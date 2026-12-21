package local.mibdash;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.util.Enumeration;
import java.util.Hashtable;

import de.audi.atip.base.IFrameworkAccess;
import de.audi.atip.hmi.event.KeyEvent;

/*
 * ClusterMap K3663 roller probe and menu test (P3).
 *
 * The event filter is attached for the whole HMI run. The roller menu test
 * (Menu, active only while /tmp/mibdash.enable exists) may keep roller events
 * from the HMI; the recorder below only reads.
 *
 *   touch /tmp/mibdash.record   start recording (up to 10 minutes)
 *   rm /tmp/mibdash.record      stop recording
 *   /tmp/mibdash_rec/report.txt     the events
 *   /mnt/persist/mibdash/probe.log    what the probe itself did (kept across restarts)
 *
 * Java 1.2 class library and language only (the unit's J9): no
 * StringBuilder, string "+", boxing or class literals.
 */
public final class Probe implements Runnable {
    static final String DIR = Root.f("/tmp/mibdash_rec");
    static final String REPORT = Root.f("/tmp/mibdash_rec/report.txt");
    static final String STATUS = Root.f("/mnt/persist/mibdash/probe.log");
    static final String STATUS_OLD = Root.f("/mnt/persist/mibdash/probe.log.old");
    static final long MAX_STATUS_BYTES = 16L * 1024L;
    static final String ENABLE = Root.f("/tmp/mibdash.record");
    static final String BOOT_FLAG = Root.f("/mnt/persist/mibdash/starting");
    static final String FAIL1 = Root.f("/mnt/persist/mibdash/fail1");
    static final String FAIL2 = Root.f("/mnt/persist/mibdash/fail2");
    /* beta3a: 30 s after the menu thread starts (was 2 minutes). With 2 minutes
     * any two short MMI runs in a row (moving the car, tests) switched MIBDash
     * off although nothing was wrong; every real failure seen so far showed
     * at once, at the start. */
    /* 1.0 (12.12): 10 s, and lsd.sh switches off only after 3 failed starts in a
     * row. With 30 s two short MMI wake-ups (unlocking the car) switched it off. */
    static final long CONFIRM_MS = 10L * 1000L;
    static final long VU_START_MS = 30L * 1000L;
    static final long OBD_DELAY_MS = 0L;   // rc11: ESP32 receiver right after launch; boot guard (CONFIRM_MS) unchanged

    static final long MAX_RECORD_MS = 10L * 60L * 1000L;
    static final long MAX_REPORT_BYTES = 1024L * 1024L;
    static final int MAX_PENDING_CHARS = 128 * 1024;
    static final int MAX_GETTERS = 12;
    static final int MAX_CLASSES = 128;
    static final int MAX_OTHER_PER_CLASS = 300;
    static final int MAX_TEXT = 300;

    private static final Object LOCK = new Object();
    private static Probe instance;

    private final IFrameworkAccess framework;
    private final ProbeFilter filter = new ProbeFilter();
    private volatile boolean stopped;

    /* Guarded by LOCK. */
    private static boolean recording;
    private static long recordStart;
    private static StringBuffer pending = new StringBuffer();
    private static int dropped;
    private static int keyEvents;
    private static int allJobs;
    private static Hashtable classCounts = new Hashtable();
    private static Hashtable getterCache = new Hashtable();
    private static long reportBytes;

    private Probe(IFrameworkAccess framework) {
        this.framework = framework;
    }

    /* ---------------------------------------------------------------- start */

    public static void bootReached() {
        status("green menu bundle started; boot confirmed after 10 s up");
    }

    /* Boot guard (P3g): lsd.sh leaves mibdash/starting at every start with the
     * probe; a start that never gets here (10 s up) counts as failed,
     * and three failed starts in a row make lsd.sh start the HMI without it. */
    private static void confirmBoot() {
        try {
            boolean a = new File(BOOT_FLAG).delete();
            boolean b = new File(FAIL1).delete();
            b = new File(FAIL2).delete() || b;
            StringBuffer m = new StringBuffer("boot confirmed after 10 s");
            if (!a) {
                m.append(" (starting flag was not there)");
            }
            if (b) {
                m.append(", earlier failed starts cleared");
            }
            status(m.toString());
        } catch (Throwable t) {
            status("boot confirm error", t);
        }
    }

    /* 1.0.1: a start that did not reach the 10 s confirmation is a crash only
     * if the MMI came back quickly. lsd.sh counts every unconfirmed start (17.12,
     * a user: three short MMI runs - car unlocked and locked again - switched
     * MIBDash off). Here, at launch (the HMI came up, so lsd is fine), the time
     * since the previous launch decides: more than 3 minutes = the MMI was simply
     * off, so fail1/fail2 written by lsd.sh this time are taken back. A real
     * crash loop restarts within a minute or two and is still stopped after
     * 3 starts. A clock that went backwards takes nothing back. */
    static final String LAST_LAUNCH = Root.f("/mnt/persist/mibdash/last_launch");
    static final long SHORT_RUN_GAP_MS = 3L * 60L * 1000L;

    private static void forgiveShortRuns() {
        try {
            long now = System.currentTimeMillis();
            String prev = Trip.readFile(LAST_LAUNCH);
            long before = -1L;
            if (prev != null) {
                try {
                    before = Long.parseLong(prev.trim());
                } catch (Throwable t) {
                    before = -1L;
                }
            }
            File f1 = new File(FAIL1);
            File f2 = new File(FAIL2);
            if ((f1.exists() || f2.exists()) && before > 0L && now - before > SHORT_RUN_GAP_MS) {
                f1.delete();
                f2.delete();
                StringBuffer m = new StringBuffer("short MMI run before this start not counted (previous start ");
                m.append((now - before) / 60000L).append(" min ago)");
                status(m.toString());
            }
            FileOutputStream o = null;
            try {
                o = new FileOutputStream(LAST_LAUNCH);
                o.write(Long.toString(now).getBytes());
                o.write('\n');
            } finally {
                if (o != null) {
                    o.close();
                }
            }
        } catch (Throwable t) {
            status("short run check error", t);
        }
    }

    public static void launch(IFrameworkAccess framework) {
        forgiveShortRuns();
        synchronized (LOCK) {
            if (instance != null) {
                status("launch: already running");
                return;
            }
            instance = new Probe(framework);
        }
        Thread t = new Thread(instance, "ClusterMapProbe");
        t.setDaemon(true);
        // normal priority: the menu's pictures must keep time while the HMI is busy
        t.setPriority(Thread.NORM_PRIORITY);
        t.start();
        status(framework == null ? "launched (framework is null)" : "launched");
    }

    public static void shutdown() {
        Probe p;
        synchronized (LOCK) {
            p = instance;
            instance = null;
        }
        Menu.shutdown();
        try {
            Vu.shutdown();
        } catch (Throwable t) {
            // ignore
        }
        try {
            Obd.shutdown();
        } catch (Throwable t) {
            // ignore
        }
        if (p != null) {
            p.stopped = true;
            p.stopRecording("bundle stopped");
        }
    }

    /* ---------------------------------------------------------------- loop */

    public void run() {
        try {
            framework.getHMIService().getEventDispatcherAdmin().addEventFilter(filter);
            status("thread running, filter attached; menu waits for /tmp/mibdash.enable");
            Bt.init(framework, framework.getHMIService());
        } catch (Throwable t) {
            status("addEventFilter failed, probe stops", t);
            return;
        }
        long lastTick = 0;
        long started = System.currentTimeMillis();
        boolean confirmed = false;
        boolean vuStarted = false;
        while (!stopped) {
            synchronized (Menu.M) {
                try {
                    Menu.M.wait(Menu.nextWakeMs());
                } catch (InterruptedException e) {
                    // keep going until stopped
                }
            }
            if (stopped) {
                break;
            }
            try {
                Menu.service();
            } catch (Throwable t) {
                status("menu error", t);
            }
            try {
                Bt.service(System.currentTimeMillis());   // P6e test: BT track change
                EspOta.service();                           // MIBDash: ESP32 update from the SD card
                EspLog.service();                           // beta2: ESP log for "Save logs"
            } catch (Throwable t) {
                status("bt error", t);
            }
            // beta3: VU meter stage 1 (read only, GEM switch). Its own try: on
            // the car its class failed to load and the error went to probe.log
            // four times a second; now the first failure switches it off.
            // the ESP32 receiver starts right after launch (rc11; P4e had 30 s,
            // before that 2 minutes at the boot confirmation). It only listens
            // on UDP and retries the port quietly, so it does not need the
            // confirmation; the boot guard stays.
            long up = System.currentTimeMillis() - started;
            if (confirmed || up >= OBD_DELAY_MS || up < 0 || new File(Menu.ENABLE).exists()) {
                try {
                    Obd.service();
                } catch (Throwable t) {
                    status("obd error", t);
                }
            }
            long now = System.currentTimeMillis();
            if (!confirmed && (now - started >= CONFIRM_MS || now < started)) {
                confirmed = true;
                confirmBoot();
            }
            // VU thread keeps its old start time (30 s up): only the boot
            // confirmation moved to 10 s in 1.0 (12.12).
            if (!vuStarted && (now - started >= VU_START_MS || now < started)) {
                vuStarted = true;
                // beta4a: VU spectrum thread (idle unless switched on in GEM)
                try {
                    Vu.start();
                } catch (Throwable t) {
                    status("vu start failed", t);
                }
            }
            if (now - lastTick < 1000L && now >= lastTick) {
                continue;
            }
            lastTick = now;
            try {
                tick();
            } catch (Throwable t) {
                status("tick error", t);
                stopRecording("tick error");
            }
        }
        try {
            framework.getHMIService().getEventDispatcherAdmin().removeEventFilter(filter);
        } catch (Throwable t) {
            status("removeEventFilter failed", t);
        }
        status("thread ended");
    }

    private void tick() {
        boolean want = new File(ENABLE).exists();
        boolean rec;
        long start;
        synchronized (LOCK) {
            rec = recording;
            start = recordStart;
        }
        if (want && !rec) {
            startRecording();
            return;
        }
        if (!rec) {
            return;
        }
        flush();
        if (!want) {
            stopRecording("enable file removed");
        } else if (System.currentTimeMillis() - start > MAX_RECORD_MS) {
            stopRecording("10 minutes reached");
            new File(ENABLE).delete();
        } else if (reportBytes > MAX_REPORT_BYTES) {
            stopRecording("report size limit reached");
            new File(ENABLE).delete();
        }
    }

    private void startRecording() {
        synchronized (LOCK) {
            recording = true;
            recordStart = System.currentTimeMillis();
            pending = new StringBuffer();
            dropped = 0;
            keyEvents = 0;
            allJobs = 0;
            classCounts = new Hashtable();
        }
        StringBuffer b = new StringBuffer();
        b.append("=== recording started t=").append(System.currentTimeMillis()).append('\n');
        appendReport(b.toString());
        status(new File(REPORT).exists() ? "recording to /tmp/mibdash_rec/report.txt"
                : "recording, but /tmp/mibdash_rec/report.txt could not be written");
    }

    void stopRecording(String why) {
        boolean was;
        synchronized (LOCK) {
            was = recording;
            recording = false;
        }
        if (!was) {
            return;
        }
        flush();
        StringBuffer b = new StringBuffer();
        synchronized (LOCK) {
            b.append("=== recording stopped (").append(why).append(") t=")
                .append(System.currentTimeMillis()).append('\n');
            b.append("logged lines: ").append(keyEvents).append(", all jobs: ").append(allJobs)
                .append(", dropped lines: ").append(dropped).append('\n');
            b.append("payload classes seen:\n");
            Enumeration e = classCounts.keys();
            while (e.hasMoreElements()) {
                Object k = e.nextElement();
                int[] n = (int[]) classCounts.get(k);
                b.append("  ").append(((Class) k).getName()).append(" x").append(n[0]).append('\n');
            }
        }
        appendReport(b.toString());
        StringBuffer s = new StringBuffer();
        s.append("recording stopped: ").append(why);
        status(s.toString());
    }

    /* ---------------------------------------------------------------- events */

    /* Called by ProbeFilter for every HMI job while recording. Must be quick. */
    static void seen(Object payload) {
        if (payload == null) {
            return;
        }
        Class c = payload.getClass();
        int seenOfClass;
        synchronized (LOCK) {
            if (!recording) {
                return;
            }
            allJobs++;
            int[] n = (int[]) classCounts.get(c);
            if (n != null) {
                seenOfClass = ++n[0];
            } else if (classCounts.size() < MAX_CLASSES) {
                classCounts.put(c, new int[] {1});
                seenOfClass = 1;
            } else {
                seenOfClass = Integer.MAX_VALUE;
            }
        }
        boolean key = payload instanceof KeyEvent;
        boolean sm = c.getName().endsWith(".StateMachineEvent");
        boolean other = !key && !sm;
        // other events (model updates and the like): the first ones of each
        // kind, with their text, to see what data reaches the HMI
        if (other && seenOfClass > MAX_OTHER_PER_CLASS) {
            return;
        }
        long now = System.currentTimeMillis();
        StringBuffer b = new StringBuffer(160);
        b.append("t=").append(now);
        synchronized (LOCK) {
            b.append(" dt=").append(now - recordStart);
        }
        b.append(' ').append(shortName(c.getName()));
        if (key) {
            b.append(" id=").append(((KeyEvent) payload).getID());
        }
        Method[] getters = gettersOf(c);
        for (int i = 0; i < getters.length; i++) {
            Method m = getters[i];
            b.append(' ').append(m.getName()).append('=');
            try {
                b.append(String.valueOf(m.invoke(payload, new Object[0])));
            } catch (Throwable t) {
                b.append('!');
            }
        }
        if (other) {
            String text;
            try {
                text = String.valueOf(payload);
            } catch (Throwable t) {
                text = "!";
            }
            if (text.length() > MAX_TEXT) {
                text = text.substring(0, MAX_TEXT);
            }
            b.append(" text=").append(text.replace('\n', ' '));
        }
        b.append('\n');
        synchronized (LOCK) {
            keyEvents++;
            if (pending.length() + b.length() > MAX_PENDING_CHARS) {
                dropped++;
            } else {
                pending.append(b.toString());
            }
        }
    }

    static void filterError(Throwable t) {
        synchronized (LOCK) {
            dropped++;
        }
    }

    private static Method[] gettersOf(Class c) {
        synchronized (LOCK) {
            Method[] cached = (Method[]) getterCache.get(c);
            if (cached != null) {
                return cached;
            }
        }
        Method[] all = c.getMethods();
        Method[] pick = new Method[MAX_GETTERS];
        int n = 0;
        for (int i = 0; i < all.length && n < MAX_GETTERS; i++) {
            Method m = all[i];
            String name = m.getName();
            if (m.getParameterTypes().length != 0) {
                continue;
            }
            if (!(name.startsWith("get") || name.startsWith("is"))) {
                continue;
            }
            if (name.equals("getClass") || name.equals("getID")) {
                continue;
            }
            if (!m.getDeclaringClass().getName().startsWith("de.")) {
                continue;
            }
            Class r = m.getReturnType();
            if (!(r.isPrimitive() || r.getName().equals("java.lang.String"))) {
                continue;
            }
            if (r.getName().equals("void")) {
                continue;
            }
            pick[n++] = m;
        }
        Method[] result = new Method[n];
        System.arraycopy(pick, 0, result, 0, n);
        synchronized (LOCK) {
            getterCache.put(c, result);
        }
        StringBuffer s = new StringBuffer();
        s.append("getters of ").append(c.getName()).append(':');
        for (int i = 0; i < n; i++) {
            s.append(' ').append(result[i].getName());
        }
        status(s.toString());
        return result;
    }

    private static String shortName(String n) {
        int i = n.lastIndexOf('.');
        return i < 0 ? n : n.substring(i + 1);
    }

    /* ---------------------------------------------------------------- files */

    private static void flush() {
        String text;
        synchronized (LOCK) {
            if (pending.length() == 0) {
                return;
            }
            text = pending.toString();
            pending = new StringBuffer();
        }
        appendReport(text);
    }

    private static void appendReport(String text) {
        byte[] bytes = text.getBytes();
        if (append(REPORT, bytes)) {
            synchronized (LOCK) {
                reportBytes += bytes.length;
            }
        }
    }

    public static void status(String what) {
        try {
            File f = new File(STATUS);
            if (f.length() > MAX_STATUS_BYTES) {
                File old = new File(STATUS_OLD);
                old.delete();
                f.renameTo(old);
            }
        } catch (Throwable t) {
            // keep logging anyway
        }
        StringBuffer b = new StringBuffer();
        b.append(System.currentTimeMillis()).append(' ').append(what).append('\n');
        append(STATUS, b.toString().getBytes());
    }

    private static final Object ERR_LOCK = new Object();
    private static String lastErr;
    private static long lastErrAt;
    private static int errRepeats;

    /* beta3: the same error again within a minute is only counted (probe.log
     * is on flash); the cause of an initializer failure is written too. */
    public static void status(String what, Throwable t) {
        StringBuffer b = new StringBuffer();
        b.append(what).append(": ").append(String.valueOf(t));
        if (t instanceof ExceptionInInitializerError) {
            b.append(" caused by ").append(String.valueOf(((ExceptionInInitializerError) t).getException()));
        }
        String text = b.toString();
        long now = System.currentTimeMillis();
        synchronized (ERR_LOCK) {
            if (text.equals(lastErr) && now - lastErrAt < 60000L && now >= lastErrAt) {
                errRepeats++;
                return;
            }
            if (errRepeats > 0 && lastErr != null) {
                StringBuffer r = new StringBuffer(lastErr);
                r.append(" (repeated ").append(errRepeats).append(" more times)");
                status(r.toString());
            }
            lastErr = text;
            lastErrAt = now;
            errRepeats = 0;
        }
        status(text);
    }

    /* beta3a: synchronized - two threads appending at once on the unit lost
     * the start of a line in probe.log ("nning, filter attached"). */
    private static synchronized boolean append(String path, byte[] bytes) {
        FileOutputStream out = null;
        try {
            new File(DIR).mkdirs();
            out = new FileOutputStream(path, true);
            out.write(bytes);
            return true;
        } catch (Throwable t) {
            return false;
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
