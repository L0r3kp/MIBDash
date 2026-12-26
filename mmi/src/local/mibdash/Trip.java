package local.mibdash;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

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
    static final String[] KEYS = new String[]{"id", "dist", "time", "fuel", "vmax", "bst", "rpm", "oil", "gbx", "regen"};
    private static final Object T = new Object();
    private static final int[] value = new int[KEYS.length];
    private static boolean loaded;
    private static int version;
    private static boolean dirty;
    private static int savedId;
    private static long savedAt;
    private static String line;
    static final long JOIN_MS = 0x6DDD00L;
    static final long CLOCK_OK_MS = 1577836800000L;
    static final String[] BKEYS;
    private static final int[] base;
    private static int hideId;
    private static long lastSeen;
    static final String[] PKEYS;
    private static final int[] park;
    private static long resetSentAt;
    private static long staleMin;

    private Trip() {
    }

    static boolean sum(int n) {
        return n == 1 || n == 2 || n == 3 || n == 9;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int get(int n) {
        Object object = T;
        synchronized (object) {
            Trip.load();
            if (n == 0) {
                return value[0];
            }
            int n2 = value[0] != Integer.MIN_VALUE && value[0] == hideId ? Integer.MIN_VALUE : value[n];
            int n3 = base[n];
            if (Trip.sum(n)) {
                if (n3 == Integer.MIN_VALUE && n2 == Integer.MIN_VALUE) {
                    return hideId != Integer.MIN_VALUE ? 0 : Integer.MIN_VALUE;
                }
                return (n3 == Integer.MIN_VALUE ? 0 : n3) + (n2 == Integer.MIN_VALUE ? 0 : n2);
            }
            if (n3 == Integer.MIN_VALUE) {
                return n2;
            }
            return n2 == Integer.MIN_VALUE || n3 > n2 ? n3 : n2;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void reset() {
        Object object = T;
        synchronized (object) {
            Trip.load();
            for (int i = 0; i < base.length; ++i) {
                Trip.base[i] = Integer.MIN_VALUE;
            }
            hideId = value[0] == Integer.MIN_VALUE ? 0 : value[0];
            ++version;
            dirty = true;
            savedAt = 0L;
        }
        Menu.log("trip: statistics reset");
        Rec.event("statistics reset");
        long l = System.currentTimeMillis();
        Trip.save(l);
        Object object2 = T;
        synchronized (object2) {
            resetSentAt = l;
        }
        Obd.sendToEsp("TRIP RESET");
    }

    private static void fold(long l) {
        int n;
        int n2;
        boolean bl = l >= 1577836800000L && lastSeen >= 1577836800000L && l >= lastSeen;
        boolean bl2 = !bl || l - lastSeen <= 0x6DDD00L;
        String string = bl ? "clock" : "clock not set";
        int[] nArray = Trip.parkNow();
        if (nArray != null) {
            n2 = nArray[0] != park[0] || nArray[1] != park[1] || nArray[2] != park[2] ? 1 : 0;
            n = n2 != 0 ? nArray[0] : 0;
            long l2 = bl ? (l - lastSeen) / 60000L : 0L;
            StringBuffer stringBuffer = new StringBuffer(n2 != 0 ? "module slept " : "module did not sleep");
            if (n2 != 0) {
                stringBuffer.append(n).append(" min");
            }
            if (bl) {
                stringBuffer.append(", MMI clock ").append(l2).append(" min");
            }
            string = stringBuffer.toString();
            bl2 = (long)n * 60000L <= 0x6DDD00L && l2 * 60000L <= 0x6DDD00L;
            for (int i = 0; i < 3; ++i) {
                Trip.park[i] = nArray[i];
            }
        }
        if (!bl2) {
            for (n2 = 0; n2 < base.length; ++n2) {
                Trip.base[n2] = Integer.MIN_VALUE;
            }
            String string2 = new StringBuffer("trip: new trip after a long stop (").append(string).append(") - statistics from zero").toString();
            Menu.log(string2);
            Rec.event(string2);
        } else if (value[0] != hideId) {
            for (n2 = 1; n2 < base.length; ++n2) {
                n = value[n2];
                if (n == Integer.MIN_VALUE) continue;
                if (Trip.sum(n2)) {
                    Trip.base[n2] = (base[n2] == Integer.MIN_VALUE ? 0 : base[n2]) + n;
                    continue;
                }
                if (base[n2] != Integer.MIN_VALUE && n <= base[n2]) continue;
                Trip.base[n2] = n;
            }
            String string3 = new StringBuffer("trip: new trip after a short stop (").append(string).append(") - added").toString();
            Menu.log(string3);
            Rec.event(string3);
        }
        hideId = Integer.MIN_VALUE;
    }

    private static int[] parkNow() {
        int n = Obd.get(25);
        if (n == Integer.MIN_VALUE) {
            return null;
        }
        int[] nArray = new int[]{n, Obd.get(26), Obd.get(27)};
        return nArray;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int version() {
        Object object = T;
        synchronized (object) {
            return version;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void parse(String string) {
        int[] nArray = new int[KEYS.length];
        for (int i = 0; i < nArray.length; ++i) {
            nArray[i] = Integer.MIN_VALUE;
        }
        Trip.read(string, nArray);
        if (nArray[0] == Integer.MIN_VALUE) {
            return;
        }
        long l = System.currentTimeMillis();
        Object object = T;
        synchronized (object) {
            boolean bl;
            int n;
            int[] nArray2;
            Trip.load();
            int n2 = value[0];
            if (park[0] == Integer.MIN_VALUE && (nArray2 = Trip.parkNow()) != null) {
                for (n = 0; n < 3; ++n) {
                    Trip.park[n] = nArray2[n];
                }
                dirty = true;
            }
            if (n2 != Integer.MIN_VALUE && nArray[0] == n2 && (Trip.less(nArray[1], value[1]) || Trip.less(nArray[2], value[2]))) {
                return;
            }
            if (n2 != Integer.MIN_VALUE && nArray[0] != n2) {
                Trip.fold(l);
            }
            boolean bl2 = bl = nArray[1] != value[1] || nArray[2] != value[2] || nArray[0] != n2;
            if (bl && n2 != Integer.MIN_VALUE && nArray[0] == n2 && nArray[0] != hideId && l >= 1577836800000L && lastSeen >= 1577836800000L && l >= lastSeen && l - lastSeen > 0x6DDD00L) {
                staleMin = (l - lastSeen) / 60000L;
            }
            // 1.0.2-rc2: time counts only while moving, so a stop with the ignition
            // on changes nothing - still "seen" while the engine ECU answers
            if ((bl || Obd.get(Obd.RPM) != Integer.MIN_VALUE) && l >= 1577836800000L) {
                lastSeen = l;
            }
            n = 0;
            for (int i = 0; i < nArray.length; ++i) {
                if (value[i] == nArray[i]) continue;
                Trip.value[i] = nArray[i];
                n = 1;
            }
            if (n != 0) {
                ++version;
                dirty = true;
                line = string.trim();
            }
            if (hideId == Integer.MIN_VALUE || nArray[0] != hideId || l - resetSentAt < 10000L && l >= resetSentAt) {
                return;
            }
            resetSentAt = l;
        }
        Obd.sendToEsp("TRIP RESET");
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void checkStale() {
        long l;
        Object object = T;
        synchronized (object) {
            l = staleMin;
            staleMin = -1L;
        }
        if (l < 0L) {
            return;
        }
        object = new StringBuffer("trip: same trip after a long stop (MMI clock ").append(l).append(" min) - statistics from zero").toString();
        Menu.log((String)object);
        Rec.event((String)object);
        Trip.reset();
    }

    private static boolean less(int n, int n2) {
        return n != Integer.MIN_VALUE && n2 != Integer.MIN_VALUE && n < n2;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void save(long l) {
        String string;
        Object object = T;
        synchronized (object) {
            int n;
            if (!dirty || value[0] == savedId && l - savedAt < 60000L) {
                return;
            }
            dirty = false;
            savedId = value[0];
            savedAt = l;
            StringBuffer stringBuffer = new StringBuffer(line.length() + 160);
            stringBuffer.append(line).append('\n').append("base");
            for (n = 0; n < BKEYS.length; ++n) {
                int n2;
                n2 = n == 0 ? hideId : (n == BKEYS.length - 1 ? (int)(lastSeen / 1000L) : base[n]);
                if (n2 == Integer.MIN_VALUE) continue;
                stringBuffer.append(' ').append(BKEYS[n]).append('=').append(n2);
            }
            for (n = 0; n < PKEYS.length; ++n) {
                if (park[n] == Integer.MIN_VALUE) continue;
                stringBuffer.append(' ').append(PKEYS[n]).append('=').append(park[n]);
            }
            string = stringBuffer.toString();
        }
        object = null;
        try {
            object = new FileOutputStream(FILE);
            ((FileOutputStream)object).write(string.getBytes());
            ((FileOutputStream)object).write(10);
        }
        catch (Throwable throwable) {
            Menu.log("trip.txt not written");
        }
        finally {
            if (object != null) {
                try {
                    ((FileOutputStream)object).close();
                }
                catch (Throwable throwable) {}
            }
        }
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        for (int i = 0; i < value.length; ++i) {
            Trip.value[i] = Integer.MIN_VALUE;
            Trip.base[i] = Integer.MIN_VALUE;
        }
        String string = Trip.readFile(FILE);
        if (string != null) {
            int n = string.indexOf(10);
            String string2 = n < 0 ? string : string.substring(0, n);
            Trip.read(string2, value);
            line = string2.trim();
            savedId = value[0];
            if (n >= 0) {
                int n2;
                int[] nArray = new int[BKEYS.length];
                for (n2 = 0; n2 < nArray.length; ++n2) {
                    nArray[n2] = Integer.MIN_VALUE;
                }
                Trip.readKeys(string.substring(n + 1), BKEYS, nArray);
                for (n2 = 1; n2 < KEYS.length; ++n2) {
                    Trip.base[n2] = nArray[n2];
                }
                hideId = nArray[0];
                int[] nArray2 = new int[]{Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
                Trip.readKeys(string.substring(n + 1), PKEYS, nArray2);
                for (int i = 0; i < 3; ++i) {
                    Trip.park[i] = nArray2[i];
                }
                lastSeen = nArray[BKEYS.length - 1] == Integer.MIN_VALUE ? 0L : (long)nArray[BKEYS.length - 1] * 1000L;
            }
        }
    }

    static void read(String string, int[] nArray) {
        Trip.readKeys(string, KEYS, nArray);
    }

    static void readKeys(String string, String[] stringArray, int[] nArray) {
        int n = 0;
        int n2 = string.length();
        block2: while (n < n2) {
            while (n < n2 && string.charAt(n) <= ' ') {
                ++n;
            }
            int n3 = n;
            while (n < n2 && string.charAt(n) > ' ') {
                ++n;
            }
            int n4 = string.indexOf(61, n3);
            if (n4 <= n3 || n4 >= n) continue;
            String string2 = string.substring(n3, n4);
            for (int i = 0; i < stringArray.length; ++i) {
                if (!stringArray[i].equals(string2)) continue;
                try {
                    nArray[i] = Integer.parseInt(string.substring(n4 + 1, n));
                }
                catch (NumberFormatException numberFormatException) {}
                continue block2;
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    static String readFile(String string) {
        String string2;
        File file = new File(string);
        if (!file.exists()) return null;
        if (file.length() > 4096L) {
            return null;
        }
        FileInputStream fileInputStream = null;
        try {
            int n;
            int n2;
            fileInputStream = new FileInputStream(file);
            byte[] byArray = new byte[(int)file.length()];
            for (n = 0; n < byArray.length && (n2 = fileInputStream.read(byArray, n, byArray.length - n)) >= 0; n += n2) {
            }
            string2 = new String(byArray, 0, n);
            if (fileInputStream == null) return string2;
        }
        catch (Throwable throwable) {
            try {
                String string3 = null;
                return string3;
            }
            catch (Throwable throwable2) {
                throw throwable2;
            }
            finally {
                if (fileInputStream != null) {
                    try {
                        fileInputStream.close();
                    }
                    catch (Throwable throwable3) {}
                }
            }
        }
        try {
            fileInputStream.close();
            return string2;
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        return string2;
    }

    static {
        savedId = Integer.MIN_VALUE;
        line = "";
        BKEYS = new String[]{"hide", "bdist", "btime", "bfuel", "bvmax", "bbst", "brpm", "boil", "bgbx", "bregen", "seen"};
        base = new int[KEYS.length];
        hideId = Integer.MIN_VALUE;
        PKEYS = new String[]{"pslp", "pvsl", "pvmn"};
        park = new int[]{Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        staleMin = -1L;
    }
}

