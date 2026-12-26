package local.mibdash;

import java.io.FileOutputStream;

final class FuelAvg {
    static final String FILE = Root.f("/mnt/persist/mibdash/fuelavg.txt");
    static final int MIN_M = 20000;
    static final int HALF_M = 800000;
    private static long distM;
    private static long fuelMl;
    private static boolean loaded;
    private static boolean dirty;
    private static long savedAt;
    private static int lastId;
    private static int lastDist;
    private static int lastFuel;

    private FuelAvg() {
    }

    static synchronized void service(long l) {
        FuelAvg.load();
        int n = Trip.get(0);
        int n2 = Trip.get(1);
        int n3 = Trip.get(3);
        if (n == Integer.MIN_VALUE || n2 == Integer.MIN_VALUE || n3 == Integer.MIN_VALUE) {
            return;
        }
        if (n == lastId) {
            int n4 = n2 - lastDist;
            int n5 = n3 - lastFuel;
            if (n4 > 0 && n4 < 5000 && n5 >= 0 && n5 < 2000) {
                fuelMl += (long)n5;
                dirty = true;
                if ((distM += (long)n4) > 800000L) {
                    distM /= 2L;
                    fuelMl /= 2L;
                }
            }
        }
        lastId = n;
        lastDist = n2;
        lastFuel = n3;
        if (dirty && (l - savedAt > 60000L || l < savedAt)) {
            FuelAvg.save();
            savedAt = l;
        }
    }

    static synchronized int rangeKm(int n) {
        FuelAvg.load();
        if (n == Integer.MIN_VALUE || n < 0 || distM < 20000L || fuelMl <= 0L) {
            return Integer.MIN_VALUE;
        }
        long l = (long)n * distM / fuelMl;
        return l > 3000L ? Integer.MIN_VALUE : (int)l;
    }

    static synchronized int avg10() {
        FuelAvg.load();
        if (distM < 20000L || fuelMl <= 0L) {
            return Integer.MIN_VALUE;
        }
        return (int)(fuelMl * 1000L / distM);
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        String string = Trip.readFile(FILE);
        if (string == null) {
            return;
        }
        try {
            int n = string.indexOf("dist=");
            int n2 = string.indexOf("fuel=");
            if (n >= 0 && n2 >= 0) {
                distM = Long.parseLong(string.substring(n + 5, FuelAvg.end(string, n + 5)));
                fuelMl = Long.parseLong(string.substring(n2 + 5, FuelAvg.end(string, n2 + 5)));
            }
        }
        catch (Throwable throwable) {
            distM = 0L;
            fuelMl = 0L;
        }
    }

    private static int end(String string, int n) {
        int n2;
        for (n2 = n; n2 < string.length() && string.charAt(n2) >= '0' && string.charAt(n2) <= '9'; ++n2) {
        }
        return n2;
    }

    private static void save() {
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(FILE);
            fileOutputStream.write(new StringBuffer("dist=").append(distM).append(" fuel=").append(fuelMl).append('\n').toString().getBytes());
            fileOutputStream.close();
            dirty = false;
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    static {
        lastId = Integer.MIN_VALUE;
    }
}

