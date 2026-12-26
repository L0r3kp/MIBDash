package local.mibdash;

import de.audi.atip.hmi.event.KeyEvent;
import de.audi.atip.hmi.event.WheelButtonEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

final class Menu {
    static final String ENABLE = Root.f("/tmp/mibdash.enable");
    static final String OFF = Root.f("/mnt/persist/mibdash/menu.off");
    static final String AUTO_OFF = Root.f("/mnt/persist/mibdash/autostart.off");
    static final String YIELD = Root.f("/tmp/clustermap.yield");
    private static long lastYieldTouch;
    private static boolean autoOn;
    private static long autoChecked;
    private static int autoTab;
    static final String SCRIPT;
    static final String LOG;
    static final long LOG_MAX = 65536L;
    static final int ID_PRESS = 10401;
    static final int ID_RELEASE = 10402;
    static final int ID_WHEEL = 10403;
    static final int ROLLER_CODE = 20;
    static final int ROLLER_SOURCE = 4;
    static final int BACK_CODE = 19;
    static final String MUSIC_OFF;
    static final String MUSIC_CODES;
    static final int[] PTT_FOLLOW;
    private static int[] musicPrev;
    private static int[] musicNext;
    private static long musicCheckedAt;
    private static boolean musicOff;
    private static int musicKept;
    static final long HOLD_MS = 700L;
    static final String OPEN_HOLD;
    static final long OPEN_HOLD_MS = 1000L;
    private static volatile boolean openHold;
    private static long openHoldCheckedAt;
    static final String LAST;
    static final String[] LAST_KEYS;
    static final int MAIN = 0;
    static final int ENGINE = 1;
    static final int GAMES = 2;
    static final int TETRIS = 3;
    static final int SET = 4;
    static final int ERR = 5;
    static final int PERF = 6;
    static final int WARN = 7;
    static final int BALL = 8;
    static final long WARN_STOP_MS = 3000L;
    static final long SLIDE_FRAME_MS = 25L;
    static final int PORT = 19830;
    static final int ACCEPT_MS = 8000;
    static final long HEARTBEAT_MS = 1000L;
    static final Object M;
    private static boolean want;
    private static int view;
    private static int mainIdx;
    private static int carSub;
    private static boolean dpfWarnShown;
    private static boolean statsAsk;
    private static int statsSel;
    private static int gamesSel;
    private static int tetrisSel;
    private static int listLevel;
    private static int listSub;
    private static int listSel;
    private static int errLevel;
    private static int errMod;
    private static int errSel;
    private static int errCode;
    private static boolean readWanted;
    private static boolean clearWanted;
    private static int perfLevel;
    private static int perfSel;
    private static int perfCmd;
    private static boolean warnShown;
    private static boolean warnDismissed;
    private static boolean warnWas;
    private static int warnState;
    private static long stoppedSince;
    private static long regenSeenAt;
    private static long regenStartUntil;
    private static boolean regenStartDismissed;
    private static boolean regenStartShown;
    static final long REGEN_START_MS = 6000L;
    static final long REGEN_CONFIRM_MS = 30000L;
    private static long regenActiveMs;
    private static long regenLastActive;
    private static boolean regenAnnounced;
    private static long waitSince;
    private static boolean waitDismissed;
    private static boolean waitShown;
    private static boolean setupShown;
    private static boolean setupDismissed;
    private static long setupSince;
    static final long SETUP_AFTER_MS = 15000L;
    private static boolean lostShown;
    private static boolean lostDismissed;
    static final long LOST_MS = 5000L;
    static final long WAIT_ENGINE_MS = 20000L;
    static final long WAIT_GONE_MS = 120000L;
    private static long finishedUntil;
    private static String lastSaved;
    private static boolean lastLoaded;
    private static ServerSocket server;
    private static Socket conn;
    private static OutputStream out;
    private static boolean playerUp;
    private static int sentView;
    private static int sentArg;
    private static long lastSend;
    private static Screen screen;
    private static int steps;
    private static int sentStamp;
    private static long pressAt;
    private static boolean pressKept;
    private static long lastActivity;
    private static int otherLogged;
    private static boolean backKept;
    private static int clearModule;
    private static boolean tripResetWanted;
    private static boolean remShown;
    private static int remIdx;
    private static int remAsked;
    private static int remSoundFor;
    private static long remCheckAt;
    private static int remDue;
    private static Method naviSet;
    private static boolean naviTried;
    static Runnable simPlayer;

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static boolean clusterMenuShown() {
        Object object = M;
        synchronized (object) {
            return want;
        }
    }

    static boolean enabled() {
        return new File(ENABLE).exists() && !new File(OFF).exists();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void autostart(long l) {
        int n;
        if (autoChecked < 0L || l - autoChecked >= 3000L || l < autoChecked) {
            autoChecked = l;
            int n2 = n = !new File(AUTO_OFF).exists() ? 1 : 0;
            if ((n != 0) != autoOn) {
                autoOn = n != 0;
                autoTab = -3;
                Menu.log(n != 0 ? "autostart on" : "autostart off");
            }
        }
        if (!autoOn) {
            return;
        }
        n = Bt.clusterTab();
        if (n == -2 || n == autoTab) {
            return;
        }
        if (n != 190139 || new File(OFF).exists()) {
            autoTab = n;
            return;
        }
        Object object = M;
        synchronized (object) {
            if (want) {
                autoTab = n;
                return;
            }
            if (warnShown) {
                return;
            }
        }
        autoTab = n;
        if (!new File(ENABLE).exists()) {
            Menu.touch(ENABLE);
            Menu.log("autostart: menu switched on without the MIBDash OBD module");
        }
        object = M;
        synchronized (object) {
            if (want || warnShown) {
                return;
            }
            want = true;
            Menu.resume();
            lastActivity = l;
            M.notifyAll();
        }
        Menu.log("autostart: cluster on NAV, menu opened");
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void openFromMainIcon() {
        if (new File(OFF).exists()) {
            Menu.log("main icon: menu is switched off in GEM - nothing opened");
            return;
        }
        if (!new File(ENABLE).exists()) {
            Menu.touch(ENABLE);
        }
        Object object = M;
        synchronized (object) {
            if (!want && !warnShown) {
                want = true;
                Menu.resume();
                lastActivity = System.currentTimeMillis();
                M.notifyAll();
            }
        }
        Menu.log("main icon: cluster menu opened");
    }

    private static void touch(String string) {
        FileOutputStream fileOutputStream = null;
        try {
            fileOutputStream = new FileOutputStream(string);
        }
        catch (Throwable throwable) {
            Menu.log("autostart: cannot create the enable file");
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

    private static boolean openOnHold() {
        long l = System.currentTimeMillis();
        if (l - openHoldCheckedAt >= 3000L || l < openHoldCheckedAt) {
            openHoldCheckedAt = l;
            openHold = new File(OPEN_HOLD).exists();
        }
        return openHold;
    }

    static void moduleWasReset() {
        setupDismissed = false;
        setupSince = 0L;
    }

    private Menu() {
    }

    private static boolean has(int[] nArray, int n) {
        for (int i = 0; i < nArray.length; ++i) {
            if (nArray[i] != n) continue;
            return true;
        }
        return false;
    }

    private static int[] codes(String string) {
        int[] nArray = new int[8];
        int n = 0;
        int n2 = -1;
        for (int i = 0; i <= string.length(); ++i) {
            int n3;
            int n4 = n3 = i < string.length() ? (int)string.charAt(i) : 44;
            if (n3 >= 48 && n3 <= 57) {
                n2 = (n2 < 0 ? 0 : n2 * 10) + (n3 - 48);
                continue;
            }
            if (n2 > 0 && n2 != 20 && n2 != 19 && n < nArray.length) {
                nArray[n++] = n2;
            }
            n2 = -1;
            if (n3 != 44 && n3 != 32) break;
        }
        if (n == 0) {
            return null;
        }
        int[] nArray2 = new int[n];
        System.arraycopy(nArray, 0, nArray2, 0, n);
        return nArray2;
    }

    private static void musicSettings(long l) {
        if (musicCheckedAt != 0L && l >= musicCheckedAt && l - musicCheckedAt < 5000L) {
            return;
        }
        musicCheckedAt = l;
        musicOff = new File(MUSIC_OFF).exists();
        String string = Trip.readFile(MUSIC_CODES);
        int[] nArray = new int[]{5, 49};
        int[] nArray2 = new int[]{18};
        if (string != null) {
            int[] nArray3;
            int n = string.indexOf("prev=");
            if (n >= 0 && (nArray3 = Menu.codes(string.substring(n + 5))) != null) {
                nArray = nArray3;
            }
            if ((n = string.indexOf("next=")) >= 0 && (nArray3 = Menu.codes(string.substring(n + 5))) != null) {
                nArray2 = nArray3;
            }
        }
        musicPrev = nArray;
        musicNext = nArray2;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static int musicKey(int n, int n2) {
        int n3;
        long l = System.currentTimeMillis();
        String string = null;
        Object object = M;
        synchronized (object) {
            Menu.musicSettings(l);
            boolean bl = Menu.has(musicPrev, n);
            boolean bl2 = Menu.has(musicNext, n);
            if (!bl && !bl2) {
                if (musicKept >= 0 && Menu.has(musicNext, musicKept) && Menu.has(PTT_FOLLOW, n)) {
                    return 1;
                }
                return -1;
            }
            if (n2 == 10401) {
                boolean bl3 = !musicOff && want && Menu.enabled() && Bt.clusterOnNav();
                musicKept = bl3 ? n : -1;
                n3 = bl3 ? 1 : 0;
            } else if (n2 == 10402) {
                if (musicKept == n) {
                    musicKept = -1;
                    n3 = 1;
                    string = bl ? "previous" : "next";
                } else {
                    n3 = 0;
                }
            } else {
                n3 = musicKept == n ? 1 : 0;
            }
        }
        if (string != null) {
            boolean bl = Bt.track(string.equals("next"));
            StringBuffer stringBuffer = new StringBuffer("music key ");
            stringBuffer.append(n).append(": ").append(string).append(" track").append(bl ? "" : " - no HMI access");
            Menu.log(stringBuffer.toString());
        }
        return n3;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static boolean filter(Object object) {
        if (!(object instanceof KeyEvent)) {
            return Ext.other(object);
        }
        KeyEvent keyEvent = (KeyEvent)object;
        if (Ext.key(keyEvent)) {
            return true;
        }
        int n = keyEvent.getID();
        if (keyEvent.getKeyCode() == 19 && keyEvent.getKeySource() == 4 && (n == 10401 || n == 10402)) {
            return Menu.backKey(n);
        }
        if (keyEvent.getKeySource() == 4 && keyEvent.getKeyCode() != 20 && keyEvent.getKeyCode() != 19 && Menu.musicKey(keyEvent.getKeyCode(), n) == 1) {
            return true;
        }
        if (keyEvent.getKeyCode() != 20 || keyEvent.getKeySource() != 4) {
            if (keyEvent.getKeySource() == 4 && otherLogged < 100) {
                ++otherLogged;
                StringBuffer stringBuffer = new StringBuffer(64);
                stringBuffer.append("other key id=").append(n).append(" code=").append(keyEvent.getKeyCode()).append(" source=").append(keyEvent.getKeySource());
                Object object2 = M;
                synchronized (object2) {
                    stringBuffer.append(want ? " (menu shown)" : " (map)");
                }
                Menu.log(stringBuffer.toString());
            }
            return false;
        }
        if (n != 10401 && n != 10402 && n != 10403) {
            return false;
        }
        int n2 = -1;
        if (n == 10403) {
            n2 = ((WheelButtonEvent)keyEvent).getDirection();
        }
        boolean bl = Menu.enabled();
        long l = System.currentTimeMillis();
        boolean bl2 = false;
        String string = null;
        long l2 = -1L;
        boolean bl3 = Bt.clusterOnNav();
        Object object3 = M;
        synchronized (object3) {
            if (!bl) {
                if (want) {
                    want = false;
                    string = "menu disabled: back to the map";
                }
                pressKept = false;
                pressAt = 0L;
            } else if (!bl3) {
                pressKept = false;
                pressAt = 0L;
            } else if (warnShown) {
                if (n == 10401) {
                    pressAt = l;
                    pressKept = true;
                    bl2 = true;
                } else if (n == 10402) {
                    bl2 = pressKept;
                    pressKept = false;
                    long l3 = pressAt == 0L ? 0L : l - pressAt;
                    pressAt = 0L;
                    if (remShown && remIdx >= 0) {
                        if (l3 >= 800L) {
                            Remind.later(remIdx);
                        } else {
                            Remind.done(remIdx);
                        }
                        remAsked = remIdx;
                        remDue = -1;
                        remCheckAt = 0L;
                        string = l3 >= 800L ? "reminder put off" : "reminder confirmed";
                    } else {
                        warnDismissed = true;
                        waitDismissed = waitShown;
                        setupDismissed = setupDismissed || setupShown;
                        regenStartDismissed = regenStartShown;
                        lostDismissed = lostShown;
                        string = setupShown ? "set-up window hidden" : (waitShown ? "waiting window hidden" : "DPF warning hidden");
                    }
                } else {
                    bl2 = true;
                }
            } else if (n == 10401) {
                pressAt = l;
                pressKept = want;
                bl2 = want;
                if (want) {
                    lastActivity = l;
                }
            } else if (n == 10402) {
                l2 = pressAt == 0L ? 0L : l - pressAt;
                pressAt = 0L;
                if (pressKept) {
                    pressKept = false;
                    bl2 = true;
                    lastActivity = l;
                    if (l2 >= 700L) {
                        want = false;
                        if (!Ext.gameActive()) {
                            Game.stop();
                        }
                        string = "hold in menu: back to the map";
                    } else {
                        string = Menu.click();
                    }
                } else if (l2 > 0L && Menu.openOnHold() && l2 < 1000L) {
                    string = "click on the map: left to the map (menu opens on hold)";
                } else if (l2 > 0L) {
                    want = true;
                    Menu.resume();
                    lastActivity = l;
                    string = l2 >= 700L ? "hold on the map: back where it was left" : "click on the map: back where it was left";
                }
            } else if (want) {
                bl2 = true;
                lastActivity = l;
                string = Menu.wheel(n2 == 0 ? -1 : 1);
            }
            M.notifyAll();
        }
        object3 = new StringBuffer(96);
        ((StringBuffer)object3).append(n == 10401 ? "press" : (n == 10402 ? "release" : "step"));
        if (n == 10403) {
            ((StringBuffer)object3).append(" dir=").append(n2);
        }
        if (l2 >= 0L) {
            ((StringBuffer)object3).append(" held=").append(l2).append("ms");
        }
        ((StringBuffer)object3).append(bl2 ? " KEPT" : " passed");
        if (!bl3) {
            ((StringBuffer)object3).append(" (cluster not on NAV)");
        }
        if (string != null) {
            ((StringBuffer)object3).append(" | ").append(string);
        }
        Menu.log(((StringBuffer)object3).toString());
        if (n == 10403 && !bl2) {
            Bt.roller(object, n2);
        }
        return bl2;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static boolean backKey(int n) {
        boolean bl;
        boolean bl2 = Menu.enabled();
        long l = System.currentTimeMillis();
        String string = null;
        Object object = M;
        synchronized (object) {
            if (n == 10401) {
                bl = backKept = bl2 && (want || warnShown) && Bt.clusterOnNav();
            } else {
                bl = backKept;
                if (backKept && warnShown) {
                    backKept = false;
                    warnDismissed = true;
                    waitDismissed = waitShown;
                    setupDismissed = setupDismissed || setupShown;
                    regenStartDismissed = regenStartShown;
                    lostDismissed = lostShown;
                    string = setupShown ? "set-up window hidden" : (waitShown ? "waiting window hidden" : "DPF warning hidden");
                } else if (backKept) {
                    backKept = false;
                    lastActivity = l;
                    string = Menu.back();
                }
            }
            M.notifyAll();
        }
        object = new StringBuffer(48);
        ((StringBuffer)object).append("list button ").append(n == 10401 ? "press" : "release");
        ((StringBuffer)object).append(bl ? " KEPT" : " passed");
        if (string != null) {
            ((StringBuffer)object).append(" | ").append(string);
        }
        Menu.log(((StringBuffer)object).toString());
        return bl;
    }

    private static String back() {
        if (view == 0) {
            want = false;
            if (!Ext.gameActive()) {
                Game.stop();
            }
            return "back: map";
        }
        if (view == 1 && statsAsk) {
            statsAsk = false;
            return "back: statistics reset cancelled";
        }
        if (view == 1 || view == 2) {
            view = 0;
            return "back: main screen";
        }
        if (view == 6) {
            if (perfLevel == 0) {
                view = 0;
                return "back: main screen";
            }
            if (perfLevel == 1) {
                perfCmd = 2;
            }
            perfSel = perfLevel == 2 ? 1 : 0;
            perfLevel = 0;
            return "back: performance menu";
        }
        if (view == 3) {
            if (Game.running()) {
                Game.pause();
                return "back: game paused";
            }
            Game.stop();
            view = 2;
            return "back: games list";
        }
        if (view == 8) {
            if (Ball.running()) {
                Ball.pause();
                return "back: game paused";
            }
            Ball.stop();
            view = 2;
            return "back: games list";
        }
        if (view == 4) {
            if (listLevel >= 1) {
                listLevel = 0;
                listSel = listSub;
                return "back: settings list";
            }
            view = 0;
            return "back: main screen";
        }
        if (errLevel == 0) {
            view = 0;
            return "back: main screen";
        }
        if (errLevel == 1) {
            errLevel = 0;
            errSel = errMod;
            return "back: modules";
        }
        if (errLevel == 2) {
            errLevel = 1;
            errSel = errCode;
            return "back: codes";
        }
        if (errLevel == 3) {
            errLevel = 0;
            errSel = 6;
            return "back: clear cancelled";
        }
        if (Dtc.clearState() == 1 || clearWanted) {
            return "back: still clearing";
        }
        Dtc.clearSeen();
        errLevel = 0;
        errSel = 0;
        return "back: modules";
    }

    private static String click() {
        if (view == 0) {
            if (mainIdx == 0) {
                view = 1;
                carSub = 0;
                statsAsk = false;
            } else if (mainIdx == 1) {
                view = 6;
                perfLevel = 0;
                perfSel = 0;
            } else if (mainIdx == 2) {
                view = 5;
                errLevel = 0;
                errSel = 0;
                readWanted = !Dtc.reading();
            } else if (mainIdx == 3) {
                view = 2;
                gamesSel = 0;
            } else {
                view = 4;
                listLevel = 0;
                listSel = 0;
            }
            return "click: open";
        }
        if (view == 1 && statsAsk) {
            statsAsk = false;
            if (statsSel == 1) {
                Trip.reset();
                return "click: statistics reset";
            }
            return "click: statistics reset cancelled";
        }
        if (view == 1 && carSub == 2) {
            statsAsk = true;
            statsSel = 0;
            return "click: reset the statistics?";
        }
        if (view == 1) {
            view = 0;
            return "click: back to the main screen";
        }
        if (view == 5) {
            return Menu.errClick();
        }
        if (view == 6) {
            return Menu.perfClick();
        }
        if (view == 2) {
            if (gamesSel == 0) {
                view = 3;
                tetrisSel = 0;
                return "click: Tetris";
            }
            if (gamesSel == 1 || gamesSel == 2) {
                view = 8;
                Ball.select(gamesSel == 1 ? 0 : 1);
                tetrisSel = 0;
                return gamesSel == 1 ? "click: Arkanoid" : "click: Pong";
            }
            view = 0;
            return "click: back to the main screen";
        }
        if (view == 8) {
            if (Ball.running()) {
                Ball.click();
                return "click: launch";
            }
            if (Ball.paused()) {
                if (Menu.driving()) {
                    return "click: still driving, game stays paused";
                }
                Ball.resume();
                return "click: game resumed";
            }
            if (tetrisSel == 0) {
                if (Menu.driving()) {
                    return "click: no game while driving";
                }
                Ball.start();
                return "click: game start";
            }
            if (tetrisSel == 1) {
                Settings.set(3, (Settings.get(3) + 1) % Settings.COUNT[3]);
                return "click: ball style";
            }
            view = 2;
            return "click: back to the games list";
        }
        if (view == 3) {
            if (Game.running()) {
                Game.click();
                return "click: rotate";
            }
            if (Game.paused()) {
                if (Menu.driving()) {
                    return "click: still driving, game stays paused";
                }
                Game.resume();
                return "click: game resumed";
            }
            if (tetrisSel == 0) {
                if (Menu.driving()) {
                    return "click: no game while driving";
                }
                Game.click();
                return "click: game start";
            }
            view = 2;
            return "click: back to the games list";
        }
        if (listLevel == 2) {
            listLevel = 0;
            listSel = listSub;
            return "settings: back from About";
        }
        if (listLevel == 0) {
            if (listSel >= 4) {
                view = 0;
                return "settings: back to the main screen";
            }
            if (listSel == 3) {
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

    private static void resume() {
        Menu.loadLast();
        if (view == 6) {
            perfLevel = 0;
            perfSel = 0;
        } else if (view == 5) {
            if (errLevel >= 3) {
                if (errLevel == 4) {
                    Dtc.clearSeen();
                }
                errLevel = 0;
                errSel = 0;
            }
        } else if (view == 3 || view == 8) {
            tetrisSel = 0;
        } else if (view == 4 && listLevel == 2) {
            listLevel = 0;
            listSel = 3;
        } else if (view == 4 && listLevel == 1) {
            listSel = Settings.get(listSub);
        }
    }

    private static void loadLast() {
        if (lastLoaded) {
            return;
        }
        lastLoaded = true;
        String string = Trip.readFile(LAST);
        if (string == null) {
            return;
        }
        int[] nArray = new int[]{-1, -1, -1, -1, -1};
        Trip.readKeys(string, LAST_KEYS, nArray);
        if (nArray[0] < 0 || nArray[0] > 8 || nArray[0] == 7) {
            return;
        }
        int n = view = nArray[0] == 3 || nArray[0] == 8 ? 2 : nArray[0];
        if (nArray[1] >= 0 && nArray[1] < 5) {
            mainIdx = nArray[1];
        }
        if (nArray[2] >= 0 && nArray[2] < 5) {
            int n2 = carSub = Screen.carShown(nArray[2]) ? nArray[2] : 0;
        }
        if (nArray[3] >= 0 && nArray[3] < 4) {
            gamesSel = nArray[3];
        }
        if (nArray[4] >= 0 && nArray[4] < 3) {
            listLevel = 0;
            listSel = nArray[4];
        }
        errLevel = 0;
        errSel = 0;
        perfLevel = 0;
        lastSaved = Menu.lastLine();
    }

    private static String lastLine() {
        StringBuffer stringBuffer = new StringBuffer(48);
        stringBuffer.append("view=").append(view).append(" main=").append(mainIdx).append(" car=").append(carSub).append(" games=").append(gamesSel).append(" set=").append(listLevel >= 1 ? listSub : listSel);
        return stringBuffer.toString();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void saveLast() {
        String string;
        Object object = M;
        synchronized (object) {
            if (!lastLoaded) {
                return;
            }
            string = Menu.lastLine();
            if (string.equals(lastSaved)) {
                return;
            }
            lastSaved = string;
        }
        object = null;
        try {
            object = new FileOutputStream(LAST);
            ((FileOutputStream)object).write(string.getBytes());
            ((FileOutputStream)object).write(10);
        }
        catch (Throwable throwable) {
            Menu.log("last.txt not written");
        }
        finally {
            if (object != null) {
                try {
                    ((FileOutputStream)object).close();
                }
                catch (Throwable throwable) {}
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void askDtc(boolean bl) {
        Object object = M;
        synchronized (object) {
            if (bl) {
                clearWanted = true;
                clearModule = -1;
                clearModule = -1;
            } else {
                readWanted = !Dtc.reading();
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void askDtcClear(int n) {
        Object object = M;
        synchronized (object) {
            clearWanted = true;
            clearModule = n;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void askPerf(int n) {
        Object object = M;
        synchronized (object) {
            perfCmd = n;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void askTripReset() {
        Object object = M;
        synchronized (object) {
            tripResetWanted = true;
        }
    }

    private static boolean perfArmed() {
        return want && view == 6 && perfLevel == 1;
    }

    private static String perfClick() {
        if (perfLevel == 0) {
            if (perfSel == 0) {
                perfLevel = 1;
                perfCmd = 1;
                return "performance: armed";
            }
            if (perfSel == 1) {
                if (!Perf.anyRecord()) {
                    return "performance: no records to clear";
                }
                perfLevel = 2;
                perfSel = 0;
                return "performance: clear asked";
            }
            view = 0;
            return "performance: back to the main screen";
        }
        if (perfLevel == 1) {
            int n = Perf.state();
            if (n == 4 || n == 5) {
                perfCmd = 1;
                return "performance: new run";
            }
            perfCmd = 2;
            perfLevel = 0;
            perfSel = 0;
            return "performance: cancelled";
        }
        if (perfSel == 1) {
            Perf.clearRecords();
            perfLevel = 0;
            perfSel = 0;
            return "performance: records CLEARED";
        }
        perfLevel = 0;
        perfSel = 1;
        return "performance: clear cancelled";
    }

    private static String errClick() {
        boolean bl;
        boolean bl2 = bl = Dtc.reading() || Dtc.clearState() == 1;
        if (errLevel == 0) {
            if (errSel < 5) {
                if (Dtc.count(errSel) == 0) {
                    return "faults: nothing to open";
                }
                errMod = errSel;
                errLevel = 1;
                errSel = 0;
                return "faults: module opened";
            }
            if (errSel == 5) {
                if (bl) {
                    return "faults: busy";
                }
                readWanted = true;
                return "faults: read";
            }
            if (errSel == 6) {
                if (bl || !Screen.standing()) {
                    return "faults: clearing not possible now";
                }
                errLevel = 3;
                errSel = 0;
                return "faults: clear asked";
            }
            view = 0;
            return "faults: back to the main screen";
        }
        if (errLevel == 1) {
            int n = Dtc.count(errMod);
            if (errSel >= n) {
                errLevel = 0;
                errSel = errMod;
                return "faults: back to the modules";
            }
            errCode = errSel;
            errLevel = 2;
            return "faults: code opened";
        }
        if (errLevel == 2) {
            errLevel = 1;
            errSel = errCode;
            return "faults: back to the codes";
        }
        if (errLevel == 3) {
            if (errSel == 1 && Screen.standing() && !bl) {
                clearWanted = true;
                clearModule = -1;
                errLevel = 4;
                return "faults: CLEAR confirmed";
            }
            errLevel = 0;
            errSel = 6;
            return "faults: clear cancelled";
        }
        if (Dtc.clearState() == 1 || clearWanted) {
            return "faults: still clearing";
        }
        Dtc.clearSeen();
        errLevel = 0;
        errSel = 0;
        return "faults: back to the modules";
    }

    private static String wheel(int n) {
        if (view == 0) {
            mainIdx = (mainIdx + n + 5) % 5;
            return n < 0 ? "roller up: main screen" : "roller down: main screen";
        }
        if (view == 1 && statsAsk) {
            statsSel = Menu.clamp(statsSel + n, 2);
            return "roller: statistics reset question";
        }
        if (view == 1) {
            for (int i = 0; i < 5 && !Screen.carShown(carSub = (carSub + n + 5) % 5); ++i) {
            }
            return n < 0 ? "roller up: vehicle data page" : "roller down: vehicle data page";
        }
        if (view == 2) {
            gamesSel = Menu.clamp(gamesSel + n, 4);
        } else if (view == 8) {
            if (Ball.running()) {
                Ball.move(n);
            } else {
                tetrisSel = Menu.clamp(tetrisSel + n, 3);
            }
        } else if (view == 3) {
            if (Game.running()) {
                Game.move(n);
            } else {
                tetrisSel = Menu.clamp(tetrisSel + n, 2);
            }
        } else if (view == 4) {
            if (listLevel == 2) {
                return null;
            }
            listSel = Menu.clamp(listSel + n, listLevel == 0 ? 5 : Settings.COUNT[listSub] + 1);
        } else if (view == 6) {
            if (perfLevel == 0) {
                perfSel = Menu.clamp(perfSel + n, 3);
            } else if (perfLevel == 2) {
                perfSel = Menu.clamp(perfSel + n, 2);
            }
        } else if (view == 5) {
            if (errLevel == 0) {
                errSel = Screen.errRowAt(Menu.clamp(Screen.errPosOf(errSel) + n, Screen.errRows()));
            } else if (errLevel == 1) {
                errSel = Menu.clamp(errSel + n, Dtc.count(errMod) + 1);
            } else if (errLevel == 2) {
                errCode = Menu.clamp(errCode + n, Dtc.count(errMod));
            } else if (errLevel == 3) {
                errSel = Menu.clamp(errSel + n, 2);
            }
        }
        return null;
    }

    private static int clamp(int n, int n2) {
        return n < 0 ? 0 : (n > n2 - 1 ? n2 - 1 : n);
    }

    private static int arg() {
        if (view == 0) {
            return mainIdx;
        }
        if (view == 2) {
            return gamesSel;
        }
        if (view == 1) {
            if (!Screen.carShown(carSub)) {
                carSub = 0;
                statsAsk = false;
            }
            if (statsAsk && carSub == 2) {
                return 16 + statsSel;
            }
            statsAsk = false;
            return carSub;
        }
        if (view == 3) {
            return tetrisSel;
        }
        if (view == 8) {
            return Ball.mode() * 16 + tetrisSel;
        }
        if (view == 4) {
            return listLevel * 256 + listSub * 16 + listSel;
        }
        if (view == 6) {
            return perfLevel << 12 | perfSel;
        }
        if (view == 5) {
            int n = Dtc.count(errMod);
            if (errLevel == 1) {
                errSel = Menu.clamp(errSel, n + 1);
            } else if (errLevel == 2) {
                if (n == 0) {
                    errLevel = 1;
                    errSel = 0;
                } else {
                    errCode = Menu.clamp(errCode, n);
                }
            }
            int n2 = errLevel == 2 ? errCode : errSel;
            return errLevel << 12 | errMod << 8 | n2;
        }
        return 0;
    }

    private static void yieldTouch(long l) {
        if (!playerUp) {
            lastYieldTouch = 0L;
            return;
        }
        if (lastYieldTouch != 0L && l - lastYieldTouch < 60000L && l >= lastYieldTouch) {
            return;
        }
        lastYieldTouch = l;
        try {
            File file = new File(YIELD);
            if (!file.exists()) {
                new FileOutputStream(YIELD).close();
            } else {
                file.setLastModified(l);
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static void naviLabel(boolean bl) {
        if (!naviTried) {
            naviTried = true;
            try {
                naviSet = Class.forName("local.mibdash.NaviLabel").getMethod("set", Boolean.TYPE);
            }
            catch (Throwable throwable) {
                naviSet = null;
                Menu.log(new StringBuffer("navi label: not available: ").append(String.valueOf(throwable)).toString());
            }
        }
        if (naviSet != null) {
            try {
                naviSet.invoke(null, bl ? Boolean.TRUE : Boolean.FALSE);
            }
            catch (Throwable throwable) {
                naviSet = null;
                Menu.log(new StringBuffer("navi label: stopped: ").append(String.valueOf(throwable)).toString());
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void service() {
        int n;
        int n2;
        int n3;
        long l;
        int n4;
        int n5;
        int n6;
        int n7;
        boolean bl;
        int n8;
        int n9;
        int n10;
        boolean bl2;
        int n11;
        boolean bl3;
        boolean bl4;
        long l2 = System.currentTimeMillis();
        Menu.autostart(l2);
        Menu.yieldTouch(l2);
        boolean bl5 = Menu.enabled();
        int n12 = Obd.get(5);
        int n13 = Screen.regenKind() == 2 && !Car.petrol() ? 2 : 0;
        boolean bl6 = Sound.service(l2);
        WlanProbe.service(l2);
        Ext.service(l2);
        GW.service(l2);
        MmiClock.service(l2);
        MmiCar.service(l2);
        FuelAvg.service(l2);
        Remind.save();
        if (l2 - remCheckAt >= 5000L || l2 < remCheckAt) {
            remCheckAt = l2;
            remDue = Remind.dueNow();
        }
        boolean bl7 = false;
        boolean bl8 = false;
        String string = null;
        Object object = M;
        synchronized (object) {
            boolean bl9;
            boolean bl10;
            bl4 = readWanted;
            bl3 = clearWanted;
            n11 = clearModule;
            clearModule = -1;
            bl2 = tripResetWanted;
            tripResetWanted = false;
            readWanted = false;
            clearWanted = false;
            n10 = perfCmd;
            perfCmd = 0;
            if (want && !Menu.enabled()) {
                want = false;
            }
            n9 = want ? view : -1;
            n8 = Menu.arg();
            boolean bl11 = bl = Menu.perfArmed() || Ext.perfActive();
            if (bl6) {
                regenStartUntil = l2 + 6000L;
                regenStartDismissed = false;
                bl7 = true;
                string = "DPF regeneration started: test from GEM";
            }
            if (n13 == 2) {
                if (regenSeenAt == 0L || l2 - regenSeenAt >= 90000L || l2 < regenSeenAt) {
                    regenAnnounced = false;
                    regenActiveMs = 0L;
                    regenLastActive = 0L;
                }
                if (regenLastActive != 0L && l2 > regenLastActive) {
                    long l3 = l2 - regenLastActive;
                    regenActiveMs += l3 > 2000L ? 2000L : l3;
                }
                regenLastActive = l2;
                if (!regenAnnounced && regenActiveMs >= 30000L) {
                    regenAnnounced = true;
                    regenStartUntil = l2 + 6000L;
                    regenStartDismissed = false;
                    bl7 = bl5;
                    string = "DPF regeneration started (active 30 s): message shown";
                }
                regenSeenAt = l2;
            }
            n7 = regenSeenAt != 0L && l2 - regenSeenAt < 90000L ? 1 : 0;
            int n14 = n6 = n12 == 0 ? 1 : 0;
            if (n6 == 0) {
                stoppedSince = 0L;
                warnDismissed = false;
                warnWas = false;
                finishedUntil = 0L;
            } else if (stoppedSince == 0L) {
                stoppedSince = l2;
            }
            if (n7 != 0) {
                int n15 = n5 = n6 != 0 && l2 - stoppedSince >= 3000L && !warnDismissed ? 1 : 0;
                if (n5 != 0) {
                    warnWas = true;
                }
                warnState = 0;
            } else {
                if (warnWas && n6 != 0 && !warnDismissed) {
                    finishedUntil = l2 + 6000L;
                }
                warnWas = false;
                n5 = l2 < finishedUntil && n6 != 0 && !warnDismissed ? 1 : 0;
                warnState = 1;
            }
            int n16 = n5 = n5 != 0 && bl5 ? 1 : 0;
            if ((n5 != 0) != dpfWarnShown) {
                dpfWarnShown = n5 != 0;
                string = n5 != 0 ? (warnState == 0 ? "DPF warning shown (regeneration, standing)" : "DPF warning: regeneration finished") : "DPF warning gone";
            }
            n4 = n5 == 0 && bl5 && l2 < regenStartUntil && !regenStartDismissed ? 1 : 0;
            regenStartShown = n4 != 0;
            boolean bl12 = bl10 = n5 == 0 && n4 == 0 && n9 >= 0 && bl5 && Obd.packets() == 0 && Obd.moduleSeen();
            if (bl10 && waitSince == 0L) {
                waitSince = l2;
            }
            int n17 = 0;
            if (bl10) {
                l = l2 - waitSince;
                n17 = l < 0L ? 0 : (l >= 120000L ? 2 : (l >= 20000L ? 1 : 0));
            }
            bl10 = bl10 && !waitDismissed;
            l = Obd.lastPacketAt();
            int n18 = n3 = n5 == 0 && n4 == 0 && !bl10 && n9 >= 0 && bl5 && Obd.packets() > 0 && l > 0L && l2 - l >= 5000L && !Obd.engineEcuOff() ? 1 : 0;
            if (n3 == 0) {
                lostDismissed = false;
            }
            if (!((n3 != 0) == lostShown || n3 != 0 && lostDismissed)) {
                string = n3 != 0 ? "module lost: window shown" : "module lost: window gone (data back)";
            }
            n3 = n3 != 0 && !lostDismissed ? 1 : 0;
            lostShown = n3 != 0;
            int n19 = n2 = n3 != 0 && l2 - l >= 120000L ? 1 : 0;
            if (bl10 != waitShown) {
                StringBuffer stringBuffer = new StringBuffer(bl10 ? "waiting for the module: window shown" : "waiting for the module: window gone");
                if (!bl10 && Obd.packets() > 0) {
                    stringBuffer.append(" (data after ").append((l2 - waitSince) / 1000L).append(" s)");
                }
                string = stringBuffer.toString();
            }
            waitShown = bl10;
            int n20 = n = n5 == 0 && n4 == 0 && !bl10 && n3 == 0 && n9 >= 0 && bl5 && Obd.packets() == 0 && !Obd.moduleSeen() ? 1 : 0;
            if (n != 0 && setupSince == 0L) {
                setupSince = l2;
            }
            int n21 = n = n != 0 && l2 - setupSince >= 15000L && !setupDismissed ? 1 : 0;
            if ((n != 0) != setupShown) {
                StringBuffer stringBuffer = new StringBuffer(n != 0 ? "module never paired: set-up window shown" : "set-up window gone");
                if (n != 0 && WlanProbe.apSsid() == null) {
                    stringBuffer.append(" (no network name yet)");
                }
                if (n == 0 && Obd.packets() > 0) {
                    stringBuffer.append(" (module connected)");
                }
                string = stringBuffer.toString();
            }
            setupShown = n != 0;
            boolean bl13 = bl9 = n5 == 0 && n4 == 0 && !bl10 && n3 == 0 && n == 0 && n9 >= 0 && bl5 && remDue >= 0 && remDue != remAsked;
            if (bl9 != remShown || bl9 && remDue != remIdx) {
                string = bl9 ? "reminder shown on the cluster" : "reminder window gone";
            }
            remShown = bl9;
            int n22 = remIdx = bl9 ? remDue : -1;
            if (bl9 && remSoundFor != remDue) {
                remSoundFor = remDue;
                bl8 = true;
            }
            if (remDue < 0) {
                remAsked = -1;
            }
            boolean bl14 = warnShown = n5 != 0 || bl10 || n4 != 0 || n3 != 0 || n != 0 || bl9;
            if (n5 != 0) {
                n9 = 7;
                n8 = warnState;
            } else if (n4 != 0) {
                n9 = 7;
                n8 = 5;
            } else if (bl10) {
                n9 = 7;
                n8 = 2 + n17;
            } else if (n3 != 0) {
                n9 = 7;
                n8 = n2 != 0 ? 4 : 6;
            } else if (n != 0) {
                n9 = 7;
                n8 = 7;
            } else if (bl9) {
                n9 = 7;
                n8 = 16 + remIdx;
            }
        }
        if (string != null) {
            Menu.log(string);
        }
        if (bl8) {
            Sound.play(Sound.dpfTone(), 2, "reminder");
        }
        if (bl7) {
            if (bl6) {
                Sound.play(Sound.dpfTone(), 1, "GEM test of the regeneration message");
            } else {
                Sound.dpf();
            }
        }
        Menu.naviLabel(playerUp && n9 >= 0);
        Settings.save();
        Menu.saveLast();
        Dtc.service(l2);
        Trip.checkStale();
        Trip.save(l2);
        Rec.flush(l2);
        Perf.service(l2);
        if (n10 == 1) {
            Perf.arm();
        } else if (n10 == 2 || !bl && Perf.state() != 0 && Perf.state() != 5) {
            Menu.log("performance: stopped");
            Perf.stop();
        }
        if (bl2) {
            Trip.reset();
            Menu.log("trip: statistics reset (MIBDash screen on the MMI)");
        }
        if (bl3 && n11 >= 0) {
            Menu.log("faults: clearing one module: ".concat(String.valueOf(n11)));
            Dtc.clearModule(n11);
        } else if (bl3) {
            Menu.log("faults: clearing all");
            Dtc.clearAll();
        } else if (bl4) {
            Dtc.read();
        }
        boolean bl15 = Ext.gameActive();
        if (n9 != 3 && n9 != 7 && !bl15) {
            Game.stop();
        }
        if (n9 != 8 && n9 != 7 && !bl15) {
            Ball.stop();
        }
        if (n9 < 0) {
            if (playerUp) {
                Menu.stopPlayer("map wanted");
            }
            return;
        }
        if (!playerUp && !Menu.startPlayer()) {
            Object object2 = M;
            synchronized (object2) {
                want = false;
            }
            return;
        }
        if ((n9 == 0 || n9 == 1 && n8 < 16 && sentArg < 16) && sentView == n9 && n8 != sentArg) {
            n7 = n9 == 0 ? 5 : Screen.carPages();
            n6 = n9 == 0 ? n8 : Screen.carPos(n8);
            n5 = n9 == 0 ? sentArg : Screen.carPos(sentArg);
            n4 = n6 == (n5 + 1) % n7 ? 1 : -1;
            try {
                if (screen.slideStart(n9, n8, n4)) {
                    long l4;
                    l = l4 = System.currentTimeMillis();
                    n3 = 0;
                    n2 = 0;
                    while ((n = screen.slideNext()) >= 0) {
                        out.write(screen.out(), 0, n);
                        out.flush();
                        ++n3;
                        n2 += n;
                        long l5 = (l += 25L) - System.currentTimeMillis();
                        if (l5 <= 0L) continue;
                        try {
                            Thread.sleep(l5);
                        }
                        catch (InterruptedException interruptedException) {}
                    }
                    StringBuffer stringBuffer = new StringBuffer();
                    stringBuffer.append(n9 == 0 ? "cluster: main screen " : "cluster: vehicle data page ");
                    stringBuffer.append(n8 + 1).append(" (slide ");
                    stringBuffer.append(n3).append(" pictures, ").append(n2 / 1024).append(" KB, ");
                    stringBuffer.append(System.currentTimeMillis() - l4).append(" ms)");
                    Menu.log(stringBuffer.toString());
                    sentArg = n8;
                    sentStamp = Settings.version() * 7919 + n8;
                    lastSend = System.currentTimeMillis();
                    return;
                }
            }
            catch (Throwable throwable) {
                Menu.streamFailed(throwable);
                return;
            }
        }
        if (n9 == 3) {
            if (Game.running() && Menu.driving()) {
                Game.pause();
                Menu.log("game paused: the car moves");
            }
            Game.tick(l2);
        }
        if (n9 == 8) {
            if (Ball.running() && Menu.driving()) {
                Ball.pause();
                Menu.log("game paused: the car moves");
            }
            Ball.tick(l2);
        }
        n7 = n9 != sentView ? 1 : 0;
        n6 = Settings.version() * 7919 + n8 * 31;
        if (n9 == 3) {
            n6 += Game.version() + (Menu.driving() ? 0x100000 : 0);
        } else if (n9 == 8) {
            n6 += Ball.version() + (Menu.driving() ? 0x100000 : 0);
        } else if (n9 == 1) {
            n6 += n8 >= 16 ? 0 : Obd.packets() + Trip.version() * 13;
        } else if (n9 == 5) {
            n6 += Dtc.version() * 3 + (Screen.standing() ? 1 : 0);
        } else if (n9 == 0 && n8 == 2) {
            n6 += Dtc.version() * 3;
        } else if (n9 == 7) {
            n6 += n8 >= 2 && n8 <= 4 || n8 == 6 ? (int)(l2 / 400L % 4L) : Obd.packets();
            n6 += n8 == 7 && WlanProbe.apSsid() != null ? 1 << 20 : 0;   // rc4: set-up window redrawn when the hotspot name is known
        } else if (n9 == 4 && n8 >= 512) {
            n6 += (Obd.espVersion() == null ? 0 : 1) + (Obd.espSn() == null ? 0 : 2);
        } else if (n9 == 6) {
            n6 += Perf.version() * 3 + Obd.packets();
        } else if (n9 == 0 && n8 == 1) {
            n6 += Perf.version() * 3;
        }
        if (n7 == 0 && n6 == sentStamp && l2 - lastSend < 1000L && l2 >= lastSend) {
            return;
        }
        try {
            n5 = screen.picture(n9, n8, n7 != 0);
            out.write(screen.out(), 0, n5);
            out.flush();
        }
        catch (Throwable throwable) {
            Menu.streamFailed(throwable);
            return;
        }
        if (n7 != 0 || n9 != 3 && n9 != 8 && n8 != sentArg) {
            StringBuffer stringBuffer = new StringBuffer();
            stringBuffer.append("cluster: view ").append(n9).append(" arg ").append(n8);
            Menu.log(stringBuffer.toString());
        }
        sentStamp = n6;
        sentView = n9;
        sentArg = n8;
        lastSend = l2;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void streamFailed(Throwable throwable) {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append("stream to the player failed (").append(String.valueOf(throwable)).append("), roller back to stock");
        Menu.log(stringBuffer.toString());
        Object object = M;
        synchronized (object) {
            want = false;
        }
        Menu.stopPlayer("player gone");
    }

    static long nextWakeMs() {
        if (!playerUp) {
            return 250L;
        }
        if (sentView == 3 && Game.running()) {
            long l = Game.msToNextTick(System.currentTimeMillis());
            return l > 250L ? 250L : l;
        }
        if (sentView == 8 && Ball.running()) {
            return 60L;
        }
        if (sentView == 1 || sentView == 6 || sentView == 7) {
            return 100L;
        }
        return 250L;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static boolean startPlayer() {
        Object object;
        try {
            if (screen == null) {
                long l = System.currentTimeMillis();
                Menu.log("cluster menu: loading the pictures");
                screen = Screen.load();
                Menu.log(new StringBuffer("cluster menu: pictures loaded in ").append(System.currentTimeMillis() - l).append(" ms").toString());
            }
            if (server == null) {
                ServerSocket serverSocket = new ServerSocket(19830, 1, InetAddress.getByName("127.0.0.1"));
                serverSocket.setSoTimeout(8000);
                server = serverSocket;
            }
        }
        catch (Throwable throwable) {
            StringBuffer stringBuffer = new StringBuffer();
            stringBuffer.append("menu cannot start: ").append(String.valueOf(throwable));
            Menu.log(stringBuffer.toString());
            Probe.status(stringBuffer.toString());
            return false;
        }
        Menu.log("cluster menu: starting the player");
        int n = Menu.run("start", null);
        if (n != 0) {
            StringBuffer stringBuffer = new StringBuffer(64);
            stringBuffer.append("player did not start, script exit ").append(n).append(n == 2 ? " (another stream-player runs: phone connected?)" : "").append(", roller back to stock");
            Menu.log(stringBuffer.toString());
            Probe.status(stringBuffer.toString());
            return false;
        }
        try {
            object = server.accept();
            try {
                ((Socket)object).setTcpNoDelay(true);
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            OutputStream outputStream = ((Socket)object).getOutputStream();
            Object object2 = M;
            synchronized (object2) {
                conn = (Socket) object;
                out = outputStream;
            }
        }
        catch (Throwable throwable) {
            StringBuffer stringBuffer = new StringBuffer();
            stringBuffer.append("player did not connect: ").append(String.valueOf(throwable));
            Menu.log(stringBuffer.toString());
            Probe.status(stringBuffer.toString());
            Menu.run("hide", null);
            return false;
        }
        playerUp = true;
        sentView = -1;
        object = M;
        synchronized (object) {
            steps = 0;
        }
        Menu.log("player connected");
        return true;
    }

    private static void stopPlayer(String string) {
        Menu.closeConn();
        playerUp = false;
        sentView = -1;
        int n = Menu.run("hide", null);
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append("cluster: map (").append(string).append(", script exit ").append(n).append(')');
        Menu.log(stringBuffer.toString());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void closeConn() {
        Socket socket;
        Object object = M;
        synchronized (object) {
            socket = conn;
            conn = null;
            out = null;
        }
        if (socket != null) {
            try {
                socket.close();
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void shutdown() {
        Object object = M;
        synchronized (object) {
            want = false;
            M.notifyAll();
        }
        Menu.closeConn();
        try {
            if (server != null) {
                server.close();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    static boolean driving() {
        int n = Obd.get(5);
        return n != Integer.MIN_VALUE && n >= 5;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private static int run(String string, String string2) {
        int n;
        String[] stringArray;
        if (simPlayer != null) {
            if (!"start".equals(string)) return 0;
            simPlayer.run();
            return 0;
        }
        if (string2 == null) {
            String[] stringArray2 = new String[3];
            stringArray2[0] = "/bin/sh";
            stringArray2[1] = SCRIPT;
            stringArray = stringArray2;
            stringArray2[2] = string;
        } else {
            String[] stringArray3 = new String[4];
            stringArray3[0] = "/bin/sh";
            stringArray3[1] = SCRIPT;
            stringArray3[2] = string;
            stringArray = stringArray3;
            stringArray3[3] = string2;
        }
        String[] stringArray4 = stringArray;
        Process process = null;
        try {
            process = Runtime.getRuntime().exec(stringArray4);
            try {
                process.getOutputStream().close();
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            n = process.waitFor();
            if (process == null) return n;
        }
        catch (Throwable throwable) {
            try {
                StringBuffer stringBuffer = new StringBuffer();
                stringBuffer.append("script ").append(string).append(" failed to run: ").append(String.valueOf(throwable));
                Menu.log(stringBuffer.toString());
                Probe.status(stringBuffer.toString());
                int n2 = 99;
                return n2;
            }
            catch (Throwable throwable2) {
                throw throwable2;
            }
            finally {
                if (process != null) {
                    try {
                        process.getInputStream().close();
                    }
                    catch (Throwable throwable3) {}
                    try {
                        process.getErrorStream().close();
                    }
                    catch (Throwable throwable4) {}
                }
            }
        }
        try {
            process.getInputStream().close();
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            process.getErrorStream().close();
            return n;
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        return n;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void log(String string) {
        FileOutputStream fileOutputStream = null;
        try {
            Comparable<File> comparable;
            File file = new File(LOG);
            File file2 = file.getParentFile();
            if (file2 != null) {
                file2.mkdirs();
            }
            if (file.length() >= 65536L) {
                comparable = new File(LOG.concat(".old"));
                ((File)comparable).delete();
                file.renameTo((File)comparable);
            }
            fileOutputStream = new FileOutputStream(LOG, true);
            StringBuffer line = new StringBuffer(string.length() + 16);
            line.append(System.currentTimeMillis()).append(' ').append(string).append('\n');
            fileOutputStream.write(line.toString().getBytes());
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
        autoChecked = -1L;
        autoTab = -3;
        SCRIPT = Root.f("/mnt/persist/mibdash/menu.sh");
        LOG = Root.f("/tmp/mibdash.log");
        MUSIC_OFF = Root.f("/mnt/persist/mibdash/music_keys.off");
        MUSIC_CODES = Root.f("/mnt/persist/mibdash/music_keys.txt");
        PTT_FOLLOW = new int[]{23, 28};
        musicPrev = new int[]{5, 49};
        musicNext = new int[]{18};
        musicKept = -1;
        OPEN_HOLD = Root.f("/mnt/persist/mibdash/open_hold");
        LAST = Root.f("/mnt/persist/mibdash/last.txt");
        LAST_KEYS = new String[]{"view", "main", "car", "games", "set"};
        M = new Object();
        view = 0;
        lastSaved = "";
        sentView = -1;
        clearModule = -1;
        remIdx = -1;
        remAsked = -1;
        remSoundFor = -1;
        remDue = -1;
    }
}

