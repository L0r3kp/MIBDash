package local.mibdash;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/*
 * 1.0.1-beta4: two ball games on the games page, both lying on their side
 * like the Tetris (the roller moves up / down only):
 *
 *   ARKANOID  the paddle on the left, bricks on the right; 3 lives, a new
 *             level when the bricks are gone (other layout, faster ball).
 *   PONG      the player on the left, the MMI on the right; first to 7.
 *
 *   roller up / down   paddle up / down (PADDLE_STEP px a step)
 *   short click        launch the ball (Arkanoid; Pong serves by itself)
 *   hold               back to the map (Menu; the game stops)
 *   list button        pause; in the pause a click resumes, the list button
 *                      leaves (as the Tetris)
 * No game while the car moves (Menu.driving()), as the Tetris.
 *
 * Field 480 x 160 px at FX0, FY0 (the Tetris board's height). Physics in
 * 4 ms steps from tick(); the picture about every FRAME_MS.
 *
 * Best: Arkanoid score in arkanoid_best.txt, Pong games won in pong_wins.txt
 * (/mnt/persist/mibdash/).
 *
 * All state guarded by G: the HMI event thread calls the controls, the probe
 * thread calls tick() and Screen reads snapshot().
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Ball {
    static final int ARKANOID = 0;
    static final int PONG = 1;

    static final int IDLE = 0;
    static final int RUNNING = 1;
    static final int OVER = 2;
    static final int PAUSED = 3;

    /* Field (Screen draws it here). */
    static final int FX0 = 200;               // beta4: from x 200 - the cluster's speed-limit sign covers about x 130-185, y 50-120 (a tester 19.12)
    static final int FY0 = 64;
    static final int FW = 440;
    static final int FH = 160;
    static final int FX1 = FX0 + FW;
    static final int FY1 = FY0 + FH;

    static final int BALL = 14;   // beta4: 14 px so the wheel / turbo / glow styles are readable (was 8)
    static final int PAD_W = 6;
    static final int PAD_H = 36;
    static final int PAD_X = FX0 + 6;                 // player's paddle, left
    static final int CPU_X = FX1 - 6 - PAD_W;         // Pong: the MMI's paddle, right
    static final int PADDLE_STEP = 12;

    /* Arkanoid bricks: BCOLS x BROWS cells of CELL_W x CELL_H at the right. */
    static final int BCOLS = 7;
    static final int BROWS = 8;
    static final int CELL_W = 24;
    static final int CELL_H = 20;
    static final int BX0 = FX1 - 8 - BCOLS * CELL_W;
    static final int LIVES = 3;
    static final int PONG_TO = 7;

    static final long FRAME_MS = 60L;
    private static final double STEP_S = 0.004;
    private static final String[] BEST = {
        Root.f("/mnt/persist/mibdash/arkanoid_best.txt"),
        Root.f("/mnt/persist/mibdash/pong_wins.txt"),
    };

    static final Object G = new Object();

    /* Guarded by G. */
    private static int mode = ARKANOID;
    private static int state = IDLE;
    private static boolean held;          // ball waits on the paddle (Arkanoid) / serve pause (Pong)
    private static long serveAt;          // Pong: the serve goes at
    private static double bx;             // ball's top left, px
    private static double by;
    private static double vx;             // px/s
    private static double vy;
    private static double spin;           // beta4: rolling angle (rad) for the ball styles, guarded by G
    private static double speed;
    private static double padY;           // player's paddle top
    private static double cpuY;           // Pong: the MMI's paddle top
    private static double cpuAim;         // Pong: the MMI's error for this rally
    private static final int[][] bricks = new int[BCOLS][BROWS];   // 0 none, else hits left (colour)
    private static int left;              // bricks left
    private static int score;             // Arkanoid points / Pong player's points
    private static int other;             // Arkanoid lives / Pong the MMI's points
    private static int level = 1;
    private static boolean won;           // Pong: last game
    private static final int[] best = {-1, -1};
    private static long last;
    private static int version;
    private static int seed = (int) System.currentTimeMillis();

    private Ball() {
    }

    /* ---------------------------------------------------------- controls */

    /* Menu: which game the page shows (stops the other one's run). */
    static void select(int m) {
        synchronized (G) {
            if (m != mode) {
                state = IDLE;
                mode = m;
                version++;
            }
        }
    }

    static int mode() {
        synchronized (G) {
            return mode;
        }
    }

    static void start() {
        synchronized (G) {
            loadBest(mode);
            score = 0;
            level = 1;
            won = false;
            other = mode == ARKANOID ? LIVES : 0;
            if (mode == ARKANOID) {
                layout();
            }
            padY = FY0 + (FH - PAD_H) / 2;
            cpuY = padY;
            state = RUNNING;
            last = 0;
            serve(System.currentTimeMillis(), true);
            version++;
        }
    }

    /* Click while running: Arkanoid launches the held ball. */
    static void click() {
        synchronized (G) {
            if (state == RUNNING && held && mode == ARKANOID) {
                held = false;
                double a = (random() % 60 - 30) * Math.PI / 180.0;
                vx = speed * Math.cos(a);
                vy = speed * Math.sin(a);
                version++;
            }
        }
    }

    static void move(int d) {
        synchronized (G) {
            if (state != RUNNING) {
                return;
            }
            padY += d * PADDLE_STEP;
            if (padY < FY0) {
                padY = FY0;
            }
            if (padY > FY1 - PAD_H) {
                padY = FY1 - PAD_H;
            }
            if (held && mode == ARKANOID) {
                by = padY + (PAD_H - BALL) / 2;
            }
            version++;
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
                last = 0;
                if (serveAt != 0) {
                    serveAt = System.currentTimeMillis() + 800L;
                }
                version++;
            }
        }
    }

    static void stop() {
        synchronized (G) {
            if (state != IDLE && state != OVER) {
                if (mode == ARKANOID && score > 0) {
                    saveBest(ARKANOID);   // left half way: the record still counts
                }
                state = IDLE;
                version++;
            }
        }
    }

    static int version() {
        synchronized (G) {
            return version;
        }
    }

    /* Arkanoid best score / Pong games won (0 if none). */
    static int best(int m) {
        synchronized (G) {
            if (best[m] < 0) {
                loadBest(m);
            }
            return best[m];
        }
    }

    static long msToNextTick(long now) {
        synchronized (G) {
            return state == RUNNING ? FRAME_MS : 1000L;
        }
    }

    /* Probe thread: moves the ball up to now. */
    static void tick(long now) {
        synchronized (G) {
            if (state != RUNNING) {
                return;
            }
            if (last == 0 || now < last || now - last > 250L) {
                last = now;
                return;
            }
            double dt = (now - last) / 1000.0;
            last = now;
            if (held) {
                if (mode == PONG && now >= serveAt) {
                    held = false;
                    serveAt = 0;
                }
                cpuMove(dt);
                version++;
                return;
            }
            int n = (int) (dt / STEP_S) + 1;
            double s = dt / n;
            for (int i = 0; i < n && state == RUNNING && !held; i++) {
                step(s, now);
            }
            cpuMove(dt);
            version++;
        }
    }

    /* For Screen: numbers {state, score, other, level, best, won, held, mode}. */
    static int snapshot(int[] num, double[] pos, int[][] cells) {
        synchronized (G) {
            num[0] = state;
            num[1] = score;
            num[2] = other;
            num[3] = level;
            num[4] = best[mode] < 0 ? 0 : best[mode];
            num[5] = won ? 1 : 0;
            num[6] = held ? 1 : 0;
            num[7] = mode;
            pos[0] = bx;
            pos[1] = by;
            pos[2] = padY;
            pos[3] = cpuY;
            if (pos.length > 5) {
                pos[4] = spin;
                pos[5] = held ? 0 : speed;
            }
            for (int x = 0; x < BCOLS; x++) {
                for (int y = 0; y < BROWS; y++) {
                    cells[x][y] = bricks[x][y];
                }
            }
            return state;
        }
    }

    /* ------------------------------------------------------------ rules */

    /* Caller holds G: ball to its start. */
    private static void serve(long now, boolean toPlayer) {
        speed = mode == ARKANOID ? 120.0 + (level - 1) * 12.0 : 125.0 + (score + other) * 4.0;   // beta4c: ~30% slower (author 20.12; was 170 + 18/level, 180 + 6/point)
        held = true;
        if (mode == ARKANOID) {
            bx = PAD_X + PAD_W + 1;
            by = padY + (PAD_H - BALL) / 2;
            vx = 0;
            vy = 0;
            serveAt = 0;
            return;
        }
        bx = FX0 + (FW - BALL) / 2;
        by = FY0 + (FH - BALL) / 2;
        double a = (random() % 50 - 25) * Math.PI / 180.0;
        vx = (toPlayer ? -1 : 1) * speed * Math.cos(a);
        vy = speed * Math.sin(a);
        cpuAim = random() % 25 - 12;
        serveAt = now + 1000L;
    }

    /* Caller holds G: one physics step. */
    private static void step(double s, long now) {
        double ox = bx;
        double oy = by;
        bx += vx * s;
        by += vy * s;
        spin += (vx < 0 ? -speed : speed) * s / (BALL / 2.0);
        if (spin > 6.283185307179586 || spin < -6.283185307179586) {
            spin = spin % 6.283185307179586;
        }
        if (by < FY0) {
            by = FY0 + (FY0 - by);
            vy = -vy;
        } else if (by > FY1 - BALL) {
            by = (FY1 - BALL) - (by - (FY1 - BALL));
            vy = -vy;
        }
        // player's paddle (left)
        if (vx < 0 && ox >= PAD_X + PAD_W && bx < PAD_X + PAD_W && by + BALL > padY && by < padY + PAD_H) {
            bx = PAD_X + PAD_W;
            bounce(padY, 1);
            return;
        }
        if (mode == PONG) {
            if (vx > 0 && ox + BALL <= CPU_X && bx + BALL > CPU_X && by + BALL > cpuY && by < cpuY + PAD_H) {
                bx = CPU_X - BALL;
                bounce(cpuY, -1);
                cpuAim = random() % 25 - 12;
                return;
            }
            if (bx + BALL < FX0) {
                other++;
                point(now, true);
            } else if (bx > FX1) {
                score++;
                point(now, false);
            }
            return;
        }
        // Arkanoid: right wall, bricks, lost ball
        if (bx > FX1 - BALL) {
            bx = (FX1 - BALL) - (bx - (FX1 - BALL));
            vx = -vx;
        }
        hitBrick(ox, oy);
        if (bx + BALL < FX0) {
            other--;
            if (other <= 0) {
                over();
            } else {
                serve(now, true);
            }
        }
    }

    /* Caller holds G: off a paddle, the angle from where it hit (up to 60 deg). */
    private static void bounce(double padTop, int dir) {
        double rel = ((by + BALL / 2.0) - (padTop + PAD_H / 2.0)) / (PAD_H / 2.0 + BALL / 2.0);
        if (rel < -1) {
            rel = -1;
        }
        if (rel > 1) {
            rel = 1;
        }
        double max = mode == ARKANOID ? 250.0 : 300.0;   // beta4c (was 360 / 420)
        speed = speed * 1.02 > max ? max : speed * 1.02;   // beta4c: +2% a hit (was 3%)
        double a = rel * 60.0 * Math.PI / 180.0;
        vx = dir * speed * Math.cos(a);
        vy = speed * Math.sin(a);
    }

    /* Caller holds G: Pong point; toPlayer: the next serve goes to the player. */
    private static void point(long now, boolean toPlayer) {
        if (score >= PONG_TO || other >= PONG_TO) {
            won = score > other;
            if (won) {
                best[PONG] = (best[PONG] < 0 ? 0 : best[PONG]) + 1;
                saveBest(PONG);
            }
            state = OVER;
            return;
        }
        serve(now, toPlayer);
    }

    /* Caller holds G: the MMI's paddle follows the ball, at most CPU px/s. */
    private static void cpuMove(double dt) {
        if (mode != PONG) {
            return;
        }
        double target = vx > 0 && !held ? by + BALL / 2.0 + cpuAim : FY0 + FH / 2.0;
        double max = (110.0 + score * 9.0) * dt;   // beta4c: the MMI's paddle slower too, with the slower ball (was 150 + 12)
        double d = target - (cpuY + PAD_H / 2.0);
        if (d > max) {
            d = max;
        } else if (d < -max) {
            d = -max;
        }
        cpuY += d;
        if (cpuY < FY0) {
            cpuY = FY0;
        }
        if (cpuY > FY1 - PAD_H) {
            cpuY = FY1 - PAD_H;
        }
    }

    /* Caller holds G: the first brick the ball touches goes; the side it came
     * from decides the bounce. */
    private static void hitBrick(double ox, double oy) {
        int c0 = cellX(bx);
        int c1 = cellX(bx + BALL - 1);
        int r0 = cellY(by);
        int r1 = cellY(by + BALL - 1);
        for (int c = c0; c <= c1; c++) {
            for (int r = r0; r <= r1; r++) {
                if (c < 0 || c >= BCOLS || r < 0 || r >= BROWS || bricks[c][r] == 0) {
                    continue;
                }
                double x0 = BX0 + c * CELL_W;
                double y0 = FY0 + r * CELL_H;
                boolean wasInX = ox + BALL > x0 && ox < x0 + CELL_W;
                boolean wasInY = oy + BALL > y0 && oy < y0 + CELL_H;
                if (wasInX && !wasInY) {
                    vy = -vy;
                    by = oy;
                } else {
                    vx = -vx;
                    bx = ox;
                }
                bricks[c][r]--;
                if (bricks[c][r] == 0) {
                    left--;
                    score += 10 * level;
                } else {
                    score += 5;
                }
                if (score > best[ARKANOID]) {
                    best[ARKANOID] = score;
                }
                if (left <= 0) {
                    level++;
                    layout();
                    serve(System.currentTimeMillis(), true);
                }
                return;
            }
        }
    }

    private static int cellX(double x) {
        double d = x - BX0;
        return d < 0 ? -1 : (int) (d / CELL_W);
    }

    private static int cellY(double y) {
        double d = y - FY0;
        return d < 0 ? -1 : (int) (d / CELL_H);
    }

    /* Caller holds G: the level's bricks. Level 1 full wall, 2 chequered,
     * 3 arrow; from 4 the far column takes two hits; then the layouts repeat. */
    private static void layout() {
        left = 0;
        int kind = (level - 1) % 3;
        for (int c = 0; c < BCOLS; c++) {
            for (int r = 0; r < BROWS; r++) {
                boolean on;
                if (kind == 0) {
                    on = c >= 1;
                } else if (kind == 1) {
                    on = (c + r) % 2 == 0;
                } else {
                    int mid = r < BROWS / 2 ? BROWS / 2 - 1 - r : r - BROWS / 2;
                    on = c >= mid;
                }
                int hits = on ? (level >= 4 && c == BCOLS - 1 ? 2 : 1) : 0;
                bricks[c][r] = hits;
                if (hits > 0) {
                    left++;
                }
            }
        }
    }

    /* Caller holds G. */
    private static void over() {
        state = OVER;
        if (mode == ARKANOID) {
            saveBest(ARKANOID);
        }
    }

    private static int random() {
        seed = seed * 1103515245 + 12345;
        int r = (seed >>> 16) & 0x7fff;
        return r;
    }

    /* Caller holds G. */
    private static void loadBest(int m) {
        best[m] = 0;
        FileInputStream in = null;
        try {
            File f = new File(BEST[m]);
            if (!f.exists() || f.length() > 32) {
                return;
            }
            in = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = in.read(b);
            if (n > 0) {
                best[m] = Integer.parseInt(new String(b, 0, n).trim());
            }
        } catch (Throwable t) {
            best[m] = 0;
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

    /* Caller holds G. */
    private static void saveBest(int m) {
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(BEST[m]);
            out.write(String.valueOf(best[m] < 0 ? 0 : best[m]).getBytes());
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
