package local.mibdash;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InterruptedIOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

final class Obd
implements Runnable {
    static final int PORT = Root.R != null ? 39162 : 49162;
    static final String LOG = Root.f("/tmp/mibdash_obd.log");
    static final String HOTSPOT_IP = "10.173.189.1";
    static final String[] WAYS = new String[]{"any", "0.0.0.0", "hotspot 10.173.189.1"};
    static final long LOG_MAX = 262144L;
    static final long STALE_MS = 3000L;
    static final long STALE_SLOW_MS = 12000L;
    static final int OIL = 0;
    static final int COOL = 1;
    static final int GBX = 2;
    static final int BST = 3;
    static final int RPM = 4;
    static final int SPD = 5;
    static final int SOOTC = 6;
    static final int SOOTS = 7;
    static final int DPFKM = 8;
    static final int FILL = 9;
    static final int REGEN = 10;
    static final int REGP = 11;
    static final int DPFDP = 12;
    static final int EGT1 = 13;
    static final int ASH = 14;
    static final int EGT2 = 15;
    static final int DPFAVG = 16;
    static final int DPFT = 17;
    static final int VOLT = 18;
    static final int REGT = 19;
    static final int IAT = 20;
    static final int FUEL = 21;
    static final int FILLEST = 22;
    static final int IAT2 = 23;
    static final int VBAT = 24;
    static final int SLP = 25;
    static final int VSL = 26;
    static final int VMN = 27;
    static final int SLW = 28;
    static final int CRK = 29;
    static final int GT30 = 30;
    static final int GGEN = 31;
    static final int GBAT = 32;
    static final int GCUR = 33;
    static final int GALT = 34;
    static final int GSOC = 35;
    static final int GCOND = 36;
    static final int GRES = 37;
    static final int GBAL = 38;
    static final int GAH = 39;
    static final int GREST = 40;
    static final int OILMM = 41;
    static final int SCRC = 42;
    static final int TANK = 43;
    static final int SCRKM = 44;
    static final int SCRL = 45;
    static final int ODO = 46;
    static final String[] KEYS = new String[]{"oil", "cool", "gbx", "bst", "rpm", "spd", "sootc", "soots", "dpfkm", "fill", "regen", "regp", "dpfdp", "egt1", "ash", "egt2", "dpfavg", "dpft", "volt", "regt", "iat", "fuel", "fille", "iat2", "v", "slp", "vsl", "vmn", "slw", "crk", "gt30", "ggen", "gbat", "gcur", "galt", "gsoc", "gcond", "gres", "gbal", "gah", "grest", "oilmm", "scrc", "tank", "scrkm", "scrl", "odo"};
    private static final Object L = new Object();
    private static final int[] value = new int[KEYS.length];
    private static final long[] when = new long[KEYS.length];
    private static int packets;
    private static boolean menuAsked;
    private static String lastFrom;
    private static Thread thread;
    static final long RETRY_MS = 5000L;
    private static long nextTry;
    private static int failures;
    private static volatile boolean stopped;
    private static DatagramSocket socket;
    static final int[] SPARE;
    private static int boundPort;
    private static long lastPortSent;
    private static InetAddress espAddr;
    static final int ESP_PORT = 19841;
    private static volatile String espFw;
    static final String FW_FILE;
    static final String PORT_BUSY;
    static final String KOMBI_FILE;
    private static volatile String kombi;
    static final String MODULE_SEEN;
    private static volatile boolean seenCached;
    private static long seenCheckedAt;
    private static long lastPacketAt;
    private static boolean engineEcuOff;

    private Obd() {
    }

    static void service() {
        if (thread != null) {
            return;
        }
        long l = System.currentTimeMillis();
        if (l < nextTry && nextTry - l < 10000L) {
            return;
        }
        nextTry = l + 5000L;
        stopped = false;
        Thread thread = new Thread((Runnable)new Obd(), "ClusterMapObd");
        thread.setDaemon(true);
        thread.start();
        Obd.thread = thread;
    }

    static void shutdown() {
        stopped = true;
        DatagramSocket datagramSocket = socket;
        if (datagramSocket != null) {
            try {
                datagramSocket.close();
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
    }

    private static void mark(String string, boolean bl) {
        try {
            File file = new File(string);
            if (bl) {
                if (!file.exists()) {
                    new FileOutputStream(file).close();
                }
            } else {
                file.delete();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void run() {
        int n = failures % 3;
        Throwable throwable = null;
        DatagramSocket datagramSocket = null;
        try {
            datagramSocket = n == 1 ? new DatagramSocket(PORT, InetAddress.getByName("0.0.0.0")) : (n == 2 ? new DatagramSocket(PORT, InetAddress.getByName(HOTSPOT_IP)) : new DatagramSocket(PORT));
            boundPort = PORT;
        }
        catch (Throwable throwable2) {
            throwable = throwable2;
            for (int i = 0; i < SPARE.length && datagramSocket == null; ++i) {
                try {
                    datagramSocket = new DatagramSocket(SPARE[i]);
                    boundPort = SPARE[i];
                    continue;
                }
                catch (Throwable throwable3) {
                    datagramSocket = null;
                }
            }
        }
        if (datagramSocket == null) {
            if (++failures <= 3 || failures % 12 == 0) {
                StringBuffer stringBuffer = new StringBuffer("cannot open UDP port 49162 nor the spare ports yet (try ");
                stringBuffer.append(failures).append(", way ").append(WAYS[n]).append(", again every 5 s)");
                Obd.log(stringBuffer.toString(), throwable);
            }
            if (failures == 1) {
                Probe.status("obd receiver: UDP 49162 not available yet, retrying every 5 s");
            }
            Obd.mark(PORT_BUSY, true);
            thread = null;
            return;
        }
        try {
            datagramSocket.setSoTimeout(1000);
        }
        catch (Throwable throwable4) {
            // empty catch block
        }
        socket = datagramSocket;
        lastPortSent = 0L;
        StringBuffer stringBuffer = new StringBuffer("listening on UDP ");
        stringBuffer.append(boundPort);
        if (boundPort != PORT) {
            stringBuffer.append(" (spare port: 49162 refused");
            if (throwable != null) {
                stringBuffer.append(": ").append(String.valueOf(throwable.getMessage()));
            }
            stringBuffer.append(')');
        }
        if (failures > 0) {
            stringBuffer.append(" (after ").append(failures).append(" tries, way ").append(WAYS[n]).append(')');
        }
        Obd.log(stringBuffer.toString());
        Probe.status(stringBuffer.toString());
        Obd.mark(PORT_BUSY, false);
        byte[] byArray = new byte[512];
        while (!stopped) {
            boolean bl;
            int n2;
            DatagramPacket datagramPacket = new DatagramPacket(byArray, byArray.length);
            try {
                datagramSocket.receive(datagramPacket);
            }
            catch (InterruptedIOException interruptedIOException) {
                continue;
            }
            catch (Throwable throwable5) {
                if (stopped) continue;
                Obd.log("receive failed", throwable5);
                try {
                    Thread.sleep(1000L);
                }
                catch (InterruptedException interruptedException) {}
                continue;
            }
            String string = new String(datagramPacket.getData(), 0, datagramPacket.getLength());
            String string2 = String.valueOf(datagramPacket.getAddress());
            Object object = L;
            synchronized (object) {
                espAddr = datagramPacket.getAddress();
            }
            long l = System.currentTimeMillis();
            if (lastPortSent == 0L || l - lastPortSent > 30000L || l < lastPortSent) {
                lastPortSent = l;
                try {
                    byte[] byArray2 = new StringBuffer("PORT ").append(boundPort).toString().getBytes();
                    datagramSocket.send(new DatagramPacket(byArray2, byArray2.length, datagramPacket.getAddress(), 19841));
                    byte[] byArray3 = new StringBuffer("CAR engine=").append(Car.engine()).toString().getBytes();
                    datagramSocket.send(new DatagramPacket(byArray3, byArray3.length, datagramPacket.getAddress(), 19841));
                }
                catch (Throwable throwable6) {
                    // empty catch block
                }
            }
            if (string.startsWith("TRIP1")) {
                try {
                    Trip.parse(string);
                    Rec.trip(string);
                }
                catch (Throwable throwable7) {
                    Obd.log("bad TRIP packet", throwable7);
                }
                continue;
            }
            if (string.startsWith("PERF1")) {
                try {
                    Perf.parse(string);
                }
                catch (Throwable throwable8) {
                    Obd.log("bad PERF packet", throwable8);
                }
                continue;
            }
            if (string.startsWith("DTC1")) {
                try {
                    Dtc.parse(string);
                    Obd.log(string.trim());
                }
                catch (Throwable throwable9) {
                    Obd.log("bad DTC packet", throwable9);
                }
                continue;
            }
            Obd.noteVersion(string);
            Obd.noteSn(string);
            Obd.noteKombi(string);
            try {
                Batt.note(string);
                Rec.cmd(string);
            }
            catch (Throwable throwable10) {
                Obd.log("battery note failed", throwable10);
            }
            try {
                n2 = Obd.parse(string, string2);
            }
            catch (Throwable throwable11) {
                Obd.log("bad packet", throwable11);
                continue;
            }
            Object object2 = L;
            synchronized (object2) {
                bl = menuAsked;
                menuAsked = false;
            }
            if (bl) {
                Obd.enableMenu(string2);
            }
            if (n2 > 5 && n2 % 50 != 0) continue;
            object2 = new StringBuffer();
            ((StringBuffer)object2).append('#').append(n2).append(" from ").append(string2).append(": ").append(string.trim());
            Obd.log(((StringBuffer)object2).toString());
        }
        try {
            datagramSocket.close();
        }
        catch (Throwable throwable12) {
            // empty catch block
        }
        Obd.log("receiver stopped");
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void noteVersion(String string) {
        int n = string.indexOf(" fw=");
        if (n < 0) {
            return;
        }
        int n2 = string.indexOf(32, n + 4);
        String string2 = string.substring(n + 4, n2 < 0 ? string.length() : n2).trim();
        if (string2.equals(espFw)) {
            return;
        }
        espFw = string2;
        FileOutputStream fileOutputStream = null;
        try {
            fileOutputStream = new FileOutputStream(FW_FILE);
            fileOutputStream.write(string2.getBytes());
            fileOutputStream.write(10);
        }
        catch (Throwable throwable) {
        }
        finally {
            if (fileOutputStream != null) {
                try {
                    fileOutputStream.close();
                }
                catch (Throwable throwable) {}
            }
        }
        Obd.log(new StringBuffer("ESP32 program version ").append(string2).toString());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void noteKombi(String string) {
        int n = string.indexOf(" kombi=");
        if (n < 0) {
            return;
        }
        int n2 = string.indexOf(32, n + 7);
        String string2 = string.substring(n + 7, n2 < 0 ? string.length() : n2).trim();
        if (string2.length() == 0 || string2.equals(kombi)) {
            return;
        }
        kombi = string2;
        String string3 = Trip.readFile(KOMBI_FILE);
        if (string3 != null && string3.trim().equals(string2)) {
            return;
        }
        FileOutputStream fileOutputStream = null;
        try {
            fileOutputStream = new FileOutputStream(KOMBI_FILE);
            fileOutputStream.write(string2.getBytes());
            fileOutputStream.write(10);
        }
        catch (Throwable throwable) {
        }
        finally {
            if (fileOutputStream != null) {
                try {
                    fileOutputStream.close();
                }
                catch (Throwable throwable) {}
            }
        }
        Obd.log(new StringBuffer("cluster ").append(string2).toString());
    }

    static String espVersion() {
        return espFw;
    }

    /* 1.0.2: the module's serial number (sn=, 8 octal digits from the last 3 bytes
     * of its MAC - author 24.12), null until a module with 1.0.2 has spoken. */
    private static volatile String espSn;

    private static void noteSn(String string) {
        int n = string.indexOf(" sn=");
        if (n < 0) {
            return;
        }
        int n2 = string.indexOf(32, n + 4);
        String s = string.substring(n + 4, n2 < 0 ? string.length() : n2).trim();
        if (s.length() == 0 || s.length() > 12 || s.equals(espSn)) {
            return;
        }
        for (int i = 0; i < s.length(); ++i) {
            if (s.charAt(i) < '0' || s.charAt(i) > '7') {
                return;
            }
        }
        espSn = s;
        Obd.log(new StringBuffer("module SN ").append(s).toString());
    }

    static String espSn() {
        return espSn;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static InetAddress espAddress() {
        Object object = L;
        synchronized (object) {
            return espAddr;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static boolean sendToEsp(String string) {
        DatagramSocket datagramSocket;
        InetAddress inetAddress;
        Object object = L;
        synchronized (object) {
            inetAddress = espAddr;
            datagramSocket = socket;
        }
        if (inetAddress == null || datagramSocket == null) {
            Obd.log(new StringBuffer("no ESP32 heard yet, cannot send: ").append(string).toString());
            return false;
        }
        try {
            byte[] bytes = string.getBytes();
            datagramSocket.send(new DatagramPacket(bytes, bytes.length, inetAddress, 19841));
            Obd.log(new StringBuffer("to ESP32: ").append(string).toString());
            return true;
        }
        catch (Throwable throwable) {
            Obd.log("send to the ESP32 failed", throwable);
            return false;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static int parse(String string, String string2) {
        long l = System.currentTimeMillis();
        int n = 0;
        int n2 = string.length();
        if (string.indexOf(" reset=1") >= 0) {
            Obd.moduleReset(string2);
            return packets;
        }
        if (!seenCached) {
            Obd.markModuleSeen();
        }
        Object object = L;
        synchronized (object) {
            ++packets;
            lastPacketAt = l;
            if (string.indexOf(" ecu=0") >= 0) {
                engineEcuOff = true;
            } else if (string.indexOf(" ecu=1") >= 0) {
                engineEcuOff = false;
            }
            lastFrom = string2;
            while (n < n2) {
                String string3;
                int n3;
                while (n < n2 && string.charAt(n) <= ' ') {
                    ++n;
                }
                int n4 = n;
                while (n < n2 && string.charAt(n) > ' ') {
                    ++n;
                }
                if (n <= n4 || (n3 = (string3 = string.substring(n4, n)).indexOf(61)) <= 0) continue;
                String string4 = string3.substring(0, n3);
                if (string4.equals("menu") && string3.substring(n3 + 1).equals("on")) {
                    menuAsked = true;
                }
                for (int i = 0; i < KEYS.length; ++i) {
                    if (!KEYS[i].equals(string4)) continue;
                    try {
                        Obd.value[i] = Integer.parseInt(string3.substring(n3 + 1));
                        Obd.when[i] = l;
                        continue;
                    }
                    catch (NumberFormatException numberFormatException) {
                        // empty catch block
                    }
                }
            }
            return packets;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void enableMenu(String string) {
        File file = new File(Menu.ENABLE);
        if (file.exists()) {
            return;
        }
        FileOutputStream fileOutputStream = null;
        try {
            fileOutputStream = new FileOutputStream(file);
            StringBuffer stringBuffer = new StringBuffer("roller menu switched on by ");
            stringBuffer.append(string);
            Obd.log(stringBuffer.toString());
            Probe.status(stringBuffer.toString());
            Obd.markModuleSeen();
        }
        catch (Throwable throwable) {
            Obd.log("cannot switch the menu on", throwable);
        }
        finally {
            if (fileOutputStream != null) {
                try {
                    fileOutputStream.close();
                }
                catch (Throwable throwable) {}
            }
        }
    }

    static boolean moduleSeen() {
        if (seenCached) {
            return true;
        }
        long l = System.currentTimeMillis();
        if (l - seenCheckedAt < 5000L && l >= seenCheckedAt) {
            return false;
        }
        seenCheckedAt = l;
        seenCached = new File(MODULE_SEEN).exists();
        return seenCached;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void moduleReset(String string) {
        seenCached = false;
        seenCheckedAt = System.currentTimeMillis();
        new File(MODULE_SEEN).delete();
        Object object = L;
        synchronized (object) {
            lastPacketAt = 0L;
            packets = 0;
        }
        Menu.moduleWasReset();
        Obd.log(new StringBuffer("module network reset (from ").append(string).append("): set-up window again").toString());
    }

    private static void markModuleSeen() {
        seenCached = true;
        File file = new File(MODULE_SEEN);
        if (file.exists()) {
            return;
        }
        FileOutputStream fileOutputStream = null;
        try {
            fileOutputStream = new FileOutputStream(file);
            fileOutputStream.write(49);
        }
        catch (Throwable throwable) {
        }
        finally {
            if (fileOutputStream != null) {
                try {
                    fileOutputStream.close();
                }
                catch (Throwable throwable) {}
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int get(int n) {
        long l = System.currentTimeMillis();
        Object object = L;
        synchronized (object) {
            long l2;
            long l3 = when[n];
            long l4 = l2 = n >= 6 && n <= 8 || n == 17 ? 12000L : 3000L;
            if (l3 == 0L || l - l3 > l2 || l < l3) {
                return Integer.MIN_VALUE;
            }
            return value[n];
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int packets() {
        Object object = L;
        synchronized (object) {
            return packets;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static boolean engineEcuOff() {
        Object object = L;
        synchronized (object) {
            return engineEcuOff;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static long lastPacketAt() {
        Object object = L;
        synchronized (object) {
            return lastPacketAt;
        }
    }

    static void log(String string, Throwable throwable) {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append(string).append(": ").append(String.valueOf(throwable));
        Obd.log(stringBuffer.toString());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void log(String string) {
        FileOutputStream fileOutputStream = null;
        try {
            File file = new File(LOG);
            fileOutputStream = new FileOutputStream(LOG, file.length() < 262144L);
            StringBuffer stringBuffer = new StringBuffer(string.length() + 16);
            stringBuffer.append(System.currentTimeMillis()).append(' ').append(string).append('\n');
            fileOutputStream.write(stringBuffer.toString().getBytes());
        }
        catch (Throwable throwable) {
        }
        finally {
            if (fileOutputStream != null) {
                try {
                    fileOutputStream.close();
                }
                catch (Throwable throwable) {}
            }
        }
    }

    static {
        lastFrom = "";
        SPARE = new int[]{PORT - 1, PORT - 2};
        boundPort = PORT;
        FW_FILE = Root.f("/tmp/mibdash_espver.txt");
        PORT_BUSY = Root.f("/tmp/mibdash_port_busy");
        KOMBI_FILE = Root.f("/mnt/persist/mibdash/kombi.txt");
        MODULE_SEEN = Root.f("/mnt/persist/mibdash/module_seen");
    }
}

