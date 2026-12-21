package local.mibdash;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/*
 * The user's choices from the settings page: accent colour, skin, language;
 * beta4: also the ball style of Arkanoid / Pong (chosen in the game's box).
 * Kept in /mnt/persist/mibdash/settings.txt, three lines "accent=0" etc.,
 * written only when a choice changes (from the probe thread, see save()).
 * A missing or broken file gives the defaults (red, Audi, Polish).
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Settings {
    static final String FILE = Root.f("/mnt/persist/mibdash/settings.txt");

    static final int ACCENT = 0;
    static final int SKIN = 1;
    static final int LANG = 2;
    static final int BALLSTYLE = 3;   // beta4: 0 wheel, 1 turbo, 2 glow
    static final String[] KEYS = {"accent", "skin", "lang", "ball"};
    /* Number of choices for each setting. */
    static final int[] COUNT = {5, 3, 2, 3};

    /* RGB of the accent colours: red, blue, green, orange, white. */
    static final int[][] ACCENT_RGB = {
        {215, 30, 40}, {40, 130, 235}, {40, 190, 110}, {245, 140, 30}, {225, 230, 238},
    };

    private static final Object S = new Object();
    /* Guarded by S. */
    private static final int[] value = new int[4];
    private static int version;
    private static boolean dirty;
    private static boolean loaded;

    private Settings() {
    }

    static int get(int which) {
        synchronized (S) {
            load();
            return value[which];
        }
    }

    /* Changes since start; the screen redraws when this moves. */
    static int version() {
        synchronized (S) {
            return version;
        }
    }

    /* From the HMI event thread: change in memory only, save() writes it. */
    static void set(int which, int v) {
        synchronized (S) {
            load();
            if (v < 0 || v >= COUNT[which] || value[which] == v) {
                return;
            }
            value[which] = v;
            version++;
            dirty = true;
        }
    }

    /* From the probe thread. */
    static void save() {
        String text;
        synchronized (S) {
            if (!dirty) {
                return;
            }
            dirty = false;
            StringBuffer b = new StringBuffer(48);
            for (int i = 0; i < KEYS.length; i++) {
                b.append(KEYS[i]).append('=').append(value[i]).append('\n');
            }
            text = b.toString();
        }
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(FILE);
            out.write(text.getBytes());
            Menu.log("settings saved");
        } catch (Throwable t) {
            StringBuffer b = new StringBuffer("settings not saved: ");
            b.append(String.valueOf(t));
            Menu.log(b.toString());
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

    /* Caller holds S. */
    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        FileInputStream in = null;
        try {
            File f = new File(FILE);
            if (!f.exists() || f.length() > 256) {
                return;
            }
            in = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = in.read(b);
            String text = n > 0 ? new String(b, 0, n) : "";
            int i = 0;
            while (i < text.length()) {
                int end = text.indexOf('\n', i);
                if (end < 0) {
                    end = text.length();
                }
                String line = text.substring(i, end).trim();
                i = end + 1;
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String k = line.substring(0, eq);
                for (int j = 0; j < KEYS.length; j++) {
                    if (KEYS[j].equals(k)) {
                        try {
                            int v = Integer.parseInt(line.substring(eq + 1).trim());
                            if (v >= 0 && v < COUNT[j]) {
                                value[j] = v;
                            }
                        } catch (NumberFormatException e) {
                            // keep the default
                        }
                    }
                }
            }
        } catch (Throwable t) {
            // defaults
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
}
