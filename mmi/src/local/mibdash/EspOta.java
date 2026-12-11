package local.mibdash;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;

/*
 * MIBDash: a new ESP32 program from the SD card, sent over Wi-Fi.
 *
 * The SD install puts it in /mnt/persist/mibdash/esp: firmware.bin,
 * firmware.md5 (32 hex digits) and version.txt. "mibdash.sh esp-update" (GEM)
 * creates /tmp/mibdash.espupdate; this class then, on its own thread:
 *  - checks the ESP32 has been heard (driving is fine since 1.0),
 *  - connects to the ESP32 on TCP 19842: "MIBDASH-OTA <size> <md5>\n",
 *    waits for "GO", sends the file, waits for "OK" (the ESP32 restarts).
 * The ESP32 writes it to its second program slot and keeps the old one
 * until the whole file has arrived and its MD5 matches.
 * The outcome goes to /mnt/persist/mibdash/esp/result.txt (one line).
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class EspOta implements Runnable {
    static final String DIR = Root.f("/mnt/persist/mibdash/esp/");
    static final String REQUEST = Root.f("/tmp/mibdash.espupdate");
    static final String RESULT = Root.f("/mnt/persist/mibdash/esp/result.txt");
    static final String BIN = Root.f("/mnt/persist/mibdash/esp/firmware.bin");
    static final String MD5 = Root.f("/mnt/persist/mibdash/esp/firmware.md5");
    static final String VER = Root.f("/mnt/persist/mibdash/esp/version.txt");
    static final int PORT = 19842;

    private static volatile boolean running;

    private EspOta() {
    }

    /* Probe thread, often: start a transfer when asked. */
    static void service() {
        if (running) {
            return;
        }
        File req = new File(REQUEST);
        if (!req.exists()) {
            return;
        }
        req.delete();
        running = true;
        Thread t = new Thread(new EspOta(), "mibdash-espota");
        t.setDaemon(true);
        t.start();
    }

    public void run() {
        try {
            result(send());
        } catch (Throwable t) {
            result(new StringBuffer(en() ? "ERROR: " : "BLAD: ").append(String.valueOf(t)).toString());
        } finally {
            running = false;
        }
    }

    private static String send() throws Exception {
        File bin = new File(BIN);
        String md5 = Trip.readFile(MD5);
        if (!bin.exists() || md5 == null || md5.trim().length() != 32) {
            return en() ? "ERROR: no new MIBDash OBD program in the MMI (install the package from the SD card)" : "BLAD: brak nowego programu MIBDash OBD w MMI (zainstaluj paczke z karty SD)";
        }
        md5 = md5.trim();
        InetAddress a = Obd.espAddress();
        if (a == null) {
            return en() ? "ERROR: MIBDash OBD is not connected to the MMI" : "BLAD: MIBDash OBD nie jest polaczony z MMI";
        }
        long size = bin.length();
        Menu.log(new StringBuffer("ESP update: sending ").append(size).append(" bytes to ").append(String.valueOf(a)).toString());
        Socket s = new Socket(a, PORT);
        try {
            s.setSoTimeout(15000);
            OutputStream out = s.getOutputStream();
            InputStream in = s.getInputStream();
            StringBuffer h = new StringBuffer("MIBDASH-OTA ");
            h.append(size).append(' ').append(md5).append('\n');
            out.write(h.toString().getBytes());
            out.flush();
            String r = line(in);
            if (!"GO".equals(r)) {
                return new StringBuffer(en() ? "ERROR: MIBDash OBD refused: " : "BLAD: MIBDash OBD odmowil: ").append(r).toString();
            }
            FileInputStream f = new FileInputStream(bin);
            try {
                byte[] b = new byte[1024];
                int n;
                while ((n = f.read(b)) > 0) {
                    out.write(b, 0, n);
                }
                out.flush();
            } finally {
                f.close();
            }
            s.setSoTimeout(30000);
            r = line(in);
            if ("OK".equals(r)) {
                String v = Trip.readFile(VER);
                return new StringBuffer(en() ? "OK: MIBDash OBD updated to " : "OK: MIBDash OBD zaktualizowany do ").append(v == null ? "?" : v.trim())
                    .append(en() ? " - restarting (about 10 s)" : " - uruchamia sie ponownie (ok. 10 s)").toString();
            }
            return new StringBuffer(en() ? "ERROR: " : "BLAD: ").append(r).toString();
        } finally {
            try {
                s.close();
            } catch (Throwable t) {
                // ignore
            }
        }
    }

    /* One reply line, without the newline. */
    private static String line(InputStream in) throws Exception {
        StringBuffer b = new StringBuffer();
        int c;
        while ((c = in.read()) >= 0 && c != '\n') {
            if (c != '\r' && b.length() < 200) {
                b.append((char) c);
            }
        }
        return b.toString();
    }

    private static void result(String text) {
        Menu.log(new StringBuffer("ESP update: ").append(text).toString());
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(RESULT);
            out.write(text.getBytes());
            out.write('\n');
        } catch (Throwable t) {
            // log only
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

    /* rc12: the result line in the chosen language (Settings, lang 1 = English). */
    private static boolean en() {
        try {
            return Settings.get(Settings.LANG) == 1;
        } catch (Throwable t) {
            return false;
        }
    }
}
