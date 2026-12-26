package local.mibdash;

import java.io.File;

/*
 * MIBDash: which car the menu is on, set in the green menu (GEM) and kept in
 * /mnt/persist/mibdash/car.txt, lines "gearbox=manual", "fuel=petrol",
 * "engine=20tdi". Missing file or key = the tested car (3.0 TDI, automatic,
 * diesel). Read again at most every 5 s, so a change in GEM shows quickly.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Car {
    static final String FILE = Root.f("/mnt/persist/mibdash/car.txt");

    private static long readAt;
    private static long stamp = -1;
    private static boolean manual;
    private static boolean petrol;
    private static boolean dpfRemoved;
    private static String engine = "auto";

    private Car() {
    }

    private static synchronized void load() {
        long now = System.currentTimeMillis();
        if (stamp != -1 && now - readAt < 5000L && now >= readAt) {
            return;
        }
        readAt = now;
        File f = new File(FILE);
        long m = f.exists() ? f.lastModified() : 0;
        if (m == stamp) {
            return;
        }
        stamp = m;
        String text = Trip.readFile(FILE);
        manual = has(text, "gearbox=manual");
        petrol = has(text, "fuel=petrol");
        // 1.0.2: "dpf=removed" set in GEM - only the DPF page is hidden
        dpfRemoved = has(text, "dpf=removed");
        // rc17: engine chosen in GEM; "auto" (not set) = the ESP32 recognises it
        engine = has(text, "engine=30bitdi") ? "30bitdi" : has(text, "engine=30tdi") ? "30tdi"
                : has(text, "engine=20tdi") ? "20tdi" : "auto";
    }

    private static boolean has(String text, String line) {
        if (text == null) {
            return false;
        }
        int i = text.indexOf(line);
        return i >= 0 && (i == 0 || text.charAt(i - 1) <= ' ');
    }

    /* Manual gearbox: no gearbox oil temperature. */
    static boolean manual() {
        load();
        return manual;
    }

    /* rc17: engine set in GEM (30tdi, 30bitdi, 20tdi) or "auto"; sent to the ESP32. */
    static String engine() {
        load();
        return engine;
    }

    /* Petrol engine: no DPF. */
    static boolean petrol() {
        load();
        return petrol;
    }

    /* 1.0.2: DPF removed (GEM > MIBDash_auto > 10): no DPF page in the cluster menu. */
    static boolean dpfRemoved() {
        load();
        return dpfRemoved;
    }
}
