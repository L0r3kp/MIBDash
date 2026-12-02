package local.mibdash;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/*
 * Trip statistics (P6). The ESP32 keeps them: a new trip starts when, after
 * the ignition was off (engine control unit silent), the engine runs and the
 * car moves; start-stop or switching the ignition on alone does not start
 * one. Once a second it sends
 *
 *   TRIP1 id=12 dist=48231 time=3120 fuel=3950 vmax=187 bst=1624 rpm=4210
 *         oil=104 gbx=88 regen=0
 *
 *   dist m, time s (ignition on), fuel ml, vmax km/h, bst max boost 0.1 kPa
 *   (above the outside pressure), rpm max, oil / gbx max degC, regen s of DPF
 *   regeneration in this trip. A key missing = not known.
 *
 * The last values are kept in /mnt/persist/mibdash/trip.txt (same line) so
 * the page shows the last trip before the ESP32 is heard.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Trip {
    static final String FILE = Root.f("/mnt/persist/mibdash/trip.txt");
    static final int NONE = Integer.MIN_VALUE;

    static final int ID = 0;
    static final int DIST = 1;
    static final int TIME = 2;
    static final int FUEL = 3;
    static final int VMAX = 4;
    static final int BST = 5;
    static final int RPM = 6;
    static final int OIL = 7;
    static final int GBX = 8;
    static final int REGEN = 9;
    static final String[] KEYS = {"id", "dist", "time", "fuel", "vmax", "bst", "rpm", "oil", "gbx", "regen"};

    private static final Object T = new Object();
    /* Guarded by T. */
    private static final int[] value = new int[KEYS.length];
    private static boolean loaded;
    private static int version;
    private static boolean dirty;
    private static int savedId = NONE;
    private static long savedAt;
    private static String line = "";

    private Trip() {
    }

    static int get(int which) {
        synchronized (T) {
            load();
            return value[which];
        }
    }

    static int version() {
        synchronized (T) {
            return version;
        }
    }

    /* A "TRIP1 ..." packet. */
    static void parse(String text) {
        int[] v = new int[KEYS.length];
        for (int i = 0; i < v.length; i++) {
            v[i] = NONE;
        }
        read(text, v);
        if (v[ID] == NONE) {
            return;
        }
        synchronized (T) {
            load();
            boolean changed = false;
            for (int i = 0; i < v.length; i++) {
                if (value[i] != v[i]) {
                    value[i] = v[i];
                    changed = true;
                }
            }
            if (changed) {
                version++;
                dirty = true;
                line = text.trim();
            }
        }
    }

    /* Probe thread: writes the file on a new trip and at most once a minute. */
    static void save(long now) {
        String out;
        synchronized (T) {
            if (!dirty || (value[ID] == savedId && now - savedAt < 60000L)) {
                return;
            }
            dirty = false;
            savedId = value[ID];
            savedAt = now;
            out = line;
        }
        FileOutputStream f = null;
        try {
            f = new FileOutputStream(FILE);
            f.write(out.getBytes());
            f.write('\n');
        } catch (Throwable t) {
            Menu.log("trip.txt not written");
        } finally {
            if (f != null) {
                try {
                    f.close();
                } catch (Throwable t) {
                    // ignore
                }
            }
        }
    }

    /* Caller holds T. */
    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        for (int i = 0; i < value.length; i++) {
            value[i] = NONE;
        }
        String text = readFile(FILE);
        if (text != null) {
            read(text, value);
            line = text.trim();
            savedId = value[ID];
        }
    }

    /* "key=value" pairs of KEYS into v (others ignored). */
    static void read(String text, int[] v) {
        readKeys(text, KEYS, v);
    }

    static void readKeys(String text, String[] keys, int[] v) {
        int i = 0;
        int len = text.length();
        while (i < len) {
            while (i < len && text.charAt(i) <= ' ') {
                i++;
            }
            int start = i;
            while (i < len && text.charAt(i) > ' ') {
                i++;
            }
            int eq = text.indexOf('=', start);
            if (eq <= start || eq >= i) {
                continue;
            }
            String k = text.substring(start, eq);
            for (int j = 0; j < keys.length; j++) {
                if (keys[j].equals(k)) {
                    try {
                        v[j] = Integer.parseInt(text.substring(eq + 1, i));
                    } catch (NumberFormatException e) {
                        // keep
                    }
                    break;
                }
            }
        }
    }

    static String readFile(String name) {
        File f = new File(name);
        if (!f.exists() || f.length() > 4096) {
            return null;
        }
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = 0;
            while (n < b.length) {
                int r = in.read(b, n, b.length - n);
                if (r < 0) {
                    break;
                }
                n += r;
            }
            return new String(b, 0, n);
        } catch (Throwable t) {
            return null;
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
