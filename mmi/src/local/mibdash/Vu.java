package local.mibdash;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

/*
 * MIBDash 1.0-beta4a: VU spectrum on the centre screen "Now playing" (Media,
 * screen 20094): 10 bars from bass to treble.
 * Under the title lines, above the play bar, from the left to the cover.
 * On by default; off while /mnt/persist/mibdash/vu.off exists (GEM >
 * mibdash_opcje; beta4c).
 *
 * This thread (never the HMI's): every 100 ms while that screen shows, the
 * newest PCM block of /dev/shmem/NVshm-tdm-0 (found in beta3: 512 stereo
 * s16le frames, header byte 1 = playing, word 7 = newest block), mono, Hann
 * window, 512-point FFT (VuFft), 10 bands, falling bars with peak caps.
 * The bars are drawn by VuBars (compiled against the unit's HMI classes,
 * loaded by name): it hands each frame to the HMI's own thread with a
 * RunnableEvent, as the Media and navigation code do.
 * Only Bluetooth music reaches tdm-0 (beta3 logs); other sources: bars stay down.
 *
 * Safety: the first error here, or 3 in VuBars, switches the VU off until
 * the next MMI start, and the bars are taken off the screen.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Vu implements Runnable {
    static final String OFF = Root.f("/mnt/persist/mibdash/vu.off");
    static final String LOG = Root.f("/tmp/mibdash_vu_bars.log");
    static final String SHM = Root.f("/dev/shmem/NVshm-tdm-0");
    /* "Now playing": 20094 dataPlayerAudioNowPlaying (seen 5.12) and 20197
     * extPlayerA2DP13 (Bluetooth player, seen 6.12) - same layout
     * (MediaScreenBag4 / MediaScreenBag6: container 34,106, play bar 134,202,
     * cover 537,3 inside it). beta5c. */
    static final int SCREEN = 20094;
    static final int SCREEN_BT = 20197;
    static final int BARS = 10;
    static final int[] BLOCK_AT = {160, 16544, 32928};
    static final int BLOCK = 2048;
    static final long FRAME_MS = 100L;
    /* FFT bins per band (48 kHz / 512 = 94 Hz per bin): first bin of each band, then the end. */
    static final int[] EDGE = {1, 2, 3, 5, 8, 12, 19, 30, 48, 81, 171};
    /* Treble carries less energy: lift per band, in 1/8 octave. */
    static final int[] TILT = {0, 0, 2, 4, 6, 8, 11, 14, 17, 20};
    /* Shown range, log2 of the magnitude in 1/8 octave: floor and full scale. */
    static final int FLOOR = 4 * 8;
    static final int TOP = 12 * 8;
    static final int SCALE = 1000;

    /* Implemented by VuBars. */
    interface Hook {
        /* Levels 0..SCALE; screen = the HMI's screen object. */
        void frame(Object screen, int[] level, int[] peak);

        /* Take the bars off. */
        void hide();

        /* Errors seen on the HMI thread. */
        int errors();
    }

    private static Thread thread;
    private static volatile boolean stop;

    private final byte[] head = new byte[32];
    private final byte[] block = new byte[BLOCK];
    private final byte[] junk = new byte[4096];
    private final int[] re = new int[VuFft.N];
    private final int[] im = new int[VuFft.N];
    private final int[] level = new int[BARS];
    private final int[] peak = new int[BARS];
    private final int[] hold = new int[BARS];
    private Hook hook;
    private boolean shown;

    Vu() {
    }

    /* Probe, once. */
    static void start() {
        if (thread != null) {
            return;
        }
        Thread t = new Thread(new Vu(), "MIBDash-VU");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        thread = t;
        t.start();
    }

    static void shutdown() {
        stop = true;
    }

    public void run() {
        long lastCheck = 0;
        int on = -1;
        boolean logged = false;
        try {
            while (!stop) {
                long now = System.currentTimeMillis();
                if (now - lastCheck >= 5000L || now < lastCheck) {
                    lastCheck = now;
                    int o = new File(OFF).exists() ? 0 : 1;
                    if (o != on) {
                        on = o;
                        line(o == 0 ? "vu off (GEM)" : "vu on");
                        if (o == 0) {
                            hide();
                        }
                    }
                }
                if (on == 0) {
                    sleep(1000L);
                    continue;
                }
                Object sc = Bt.centreScreen();
                int sid = sc == null ? -1 : Bt.idOf(sc);
                if (sid != SCREEN && sid != SCREEN_BT) {
                    hide();
                    sleep(400L);
                    continue;
                }
                if (hook == null) {
                    hook = (Hook) Class.forName("local.mibdash.VuBars").newInstance();
                    line("bars ready");
                }
                if (hook.errors() >= 3) {
                    line("bars: 3 errors on the HMI thread, VU off until the next MMI start");
                    hide();
                    return;
                }
                boolean sound = analyse();
                if (!logged && sound) {
                    logged = true;
                    line("first sound on the Media screen");
                }
                hook.frame(sc, level, peak);
                shown = true;
                sleep(FRAME_MS);
            }
        } catch (Throwable t) {
            line("vu stopped: ".concat(String.valueOf(t)));
            hide();
        }
    }

    private void hide() {
        if (shown && hook != null) {
            shown = false;
            try {
                hook.hide();
            } catch (Throwable t) {
                // ignore
            }
        }
    }

    /* New levels into level[]/peak[]; false when nothing plays. */
    boolean analyse() throws Exception {
        boolean got = false;
        InputStream in = null;
        try {
            in = new FileInputStream(SHM);
            readFully(in, head, 32);
            int playing = head[1] & 255;
            int newest = le32(head, 28);
            if (playing != 0 && newest >= 0 && newest <= 2) {
                discard(in, BLOCK_AT[newest] - 32);
                readFully(in, block, BLOCK);
                got = true;
            }
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable t) {
                    // ignore
                }
            }
        }
        int[] target = new int[BARS];
        boolean sound = false;
        if (got) {
            for (int i = 0, j = 0; i < VuFft.N; i++, j += 4) {
                int l = (short) ((block[j] & 255) | (block[j + 1] << 8));
                int r = (short) ((block[j + 2] & 255) | (block[j + 3] << 8));
                re[i] = (((l + r) >> 1) * VuFft.HANN[i]) >> 14;
                im[i] = 0;
            }
            VuFft.fft(re, im);
            for (int band = 0; band < BARS; band++) {
                int max = 0;
                for (int k = EDGE[band]; k < EDGE[band + 1]; k++) {
                    int a = re[k] < 0 ? -re[k] : re[k];
                    int b = im[k] < 0 ? -im[k] : im[k];
                    int m = a > b ? a + (b >> 1) : b + (a >> 1);
                    if (m > max) {
                        max = m;
                    }
                }
                int l8 = log2x8(max) + TILT[band];
                int v = (l8 - FLOOR) * SCALE / (TOP - FLOOR);
                if (v < 0) {
                    v = 0;
                }
                if (v > SCALE) {
                    v = SCALE;
                }
                target[band] = v;
                if (v > 0) {
                    sound = true;
                }
            }
        }
        // bars jump up, fall 12% of full scale per frame; caps hold 6 frames
        for (int i = 0; i < BARS; i++) {
            int fall = level[i] - SCALE * 12 / 100;
            level[i] = target[i] > fall ? target[i] : (fall < 0 ? 0 : fall);
            if (level[i] >= peak[i]) {
                peak[i] = level[i];
                hold[i] = 6;
            } else if (hold[i] > 0) {
                hold[i]--;
            } else {
                peak[i] -= SCALE * 6 / 100;
                if (peak[i] < level[i]) {
                    peak[i] = level[i];
                }
            }
        }
        return sound;
    }

    /* log2(v) in 1/8 octave (0 for v < 1). */
    static int log2x8(int v) {
        if (v <= 0) {
            return 0;
        }
        int e = 0;
        int t = v;
        while (t > 1) {
            t >>= 1;
            e++;
        }
        int frac = e >= 3 ? (v >> (e - 3)) & 7 : (v << (3 - e)) & 7;
        return e * 8 + frac;
    }

    private static int le32(byte[] b, int o) {
        return (b[o] & 255) | ((b[o + 1] & 255) << 8) | ((b[o + 2] & 255) << 16) | (b[o + 3] << 24);
    }

    private static void readFully(InputStream in, byte[] b, int n) throws Exception {
        int got = 0;
        while (got < n) {
            int r = in.read(b, got, n - got);
            if (r < 0) {
                throw new Exception("short read");
            }
            got += r;
        }
    }

    private void discard(InputStream in, int n) throws Exception {
        while (n > 0) {
            int r = in.read(junk, 0, n < junk.length ? n : junk.length);
            if (r < 0) {
                throw new Exception("short read");
            }
            n -= r;
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            // go on
        }
    }

    static void line(String text) {
        try {
            File f = new File(LOG);
            if (f.length() > 64L * 1024L) {
                f.delete();
            }
            StringBuffer b = new StringBuffer();
            b.append(System.currentTimeMillis() / 1000L).append(' ').append(text).append('\n');
            FileOutputStream o = new FileOutputStream(LOG, true);
            try {
                o.write(b.toString().getBytes());
            } finally {
                o.close();
            }
        } catch (Throwable t) {
            // nothing more to do
        }
    }
}
