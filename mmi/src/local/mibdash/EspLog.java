package local.mibdash;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.Socket;

/*
 * MIBDash 1.0-beta2: the ESP32's own log, for "Save logs" in GEM.
 *
 * "mibdash.sh savelogs" creates /tmp/mibdash.esplog and waits a few seconds;
 * this class (probe thread asks, own thread works) connects to the ESP32 on
 * TCP 19843, which sends its whole RAM log (last ~24 KB) and closes. The text
 * goes to /tmp/mibdash_esp.log, then /tmp/mibdash_esp.done is created (also
 * when it failed: the log then says why), so the script never waits long.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class EspLog implements Runnable {
    static final String REQUEST = Root.f("/tmp/mibdash.esplog");
    static final String OUT = Root.f("/tmp/mibdash_esp.log");
    static final String DONE = Root.f("/tmp/mibdash_esp.done");
    static final int PORT = 19843;
    static final int MAX = 64 * 1024;

    private static volatile boolean running;

    private EspLog() {
    }

    /* Probe thread, often: start a download when asked. */
    static void service() {
        if (running) {
            return;
        }
        File req = new File(REQUEST);
        if (!req.exists()) {
            return;
        }
        req.delete();
        new File(DONE).delete();
        running = true;
        Thread t = new Thread(new EspLog(), "mibdash-esplog");
        t.setDaemon(true);
        t.start();
    }

    public void run() {
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(OUT);
            InetAddress a = Obd.espAddress();
            if (a == null) {
                out.write("ESP nie jest polaczone z MMI - brak logu ESP\n".getBytes());
            } else {
                fetch(a, out);
            }
        } catch (Throwable t) {
            try {
                if (out != null) {
                    out.write(new StringBuffer("\nBLAD pobierania logu ESP: ").append(String.valueOf(t)).append('\n').toString().getBytes());
                }
            } catch (Throwable u) {
                // ignore
            }
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Throwable t) {
                    // ignore
                }
            }
            try {
                new FileOutputStream(DONE).close();
            } catch (Throwable t) {
                // ignore
            }
            running = false;
        }
    }

    private static void fetch(InetAddress a, FileOutputStream out) throws Exception {
        Socket s = new Socket(a, PORT);
        try {
            s.setSoTimeout(5000);
            InputStream in = s.getInputStream();
            byte[] b = new byte[2048];
            int n;
            int total = 0;
            while (total < MAX && (n = in.read(b)) > 0) {
                out.write(b, 0, n);
                total += n;
            }
            Menu.log(new StringBuffer("ESP log: ").append(total).append(" bytes").toString());
        } finally {
            try {
                s.close();
            } catch (Throwable t) {
                // ignore
            }
        }
    }
}
