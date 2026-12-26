package local.mibdash;


final class GW {
    static final int NONE = Integer.MIN_VALUE;
    static final int M_OIL = 0;
    static final int M_COOL = 1;
    static final int M_GBX = 2;
    static final int M_BST = 3;
    static final int M_RPM = 4;
    static final int M_IAT = 5;
    static final int M_VOLT = 6;
    static final int M_SOOTC = 7;
    static final int M_SOOTS = 8;
    static final int M_DPFDP = 9;
    static final int M_EGT1 = 10;
    static final int M_EGT2 = 11;
    static final int M_SYS = 12;
    static final int M_BATT = 13;
    static final int M_ALTSET = 14;
    static final int M_CUR = 15;
    static final int M_ALT = 16;
    static final int M_FUEL = 17;
    static final int M_COUNT = 18;
    private static final int[] MIN = new int[18];
    private static final int[] MAX = new int[18];
    private static final boolean[] HAS = new boolean[18];
    private static final Object L = new Object();
    private static long last;
    private static boolean logged;

    private GW() {
    }

    static int sys() {
        int n = Obd.get(30);
        if (n != Integer.MIN_VALUE) {
            return n * 10;
        }
        return Integer.MIN_VALUE;
    }

    static int batt() {
        int n = Obd.get(32);
        if (n == Integer.MIN_VALUE || n <= 0 || n >= 65535) {
            return Integer.MIN_VALUE;
        }
        return (4000 + n + 5) / 10;
    }

    static int altSet() {
        int n = Obd.get(4);
        if (n == Integer.MIN_VALUE || n <= 300) {
            return Integer.MIN_VALUE;
        }
        int n2 = Obd.get(31);
        return n2 == Integer.MIN_VALUE ? Integer.MIN_VALUE : n2 * 10;
    }

    static int current() {
        int n = Obd.get(33);
        if (n == Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        return n >= 0 ? (n + 50) / 100 : -((-n + 50) / 100);
    }

    static int altCurrent() {
        return Obd.get(34);
    }

    static int soc() {
        int n = Obd.get(35);
        return n == Integer.MIN_VALUE || n > 100 ? Integer.MIN_VALUE : n;
    }

    static int condition() {
        int n = Obd.get(36);
        return n == Integer.MIN_VALUE || n > 10 ? Integer.MIN_VALUE : n * 10;
    }

    static int resistance() {
        int n = Obd.get(37);
        return n == Integer.MIN_VALUE || n <= 0 || n >= 255 ? Integer.MIN_VALUE : n * 2;
    }

    static int balance() {
        int n = Obd.get(38);
        return n == Integer.MIN_VALUE || n <= 0 || n >= 65535 ? Integer.MIN_VALUE : n - 1200;
    }

    static int usableAh() {
        int n = Obd.get(39);
        return n == Integer.MIN_VALUE || n <= 0 || n >= 255 ? Integer.MIN_VALUE : n;
    }

    static int restTenths() {
        int n = Obd.get(40);
        return n == Integer.MIN_VALUE || n <= 0 || n >= 255 ? Integer.MIN_VALUE : 90 + n;
    }

    static int rating() {
        int n = GW.condition();
        if (n == Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        return n >= 70 ? 0 : (n >= 50 ? 1 : 2);
    }

    static boolean any() {
        return GW.sys() != Integer.MIN_VALUE || GW.batt() != Integer.MIN_VALUE || GW.current() != Integer.MIN_VALUE;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void put(int n, int n2) {
        if (n2 == Integer.MIN_VALUE) {
            return;
        }
        Object object = L;
        synchronized (object) {
            if (!HAS[n]) {
                GW.HAS[n] = true;
                GW.MIN[n] = n2;
                GW.MAX[n] = n2;
                return;
            }
            if (n2 < MIN[n]) {
                GW.MIN[n] = n2;
            }
            if (n2 > MAX[n]) {
                GW.MAX[n] = n2;
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int min(int n) {
        Object object = L;
        synchronized (object) {
            return HAS[n] ? MIN[n] : Integer.MIN_VALUE;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int max(int n) {
        Object object = L;
        synchronized (object) {
            return HAS[n] ? MAX[n] : Integer.MIN_VALUE;
        }
    }

    static void service(long l) {
        if (l - last < 200L && l >= last) {
            return;
        }
        last = l;
        int n = Obd.get(4);
        boolean bl = n != Integer.MIN_VALUE && n > 300;
        GW.put(0, Obd.get(0));
        GW.put(1, Obd.get(1));
        GW.put(2, Obd.get(2));
        GW.put(5, Obd.get(20));
        GW.put(6, Obd.get(18));
        GW.put(7, Obd.get(6));
        GW.put(8, Obd.get(7));
        GW.put(9, Obd.get(12));
        GW.put(10, Obd.get(13));
        GW.put(11, Obd.get(15));
        GW.put(12, GW.sys());
        GW.put(13, GW.batt());
        GW.put(15, GW.current());
        GW.put(17, Obd.get(21));
        if (bl) {
            GW.put(3, Obd.get(3));
            GW.put(4, n);
            GW.put(14, GW.altSet());
            GW.put(16, GW.altCurrent());
        }
        GW.logOnce(l);
    }

    private static void logOnce(long l) {
        if (logged) {
            return;
        }
        int n = Obd.get(32);
        int n2 = Obd.get(30);
        if (n == Integer.MIN_VALUE || n2 == Integer.MIN_VALUE || Obd.get(33) == Integer.MIN_VALUE) {
            return;
        }
        logged = true;
        StringBuffer stringBuffer = new StringBuffer("battery: gateway 2A07 raw ");
        stringBuffer.append(n).append(", terminal 30 x0.1V ").append(n2);
        stringBuffer.append(", current mA ").append(Obd.get(33));
        Obd.log(stringBuffer.toString());
    }
}

