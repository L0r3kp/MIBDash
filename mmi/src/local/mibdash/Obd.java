package local.mibdash;

import java.io.File;
import java.io.FileOutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;

/*
 * Receives values from the ESP32 (OBD) over the MMI hotspot: UDP port 49162,
 * one line of text per packet, for example
 *
 *   CMD1 n=123 oil=92 cool=88 gbx=61 bst=12 rpm=1850
 *
 *   oil, cool, gbx   engine oil, coolant, gearbox oil temperature, whole degC
 *   bst              boost (relative charge pressure), tenths of a bar
 *   rpm              engine speed
 *   spd              vehicle speed, km/h
 *   n                packet number (for the log)
 *   menu=on          switch the roller menu on (as "mibdash.sh menu-on")
 * Unknown keys are ignored; a value missing from a packet keeps its last
 * value. Values older than 3 seconds count as unknown (the page shows "--").
 *
 * The receiver starts once the boot is confirmed (30 s up), or earlier
 * with menu-on, and runs on its own thread; it only listens. /tmp/cmmenu_obd.log: the first packets, then one
 * in 50, and any errors.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Obd implements Runnable {
    // in the stock pf.conf open range 49153:49162 (udp, from the hotspot); the PC
    // simulator uses 39162: Windows often reserves ports around 49162 (Hyper-V)
    static final int PORT = Root.R != null ? 39162 : 49162;
    static final String LOG = Root.f("/tmp/mibdash_obd.log");
    static final String HOTSPOT_IP = "10.173.189.1";
    static final String[] WAYS = {"any", "0.0.0.0", "hotspot " + "10.173.189.1"};
    static final long LOG_MAX = 256L * 1024L;
    static final long STALE_MS = 3000L;
    /* Manufacturer values come every ~4 s: allow longer. */
    static final long STALE_SLOW_MS = 12000L;

    static final int OIL = 0;
    static final int COOL = 1;
    static final int GBX = 2;
    static final int BST = 3;
    static final int RPM = 4;
    static final int SPD = 5;
    /* DPF (P4f): soot calculated / measured in tenths of a gram, km since the
     * last regeneration, load %, regeneration 0 none / 1 requested / 2 active,
     * its progress %, differential pressure mbar, temperature before the
     * filter degC, ash g. */
    static final int SOOTC = 6;
    static final int SOOTS = 7;
    static final int DPFKM = 8;
    static final int FILL = 9;
    static final int REGEN = 10;
    static final int REGP = 11;
    static final int DPFDP = 12;
    static final int EGT1 = 13;
    static final int ASH = 14;
    /* P4g: temperature after the filter degC, average distance between
     * regenerations km (both from standard OBD). */
    static final int EGT2 = 15;
    static final int DPFAVG = 16;
    /* P4h: minutes since the last regeneration (manufacturer data, UDS). */
    static final int DPFT = 17;
    /* P6: battery / charging voltage (engine control unit, OBD 0x42), hundredths of a volt. */
    static final int VOLT = 18;
    /* P6a: regeneration type from OBD 0x8B (0 passive, 1 active). */
    static final int REGT = 19;
    /* beta4b: for engines without oil temperature (2.0 TDI): air temperature
     * after the intercooler (0x77) or at the intake (0x0F), degC; fuel flow
     * in tenths of l/h (0x5E, or from air mass and lambda in the module). */
    static final int IAT = 20;
    static final int FUEL = 21;
    /* beta5d: DPF fill estimated by the module from soot (2.0 TDI, no
     * threshold in 0x8B): 1 = default threshold, 2 = learned at a regen. */
    static final int FILLEST = 22;
    /* rc3: air temperature after the intercooler (0x77 / 0x68 sensor 2), degC;
     * IAT is the one before it (0x0F, air drawn in). */
    static final int IAT2 = 23;
    /* 1.0.1-beta3 (battery page): module's own voltage tenths of a volt (divider),
     * the last park: minutes, volts at switch-off and lowest (tenths), wakes
     * without engine; lowest voltage while cranking (tenths). */
    static final int VBAT = 24;
    static final int SLP = 25;
    static final int VSL = 26;
    static final int VMN = 27;
    static final int SLW = 28;
    static final int CRK = 29;
    static final String[] KEYS = {"oil", "cool", "gbx", "bst", "rpm", "spd",
        "sootc", "soots", "dpfkm", "fill", "regen", "regp", "dpfdp", "egt1", "ash", "egt2", "dpfavg", "dpft", "volt", "regt",
        "iat", "fuel", "fille", "iat2", "v", "slp", "vsl", "vmn", "slw", "crk"};

    private static final Object L = new Object();
    /* Guarded by L. */
    private static final int[] value = new int[KEYS.length];
    private static final long[] when = new long[KEYS.length];
    private static int packets;
    private static boolean menuAsked;
    private static String lastFrom = "";

    private static Thread thread;
    /* Probe thread only. The port can be refused for the first minutes
     * after a start ("address not available"): retry every 5 s, quietly. */
    static final long RETRY_MS = 5000L;
    private static long nextTry;
    private static int failures;
    private static volatile boolean stopped;
    private static DatagramSocket socket;
    /* rc2: spare ports (the ESP32 sends a copy there once a second until the
     * MMI names its port with "PORT nnnnn"), and the port in use. */
    static final int[] SPARE = {PORT - 1, PORT - 2};
    private static int boundPort = PORT;
    private static long lastPortSent;
    /* P5: where the ESP32 sends from; commands go back there (guarded by L). */
    private static java.net.InetAddress espAddr;
    static final int ESP_PORT = 19841;
    /* MIBDash: the ESP32 program version from its packets ("fw=1.0-beta1"). */
    private static volatile String espFw;
    static final String FW_FILE = Root.f("/tmp/mibdash_espver.txt");

    private Obd() {
    }

    /* From the probe thread while the menu is on: start the receiver once. */
    static void service() {
        if (thread != null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextTry && nextTry - now < RETRY_MS * 2) {
            return;
        }
        nextTry = now + RETRY_MS;
        stopped = false;
        Thread t = new Thread(new Obd(), "ClusterMapObd");
        t.setDaemon(true);
        t.start();
        thread = t;
    }

    static void shutdown() {
        stopped = true;
        DatagramSocket s = socket;
        if (s != null) {
            try {
                s.close();
            } catch (Throwable t) {
                // closing anyway
            }
        }
    }

    static final String PORT_BUSY = Root.f("/tmp/mibdash_port_busy");

    /* An empty flag file (create or delete); never throws. */
    private static void mark(String path, boolean on) {
        try {
            File f = new File(path);
            if (on) {
                if (!f.exists()) {
                    new FileOutputStream(f).close();
                }
            } else {
                f.delete();
            }
        } catch (Throwable t) {
            // only a hint for the status screen
        }
    }

    public void run() {
        DatagramSocket s;
        // beta5a: 6.12 the bind failed for a whole MMI session ("The address is
        // not available", EADDRNOTAVAIL, not "in use") until the MMI restarted.
        // Each retry tries the next way of binding: the any address as J9 picks
        // it, 0.0.0.0 given explicitly, the hotspot's own address (the ESP32
        // sends to its gateway, 10.173.189.1).
        int way = failures % 3;
        Throwable err = null;
        s = null;
        try {
            if (way == 1) {
                s = new DatagramSocket(PORT, java.net.InetAddress.getByName("0.0.0.0"));
            } else if (way == 2) {
                s = new DatagramSocket(PORT, java.net.InetAddress.getByName(HOTSPOT_IP));
            } else {
                s = new DatagramSocket(PORT);
            }
            boundPort = PORT;
        } catch (Throwable t) {
            err = t;
            // rc2: 49162 refused - a spare port; the ESP32 copies its packets
            // there once a second until we name our port
            for (int i = 0; i < SPARE.length && s == null; i++) {
                try {
                    s = new DatagramSocket(SPARE[i]);
                    boundPort = SPARE[i];
                } catch (Throwable t2) {
                    s = null;
                }
            }
        }
        if (s == null) {
            failures++;
            if (failures <= 3 || failures % 12 == 0) {
                StringBuffer b = new StringBuffer("cannot open UDP port 49162 nor the spare ports yet (try ");
                b.append(failures).append(", way ").append(WAYS[way]).append(", again every 5 s)");
                log(b.toString(), err);
            }
            if (failures == 1) {
                Probe.status("obd receiver: UDP 49162 not available yet, retrying every 5 s");
            }
            mark(PORT_BUSY, true);   // beta3: shown by "mibdash.sh status"
            thread = null;
            return;
        }
        try {
            s.setSoTimeout(1000);
        } catch (Throwable t) {
            // keep going: receive just blocks
        }
        socket = s;
        lastPortSent = 0;
        StringBuffer ok = new StringBuffer("listening on UDP ");
        ok.append(boundPort);
        if (boundPort != PORT) {
            ok.append(" (spare port: 49162 refused");
            if (err != null) {
                ok.append(": ").append(String.valueOf(err.getMessage()));
            }
            ok.append(')');
        }
        if (failures > 0) {
            ok.append(" (after ").append(failures).append(" tries, way ").append(WAYS[way]).append(')');
        }
        log(ok.toString());
        Probe.status(ok.toString());
        mark(PORT_BUSY, false);
        byte[] buf = new byte[512];
        while (!stopped) {
            DatagramPacket p = new DatagramPacket(buf, buf.length);
            try {
                s.receive(p);
            } catch (java.io.InterruptedIOException e) {
                continue; // timeout: check stopped
            } catch (Throwable t) {
                if (!stopped) {
                    log("receive failed", t);
                    try {
                        Thread.sleep(1000L);
                    } catch (InterruptedException e) {
                        // ignore
                    }
                }
                continue;
            }
            String text = new String(p.getData(), 0, p.getLength());
            String from = String.valueOf(p.getAddress());
            synchronized (L) {
                espAddr = p.getAddress();
            }
            // rc2: tell the ESP32 our port (it stops the spare copies; a spare
            // port moves all its packets here); again every 30 s
            long tn = System.currentTimeMillis();
            if (lastPortSent == 0 || tn - lastPortSent > 30000L || tn < lastPortSent) {
                lastPortSent = tn;
                try {
                    byte[] pb = new StringBuffer("PORT ").append(boundPort).toString().getBytes();
                    s.send(new DatagramPacket(pb, pb.length, p.getAddress(), ESP_PORT));
                    // rc17: the engine set in GEM (scale of the boost pressure, 2.0 TDI DPF)
                    byte[] cb = new StringBuffer("CAR engine=").append(Car.engine()).toString().getBytes();
                    s.send(new DatagramPacket(cb, cb.length, p.getAddress(), ESP_PORT));
                } catch (Throwable t) {
                    // next time
                }
            }
            if (text.startsWith("TRIP1")) {
                try {
                    Trip.parse(text);
                    Rec.trip(text);   // 1.0.1-beta3a: drive recorder
                } catch (Throwable t) {
                    log("bad TRIP packet", t);
                }
                continue;
            }
            if (text.startsWith("PERF1")) {
                try {
                    Perf.parse(text);
                } catch (Throwable t) {
                    log("bad PERF packet", t);
                }
                continue;
            }
            if (text.startsWith("DTC1")) {
                try {
                    Dtc.parse(text);
                    log(text.trim());
                } catch (Throwable t) {
                    log("bad DTC packet", t);
                }
                continue;
            }
            noteVersion(text);
            noteKombi(text);
            try {
                Batt.note(text);   // 1.0.1-beta3: parks, cranking
                Rec.cmd(text);     // 1.0.1-beta3a: drive recorder
            } catch (Throwable t) {
                log("battery note failed", t);
            }
            int n;
            try {
                n = parse(text, from);
            } catch (Throwable t) {
                log("bad packet", t);
                continue;
            }
            boolean ask;
            synchronized (L) {
                ask = menuAsked;
                menuAsked = false;
            }
            if (ask) {
                enableMenu(from);
            }
            if (n <= 5 || n % 50 == 0) {
                StringBuffer b = new StringBuffer();
                b.append('#').append(n).append(" from ").append(from).append(": ").append(text.trim());
                log(b.toString());
            }
        }
        try {
            s.close();
        } catch (Throwable t) {
            // ignore
        }
        log("receiver stopped");
    }

    /* MIBDash: "fw=..." in a CMD1 packet; written to /tmp for the status. */
    private static void noteVersion(String text) {
        int k = text.indexOf(" fw=");
        if (k < 0) {
            return;
        }
        int e = text.indexOf(' ', k + 4);
        String v = text.substring(k + 4, e < 0 ? text.length() : e).trim();
        if (v.equals(espFw)) {
            return;
        }
        espFw = v;
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(FW_FILE);
            out.write(v.getBytes());
            out.write('\n');
        } catch (Throwable t) {
            // only for the status
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Throwable t) {
                    // ignore
                }
            }
        }
        log(new StringBuffer("ESP32 program version ").append(v).toString());
    }

    /* 1.0.1: " kombi=4G8920933F/0043" (cluster part number / SW, read by the
     * module from address 17). Kept in /mnt/persist so the street-name box
     * variant is right from the next start, before the module talks. */
    static final String KOMBI_FILE = Root.f("/mnt/persist/mibdash/kombi.txt");
    private static volatile String kombi;

    private static void noteKombi(String text) {
        int k = text.indexOf(" kombi=");
        if (k < 0) {
            return;
        }
        int e = text.indexOf(' ', k + 7);
        String v = text.substring(k + 7, e < 0 ? text.length() : e).trim();
        if (v.length() == 0 || v.equals(kombi)) {
            return;
        }
        kombi = v;
        String old = Trip.readFile(KOMBI_FILE);
        if (old != null && old.trim().equals(v)) {
            return;
        }
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(KOMBI_FILE);
            out.write(v.getBytes());
            out.write('\n');
        } catch (Throwable t) {
            // only the street-name box variant depends on it
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Throwable t) {
                    // ignore
                }
            }
        }
        log(new StringBuffer("cluster ").append(v).toString());
    }

    static String espVersion() {
        return espFw;
    }

    static java.net.InetAddress espAddress() {
        synchronized (L) {
            return espAddr;
        }
    }

    /* P5: a command to the ESP32 ("DTC READ"), false if it was never heard. */
    static boolean sendToEsp(String cmd) {
        java.net.InetAddress a;
        DatagramSocket s;
        synchronized (L) {
            a = espAddr;
            s = socket;
        }
        if (a == null || s == null) {
            log(new StringBuffer("no ESP32 heard yet, cannot send: ").append(cmd).toString());
            return false;
        }
        try {
            byte[] b = cmd.getBytes();
            s.send(new DatagramPacket(b, b.length, a, ESP_PORT));
            log(new StringBuffer("to ESP32: ").append(cmd).toString());
            return true;
        } catch (Throwable t) {
            log("send to the ESP32 failed", t);
            return false;
        }
    }

    private static int parse(String text, String from) {
        long now = System.currentTimeMillis();
        int i = 0;
        int len = text.length();
        synchronized (L) {
            packets++;
            lastPacketAt = now;
            // beta4a: ignition off (the engine ECU stopped answering) - the module then
            // loses the MMI's Wi-Fi and sleeps; that is no "module lost" (author 19.12)
            if (text.indexOf(" ecu=0") >= 0) {
                engineEcuOff = true;
            } else if (text.indexOf(" ecu=1") >= 0) {
                engineEcuOff = false;
            }
            lastFrom = from;
            while (i < len) {
                while (i < len && text.charAt(i) <= ' ') {
                    i++;
                }
                int start = i;
                while (i < len && text.charAt(i) > ' ') {
                    i++;
                }
                if (i > start) {
                    String tok = text.substring(start, i);
                    int eq = tok.indexOf('=');
                    if (eq > 0) {
                        String k = tok.substring(0, eq);
                        if (k.equals("menu") && tok.substring(eq + 1).equals("on")) {
                            menuAsked = true;
                        }
                        for (int j = 0; j < KEYS.length; j++) {
                            if (KEYS[j].equals(k)) {
                                try {
                                    value[j] = Integer.parseInt(tok.substring(eq + 1));
                                    when[j] = now;
                                } catch (NumberFormatException e) {
                                    // keep the last good value
                                }
                            }
                        }
                    }
                }
            }
            return packets;
        }
    }

    /* "menu=on" from the ESP32: the same as "mibdash.sh menu-on" (a file in
     * /tmp, so it is gone after every MMI restart until the ESP32 asks again). */
    private static void enableMenu(String from) {
        File f = new File(Menu.ENABLE);
        if (f.exists()) {
            return;
        }
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(f);
            StringBuffer b = new StringBuffer("roller menu switched on by ");
            b.append(from);
            log(b.toString());
            Probe.status(b.toString());
            markModuleSeen();
        } catch (Throwable t) {
            log("cannot switch the menu on", t);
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

    /* 1.0.1: the module has talked to this MMI at least once (the "waiting for
     * the module" window is shown only then, not before the first pairing). */
    static final String MODULE_SEEN = Root.f("/mnt/persist/mibdash/module_seen");

    private static volatile boolean seenCached;
    private static long seenCheckedAt;

    /* Cached: the file is looked at at most every 5 s (true stays true). */
    static boolean moduleSeen() {
        if (seenCached) {
            return true;
        }
        long now = System.currentTimeMillis();
        if (now - seenCheckedAt < 5000L && now >= seenCheckedAt) {
            return false;
        }
        seenCheckedAt = now;
        seenCached = new File(MODULE_SEEN).exists();
        return seenCached;
    }

    private static void markModuleSeen() {
        seenCached = true;
        File f = new File(MODULE_SEEN);
        if (f.exists()) {
            return;
        }
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(f);
            out.write('1');
        } catch (Throwable t) {
            // only the waiting window depends on it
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

    /* For the live page. Integer.MIN_VALUE: not known or older than 3 s. */
    static int get(int which) {
        long now = System.currentTimeMillis();
        synchronized (L) {
            long w = when[which];
            long limit = which >= SOOTC && which <= DPFKM || which == DPFT ? STALE_SLOW_MS : STALE_MS;
            if (w == 0 || now - w > limit || now < w) {
                return Integer.MIN_VALUE;
            }
            return value[which];
        }
    }

    static int packets() {
        synchronized (L) {
            return packets;
        }
    }

    /* 1.0.1-beta1a: when the last packet came (0: none yet). */
    private static long lastPacketAt;

    /* beta4a: the last packet said the engine ECU does not answer (ignition off). Guarded by L. */
    private static boolean engineEcuOff;

    static boolean engineEcuOff() {
        synchronized (L) {
            return engineEcuOff;
        }
    }

    static long lastPacketAt() {
        synchronized (L) {
            return lastPacketAt;
        }
    }

    static void log(String what, Throwable t) {
        StringBuffer b = new StringBuffer();
        b.append(what).append(": ").append(String.valueOf(t));
        log(b.toString());
    }

    static void log(String line) {
        FileOutputStream out = null;
        try {
            File f = new File(LOG);
            out = new FileOutputStream(LOG, f.length() < LOG_MAX);
            StringBuffer b = new StringBuffer(line.length() + 16);
            b.append(System.currentTimeMillis()).append(' ').append(line).append('\n');
            out.write(b.toString().getBytes());
        } catch (Throwable t) {
            // never stops anything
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
