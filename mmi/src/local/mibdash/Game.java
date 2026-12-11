package local.mibdash;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/*
 * Page 3: Tetris lying on its side. The board is 20 columns (the way pieces
 * travel, left to right) by 10 rows. Pieces enter at the left and move one
 * column right per tick; a full column (all 10 rows) clears and everything to
 * its left moves one column right.
 *
 *   roller up / down   move the piece up / down
 *   short click        rotate (or start a game)
 *   hold               back to the map (handled by Menu; the game stops)
 *   list button        pause; in the pause a click resumes, the list button
 *                      leaves (beta3b)
 * beta3b: no game while the car moves (Menu.driving()): a running game is
 * paused at once, and neither a new game nor a resume starts until it stands.
 *
 * Score: 1/2/3/4 columns at once = 100/300/500/800 x level. Level goes up
 * every 10 columns; ticks get faster. The best score is kept in
 * /mnt/persist/mibdash/tetris_best.txt.
 *
 * All state is guarded by G: the HMI event thread calls the controls, the
 * probe thread calls tick() and draws.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Game {
    static final int COLS = 20;
    static final int ROWS = 10;
    static final String BEST = Root.f("/mnt/persist/mibdash/tetris_best.txt");

    static final int IDLE = 0;
    static final int RUNNING = 1;
    static final int OVER = 2;
    static final int PAUSED = 3;

    static final Object G = new Object();

    /* Seven pieces, four rotations each, four cells (x = column, y = row). */
    private static final int[][][] SHAPES = build();

    /* Guarded by G. board[x][y] = 0 empty, else piece type + 1. */
    private static final int[][] board = new int[COLS][ROWS];
    private static int state = IDLE;
    private static int type;
    private static int rot;
    private static int px;
    private static int py;
    private static int next;
    private static int score;
    private static int lines;
    private static int level = 1;
    private static int best = -1;
    private static long nextTick;
    private static int version;
    private static int seed = (int) System.currentTimeMillis();

    private Game() {
    }

    /* ---------------------------------------------------------- controls */

    static void click() {
        synchronized (G) {
            if (state == RUNNING) {
                rotate();
            } else {
                start();
            }
        }
    }

    static void move(int dy) {
        synchronized (G) {
            if (state == RUNNING && fits(type, rot, px, py + dy)) {
                py += dy;
                version++;
            }
        }
    }

    static boolean running() {
        synchronized (G) {
            return state == RUNNING;
        }
    }

    static boolean paused() {
        synchronized (G) {
            return state == PAUSED;
        }
    }

    /* beta3b: list button or driving. */
    static void pause() {
        synchronized (G) {
            if (state == RUNNING) {
                state = PAUSED;
                version++;
            }
        }
    }

    static void resume() {
        synchronized (G) {
            if (state == PAUSED) {
                state = RUNNING;
                nextTick = System.currentTimeMillis() + interval();
                version++;
            }
        }
    }

    /* Leaving the page or the menu: an unfinished game is dropped. */
    static void stop() {
        synchronized (G) {
            if (state == RUNNING || state == PAUSED) {
                state = IDLE;
                version++;
            }
        }
    }

    /* From the probe thread: move the piece on as many ticks as are due. */
    static void tick(long now) {
        synchronized (G) {
            if (state != RUNNING) {
                return;
            }
            if (now - nextTick > 5000L || now < nextTick - 5000L) {
                nextTick = now; // clock jump
            }
            int guard = 0;
            while (state == RUNNING && now >= nextTick && guard++ < 4) {
                nextTick += interval();
                if (fits(type, rot, px + 1, py)) {
                    px++;
                } else {
                    lock();
                }
                version++;
            }
        }
    }

    static long msToNextTick(long now) {
        synchronized (G) {
            if (state != RUNNING) {
                return 1000L;
            }
            long d = nextTick - now;
            return d < 5L ? 5L : d;
        }
    }

    /* Best score so far (0 if none). */
    static int best() {
        synchronized (G) {
            if (best < 0) {
                loadBest();
            }
            return best;
        }
    }

    static int version() {
        synchronized (G) {
            return version;
        }
    }

    /* ------------------------------------------------------------ rules */

    private static void start() {
        for (int x = 0; x < COLS; x++) {
            for (int y = 0; y < ROWS; y++) {
                board[x][y] = 0;
            }
        }
        score = 0;
        lines = 0;
        level = 1;
        loadBest();
        next = random();
        state = RUNNING;
        spawn();
        nextTick = System.currentTimeMillis() + interval();
        version++;
    }

    private static void spawn() {
        type = next;
        next = random();
        rot = 0;
        px = -minX(type, rot);
        py = ROWS / 2 - 2;
        if (!fits(type, rot, px, py)) {
            state = OVER;
            if (score > best) {
                best = score;
                saveBest();
            }
        }
    }

    private static void rotate() {
        int r = (rot + 1) & 3;
        int[] kicks = {0, -1, 1, -2, 2};
        for (int i = 0; i < kicks.length; i++) {
            if (fits(type, r, px, py + kicks[i])) {
                rot = r;
                py += kicks[i];
                version++;
                return;
            }
        }
        // also try one column back (against the right wall or the pile)
        if (fits(type, r, px - 1, py)) {
            rot = r;
            px--;
            version++;
        }
    }

    private static void lock() {
        int[] c = SHAPES[type][rot];
        for (int i = 0; i < 4; i++) {
            int x = px + c[2 * i];
            int y = py + c[2 * i + 1];
            if (x >= 0 && x < COLS && y >= 0 && y < ROWS) {
                board[x][y] = type + 1;
            }
        }
        int cleared = 0;
        for (int x = COLS - 1; x >= 0; x--) {
            boolean full = true;
            for (int y = 0; y < ROWS; y++) {
                if (board[x][y] == 0) {
                    full = false;
                    break;
                }
            }
            if (full) {
                cleared++;
                for (int k = x; k > 0; k--) {
                    for (int y = 0; y < ROWS; y++) {
                        board[k][y] = board[k - 1][y];
                    }
                }
                for (int y = 0; y < ROWS; y++) {
                    board[0][y] = 0;
                }
                x++; // check the same column again
            }
        }
        if (cleared > 0) {
            int[] pts = {0, 100, 300, 500, 800};
            score += pts[cleared] * level;
            lines += cleared;
            level = 1 + lines / 10;
        }
        spawn();
    }

    private static long interval() {
        long ms = 320L - (level - 1) * 25L;
        return ms < 80L ? 80L : ms;
    }

    private static boolean fits(int t, int r, int x0, int y0) {
        int[] c = SHAPES[t][r];
        for (int i = 0; i < 4; i++) {
            int x = x0 + c[2 * i];
            int y = y0 + c[2 * i + 1];
            if (x < 0 || x >= COLS || y < 0 || y >= ROWS) {
                return false;
            }
            if (board[x][y] != 0) {
                return false;
            }
        }
        return true;
    }

    private static int minX(int t, int r) {
        int[] c = SHAPES[t][r];
        int m = 99;
        for (int i = 0; i < 4; i++) {
            if (c[2 * i] < m) {
                m = c[2 * i];
            }
        }
        return m;
    }

    private static int random() {
        seed = seed * 1103515245 + 12345;
        int v = (seed >>> 16) % 7;
        return v < 0 ? -v : v;
    }

    /* Pieces as 4x4 masks (rows top to bottom), rotated in code. */
    private static int[][][] build() {
        String[] base = {
            "....XXXX........", // I
            "XX..XX..........", // O
            ".X..XXX.........", // T
            ".XX.XX..........", // S
            "XX...XX.........", // Z
            "X...XXX.........", // J
            "..X.XXX.........", // L
        };
        int[][][] s = new int[7][4][8];
        for (int t = 0; t < 7; t++) {
            boolean[][] m = new boolean[4][4];
            for (int i = 0; i < 16; i++) {
                m[i % 4][i / 4] = base[t].charAt(i) == 'X';
            }
            int size = t == 0 || t == 1 ? 4 : 3;
            for (int r = 0; r < 4; r++) {
                int n = 0;
                for (int y = 0; y < 4; y++) {
                    for (int x = 0; x < 4; x++) {
                        if (m[x][y]) {
                            s[t][r][2 * n] = x;
                            s[t][r][2 * n + 1] = y;
                            n++;
                        }
                    }
                }
                // rotate clockwise inside the piece's box
                boolean[][] o = new boolean[4][4];
                for (int y = 0; y < size; y++) {
                    for (int x = 0; x < size; x++) {
                        if (m[x][y]) {
                            o[size - 1 - y][x] = true;
                        }
                    }
                }
                if (t == 1) {
                    o = m; // O does not turn
                }
                m = o;
            }
        }
        return s;
    }

    /* ------------------------------------------------------- for drawing */

    /* Copies the board with the falling piece in it; returns the state. */
    static int snapshot(int[][] into, int[] numbers) {
        synchronized (G) {
            for (int x = 0; x < COLS; x++) {
                System.arraycopy(board[x], 0, into[x], 0, ROWS);
            }
            if (state == RUNNING || state == PAUSED) {
                int[] c = SHAPES[type][rot];
                for (int i = 0; i < 4; i++) {
                    int x = px + c[2 * i];
                    int y = py + c[2 * i + 1];
                    if (x >= 0 && x < COLS && y >= 0 && y < ROWS) {
                        into[x][y] = type + 1;
                    }
                }
            }
            if (best < 0) {
                loadBest();
            }
            numbers[0] = score;
            numbers[1] = lines;
            numbers[2] = level;
            numbers[3] = best;
            numbers[4] = next;
            return state;
        }
    }

    /* The next piece's cells in rotation 0, for the preview. */
    static int[] cells(int t) {
        return SHAPES[t][0];
    }

    private static void loadBest() {
        best = 0;
        FileInputStream in = null;
        try {
            File f = new File(BEST);
            if (!f.exists() || f.length() > 32) {
                return;
            }
            in = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = in.read(b);
            if (n > 0) {
                best = Integer.parseInt(new String(b, 0, n).trim());
            }
        } catch (Throwable t) {
            best = 0;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable t) {
                    // ignore
                }
            }
        }
    }

    private static void saveBest() {
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(BEST);
            out.write(String.valueOf(best).getBytes());
        } catch (Throwable t) {
            // a lost record is not worth more
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Throwable t) {
                    // ignore
                }
            }
        }
    }
}
