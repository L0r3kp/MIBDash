package local.mibdash;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

import de.audi.atip.hmi.event.KeyEvent;
import de.audi.atip.hmi.event.WheelButtonEvent;

/*
 * ClusterMap K3663 roller menu (P4: pages drawn by Screen, settings page).
 *
 * Steering wheel roller, as recorded by P2 on the Audi map and the Android
 * Auto map (keyCode 20, keySource 4 for all three):
 *   KeyEvent 10401 press, KeyEvent 10402 release (a hold is only a longer gap),
 *   WheelButtonEvent 10403 one per step, direction 0 = up, 1 = down.
 *
 * Only while /tmp/mibdash.enable exists (RAM: gone after every restart):
 *   hold >= 700 ms and release          -> main screen 1 on the cluster
 *   main screens (vehicle data, games, settings): the roller slides to the
 *   previous / next one (wraps), a click opens it:
 *     vehicle data: engine values from the ESP32 (Obd); click: back
 *     games: list Tetris / Back; Tetris: a box Start / Back while the game
 *       is not running; while it runs the roller moves the piece, click rotates
 *     settings: lists; the roller moves the highlight, click chooses
 *   every list ends with "Back"
 *   anywhere: hold and release          -> back to the map
 *   2 minutes without roller activity   -> back to the map
 * While a page is wanted, the roller's press, release and steps are kept from
 * the stock HMI, always as a pair: a press that went on to the HMI has its
 * release go on too, so the HMI never sees a key that stays down.
 * Anything unexpected (no enable file, an exception) lets
 * every event through.
 *
 * P3b: one stream-player for as long as the menu shows, started by
 * /mnt/persist/mibdash/cmmenu.sh with tcp://127.0.0.1:19830 as its source.
 * This class serves that stream: the current page as drawn by Screen, at
 * once on a change and at least once a second, so the page changes without
 * the map showing in between. Closing
 * the stream ends the player, which gives the map back itself. All of it runs
 * on the probe thread, never on the HMI event thread.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Menu {
    static final String ENABLE = Root.f("/tmp/mibdash.enable");
    /* MIBDash: switched off in the green menu (kept across restarts). */
    static final String OFF = Root.f("/mnt/persist/mibdash/menu.off");

    /* On when the ESP32 has switched it on since the start and GEM has not
     * switched it off. */
    static boolean enabled() {
        return new File(ENABLE).exists() && !new File(OFF).exists();
    }
    /* beta4: GEM "autostart": the menu opens by itself each time the cluster
     * comes to the NAV tab (also without the MIBDash OBD module: then the
     * menu shows that the module is missing, and the data come in as soon as
     * it connects). Closing the menu (hold) keeps it closed until the tab
     * changes and comes back. beta4c: on by default; off while this file
     * exists (GEM). */
    static final String AUTO_OFF = Root.f("/mnt/persist/mibdash/autostart.off");
    /* beta4: ClusterMap with yield support keeps its player off the cockpit
     * window while this file exists and is touched within 10 min. menu.sh
     * creates it on start and removes it on hide; we touch it every 60 s. */
    static final String YIELD = Root.f("/tmp/clustermap.yield");
    private static long lastYieldTouch;
    private static boolean autoOn;
    private static long autoChecked = -1;
    private static int autoTab = -3;

    private static void autostart(long now) {
        if (autoChecked < 0 || now - autoChecked >= 3000L || now < autoChecked) {
            autoChecked = now;
            boolean on = !new File(AUTO_OFF).exists();
            if (on != autoOn) {
                autoOn = on;
                autoTab = -3;
                log(on ? "autostart on" : "autostart off");
            }
        }
        if (!autoOn) {
            return;
        }
        int tab = Bt.clusterTab();
        if (tab == -2 || tab == autoTab) {
            return;
        }
        autoTab = tab;
        if (tab != Bt.NAV_SCREEN || new File(OFF).exists()) {
            return;
        }
        if (!new File(ENABLE).exists()) {
            touch(ENABLE);
            log("autostart: menu switched on without the MIBDash OBD module");
        }
        synchronized (M) {
            if (want || warnShown) {
                return;
            }
            want = true;
            resume();
            lastActivity = now;
            M.notifyAll();
        }
        log("autostart: cluster on NAV, menu opened");
    }

    private static void touch(String path) {
        java.io.FileOutputStream out = null;
        try {
            out = new java.io.FileOutputStream(path);
        } catch (Throwable t) {
            log("autostart: cannot create the enable file");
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

    static final String SCRIPT = Root.f("/mnt/persist/mibdash/menu.sh");
    static final String LOG = Root.f("/tmp/mibdash.log");
    static final long LOG_MAX = 64L * 1024L;

    static final int ID_PRESS = 10401;
    static final int ID_RELEASE = 10402;
    static final int ID_WHEEL = 10403;
    static final int ROLLER_CODE = 20;
    static final int ROLLER_SOURCE = 4;
    /* P5b: list button next to the roller (seen in the log: code 19,
     * source 4, ids 10401 / 10402). In our menu: back one level; on the map
     * it goes to the stock HMI as always (navigation options). */
    static final int BACK_CODE = 19;
    /* 1.0.1-beta3b: with MIBDash shown on the NAV tab the left steering wheel
     * buttons NAV (previous track) and voice (next track) change the music;
     * the stock function then waits until the menu is closed. GEM 16 / 17
     * (file mibdash/music_keys.off). Key codes from the HMI's KeyEvent:
     * KEY_NAV 5, KEY_INFO 49 (the "i NAV" button), KEY_PTT 18 (voice; 23 long,
     * 28 double press while held). Other codes can be set in
     * mibdash/music_keys.txt ("prev=5,49" / "next=18"), until the car log shows
     * them ("other key ... code=" lines). */
    static final String MUSIC_OFF = Root.f("/mnt/persist/mibdash/music_keys.off");
    static final String MUSIC_CODES = Root.f("/mnt/persist/mibdash/music_keys.txt");
    static final int[] PTT_FOLLOW = {23, 28};
    private static int[] musicPrev = {5, 49};
    private static int[] musicNext = {18};
    private static long musicCheckedAt;
    private static boolean musicOff;
    private static int musicKept = -1;   // code of the button whose press we kept

    static final long HOLD_MS = 700L;
    /* 1.0.1: GEM option "open the menu on the map with a hold": the file
     * mibdash/open_hold, looked at at most every 3 s. */
    static final String OPEN_HOLD = Root.f("/mnt/persist/mibdash/open_hold");
    static final long OPEN_HOLD_MS = 1000L;
    private static volatile boolean openHold;
    private static long openHoldCheckedAt;

    private static boolean openOnHold() {
        long now = System.currentTimeMillis();
        if (now - openHoldCheckedAt >= 3000L || now < openHoldCheckedAt) {
            openHoldCheckedAt = now;
            openHold = new File(OPEN_HOLD).exists();
        }
        return openHold;
    }
    /* P6a: where the menu was left, kept over MMI restarts. */
    static final String LAST = Root.f("/mnt/persist/mibdash/last.txt");
    static final String[] LAST_KEYS = {"view", "main", "car", "games", "set"};
    static final int MAIN = Screen.MAIN;
    static final int ENGINE = Screen.ENGINE;
    static final int GAMES = Screen.GAMES;
    static final int TETRIS = Screen.TETRIS;
    static final int SET = Screen.SET;
    static final int ERR = Screen.ERR;
    static final int PERF = Screen.PERF;
    static final int WARN = Screen.WARN;
    static final int BALL = Screen.BALL;   // beta4: Arkanoid / Pong
    /* P6 DPF warning: shown after this long standing still during a regeneration. */
    static final long WARN_STOP_MS = 3000L;
    /* Pause between slide pictures. */
    static final long SLIDE_FRAME_MS = 25L;
    static final int PORT = 19830;
    static final int ACCEPT_MS = 8000;
    static final long HEARTBEAT_MS = 1000L;

    static final Object M = new Object();

    /* Guarded by M. */
    private static boolean want;
    /* What is wanted on the cluster: a view (Screen.MAIN ...) and, per view,
     * the main screen, the highlighted row of the games list, of the game's
     * Start / Back box, and the settings list (level 0 = top list, 1 = one
     * setting's choices, listSub; listSel = highlighted row). */
    private static int view = MAIN;
    private static int mainIdx;
    private static int carSub;
    private static boolean dpfWarnShown;   // guarded by M
    /* beta3: the statistics reset question is open; 0 No, 1 Yes selected. */
    private static boolean statsAsk;
    private static int statsSel;
    private static int gamesSel;
    private static int tetrisSel;
    private static int listLevel;
    private static int listSub;
    private static int listSel;
    /* Fault codes: level (Screen.E_...), module, highlighted row, code shown. */
    private static int errLevel;
    private static int errMod;
    private static int errSel;
    private static int errCode;
    /* Asked on the HMI thread, sent to the ESP32 on the probe thread. */
    private static boolean readWanted;
    private static boolean clearWanted;
    /* P6 performance: level (Screen.P_...), highlighted row; commands for
     * the probe thread (1 arm, 2 stop). */
    private static int perfLevel;
    private static int perfSel;
    private static int perfCmd;
    /* P6 DPF warning (probe thread decides, HMI thread hides on a click). */
    private static boolean warnShown;
    private static boolean warnDismissed;
    private static boolean warnWas;
    private static int warnState;
    private static long stoppedSince;
    private static long regenSeenAt;
    /* 1.0.1: "waiting for the module" window: since when the menu waits for
     * the first packet in this MMI run, and whether a click hid it. */
    private static long regenStartUntil;
    private static boolean regenStartDismissed;
    private static boolean regenStartShown;
    static final long REGEN_START_MS = 6000L;
    /* beta4f: the message and the sound only after 30 s of an ACTIVE
     * regeneration counted within one regeneration (pauses allowed - the ECU
     * drops the bit for 10-40 s now and then). Author's logs 21.12 (CRTD):
     * passive flag runs of 2-26 s at 260-350 degC while the km since the last
     * regeneration kept growing - not regenerations; the module counts one
     * only after 60 s. a tester 7.12 (CRTF): the same flipping. */
    static final long REGEN_CONFIRM_MS = 30000L;
    private static long regenActiveMs;
    private static long regenLastActive;
    private static boolean regenAnnounced;
    private static long waitSince;
    private static boolean waitDismissed;
    private static boolean waitShown;
    private static boolean lostShown;
    private static boolean lostDismissed;
    static final long LOST_MS = 5000L;           // beta4a: 5 s (was 20 s; author 19.12: show it right after the data stops). Packets come 5 times a second
    static final long WAIT_ENGINE_MS = 20000L;    // then: start the engine
    static final long WAIT_GONE_MS = 120000L;     // then: check / replug the module
    private static long finishedUntil;
    /* P6a: last place written to LAST (probe thread) and whether it was read. */
    private static String lastSaved = "";
    private static boolean lastLoaded;
    /* Socket fields guarded by M; the rest belongs to the probe thread. */
    private static ServerSocket server;
    private static Socket conn;
    private static OutputStream out;
    private static boolean playerUp;
    private static int sentView = -1;
    private static int sentArg;
    private static long lastSend;
    private static Screen screen;
    private static int steps;
    private static int sentStamp;
    private static long pressAt;
    private static boolean pressKept;
    private static long lastActivity;
    /* P5a: other keys noted in the log, at most 300 per start. */
    private static int otherLogged;
    private static boolean backKept;

    private Menu() {
    }

    private static boolean has(int[] a, int v) {
        for (int i = 0; i < a.length; i++) {
            if (a[i] == v) {
                return true;
            }
        }
        return false;
    }

    /* "5,49" -> {5, 49}; null when nothing valid. */
    private static int[] codes(String s) {
        int[] tmp = new int[8];
        int n = 0;
        int v = -1;
        for (int i = 0; i <= s.length(); i++) {
            char c = i < s.length() ? s.charAt(i) : ',';
            if (c >= '0' && c <= '9') {
                v = (v < 0 ? 0 : v * 10) + (c - '0');
            } else {
                if (v > 0 && v != ROLLER_CODE && v != BACK_CODE && n < tmp.length) {
                    tmp[n++] = v;
                }
                v = -1;
                if (c != ',' && c != ' ') {
                    break;
                }
            }
        }
        if (n == 0) {
            return null;
        }
        int[] r = new int[n];
        System.arraycopy(tmp, 0, r, 0, n);
        return r;
    }

    /* HMI event thread: settings at most every 5 s. */
    private static void musicSettings(long now) {
        if (musicCheckedAt != 0 && now >= musicCheckedAt && now - musicCheckedAt < 5000L) {
            return;
        }
        musicCheckedAt = now;
        musicOff = new File(MUSIC_OFF).exists();
        String t = Trip.readFile(MUSIC_CODES);
        int[] p = {5, 49};
        int[] n = {18};
        if (t != null) {
            int i = t.indexOf("prev=");
            if (i >= 0) {
                int[] c = codes(t.substring(i + 5));
                if (c != null) {
                    p = c;
                }
            }
            i = t.indexOf("next=");
            if (i >= 0) {
                int[] c = codes(t.substring(i + 5));
                if (c != null) {
                    n = c;
                }
            }
        }
        musicPrev = p;
        musicNext = n;
    }

    /* 1.0.1-beta3b, HMI event thread: a steering wheel key other than the
     * roller and the list button. 1 keep it from the HMI, 0 let it go, -1 not
     * a music key (the caller logs it). Press and release always stay a
     * pair: a release goes where its press went. */
    private static int musicKey(int code, int id) {
        long now = System.currentTimeMillis();
        String what = null;
        int r;
        synchronized (M) {
            musicSettings(now);
            boolean prev = has(musicPrev, code);
            boolean next = has(musicNext, code);
            if (!prev && !next) {
                if (musicKept >= 0 && has(musicNext, musicKept) && has(PTT_FOLLOW, code)) {
                    return 1;   // long / double press of the kept voice button
                }
                return -1;
            }
            if (id == ID_PRESS) {
                boolean on = !musicOff && want && enabled() && Bt.clusterOnNav();
                musicKept = on ? code : -1;
                r = on ? 1 : 0;
            } else if (id == ID_RELEASE) {
                if (musicKept == code) {
                    musicKept = -1;
                    r = 1;
                    what = prev ? "previous" : "next";
                } else {
                    r = 0;
                }
            } else {
                r = musicKept == code ? 1 : 0;
            }
        }
        if (what != null) {
            boolean ok = Bt.track(what.equals("next"));
            StringBuffer b = new StringBuffer("music key ");
            b.append(code).append(": ").append(what).append(" track").append(ok ? "" : " - no HMI access");
            log(b.toString());
        }
        return r;
    }

    /* From the HMI event filter, for every event. True: keep it from the HMI. */
    static boolean filter(Object payload) {
        if (!(payload instanceof KeyEvent)) {
            return false;
        }
        KeyEvent k = (KeyEvent) payload;
        int id = k.getID();
        if (k.getKeyCode() == BACK_CODE && k.getKeySource() == ROLLER_SOURCE
            && (id == ID_PRESS || id == ID_RELEASE)) {
            return backKey(id);
        }
        if (k.getKeySource() == ROLLER_SOURCE && k.getKeyCode() != ROLLER_CODE && k.getKeyCode() != BACK_CODE) {
            if (musicKey(k.getKeyCode(), id) == 1) {
                return true;   // otherwise noted below and passed on, as before
            }
        }
        if (k.getKeyCode() != ROLLER_CODE || k.getKeySource() != ROLLER_SOURCE) {
            // P5a: other keys only noted, never kept from the HMI. beta2: only
            // steering wheel keys (MMI knob and console buttons filled the log)
            if (k.getKeySource() == ROLLER_SOURCE && otherLogged < 100) {
                otherLogged++;
                StringBuffer o = new StringBuffer(64);
                o.append("other key id=").append(id)
                    .append(" code=").append(k.getKeyCode()).append(" source=").append(k.getKeySource());
                synchronized (M) {
                    o.append(want ? " (menu shown)" : " (map)");
                }
                log(o.toString());
            }
            return false;
        }
        if (id != ID_PRESS && id != ID_RELEASE && id != ID_WHEEL) {
            return false;
        }
        int direction = -1;
        if (id == ID_WHEEL) {
            direction = ((WheelButtonEvent) k).getDirection();
        }
        boolean enabled = enabled();
        long now = System.currentTimeMillis();
        boolean keep = false;
        String what = null;
        long dur = -1;
        // P6h: our menu (and the DPF warning) is seen only on the cluster's NAV
        // tab; on Media, Phone... the roller stays the HMI's (and BT's)
        boolean nav = Bt.clusterOnNav();
        synchronized (M) {
            if (!enabled) {
                if (want) {
                    want = false;
                    what = "menu disabled: back to the map";
                }
                pressKept = false;
                pressAt = 0;
            } else if (!nav) {
                pressKept = false;
                pressAt = 0;
            } else if (warnShown) {
                // DPF warning on the cluster: a click hides it, nothing else
                if (id == ID_PRESS) {
                    pressAt = now;
                    pressKept = true;
                    keep = true;
                } else if (id == ID_RELEASE) {
                    keep = pressKept;
                    pressKept = false;
                    pressAt = 0;
                    warnDismissed = true;
                    waitDismissed = waitShown;
                    regenStartDismissed = regenStartShown;
                    lostDismissed = lostShown;
                    what = waitShown ? "waiting window hidden" : "DPF warning hidden";
                } else {
                    keep = true;
                }
            } else {
                if (id == ID_PRESS) {
                    pressAt = now;
                    pressKept = want;
                    keep = want;
                    if (want) {
                        lastActivity = now;
                    }
                } else if (id == ID_RELEASE) {
                    dur = pressAt == 0 ? 0 : now - pressAt;
                    pressAt = 0;
                    if (pressKept) {
                        pressKept = false;
                        keep = true;
                        lastActivity = now;
                        if (dur >= HOLD_MS) {
                            want = false;
                            Game.stop();
                            what = "hold in menu: back to the map";
                        } else {
                            what = click();
                        }
                    } else if (dur > 0 && openOnHold() && dur < OPEN_HOLD_MS) {
                        // 1.0.1 (GEM option): only a hold over 1 s opens the menu,
                        // a click stays with the map
                        what = "click on the map: left to the map (menu opens on hold)";
                    } else if (dur > 0) {
                        // beta5: a click on the NAV map opens the menu (the stock
                        // HMI does nothing with it there); holding still works too
                        want = true;
                        resume();
                        lastActivity = now;
                        what = dur >= HOLD_MS ? "hold on the map: back where it was left"
                                : "click on the map: back where it was left";
                    }
                } else if (want) {
                    keep = true;
                    lastActivity = now;
                    what = wheel(direction == 0 ? -1 : 1);
                }
            }
            M.notifyAll();
        }
        StringBuffer b = new StringBuffer(96);
        b.append(id == ID_PRESS ? "press" : id == ID_RELEASE ? "release" : "step");
        if (id == ID_WHEEL) {
            b.append(" dir=").append(direction);
        }
        if (dur >= 0) {
            b.append(" held=").append(dur).append("ms");
        }
        b.append(keep ? " KEPT" : " passed");
        if (!nav) {
            b.append(" (cluster not on NAV)");
        }
        if (what != null) {
            b.append(" | ").append(what);
        }
        log(b.toString());
        if (id == ID_WHEEL && !keep) {
            Bt.roller(payload, direction);   // P6f: BT track change on the cluster's Media tab
        }
        return keep;
    }

    /* List button: kept from the HMI while the menu shows (press and its
     * release as a pair), back one level on the release. */
    private static boolean backKey(int id) {
        boolean enabled = enabled();
        long now = System.currentTimeMillis();
        boolean keep;
        String what = null;
        synchronized (M) {
            if (id == ID_PRESS) {
                backKept = enabled && (want || warnShown) && Bt.clusterOnNav();
                keep = backKept;
            } else {
                keep = backKept;
                if (backKept && warnShown) {
                    backKept = false;
                    warnDismissed = true;
                    waitDismissed = waitShown;
                    regenStartDismissed = regenStartShown;
                    lostDismissed = lostShown;
                    what = waitShown ? "waiting window hidden" : "DPF warning hidden";
                } else if (backKept) {
                    backKept = false;
                    lastActivity = now;
                    what = back();
                }
            }
            M.notifyAll();
        }
        StringBuffer b = new StringBuffer(48);
        b.append("list button ").append(id == ID_PRESS ? "press" : "release");
        b.append(keep ? " KEPT" : " passed");
        if (what != null) {
            b.append(" | ").append(what);
        }
        log(b.toString());
        return keep;
    }

    /* One level back, HMI event thread, caller holds M. */
    private static String back() {
        if (view == MAIN) {
            want = false;
            Game.stop();
            return "back: map";
        }
        if (view == ENGINE && statsAsk) {
            statsAsk = false;
            return "back: statistics reset cancelled";
        }
        if (view == ENGINE || view == GAMES) {
            view = MAIN;
            return "back: main screen";
        }
        if (view == PERF) {
            if (perfLevel == Screen.P_MENU) {
                view = MAIN;
                return "back: main screen";
            }
            if (perfLevel == Screen.P_RUN) {
                perfCmd = 2;
            }
            perfSel = perfLevel == Screen.P_CONFIRM ? 1 : 0;
            perfLevel = Screen.P_MENU;
            return "back: performance menu";
        }
        if (view == TETRIS) {
            if (Game.running()) {
                Game.pause();   // beta3b: the list button pauses, a second one leaves
                return "back: game paused";
            }
            Game.stop();
            view = GAMES;
            return "back: games list";
        }
        if (view == BALL) {
            if (Ball.running()) {
                Ball.pause();
                return "back: game paused";
            }
            Ball.stop();
            view = GAMES;
            return "back: games list";
        }
        if (view == SET) {
            if (listLevel >= 1) {
                listLevel = 0;
                listSel = listSub;
                return "back: settings list";
            }
            view = MAIN;
            return "back: main screen";
        }
        // fault codes
        if (errLevel == Screen.E_MODULES) {
            view = MAIN;
            return "back: main screen";
        }
        if (errLevel == Screen.E_CODES) {
            errLevel = Screen.E_MODULES;
            errSel = errMod;
            return "back: modules";
        }
        if (errLevel == Screen.E_DETAIL) {
            errLevel = Screen.E_CODES;
            errSel = errCode;
            return "back: codes";
        }
        if (errLevel == Screen.E_CONFIRM) {
            errLevel = Screen.E_MODULES;
            errSel = Screen.E_ROW_CLEAR;
            return "back: clear cancelled";
        }
        if (Dtc.clearState() == Dtc.CLR_RUNNING || clearWanted) {
            return "back: still clearing";
        }
        Dtc.clearSeen();
        errLevel = Screen.E_MODULES;
        errSel = 0;
        return "back: modules";
    }

    /* Short click, HMI event thread, caller holds M. */
    private static String click() {
        if (view == MAIN) {
            if (mainIdx == Screen.M_CAR) {
                view = ENGINE;
                carSub = 0;
                statsAsk = false;
            } else if (mainIdx == Screen.M_PERF) {
                view = PERF;
                perfLevel = Screen.P_MENU;
                perfSel = 0;
            } else if (mainIdx == Screen.M_ERR) {
                view = ERR;
                errLevel = Screen.E_MODULES;
                errSel = 0;
                readWanted = !Dtc.reading();
            } else if (mainIdx == Screen.M_GAMES) {
                view = GAMES;
                gamesSel = 0;
            } else {
                view = SET;
                listLevel = 0;
                listSel = 0;
            }
            return "click: open";
        }
        if (view == ENGINE && statsAsk) {
            statsAsk = false;
            if (statsSel == 1) {
                Trip.reset();
                return "click: statistics reset";
            }
            return "click: statistics reset cancelled";
        }
        if (view == ENGINE && carSub == Screen.CAR_STATS) {
            statsAsk = true;   // beta3: the button under the statistics
            statsSel = 0;
            return "click: reset the statistics?";
        }
        if (view == ENGINE) {
            view = MAIN;
            return "click: back to the main screen";
        }
        if (view == ERR) {
            return errClick();
        }
        if (view == PERF) {
            return perfClick();
        }
        if (view == GAMES) {
            if (gamesSel == 0) {
                view = TETRIS;
                tetrisSel = 0;
                return "click: Tetris";
            }
            if (gamesSel == 1 || gamesSel == 2) {
                view = BALL;
                Ball.select(gamesSel == 1 ? Ball.ARKANOID : Ball.PONG);
                tetrisSel = 0;
                return gamesSel == 1 ? "click: Arkanoid" : "click: Pong";
            }
            view = MAIN;
            return "click: back to the main screen";
        }
        if (view == BALL) {
            if (Ball.running()) {
                Ball.click();
                return "click: launch";
            }
            if (Ball.paused()) {
                if (driving()) {
                    return "click: still driving, game stays paused";
                }
                Ball.resume();
                return "click: game resumed";
            }
            if (tetrisSel == 0) {
                if (driving()) {
                    return "click: no game while driving";
                }
                Ball.start();
                return "click: game start";
            }
            if (tetrisSel == 1) {   // beta4: ball style, cycles wheel - turbo - glow
                Settings.set(Settings.BALLSTYLE, (Settings.get(Settings.BALLSTYLE) + 1) % Settings.COUNT[Settings.BALLSTYLE]);
                return "click: ball style";
            }
            view = GAMES;
            return "click: back to the games list";
        }
        if (view == TETRIS) {
            if (Game.running()) {
                Game.click();
                return "click: rotate";
            }
            if (Game.paused()) {
                if (driving()) {
                    return "click: still driving, game stays paused";
                }
                Game.resume();
                return "click: game resumed";
            }
            if (tetrisSel == 0) {
                if (driving()) {
                    return "click: no game while driving";
                }
                Game.click();
                return "click: game start";
            }
            view = GAMES;
            return "click: back to the games list";
        }
        // settings
        if (listLevel == 2) {
            listLevel = 0;
            listSel = listSub;
            return "settings: back from About";
        }
        if (listLevel == 0) {
            if (listSel >= 4) {
                view = MAIN;
                return "settings: back to the main screen";
            }
            if (listSel == 3) {   // 1.0.1: About
                listSub = 3;
                listLevel = 2;
                listSel = 0;
                return "settings: About opened";
            }
            listSub = listSel;
            listLevel = 1;
            listSel = Settings.get(listSub);
            return "settings: choices opened";
        }
        if (listSel >= Settings.COUNT[listSub]) {
            listLevel = 0;
            listSel = listSub;
            return "settings: back to the top list";
        }
        Settings.set(listSub, listSel);
        return "settings: chosen";
    }

    /* Back into the menu where it was left (no screen half way through
     * something: a run, a question, a result -> that screen's start);
     * caller holds M. */
    private static void resume() {
        loadLast();
        if (view == PERF) {
            perfLevel = Screen.P_MENU;
            perfSel = 0;
        } else if (view == ERR) {
            if (errLevel >= Screen.E_CONFIRM) {
                if (errLevel == Screen.E_RESULT) {
                    Dtc.clearSeen();
                }
                errLevel = Screen.E_MODULES;
                errSel = 0;
            }
        } else if (view == TETRIS || view == BALL) {
            tetrisSel = 0;
        } else if (view == SET && listLevel == 2) {
            listLevel = 0;
            listSel = 3;
        } else if (view == SET && listLevel == 1) {
            listSel = Settings.get(listSub);
        }
    }

    /* The place from LAST, once per start; caller holds M. */
    private static void loadLast() {
        if (lastLoaded) {
            return;
        }
        lastLoaded = true;
        String text = Trip.readFile(LAST);
        if (text == null) {
            return;
        }
        int[] v = {-1, -1, -1, -1, -1};
        Trip.readKeys(text, LAST_KEYS, v);
        if (v[0] < MAIN || v[0] > BALL || v[0] == WARN) {
            return;
        }
        view = v[0] == TETRIS || v[0] == BALL ? GAMES : v[0];
        if (v[1] >= 0 && v[1] < Screen.MAINS) {
            mainIdx = v[1];
        }
        if (v[2] >= 0 && v[2] < Screen.CAR_PAGES) {
            carSub = Screen.carShown(v[2]) ? v[2] : Screen.CAR_ENGINE;
        }
        if (v[3] >= 0 && v[3] < 4) {
            gamesSel = v[3];
        }
        if (v[4] >= 0 && v[4] < 3) {
            listLevel = 0;
            listSel = v[4];
        }
        errLevel = Screen.E_MODULES;
        errSel = 0;
        perfLevel = Screen.P_MENU;
        lastSaved = lastLine();
    }

    /* The place as a LAST line; caller holds M. */
    private static String lastLine() {
        StringBuffer b = new StringBuffer(48);
        b.append("view=").append(view).append(" main=").append(mainIdx).append(" car=").append(carSub)
            .append(" games=").append(gamesSel).append(" set=").append(listLevel >= 1 ? listSub : listSel);
        return b.toString();
    }

    /* Probe thread: writes LAST when the place changed. */
    private static void saveLast() {
        String line;
        synchronized (M) {
            if (!lastLoaded) {
                return;
            }
            line = lastLine();
            if (line.equals(lastSaved)) {
                return;
            }
            lastSaved = line;
        }
        FileOutputStream f = null;
        try {
            f = new FileOutputStream(LAST);
            f.write(line.getBytes());
            f.write('\n');
        } catch (Throwable t) {
            log("last.txt not written");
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

    /* True while a performance run is armed on the cluster; caller holds M. */
    private static boolean perfArmed() {
        return want && view == PERF && perfLevel == Screen.P_RUN;
    }

    /* Click on the performance view; caller holds M. */
    private static String perfClick() {
        if (perfLevel == Screen.P_MENU) {
            if (perfSel == 0) {
                perfLevel = Screen.P_RUN;
                perfCmd = 1;
                return "performance: armed";
            }
            if (perfSel == 1) {
                if (!Perf.anyRecord()) {
                    return "performance: no records to clear";
                }
                perfLevel = Screen.P_CONFIRM;
                perfSel = 0;
                return "performance: clear asked";
            }
            view = MAIN;
            return "performance: back to the main screen";
        }
        if (perfLevel == Screen.P_RUN) {
            int st = Perf.state();
            if (st == Perf.DONE || st == Perf.NO_ESP) {
                perfCmd = 1;
                return "performance: new run";
            }
            perfCmd = 2;
            perfLevel = Screen.P_MENU;
            perfSel = 0;
            return "performance: cancelled";
        }
        // confirm
        if (perfSel == 1) {
            Perf.clearRecords();
            perfLevel = Screen.P_MENU;
            perfSel = 0;
            return "performance: records CLEARED";
        }
        perfLevel = Screen.P_MENU;
        perfSel = 1;
        return "performance: clear cancelled";
    }

    /* Click on the fault codes view; caller holds M. */
    private static String errClick() {
        boolean busy = Dtc.reading() || Dtc.clearState() == Dtc.CLR_RUNNING;
        if (errLevel == Screen.E_MODULES) {
            if (errSel < Dtc.MODULES) {
                if (Dtc.count(errSel) == 0) {
                    return "faults: nothing to open";
                }
                errMod = errSel;
                errLevel = Screen.E_CODES;
                errSel = 0;
                return "faults: module opened";
            }
            if (errSel == Screen.E_ROW_READ) {
                if (busy) {
                    return "faults: busy";
                }
                readWanted = true;
                return "faults: read";
            }
            if (errSel == Screen.E_ROW_CLEAR) {
                if (busy || !Screen.standing()) {
                    return "faults: clearing not possible now";
                }
                errLevel = Screen.E_CONFIRM;
                errSel = 0;
                return "faults: clear asked";
            }
            view = MAIN;
            return "faults: back to the main screen";
        }
        if (errLevel == Screen.E_CODES) {
            int n = Dtc.count(errMod);
            if (errSel >= n) {
                errLevel = Screen.E_MODULES;
                errSel = errMod;
                return "faults: back to the modules";
            }
            errCode = errSel;
            errLevel = Screen.E_DETAIL;
            return "faults: code opened";
        }
        if (errLevel == Screen.E_DETAIL) {
            errLevel = Screen.E_CODES;
            errSel = errCode;
            return "faults: back to the codes";
        }
        if (errLevel == Screen.E_CONFIRM) {
            if (errSel == 1 && Screen.standing() && !busy) {
                clearWanted = true;
                errLevel = Screen.E_RESULT;
                return "faults: CLEAR confirmed";
            }
            errLevel = Screen.E_MODULES;
            errSel = Screen.E_ROW_CLEAR;
            return "faults: clear cancelled";
        }
        // result
        if (Dtc.clearState() == Dtc.CLR_RUNNING || clearWanted) {
            return "faults: still clearing";
        }
        Dtc.clearSeen();
        errLevel = Screen.E_MODULES;
        errSel = 0;
        return "faults: back to the modules";
    }

    /* Roller step (d = -1 up, 1 down), HMI event thread, caller holds M. */
    private static String wheel(int d) {
        if (view == MAIN) {
            mainIdx = (mainIdx + d + Screen.MAINS) % Screen.MAINS;
            return d < 0 ? "roller up: main screen" : "roller down: main screen";
        }
        if (view == ENGINE && statsAsk) {
            statsSel = clamp(statsSel + d, 2);
            return "roller: statistics reset question";
        }
        if (view == ENGINE) {
            for (int i = 0; i < Screen.CAR_PAGES; i++) {
                carSub = (carSub + d + Screen.CAR_PAGES) % Screen.CAR_PAGES;
                if (Screen.carShown(carSub)) {
                    break;   // beta2/beta3: pages not shown are skipped (DPF, battery)
                }
            }
            return d < 0 ? "roller up: vehicle data page" : "roller down: vehicle data page";
        }
        if (view == GAMES) {
            gamesSel = clamp(gamesSel + d, 4);
        } else if (view == BALL) {
            if (Ball.running()) {
                Ball.move(d);
            } else {
                tetrisSel = clamp(tetrisSel + d, 3);
            }
        } else if (view == TETRIS) {
            if (Game.running()) {
                Game.move(d);
            } else {
                tetrisSel = clamp(tetrisSel + d, 2);
            }
        } else if (view == SET) {
            if (listLevel == 2) {
                return null;   // About: nothing to scroll
            }
            listSel = clamp(listSel + d, listLevel == 0 ? 5 : Settings.COUNT[listSub] + 1);
        } else if (view == PERF) {
            if (perfLevel == Screen.P_MENU) {
                perfSel = clamp(perfSel + d, 3);
            } else if (perfLevel == Screen.P_CONFIRM) {
                perfSel = clamp(perfSel + d, 2);
            }
        } else if (view == ERR) {
            if (errLevel == Screen.E_MODULES) {
                errSel = Screen.errRowAt(clamp(Screen.errPosOf(errSel) + d, Screen.errRows()));
            } else if (errLevel == Screen.E_CODES) {
                errSel = clamp(errSel + d, Dtc.count(errMod) + 1);
            } else if (errLevel == Screen.E_DETAIL) {
                errCode = clamp(errCode + d, Dtc.count(errMod));
            } else if (errLevel == Screen.E_CONFIRM) {
                errSel = clamp(errSel + d, 2);
            }
        }
        return null;
    }

    private static int clamp(int v, int n) {
        return v < 0 ? 0 : v > n - 1 ? n - 1 : v;
    }

    /* The wanted view's arg for Screen; caller holds M. */
    private static int arg() {
        if (view == MAIN) {
            return mainIdx;
        }
        if (view == GAMES) {
            return gamesSel;
        }
        if (view == ENGINE) {
            if (!Screen.carShown(carSub)) {
                carSub = Screen.CAR_ENGINE;   // switched to petrol while on the DPF page
                statsAsk = false;
            }
            if (statsAsk && carSub == Screen.CAR_STATS) {
                return Screen.STATS_ASK + statsSel;
            }
            statsAsk = false;
            return carSub;
        }
        if (view == TETRIS) {
            return tetrisSel;
        }
        if (view == BALL) {
            return Ball.mode() * 16 + tetrisSel;
        }
        if (view == SET) {
            return listLevel * 256 + listSub * 16 + listSel;
        }
        if (view == PERF) {
            return (perfLevel << 12) | perfSel;
        }
        if (view == ERR) {
            int n = Dtc.count(errMod);
            if (errLevel == Screen.E_CODES) {
                errSel = clamp(errSel, n + 1);
            } else if (errLevel == Screen.E_DETAIL) {
                if (n == 0) {
                    errLevel = Screen.E_CODES;
                    errSel = 0;
                } else {
                    errCode = clamp(errCode, n);
                }
            }
            int sel = errLevel == Screen.E_DETAIL ? errCode : errSel;
            return (errLevel << 12) | (errMod << 8) | sel;
        }
        return 0;
    }

    /* From the probe thread: bring the cluster to the wanted state. */
    private static void yieldTouch(long now) {
        if (!playerUp) {
            lastYieldTouch = 0;
            return;
        }
        if (lastYieldTouch != 0 && now - lastYieldTouch < 60000L && now >= lastYieldTouch) return;
        lastYieldTouch = now;
        try {
            java.io.File f = new java.io.File(YIELD);
            if (!f.exists()) {
                new java.io.FileOutputStream(YIELD).close();
            } else {
                f.setLastModified(now);
            }
        } catch (Throwable t) {
            // ignore: an older ClusterMap does not use the file anyway
        }
    }

    /* rc5: the cockpit's street name box off while our menu is on NAV
     * (NaviLabel, compiled against the MMI classes; absent: nothing). */
    private static java.lang.reflect.Method naviSet;
    private static boolean naviTried;

    private static void naviLabel(boolean on) {
        if (!naviTried) {
            naviTried = true;
            try {
                naviSet = Class.forName("local.mibdash.NaviLabel").getMethod("set", new Class[] {Boolean.TYPE});
            } catch (Throwable t) {
                naviSet = null;
                log(new StringBuffer("navi label: not available: ").append(String.valueOf(t)).toString());   // rc8: never silent
            }
        }
        if (naviSet != null) {
            try {
                naviSet.invoke(null, new Object[] {on ? Boolean.TRUE : Boolean.FALSE});
            } catch (Throwable t) {
                naviSet = null;
                log(new StringBuffer("navi label: stopped: ").append(String.valueOf(t)).toString());
            }
        }
    }

    static void service() {
        int target;
        int arg;
        long now = System.currentTimeMillis();
        boolean doRead;
        boolean doClear;
        int doPerf;
        boolean perfShown;
        autostart(now);
        yieldTouch(now);
        boolean enabledNow = enabled();
        int spd = Obd.get(Obd.SPD);
        int regen = Screen.regenKind() == 2 && !Car.petrol() ? 2 : 0;   // only an active regeneration warns; petrol: no DPF
        boolean regenTest = Sound.service(now);
        boolean regenSound = false;
        String warnLog = null;
        synchronized (M) {
            doRead = readWanted;
            doClear = clearWanted;
            readWanted = false;
            clearWanted = false;
            doPerf = perfCmd;
            perfCmd = 0;
            if (want && !enabled()) {
                want = false;
            }
            target = want ? view : -1;
            arg = arg();
            perfShown = perfArmed();
            // DPF warning: regeneration on (seen in the last 90 s), standing 3 s.
            // rc4: 90 s, not 10 s - the ECU drops the "in progress" bit for
            // 10-40 s again and again during one regeneration (3.0 TDI, 8.12),
            // which would flash "finished" at every pause.
            if (regenTest) {
                // beta4f: GEM D7 - the whole "regeneration started" (window + sound)
                regenStartUntil = now + REGEN_START_MS;
                regenStartDismissed = false;
                regenSound = true;
                warnLog = "DPF regeneration started: test from GEM";
            }
            if (regen == 2) {
                // 1.0.1: a new regeneration (none in the last 90 s): short message
                if (regenSeenAt == 0 || now - regenSeenAt >= 90000L || now < regenSeenAt) {
                    regenAnnounced = false;
                    regenActiveMs = 0;
                    regenLastActive = 0;
                }
                if (regenLastActive != 0 && now > regenLastActive) {
                    long d = now - regenLastActive;
                    regenActiveMs += d > 2000L ? 2000L : d;   // a gap counts at most 2 s
                }
                regenLastActive = now;
                if (!regenAnnounced && regenActiveMs >= REGEN_CONFIRM_MS) {
                    regenAnnounced = true;
                    regenStartUntil = now + REGEN_START_MS;
                    regenStartDismissed = false;
                    regenSound = enabledNow;
                    warnLog = "DPF regeneration started (active 30 s): message shown";
                }
                regenSeenAt = now;
            }
            boolean regenOn = regenSeenAt != 0 && now - regenSeenAt < 90000L;
            boolean stopped = spd == 0;
            if (!stopped) {
                stoppedSince = 0;
                warnDismissed = false;
                warnWas = false;
                finishedUntil = 0;
            } else if (stoppedSince == 0) {
                stoppedSince = now;
            }
            boolean show;
            if (regenOn) {
                show = stopped && now - stoppedSince >= WARN_STOP_MS && !warnDismissed;
                if (show) {
                    warnWas = true;
                }
                warnState = 0;
            } else {
                if (warnWas && stopped && !warnDismissed) {
                    finishedUntil = now + 6000L;   // "regeneration finished" for a moment
                }
                warnWas = false;
                show = now < finishedUntil && stopped && !warnDismissed;
                warnState = 1;
            }
            show = show && enabledNow;
            if (show != dpfWarnShown) {   // beta4: own flag (warnShown also covers the other windows - a tester 18.12: "DPF warning gone" 1086 times while "module lost" showed)
                dpfWarnShown = show;
                warnLog = show ? (warnState == 0 ? "DPF warning shown (regeneration, standing)" : "DPF warning: regeneration finished")
                    : "DPF warning gone";
            }
            // 1.0.1: "regeneration started" for 6 s (also while driving)
            boolean rstart = !show && enabledNow && now < regenStartUntil && !regenStartDismissed;
            regenStartShown = rstart;
            // 1.0.1: no data yet from a module that has been paired before
            boolean wait = !show && !rstart && target >= 0 && enabledNow && Obd.packets() == 0 && Obd.moduleSeen();
            if (wait && waitSince == 0) {
                waitSince = now;
            }
            int waitStep = 0;
            if (wait) {
                long w = now - waitSince;
                waitStep = w < 0 ? 0 : w >= WAIT_GONE_MS ? 2 : w >= WAIT_ENGINE_MS ? 1 : 0;
            }
            wait = wait && !waitDismissed;
            // 1.0.1-beta1a: the module was talking in this MMI run and went quiet
            long lastPk = Obd.lastPacketAt();
            boolean lost = !show && !rstart && !wait && target >= 0 && enabledNow && Obd.packets() > 0
                && lastPk > 0 && now - lastPk >= LOST_MS
                && !Obd.engineEcuOff();   // beta4a: after ignition off the module sleeps on purpose
            if (!lost) {
                lostDismissed = false;
            }
            if (lost != lostShown && !(lost && lostDismissed)) {
                warnLog = lost ? "module lost: window shown" : "module lost: window gone (data back)";
            }
            lost = lost && !lostDismissed;
            lostShown = lost;
            boolean lostGone = lost && now - lastPk >= WAIT_GONE_MS;
            if (wait != waitShown) {
                StringBuffer wb = new StringBuffer(wait ? "waiting for the module: window shown" : "waiting for the module: window gone");
                if (!wait && Obd.packets() > 0) {
                    wb.append(" (data after ").append((now - waitSince) / 1000L).append(" s)");
                }
                warnLog = wb.toString();
            }
            waitShown = wait;
            warnShown = show || wait || rstart || lost;
            if (show) {
                target = WARN;
                arg = warnState;
            } else if (rstart) {
                target = WARN;
                arg = 5;
            } else if (wait) {
                target = WARN;
                arg = 2 + waitStep;
            } else if (lost) {
                target = WARN;
                arg = lostGone ? 4 : 6;
            }
        }
        if (warnLog != null) {
            log(warnLog);
        }
        if (regenSound) {
            if (regenTest) {
                Sound.play(Sound.dpfTone(), 1, "GEM test of the regeneration message");
            } else {
                Sound.dpf();
            }
        }
        naviLabel(playerUp && target >= 0);
        Settings.save();
        saveLast();
        Dtc.service(now);
        Trip.save(now);
        Rec.flush(now);   // 1.0.1-beta3a
        Perf.service(now);
        if (doPerf == 1) {
            Perf.arm();
        } else if (doPerf == 2 || (!perfShown && Perf.state() != Perf.OFF && Perf.state() != Perf.NO_ESP)) {
            // cancelled, or the run screen left (map, idle, other view): stop
            log("performance: stopped");
            Perf.stop();
        }
        if (doClear) {
            log("faults: clearing all (asked on the cluster)");
            Dtc.clearAll();
        } else if (doRead) {
            Dtc.read();
        }
        if (target != TETRIS && target != WARN) {
            Game.stop();
        }
        if (target != BALL && target != WARN) {
            Ball.stop();
        }
        if (target < 0) {
            if (playerUp) {
                stopPlayer("map wanted");
            }
            return;
        }
        if (!playerUp && !startPlayer()) {
            synchronized (M) {
                want = false;
            }
            return;
        }
        // main screen to main screen, vehicle data page to page: slide
        if ((target == MAIN || target == ENGINE && arg < Screen.STATS_ASK && sentArg < Screen.STATS_ASK)
            && sentView == target && arg != sentArg) {
            int n = target == MAIN ? Screen.MAINS : Screen.carPages();
            int a = target == MAIN ? arg : Screen.carPos(arg);
            int sa = target == MAIN ? sentArg : Screen.carPos(sentArg);
            int dir = a == (sa + 1) % n ? 1 : -1;
            try {
                if (screen.slideStart(target, arg, dir)) {
                    long t0 = System.currentTimeMillis();
                    long next = t0;
                    int frames = 0;
                    int bytes = 0;
                    int len;
                    while ((len = screen.slideNext()) >= 0) {
                        out.write(screen.out(), 0, len);
                        out.flush();
                        frames++;
                        bytes += len;
                        // one picture every SLIDE_FRAME_MS, less the work it took
                        next += SLIDE_FRAME_MS;
                        long wait = next - System.currentTimeMillis();
                        if (wait > 0) {
                            try {
                                Thread.sleep(wait);
                            } catch (InterruptedException e) {
                                // go on
                            }
                        }
                    }
                    StringBuffer b = new StringBuffer();
                    b.append(target == MAIN ? "cluster: main screen " : "cluster: vehicle data page ");
                    b.append(arg + 1).append(" (slide ");
                    b.append(frames).append(" pictures, ").append(bytes / 1024).append(" KB, ");
                    b.append(System.currentTimeMillis() - t0).append(" ms)");
                    log(b.toString());
                    sentArg = arg;
                    sentStamp = Settings.version() * 7919 + arg;
                    lastSend = System.currentTimeMillis();
                    return;
                }
            } catch (Throwable t) {
                streamFailed(t);
                return;
            }
        }
        if (target == TETRIS) {
            if (Game.running() && driving()) {
                Game.pause();   // beta3b: no game while the car moves
                log("game paused: the car moves");
            }
            Game.tick(now);
        }
        if (target == BALL) {
            if (Ball.running() && driving()) {
                Ball.pause();
                log("game paused: the car moves");
            }
            Ball.tick(now);
        }
        boolean viewChange = target != sentView;
        // what the picture shows: redraw when it moves
        int stamp = Settings.version() * 7919 + arg * 31;
        if (target == TETRIS) {
            stamp += Game.version() + (driving() ? 1 << 20 : 0);
        } else if (target == BALL) {
            stamp += Ball.version() + (driving() ? 1 << 20 : 0);
        } else if (target == ENGINE) {
            stamp += arg >= Screen.STATS_ASK ? 0 : Obd.packets() + Trip.version() * 13;
        } else if (target == ERR) {
            stamp += Dtc.version() * 3 + (Screen.standing() ? 1 : 0);
        } else if (target == MAIN && arg == Screen.M_ERR) {
            stamp += Dtc.version() * 3;
        } else if (target == WARN) {
            stamp += (arg >= 2 && arg <= 4) || arg == 6 ? (int) ((now / 400L) % 4L) : Obd.packets();   // 1.0.1: waiting dots
        } else if (target == SET && arg >= 512) {
            stamp += Obd.espVersion() == null ? 0 : 1;   // 1.0.1: About shows the module once it talks
        } else if (target == PERF) {
            stamp += Perf.version() * 3 + Obd.packets();   // the big speed is live
        } else if (target == MAIN && arg == Screen.M_PERF) {
            stamp += Perf.version() * 3;
        }
        if (!viewChange && stamp == sentStamp && now - lastSend < HEARTBEAT_MS && now >= lastSend) {
            return;
        }
        try {
            int len = screen.picture(target, arg, viewChange);
            out.write(screen.out(), 0, len);
            out.flush();
        } catch (Throwable t) {
            streamFailed(t);
            return;
        }
        if (viewChange || (target != TETRIS && target != BALL && arg != sentArg)) {
            StringBuffer b = new StringBuffer();
            b.append("cluster: view ").append(target).append(" arg ").append(arg);
            log(b.toString());
        }
        sentStamp = stamp;
        sentView = target;
        sentArg = arg;
        lastSend = now;
    }

    private static void streamFailed(Throwable t) {
        StringBuffer b = new StringBuffer();
        b.append("stream to the player failed (").append(String.valueOf(t)).append("), roller back to stock");
        log(b.toString());
        synchronized (M) {
            want = false;
        }
        stopPlayer("player gone");
    }

    /* Time to the next thing the probe thread must do for the menu, in ms. */
    static long nextWakeMs() {
        if (!playerUp) {
            return 250L;
        }
        if (sentView == TETRIS && Game.running()) {
            long ms = Game.msToNextTick(System.currentTimeMillis());
            return ms > 250L ? 250L : ms;
        }
        if (sentView == BALL && Ball.running()) {
            return Ball.FRAME_MS;   // beta4: the ball moves all the time
        }
        if (sentView == ENGINE || sentView == PERF || sentView == WARN) {
            return 100L; // the ESP32 sends 5 (performance: 10) times a second
        }
        return 250L;
    }

    /* One player for as long as the menu shows: it reads our TCP stream and
     * ends by itself, giving the map back, when the stream closes. */
    private static boolean startPlayer() {
        try {
            if (screen == null) {
                screen = Screen.load();
            }
            if (server == null) {
                ServerSocket ss = new ServerSocket(PORT, 1, InetAddress.getByName("127.0.0.1"));
                ss.setSoTimeout(ACCEPT_MS);
                server = ss;
            }
        } catch (Throwable t) {
            StringBuffer b = new StringBuffer();
            b.append("menu cannot start: ").append(String.valueOf(t));
            log(b.toString());
            Probe.status(b.toString());
            return false;
        }
        int code = run("start", null);
        if (code != 0) {
            StringBuffer b = new StringBuffer(64);
            b.append("player did not start, script exit ").append(code)
                .append(code == 2 ? " (another stream-player runs: phone connected?)" : "")
                .append(", roller back to stock");
            log(b.toString());
            Probe.status(b.toString());
            return false;
        }
        try {
            Socket s = server.accept();
            try {
                s.setTcpNoDelay(true);
            } catch (Throwable t) {
                // fine without
            }
            OutputStream o = s.getOutputStream();
            synchronized (M) {
                conn = s;
                out = o;
            }
        } catch (Throwable t) {
            StringBuffer b = new StringBuffer();
            b.append("player did not connect: ").append(String.valueOf(t));
            log(b.toString());
            Probe.status(b.toString());
            run("hide", null);
            return false;
        }
        playerUp = true;
        sentView = -1;
        synchronized (M) {
            steps = 0;
        }
        log("player connected");
        return true;
    }

    private static void stopPlayer(String why) {
        closeConn();
        playerUp = false;
        sentView = -1;
        int code = run("hide", null);
        StringBuffer b = new StringBuffer();
        b.append("cluster: map (").append(why).append(", script exit ").append(code).append(')');
        log(b.toString());
    }

    private static void closeConn() {
        Socket s;
        synchronized (M) {
            s = conn;
            conn = null;
            out = null;
        }
        if (s != null) {
            try {
                s.close();
            } catch (Throwable t) {
                // closed anyway
            }
        }
    }

    /* Bundle stop: closing the stream ends the player, which restores the map. */
    static void shutdown() {
        synchronized (M) {
            want = false;
            M.notifyAll();
        }
        closeConn();
        try {
            if (server != null) {
                server.close();
            }
        } catch (Throwable t) {
            // ignore
        }
    }

    /* beta3b: the car moves (speed known and at least 5 km/h). Unknown speed
     * (no MIBDash OBD) does not block: then nothing tells it moves. */
    static boolean driving() {
        int v = Obd.get(Obd.SPD);
        return v != Integer.MIN_VALUE && v >= 5;
    }

    /* PC simulator only (sim/): stands in for menu.sh; run() is called with
     * "start" and connects its own viewer. Null on the unit. */
    static Runnable simPlayer;

    private static int run(String cmd, String arg) {
        if (simPlayer != null) {
            if ("start".equals(cmd)) {
                simPlayer.run();
            }
            return 0;
        }
        String[] argv = arg == null ? new String[] {"/bin/sh", SCRIPT, cmd}
            : new String[] {"/bin/sh", SCRIPT, cmd, arg};
        Process p = null;
        try {
            p = Runtime.getRuntime().exec(argv);
            try {
                p.getOutputStream().close();
            } catch (Throwable t) {
                // nothing to send anyway
            }
            return p.waitFor();
        } catch (Throwable t) {
            StringBuffer b = new StringBuffer();
            b.append("script ").append(cmd).append(" failed to run: ").append(String.valueOf(t));
            log(b.toString());
            Probe.status(b.toString());
            return 99;
        } finally {
            if (p != null) {
                try {
                    p.getInputStream().close();
                } catch (Throwable t) {
                    // ignore
                }
                try {
                    p.getErrorStream().close();
                } catch (Throwable t) {
                    // ignore
                }
            }
        }
    }

    static void log(String line) {
        FileOutputStream out = null;
        try {
            File f = new File(LOG);
            File dir = f.getParentFile();
            if (dir != null) {
                dir.mkdirs();
            }
            out = new FileOutputStream(LOG, f.length() < LOG_MAX);
            StringBuffer b = new StringBuffer(line.length() + 16);
            b.append(System.currentTimeMillis()).append(' ').append(line).append('\n');
            out.write(b.toString().getBytes());
        } catch (Throwable t) {
            // logging never stops the menu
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
