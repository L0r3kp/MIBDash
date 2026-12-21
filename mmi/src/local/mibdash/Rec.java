package local.mibdash;

import java.io.File;
import java.io.FileOutputStream;

/*
 * 1.0.1-beta3a: drive recorder for the log analysis. The packets from the
 * module, shortened, go to /mnt/persist/mibdash/rec.log (kept over MMI
 * restarts, so a drive can be saved later), at most REC_MAX bytes, then
 * rec.log.old; "Save logs" takes both.
 *
 *   # MIBDash rec 1 1.0.1-beta3a
 *   1797622146.4 C ecu=1 v=143 cool=88 rpm=1850 spd=62 fuel=48 maf=2210 lam=21500 lsc=32 ...
 *   1797622150.0 T id=12 dist=48231 time=3120 fuel=3950 ...
 *   1797622151.2 S mmi start
 *
 *   time: seconds since 1970 (MMI clock) with tenths; C module values every
 *   1 s (beta4c; was 2 s) with the engine running, every 30 s without; T trip every 10 s;
 *   S events. Packet number, firmware, menu flag and cluster are left out.
 *
 * Written from memory every 30 s (probe thread), so the flash is touched
 * twice a minute at most. About 600 KB an hour of driving (beta4c, 1 s).
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Rec {
    static final String FILE = Root.f("/mnt/persist/mibdash/rec.log");
    static final String OLD = Root.f("/mnt/persist/mibdash/rec.log.old");
    static final long REC_MAX = 512L * 1024L;   // beta4e: 512 KB + rec.log.old = about 1.7 h of driving at 1 s (beta4c had 1 MB: too much for /mnt/persist, the update had no room - author 21.12)
    static final long RUN_EVERY_MS = 1000L;   // beta4c: every 1 s (was 2 s; author 20.12)
    static final long IDLE_EVERY_MS = 30000L;
    static final long TRIP_EVERY_MS = 10000L;
    static final long FLUSH_MS = 30000L;
    static final int BUF_MAX = 64 * 1024;
    private static final String[] DROP = {"n=", "menu=", "fw=", "sec=", "kombi="};

    private static final Object R = new Object();
    /* Guarded by R. */
    private static StringBuffer buf = new StringBuffer(8192);
    private static long lastCmd;
    private static long lastTrip;
    private static long lastFlush;
    private static boolean started;

    private Rec() {
    }

    /* Receiver thread: a CMD1 packet. */
    static void cmd(String text) {
        long now = System.currentTimeMillis();
        boolean running = engineRuns(text);
        synchronized (R) {
            long every = running ? RUN_EVERY_MS : IDLE_EVERY_MS;
            if (lastCmd != 0 && now >= lastCmd && now - lastCmd < every) {
                return;
            }
            lastCmd = now;
            line(now, 'C', text);
        }
    }

    /* Receiver thread: a TRIP1 packet. */
    static void trip(String text) {
        long now = System.currentTimeMillis();
        synchronized (R) {
            if (lastTrip != 0 && now >= lastTrip && now - lastTrip < TRIP_EVERY_MS) {
                return;
            }
            lastTrip = now;
            line(now, 'T', text);
        }
    }

    /* An event ("statistics reset", "mmi start"). */
    static void event(String what) {
        long now = System.currentTimeMillis();
        synchronized (R) {
            stamp(now, 'S');
            buf.append(what).append('\n');
        }
    }

    private static String ver;

    /* MIBDash version from version.txt (first line), once. */
    private static String version() {
        if (ver == null) {
            String v = Trip.readFile(Root.f("/mnt/persist/mibdash/version.txt"));
            if (v == null) {
                ver = "?";
            } else {
                int e = v.indexOf('\n');
                ver = (e < 0 ? v : v.substring(0, e)).trim();
            }
        }
        return ver;
    }

    private static boolean engineRuns(String text) {
        int i = text.indexOf(" rpm=");
        if (i < 0) {
            return false;
        }
        int j = i + 5;
        int v = 0;
        while (j < text.length() && text.charAt(j) >= '0' && text.charAt(j) <= '9') {
            v = v * 10 + (text.charAt(j) - '0');
            j++;
        }
        return v > 300;
    }

    /* Caller holds R. */
    private static void stamp(long now, char type) {
        if (!started) {
            started = true;
            stamp0(now, 'S');
            buf.append("mmi start ").append(version()).append('\n');
        }
        stamp0(now, type);
    }

    private static void stamp0(long now, char type) {
        buf.append(now / 1000L).append('.').append((now / 100L) % 10L).append(' ').append(type).append(' ');
    }

    /* Caller holds R: the packet without its first word and the DROP keys. */
    private static void line(long now, char type, String text) {
        if (buf.length() > BUF_MAX) {
            return;   // flush not running: do not grow
        }
        stamp(now, type);
        int i = 0;
        int len = text.length();
        boolean first = true;
        boolean any = false;
        while (i < len) {
            while (i < len && text.charAt(i) <= ' ') {
                i++;
            }
            int s = i;
            while (i < len && text.charAt(i) > ' ') {
                i++;
            }
            if (i == s) {
                break;
            }
            if (first) {
                first = false;   // CMD1 / TRIP1
                continue;
            }
            boolean drop = false;
            for (int k = 0; k < DROP.length; k++) {
                if (text.startsWith(DROP[k], s)) {
                    drop = true;
                    break;
                }
            }
            if (drop) {
                continue;
            }
            if (any) {
                buf.append(' ');
            }
            buf.append(text.substring(s, i));
            any = true;
        }
        buf.append('\n');
    }

    /* Probe thread: to the file every 30 s. */
    static void flush(long now) {
        String out;
        synchronized (R) {
            if (buf.length() == 0 || (now >= lastFlush && now - lastFlush < FLUSH_MS)) {
                return;
            }
            lastFlush = now;
            out = buf.toString();
            buf = new StringBuffer(8192);
        }
        FileOutputStream f = null;
        try {
            File file = new File(FILE);
            boolean fresh = !file.exists();
            if (!fresh && file.length() > REC_MAX) {
                File old = new File(OLD);
                old.delete();
                file.renameTo(old);
                fresh = true;
            }
            f = new FileOutputStream(FILE, !fresh);
            if (fresh) {
                StringBuffer h = new StringBuffer("# MIBDash rec 1 ");
                h.append(version()).append('\n');
                f.write(h.toString().getBytes());
            }
            f.write(out.getBytes());
        } catch (Throwable t) {
            Menu.log("rec.log not written");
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
