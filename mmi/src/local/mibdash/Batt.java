package local.mibdash;

import java.io.File;
import java.io.FileOutputStream;

/*
 * 1.0.1-beta3: battery page. The ESP32 measures the battery itself (divider,
 * "v=125" tenths of a volt) and sends the last park in every packet:
 *
 *   slp=812 vsl=126 vmn=124 slw=3 crk=101
 *
 *   slp minutes asleep, vsl volts at switch-off, vmn lowest while parked
 *   (tenths), slw wakes without engine, crk lowest while cranking (tenths,
 *   only when the module was awake at the start).
 *
 * The MMI keeps the last 5 finished parks (taken while the engine runs, so
 * the park is over) and the last cranking value in
 * /mnt/persist/mibdash/battery.txt:
 *
 *   crk=101
 *   park 812 126 124
 *   ...newest first
 *
 * A module without the divider sends no "v": no battery page.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Batt {
    static final String FILE = Root.f("/mnt/persist/mibdash/battery.txt");
    static final int KEEP = 5;
    static final int NONE = Integer.MIN_VALUE;
    private static final String[] NOTE_KEYS = {"v", "rpm", "slp", "vsl", "vmn", "crk", "vrs", "volt"};

    /* Rating: 0 good, 1 weakening, 2 to check, NONE not known. */
    static final int GOOD = 0;
    static final int WEAK = 1;
    static final int CHECK = 2;
    /* Rest voltage counts only after a park of at least this many minutes. */
    static final int REST_MIN = 120;

    private static final Object B = new Object();
    /* Guarded by B. */
    private static boolean loaded;
    private static int[] parkMin = new int[KEEP];
    private static int[] parkV0 = new int[KEEP];
    private static int[] parkVMin = new int[KEEP];
    /* beta3c: rest voltage of the park (module "vrs": last reading before the
     * last 2 min of the park), tenths; 0 = not sent (older module). */
    private static int[] parkVRest = new int[KEEP];
    /* beta3c: charging this drive (engine running over 20 s), tenths; session only. */
    private static int chgMin = NONE;
    private static int chgMax = NONE;
    private static long runSince;
    private static int parks;
    private static int crank = NONE;
    private static boolean seen;
    private static int version;

    private Batt() {
    }

    /* Receiver thread: every CMD1 packet. */
    static void note(String text) {
        int[] v = {NONE, NONE, NONE, NONE, NONE, NONE, NONE, NONE};
        Trip.readKeys(text, NOTE_KEYS, v);
        boolean write = false;
        long now = System.currentTimeMillis();
        synchronized (B) {
            load();
            boolean running = v[1] != NONE && v[1] > 300;
            if (!running) {
                runSince = 0;
            } else if (runSince == 0 || now < runSince) {
                runSince = now;
            } else if (now - runSince >= 20000L) {
                int u = v[0] != NONE && v[0] >= 50 ? v[0] : v[7] != NONE ? (v[7] + 5) / 10 : NONE;
                if (u != NONE && u > 100) {
                    if (chgMin == NONE || u < chgMin) {
                        chgMin = u;
                        version++;
                    }
                    if (chgMax == NONE || u > chgMax) {
                        chgMax = u;
                        version++;
                    }
                }
            }
            if (v[0] != NONE && v[0] >= 50 && !seen) {
                seen = true;
                write = true;
            }
            if (v[5] != NONE && v[5] > 0 && v[5] != crank) {
                crank = v[5];
                write = true;
            }
            // finished park: the engine runs, park with a voltage, not the newest one stored
            if (v[1] != NONE && v[1] > 300 && v[2] != NONE && v[3] != NONE && v[4] != NONE && v[3] > 0
                && !(parks > 0 && parkMin[0] == v[2] && parkV0[0] == v[3] && parkVMin[0] == v[4])) {
                for (int i = KEEP - 1; i > 0; i--) {
                    parkMin[i] = parkMin[i - 1];
                    parkV0[i] = parkV0[i - 1];
                    parkVMin[i] = parkVMin[i - 1];
                    parkVRest[i] = parkVRest[i - 1];
                }
                parkMin[0] = v[2];
                parkV0[0] = v[3];
                parkVMin[0] = v[4];
                parkVRest[0] = v[6] != NONE && v[6] > 0 ? v[6] : 0;
                if (parks < KEEP) {
                    parks++;
                }
                write = true;
            }
            if (write) {
                version++;
            }
        }
        if (write) {
            save();
        }
    }

    /* The page is shown once the module measured a voltage (has the divider). */
    static boolean available() {
        synchronized (B) {
            load();
            return seen || parks > 0;
        }
    }

    static int version() {
        synchronized (B) {
            return version;
        }
    }

    static int parks() {
        synchronized (B) {
            load();
            return parks;
        }
    }

    /* Park i (0 newest): {minutes, volts at switch-off, lowest}, tenths. */
    static int[] park(int i) {
        synchronized (B) {
            load();
            if (i < 0 || i >= parks) {
                return null;
            }
            int[] r = {parkMin[i], parkV0[i], parkVMin[i], parkVRest[i]};
            return r;
        }
    }

    static int crank() {
        synchronized (B) {
            load();
            return crank;
        }
    }

    /* Rest voltage of the newest park of at least REST_MIN minutes, tenths:
     * the module's "vrs" (beta3c), else the lowest of the park (older module). */
    static int rest() {
        synchronized (B) {
            load();
            for (int i = 0; i < parks; i++) {
                if (parkMin[i] >= REST_MIN && (parkVRest[i] > 0 || parkVMin[i] > 0)) {
                    return parkVRest[i] > 0 ? parkVRest[i] : parkVMin[i];
                }
            }
            return NONE;
        }
    }

    /* beta3c: charging this drive, tenths; NONE before 20 s of engine running. */
    static int chargeMin() {
        synchronized (B) {
            return chgMin;
        }
    }

    static int chargeMax() {
        synchronized (B) {
            return chgMax;
        }
    }

    static int rateCharge(int tenths) {
        return tenths == NONE ? NONE : tenths < 132 ? WEAK : tenths > 149 ? WEAK : GOOD;
    }

    static int rateRest(int tenths) {
        return tenths == NONE ? NONE : tenths >= 125 ? GOOD : tenths >= 122 ? WEAK : CHECK;
    }

    static int rateCrank(int tenths) {
        return tenths == NONE ? NONE : tenths >= 100 ? GOOD : tenths >= 96 ? WEAK : CHECK;
    }

    /* beta3c: from the rest voltage only (cranking is caught too rarely -
     * the module sleeps when the engine starts; author 19.12). */
    static int rating() {
        return rateRest(rest());
    }

    /* Caller holds B. */
    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        String text = Trip.readFile(FILE);
        if (text == null) {
            return;
        }
        int i = 0;
        int len = text.length();
        while (i < len) {
            int e = text.indexOf('\n', i);
            if (e < 0) {
                e = len;
            }
            String l = text.substring(i, e).trim();
            i = e + 1;
            if (l.startsWith("crk=")) {
                try {
                    crank = Integer.parseInt(l.substring(4));
                } catch (NumberFormatException x) {
                    // ignore
                }
            } else if (l.equals("seen")) {
                seen = true;
            } else if (l.startsWith("park ") && parks < KEEP) {
                int a = l.indexOf(' ', 5);
                int b = a < 0 ? -1 : l.indexOf(' ', a + 1);
                if (b < 0) {
                    continue;
                }
                int c = l.indexOf(' ', b + 1);
                try {
                    parkMin[parks] = Integer.parseInt(l.substring(5, a));
                    parkV0[parks] = Integer.parseInt(l.substring(a + 1, b));
                    parkVMin[parks] = Integer.parseInt(c < 0 ? l.substring(b + 1) : l.substring(b + 1, c));
                    parkVRest[parks] = c < 0 ? 0 : Integer.parseInt(l.substring(c + 1));
                    parks++;
                } catch (NumberFormatException x) {
                    // skip the line
                }
            }
        }
    }

    private static void save() {
        StringBuffer o = new StringBuffer(160);
        synchronized (B) {
            if (seen) {
                o.append("seen\n");
            }
            if (crank != NONE) {
                o.append("crk=").append(crank).append('\n');
            }
            for (int i = 0; i < parks; i++) {
                o.append("park ").append(parkMin[i]).append(' ').append(parkV0[i]).append(' ').append(parkVMin[i]);
                if (parkVRest[i] > 0) {
                    o.append(' ').append(parkVRest[i]);
                }
                o.append('\n');
            }
        }
        FileOutputStream f = null;
        try {
            File d = new File(FILE).getParentFile();
            if (d != null && !d.exists()) {
                d.mkdirs();
            }
            f = new FileOutputStream(FILE);
            f.write(o.toString().getBytes());
        } catch (Throwable t) {
            Menu.log("battery.txt not written");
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
}
