package local.mibdash;

import java.io.FileOutputStream;

/*
 * Acceleration timing (P6). The ESP32 measures (it asks only for the speed,
 * 20-30 times a second, and works out the crossing moments between
 * readings); the MMI arms it, shows the run and keeps the records.
 *
 * To the ESP32: "PERF ARM" (start, or a new run after a result),
 * "PERF STOP". From it, about 10 times a second while armed:
 *
 *   PERF1 id=3 st=ready v=0 t=0 d=0
 *   PERF1 id=3 st=run v=87 t=5120 d=742 t100=0 t60=0 t200=0
 *   PERF1 id=3 st=done v=131 t=14420 d=2310 t100=7120 t60=5340 t200=13050 v200=142
 *
 *   st   wait (the car moves: stop first), ready (standing, go), run, done, off
 *   v    km/h, t ms since the start, d tenths of a metre
 *   t100 0-100 km/h ms, t60 60-120 km/h ms, t200 200 m ms, v200 km/h at
 *   200 m; 0 = not (yet) reached
 *
 * Records (best of each) in /mnt/persist/mibdash/perf.txt:
 *   b100=7120 b60=5340 b200=13050 v200=142
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Perf {
    static final String FILE = Root.f("/mnt/persist/mibdash/perf.txt");

    static final int OFF = 0;
    static final int WAIT = 1;
    static final int READY = 2;
    static final int RUN = 3;
    static final int DONE = 4;
    static final int NO_ESP = 5;
    static final String[] STATES = {"off", "wait", "ready", "run", "done"};

    /* Packet values. */
    static final int ID = 0;
    static final int V = 1;
    static final int T = 2;
    static final int D = 3;
    static final int T100 = 4;
    static final int T60 = 5;
    static final int T200 = 6;
    static final int V200 = 7;
    static final String[] KEYS = {"id", "v", "t", "d", "t100", "t60", "t200", "v200"};

    /* Records. */
    static final int B100 = 0;
    static final int B60 = 1;
    static final int B200 = 2;
    static final int BV200 = 3;
    static final String[] REC_KEYS = {"b100", "b60", "b200", "v200"};

    private static final Object P = new Object();
    /* Guarded by P. */
    private static int state = OFF;
    private static final int[] value = new int[KEYS.length];
    private static final int[] rec = new int[REC_KEYS.length];
    /* Which results of the last run are new records (bits 1 t100, 2 t60, 4 t200). */
    private static int newRec;
    private static int doneId = -1;
    private static boolean recLoaded;
    private static boolean recDirty;
    private static long heardAt;
    private static long askedAt;
    private static int version;

    private Perf() {
    }

    static int version() {
        synchronized (P) {
            return version;
        }
    }

    static int state() {
        synchronized (P) {
            return state;
        }
    }

    static int get(int which) {
        synchronized (P) {
            return value[which];
        }
    }

    static int record(int which) {
        synchronized (P) {
            loadRecords();
            return rec[which];
        }
    }

    static int newRecords() {
        synchronized (P) {
            return newRec;
        }
    }

    static boolean anyRecord() {
        synchronized (P) {
            loadRecords();
            return rec[B100] > 0 || rec[B60] > 0 || rec[B200] > 0;
        }
    }

    /* ------------------------------------------------------- commands */

    /* Probe thread (sends over the network). */
    static void arm() {
        synchronized (P) {
            state = WAIT;
            newRec = 0;
            for (int i = 0; i < value.length; i++) {
                value[i] = 0;
            }
            askedAt = System.currentTimeMillis();
            heardAt = 0;
            version++;
        }
        if (!Obd.sendToEsp("PERF ARM")) {
            synchronized (P) {
                state = NO_ESP;
                version++;
            }
        }
    }

    static void stop() {
        synchronized (P) {
            state = OFF;
            version++;
        }
        Obd.sendToEsp("PERF STOP");
    }

    /* HMI thread: records gone (written by save()). */
    static void clearRecords() {
        synchronized (P) {
            loadRecords();
            for (int i = 0; i < rec.length; i++) {
                rec[i] = 0;
            }
            newRec = 0;
            recDirty = true;
            version++;
        }
    }

    /* Probe thread: an armed run the ESP32 stopped answering; records file. */
    static void service(long now) {
        boolean write = false;
        StringBuffer b = null;
        synchronized (P) {
            boolean active = state == WAIT || state == READY || state == RUN;
            long last = heardAt > askedAt ? heardAt : askedAt;
            if (active && now - last > 3000L) {
                state = NO_ESP;
                version++;
            }
            if (recDirty) {
                recDirty = false;
                write = true;
                b = new StringBuffer(64);
                for (int i = 0; i < rec.length; i++) {
                    b.append(REC_KEYS[i]).append('=').append(rec[i]).append(i + 1 < rec.length ? " " : "\n");
                }
            }
        }
        if (write) {
            FileOutputStream f = null;
            try {
                f = new FileOutputStream(FILE);
                f.write(b.toString().getBytes());
            } catch (Throwable t) {
                Menu.log("perf.txt not written");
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

    /* ------------------------------------------------ packets from ESP */

    static void parse(String text) {
        int[] v = new int[KEYS.length];
        for (int i = 0; i < v.length; i++) {
            v[i] = 0;
        }
        v[ID] = -1;
        Trip.readKeys(text, KEYS, v);
        int st = -1;
        int at = text.indexOf("st=");
        if (at >= 0) {
            int end = text.indexOf(' ', at);
            String s = text.substring(at + 3, end < 0 ? text.length() : end).trim();
            for (int i = 0; i < STATES.length; i++) {
                if (STATES[i].equals(s)) {
                    st = i;
                }
            }
        }
        if (st < 0) {
            return;
        }
        boolean logIt = false;
        synchronized (P) {
            if (state == OFF && st != OFF) {
                return;                 // stopped here; the ESP32 hears it soon
            }
            heardAt = System.currentTimeMillis();
            state = st;
            System.arraycopy(v, 0, value, 0, v.length);
            if (st == DONE && v[ID] != doneId) {
                doneId = v[ID];
                logIt = true;
                loadRecords();
                newRec = 0;
                if (better(v[T100], rec[B100])) {
                    rec[B100] = v[T100];
                    newRec |= 1;
                }
                if (better(v[T60], rec[B60])) {
                    rec[B60] = v[T60];
                    newRec |= 2;
                }
                if (better(v[T200], rec[B200])) {
                    rec[B200] = v[T200];
                    rec[BV200] = v[V200];
                    newRec |= 4;
                }
                if (newRec != 0) {
                    recDirty = true;
                }
            }
            version++;
        }
        if (logIt) {
            Menu.log(text.trim());
        }
    }

    private static boolean better(int t, int best) {
        return t > 0 && (best <= 0 || t < best);
    }

    /* Caller holds P. */
    private static void loadRecords() {
        if (recLoaded) {
            return;
        }
        recLoaded = true;
        String text = Trip.readFile(FILE);
        if (text != null) {
            Trip.readKeys(text, REC_KEYS, rec);
        }
    }
}
