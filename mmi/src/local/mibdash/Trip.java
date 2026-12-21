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
 * 1.0.1-beta3: the page no longer starts from zero at every drive-off. When
 * the ESP32 starts a new trip (other id, or distance / time going down) and
 * the last change of the old one is at most 2 h ago, the old trip is added
 * to a base: distance, time, fuel and regeneration summed, maxima kept. The
 * page shows base + current trip (sums) and max(base, current) (maxima).
 * After more than 2 h the base is dropped. With the MMI clock not set or
 * gone back the base is kept (manual reset in the menu). The base, the time
 * of the last change (s) and "hide" are line 2 of trip.txt, so an MMI
 * restart counts nothing twice. Manual reset: base empty, the current trip
 * hidden until the ESP32 sends a new one ("TRIP RESET" asks it to).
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
    /* beta3: earlier trips of this drive (guarded by T). */
    static final long JOIN_MS = 2L * 3600L * 1000L;
    static final long CLOCK_OK_MS = 1577836800000L;   // 2020-01-01: before that the MMI clock is not set
    static final String[] BKEYS = {"hide", "bdist", "btime", "bfuel", "bvmax", "bbst", "brpm", "boil", "bgbx", "bregen", "seen"};
    private static final int[] base = new int[KEYS.length];
    private static int hideId = NONE;
    private static long lastSeen;
    /* beta3c: the MMI clock on this unit counts from the MMI start (rec.log
     * 18.12: "48.1"), so the stop length comes from the module: its last park
     * (Obd SLP minutes asleep, VSL, VMN). A park other than the one stored here
     * = the module slept since the last trip; its minutes decide. The same
     * park = no sleep (MMI kept on, module restart) - added. */
    static final String[] PKEYS = {"pslp", "pvsl", "pvmn"};
    private static final int[] park = {NONE, NONE, NONE};
    private static long resetSentAt;

    private Trip() {
    }

    static boolean sum(int which) {
        return which == DIST || which == TIME || which == FUEL || which == REGEN;
    }

    /* What the page shows: base + current trip (beta3). */
    static int get(int which) {
        synchronized (T) {
            load();
            if (which == ID) {
                return value[ID];
            }
            int c = value[ID] != NONE && value[ID] == hideId ? NONE : value[which];
            int b = base[which];
            if (sum(which)) {
                if (b == NONE && c == NONE) {
                    return hideId != NONE ? 0 : NONE;
                }
                return (b == NONE ? 0 : b) + (c == NONE ? 0 : c);
            }
            if (b == NONE) {
                return c;
            }
            return c == NONE || b > c ? b : c;
        }
    }

    /* Menu: the statistics reset (after the confirmation). */
    static void reset() {
        synchronized (T) {
            load();
            for (int i = 0; i < base.length; i++) {
                base[i] = NONE;
            }
            hideId = value[ID] == NONE ? 0 : value[ID];
            version++;
            dirty = true;
            savedAt = 0;
        }
        Menu.log("trip: statistics reset");
        Rec.event("statistics reset");
        long now = System.currentTimeMillis();
        save(now);
        synchronized (T) {
            resetSentAt = now;
        }
        Obd.sendToEsp("TRIP RESET");
    }

    /* Caller holds T: the current trip goes into the base (or the base is dropped). */
    private static void fold(long now) {
        boolean clockOk = now >= CLOCK_OK_MS && lastSeen >= CLOCK_OK_MS && now >= lastSeen;
        boolean join = !clockOk || now - lastSeen <= JOIN_MS;
        String why = clockOk ? "clock" : "clock not set";
        int[] cur = parkNow();
        if (cur != null) {
            boolean fresh = cur[0] != park[0] || cur[1] != park[1] || cur[2] != park[2];
            int gap = fresh ? cur[0] : 0;
            join = gap * 60000L <= JOIN_MS;
            why = fresh ? new StringBuffer("module slept ").append(gap).append(" min").toString() : "module did not sleep";
            for (int i = 0; i < 3; i++) {
                park[i] = cur[i];
            }
        }
        if (!join) {
            for (int i = 0; i < base.length; i++) {
                base[i] = NONE;
            }
            String m = new StringBuffer("trip: new trip after a long stop (").append(why).append(") - statistics from zero").toString();
            Menu.log(m);
            Rec.event(m);
        } else if (value[ID] != hideId) {
            for (int i = 1; i < base.length; i++) {
                int c = value[i];
                if (c == NONE) {
                    continue;
                }
                if (sum(i)) {
                    base[i] = (base[i] == NONE ? 0 : base[i]) + c;
                } else if (base[i] == NONE || c > base[i]) {
                    base[i] = c;
                }
            }
            String m = new StringBuffer("trip: new trip after a short stop (").append(why).append(") - added").toString();
            Menu.log(m);
            Rec.event(m);
        }
        hideId = NONE;
    }

    /* The module's last park {minutes, V at switch-off, lowest} (tenths), null if not sent. */
    private static int[] parkNow() {
        int m = Obd.get(Obd.SLP);
        if (m == NONE) {
            return null;
        }
        int[] r = {m, Obd.get(Obd.VSL), Obd.get(Obd.VMN)};
        return r;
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
        long now = System.currentTimeMillis();
        synchronized (T) {
            load();
            int oldId = value[ID];
            if (park[0] == NONE) {
                int[] cur = parkNow();   // first look at the module's park: nothing to compare yet
                if (cur != null) {
                    for (int i = 0; i < 3; i++) {
                        park[i] = cur[i];
                    }
                    dirty = true;
                }
            }
            if (oldId != NONE && v[ID] == oldId && (less(v[DIST], value[DIST]) || less(v[TIME], value[TIME]))) {
                // beta3c: the module restarted (update) and repeats its last saved
                // state of this trip (saved once a minute) - not a new trip
                return;
            }
            if (oldId != NONE && v[ID] != oldId) {
                fold(now);
            }
            if (v[DIST] != value[DIST] || v[TIME] != value[TIME] || v[ID] != oldId) {
                if (now >= CLOCK_OK_MS) {
                    lastSeen = now;   // only while the trip moves on, not while the old one is repeated
                }
            }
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
            if (hideId == NONE || v[ID] != hideId || (now - resetSentAt < 10000L && now >= resetSentAt)) {
                return;
            }
            resetSentAt = now;
        }
        Obd.sendToEsp("TRIP RESET");   // the module did not get it yet: ask again every 10 s
    }

    private static boolean less(int a, int b) {
        return a != NONE && b != NONE && a < b;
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
            StringBuffer o = new StringBuffer(line.length() + 160);
            o.append(line).append('\n').append("base");
            for (int i = 0; i < BKEYS.length; i++) {
                int x = i == 0 ? hideId : i == BKEYS.length - 1 ? (int) (lastSeen / 1000L) : base[i];
                if (x != NONE) {
                    o.append(' ').append(BKEYS[i]).append('=').append(x);
                }
            }
            for (int i = 0; i < PKEYS.length; i++) {
                if (park[i] != NONE) {
                    o.append(' ').append(PKEYS[i]).append('=').append(park[i]);
                }
            }
            out = o.toString();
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
            base[i] = NONE;
        }
        String text = readFile(FILE);
        if (text != null) {
            int nl = text.indexOf('\n');
            String first = nl < 0 ? text : text.substring(0, nl);
            read(first, value);
            line = first.trim();
            savedId = value[ID];
            if (nl >= 0) {
                int[] b = new int[BKEYS.length];
                for (int i = 0; i < b.length; i++) {
                    b[i] = NONE;
                }
                readKeys(text.substring(nl + 1), BKEYS, b);
                for (int i = 1; i < KEYS.length; i++) {
                    base[i] = b[i];
                }
                hideId = b[0];
                int[] pk = {NONE, NONE, NONE};
                readKeys(text.substring(nl + 1), PKEYS, pk);
                for (int i = 0; i < 3; i++) {
                    park[i] = pk[i];
                }
                lastSeen = b[BKEYS.length - 1] == NONE ? 0L : (long) b[BKEYS.length - 1] * 1000L;
            }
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
