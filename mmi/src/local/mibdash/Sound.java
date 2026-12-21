package local.mibdash;

import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Method;

/*
 * 1.0.1-beta4f: a sound from the MMI speakers (DPF regeneration started).
 *
 * The MMI's own tones through the OSGi service "de.audi.tghu.waveplayer.WavePlayer":
 * getSystemTonePlayer().playTone(0, id) - the radio plays its beep the same way
 * (BeepHandler: playTone(0, 17)). Tone ids (DSIWavePlayer.TONEID_*): 14 BEEP,
 * 15 WARNING_1, 16 WARNING_2, 17 BEEP_2, 19 BEEP_3, 21 NAVPOI.
 *
 * The radio and messaging ask for an audio channel first (messaging:
 * HMIAudioService.requestAndFadeToConnection(123, 0), tone, releaseConnection(123, 0)).
 * Plain playTone first; /mnt/persist/mibdash/tone_conn switches the channel
 * request on, for an MMI where the plain tone stays silent (GEM D8/D9).
 *
 * Everything by reflection, on our own thread; any failure only logs.
 * No class literals (J9 refuses class version 46 with ldc class).
 */
final class Sound {
    static final String TONE = Root.f("/mnt/persist/mibdash/dpf_tone.txt");
    static final String OFF = Root.f("/mnt/persist/mibdash/dpf_tone.off");
    static final String CONN = Root.f("/mnt/persist/mibdash/tone_conn");
    static final String TEST = Root.f("/tmp/mibdash.tone");
    static final String REGEN_TEST = Root.f("/tmp/mibdash.regentest");
    static final int DEFAULT_TONE = 21;   // author 21.12: NAVPOI for the regeneration start
    static final int[] TONES = {14, 15, 16, 17, 19, 21};
    /* tone_conn holds the channel: 123 messaging tone (default), 120 radio /
     * navigation beep, 121 TV warning beep. The MMI's audio manager decides
     * how the music behaves meanwhile (lowered, paused) - tested in the car. */
    private static int connId = 123;

    private static final Object L = new Object();
    private static int wantTone;      // guarded by L, 0 none
    private static int wantCount;
    private static String wantWhy;
    private static Thread worker;
    private static long checkAt;

    private static Object player;
    private static Method playTone;
    private static Object audio;
    private static Method request;
    private static Method release;
    private static int failLogs;

    private Sound() {
    }

    static boolean dpfOn() {
        return !new File(OFF).exists();
    }

    static int dpfTone() {
        int v = readInt(TONE);
        return known(v) ? v : DEFAULT_TONE;
    }

    static boolean known(int id) {
        for (int i = 0; i < TONES.length; i++) {
            if (TONES[i] == id) {
                return true;
            }
        }
        return false;
    }

    /* Probe thread: the regeneration was confirmed. */
    static void dpf() {
        if (dpfOn()) {
            play(dpfTone(), 1, "DPF regeneration started");
        }
    }

    /* Probe thread, every tick: GEM test requests (D1-D7), at most once a second.
     * Returns true when GEM asked for the whole "regeneration started" test. */
    static boolean service(long now) {
        if (now - checkAt < 1000L && now >= checkAt) {
            return false;
        }
        checkAt = now;
        File t = new File(TEST);
        if (t.exists()) {
            int id = readInt(TEST);
            t.delete();
            if (known(id)) {
                play(id, 1, "GEM test");
            }
        }
        File r = new File(REGEN_TEST);
        if (r.exists()) {
            r.delete();
            return true;
        }
        return false;
    }

    static void play(int id, int count, String why) {
        synchronized (L) {
            wantTone = id;
            wantCount = count;
            wantWhy = why;
            if (worker == null) {
                worker = new Thread(new Runnable() {
                    public void run() {
                        loop();
                    }
                }, "mibdash-sound");
                worker.setDaemon(true);
                worker.start();
            }
            L.notifyAll();
        }
    }

    private static void loop() {
        while (true) {
            int id;
            int n;
            String why;
            synchronized (L) {
                while (wantTone == 0) {
                    try {
                        L.wait();
                    } catch (InterruptedException e) {
                        return;
                    }
                }
                id = wantTone;
                n = wantCount;
                why = wantWhy;
                wantTone = 0;
            }
            for (int i = 0; i < n; i++) {
                once(id, why);
                pause(800L);
            }
        }
    }

    private static void once(int id, String why) {
        // author 21.12: channel 120 (radio / navigation beep) by default - heard over the music.
        // tone_conn: 120 / 121 / 123 = that channel, 0 = plain tone without a channel.
        boolean conn = true;
        connId = 120;
        if (new File(CONN).exists()) {
            int c = readInt(CONN);
            if (c == 0) {
                conn = false;
            } else if (c == 121 || c == 123) {
                connId = c;
            }
        }
        boolean asked = false;
        try {
            if (!locate(conn)) {
                return;
            }
            if (conn && audio != null) {
                request.invoke(audio, new Object[] {new Integer(connId), new Integer(0)});
                asked = true;
                pause(400L);
            }
            playTone.invoke(player, new Object[] {new Integer(0), new Integer(id)});
            Menu.log(new StringBuffer("sound: tone ").append(id).append(" played (").append(why)
                    .append(conn ? (audio != null ? ", audio channel " : ", no audio service - plain") : ", plain")
                    .append(conn && audio != null ? String.valueOf(connId) : "").append(')').toString());
            if (asked) {
                pause(1500L);
            }
        } catch (Throwable t) {
            if (failLogs++ < 5) {
                Menu.log(new StringBuffer("sound: tone ").append(id).append(" failed: ").append(String.valueOf(t)).toString());
            }
            player = null;   // look it up again next time
        } finally {
            if (asked) {
                try {
                    release.invoke(audio, new Object[] {new Integer(connId), new Integer(0)});
                } catch (Throwable t) {
                    Menu.log(new StringBuffer("sound: releasing the audio channel failed: ").append(String.valueOf(t)).toString());
                }
            }
        }
    }

    /* The tone player (and, for the channel mode, the audio service) from OSGi. */
    private static boolean locate(boolean conn) throws Exception {
        if (player != null && (!conn || audio != null)) {
            return true;
        }
        Object fw = Bt.framework();
        if (fw == null) {
            if (failLogs++ < 5) {
                Menu.log("sound: no framework access yet");
            }
            return false;
        }
        Object ctx = fw.getClass().getMethod("getBundleCxt", new Class[0]).invoke(fw, new Object[0]);
        if (player == null) {
            Object wp = service(ctx, "de.audi.tghu.waveplayer.WavePlayer");
            if (wp == null) {
                if (failLogs++ < 5) {
                    Menu.log("sound: WavePlayer service not registered");
                }
                return false;
            }
            Method g = wp.getClass().getMethod("getSystemTonePlayer", new Class[0]);
            g.setAccessible(true);
            Object p = g.invoke(wp, new Object[0]);
            if (p == null) {
                if (failLogs++ < 5) {
                    Menu.log("sound: no system tone player");
                }
                return false;
            }
            Method m = p.getClass().getMethod("playTone", new Class[] {Integer.TYPE, Integer.TYPE});
            m.setAccessible(true);
            playTone = m;
            player = p;
            Menu.log(new StringBuffer("sound: tone player found (").append(p.getClass().getName()).append(')').toString());
        }
        if (conn && audio == null) {
            Object a = service(ctx, "de.audi.atip.audio.HMIAudioService");
            if (a != null) {
                Method rq = a.getClass().getMethod("requestAndFadeToConnection", new Class[] {Integer.TYPE, Integer.TYPE});
                Method rl = a.getClass().getMethod("releaseConnection", new Class[] {Integer.TYPE, Integer.TYPE});
                rq.setAccessible(true);
                rl.setAccessible(true);
                request = rq;
                release = rl;
                audio = a;
                Menu.log("sound: audio service found");
            } else if (failLogs++ < 5) {
                Menu.log("sound: HMIAudioService not registered - plain tone");
            }
        }
        return true;
    }

    private static Object service(Object ctx, String name) throws Exception {
        Method gr = ctx.getClass().getMethod("getServiceReference", new Class[] {Class.forName("java.lang.String")});
        gr.setAccessible(true);
        Object ref = gr.invoke(ctx, new Object[] {name});
        if (ref == null) {
            return null;
        }
        Method gs = null;
        Method[] ms = ctx.getClass().getMethods();
        for (int i = 0; i < ms.length; i++) {
            if (ms[i].getName().equals("getService") && ms[i].getParameterTypes().length == 1) {
                gs = ms[i];
                break;
            }
        }
        if (gs == null) {
            return null;
        }
        gs.setAccessible(true);
        return gs.invoke(ctx, new Object[] {ref});
    }

    private static int readInt(String path) {
        try {
            FileInputStream in = new FileInputStream(path);
            try {
                byte[] b = new byte[8];
                int n = in.read(b);
                int v = 0;
                boolean any = false;
                for (int i = 0; i < n; i++) {
                    if (b[i] >= '0' && b[i] <= '9') {
                        v = v * 10 + (b[i] - '0');
                        any = true;
                    } else if (any) {
                        break;
                    }
                }
                return any ? v : -1;
            } finally {
                in.close();
            }
        } catch (Throwable t) {
            return -1;
        }
    }

    private static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            // go on
        }
    }
}
