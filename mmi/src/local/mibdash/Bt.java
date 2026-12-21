package local.mibdash;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/*
 * P6e test: Bluetooth track change from the steering wheel roller.
 *
 * 1. Watches which screen the HMI shows on each terminal (0 = centre
 *    screen, 1 = cluster) and which app has the focus there, and logs every
 *    change, to find how "cluster on the Media tab, source BT" looks.
 * 2. "sh mibdash.sh bt-next" / "bt-prev" (a file in /tmp) makes it post the
 *    same key the console next / previous buttons give (key 14 / 13,
 *    source 1, terminal 0: press, then release), exactly as the HMI's own
 *    keyboard listener posts them. The roller is not touched yet.
 *
 * All through reflection on the HMI's own interfaces (the compile-time
 * stubs do not have these methods). Java 1.2 only.
 */
final class Bt implements Runnable {
    static final String NEXT = Root.f("/tmp/mibdash.btnext");
    static final String PREV = Root.f("/tmp/mibdash.btprev");
    static final int KEY_NEXT = 14;
    static final int KEY_PREV = 13;
    /* P6f: the cluster's Media tab (seen in the car: Media 190135, Phone
     * 190172, NAV 190139, trip computer = no HMI screen). */
    // 1.0-beta1a: 190136 - the same Media tab, seen 2.12 with BT music playing
    static final int[] MEDIA_SCREENS = {190135, 190136};
    /* P6h: the cluster's NAV tab, where our menu and the map are. */
    static final int NAV_SCREEN = 190139;
    /* Roller -> track change off while this file exists. */
    static final String OFF = Root.f("/mnt/persist/mibdash/bt_roller.off");
    /* How long the HMI gets to react to the roller step itself (SD: a new
     * track = new title, cover...). P6g: the "consumed" flag did not tell
     * (set with BT too), so the HMI's own screen updates are watched. */
    static final long REACT_WAIT_MS = 500L;
    /* Updates seen this long before the step are background (play time...). */
    static final long BACKGROUND_MS = 3500L;
    /* Steps soon after a track change of ours go straight through. */
    static final long FOLLOW_MS = 3000L;

    private static Object fw;
    private static Object hmi;
    private static boolean ready;
    private static boolean failed;
    private static Method getRoot;
    private static Method getScreen;
    private static Method screenId;
    private static Method screenType;
    private static Method focusedApp;
    private static Method currentScreenId;
    private static Method getDispatcher;
    private static Method post;
    private static Method monotonic;
    private static Constructor keyEvent;
    private static Method keyCode;
    private static Method keySource;
    private static Method terminal;
    /* Argument order of the 6-argument KeyEvent constructor, found by trying. */
    private static int order = -1;

    private static String last = "";
    private static long lastPoll;
    private static Method modelId;
    /* Model id -> last update time (HMI thread writes, worker reads). */
    private static final java.util.Hashtable seenAt = new java.util.Hashtable();
    private static long lastInject;

    /* One roller step waiting for the decision (HMI thread -> Bt thread). */
    private static final Object R = new Object();
    private static Object stepEvent;
    /* 1.0.1-beta3b: a track change asked by a steering wheel button (Menu),
     * KEY_NEXT / KEY_PREV, 0 none; done on the worker thread. */
    private static int wantKey;
    private static int stepDir;
    private static int stepScreen;
    private static Thread worker;

    private Bt() {
    }

    static void init(Object framework, Object hmiService) {
        fw = framework;
        hmi = hmiService;
        worker = new Thread(new Bt(), "mibdash-bt");
        worker.setDaemon(true);
        worker.start();
    }

    private static boolean setUp() {
        if (ready) {
            return true;
        }
        if (failed || hmi == null) {
            return false;
        }
        try {
            Class hmiC = Class.forName("de.audi.atip.hmi.HMIService");
            Class rwC = Class.forName("de.audi.atip.hmi.IRootWindow");
            Class scC = Class.forName("de.audi.atip.hmi.view.Screen");
            Class edC = Class.forName("de.audi.atip.hmi.event.EventDispatcher");
            Class evC = Class.forName("de.audi.atip.hmi.event.ATIPEvent");
            Class lsC = Class.forName("de.audi.atip.hmi.event.ATIPEventListener");
            Class keC = Class.forName("de.audi.atip.hmi.event.KeyEvent");
            Class fwC = Class.forName("de.audi.atip.base.IFrameworkAccess");
            Class[] none = new Class[0];
            Class[] oneInt = new Class[] {Integer.TYPE};
            getRoot = hmiC.getMethod("getRootWindow", oneInt);
            focusedApp = hmiC.getMethod("getCurrentlyFocusedApp", oneInt);
            currentScreenId = hmiC.getMethod("getCurrentScreenID", none);
            getDispatcher = hmiC.getMethod("getEventDispatcher", none);
            getScreen = rwC.getMethod("getCurrentScreen", none);
            screenId = scC.getMethod("getID", none);
            screenType = scC.getMethod("getScreenType", none);
            post = edC.getMethod("postEvent", new Class[] {evC});
            monotonic = fwC.getMethod("getMonotonicTime", none);
            keyEvent = keC.getConstructor(new Class[] {lsC, Integer.TYPE, Long.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE});
            keyCode = keC.getMethod("getKeyCode", none);
            keySource = keC.getMethod("getKeySource", none);
            terminal = keC.getMethod("getTerminalID", none);
            modelId = Class.forName("de.audi.atip.hmi.event.ModelUpdateEvent").getMethod("getModelId", none);
            ready = true;
            Menu.log("bt: HMI access ready");
            return true;
        } catch (Throwable t) {
            failed = true;
            Menu.log(new StringBuffer("bt: HMI access not available: ").append(String.valueOf(t)).toString());
            return false;
        }
    }

    /* Probe thread, often. */
    static void service(long now) {
        boolean next = new File(NEXT).exists();
        boolean prev = new File(PREV).exists();
        if (next || prev) {
            new File(NEXT).delete();
            new File(PREV).delete();
            if (setUp()) {
                inject(next ? KEY_NEXT : KEY_PREV);
            }
        }
        if (now - lastPoll < 500L) {
            return;
        }
        lastPoll = now;
        if (!setUp()) {
            return;
        }
        String s = state();
        if (!s.equals(last)) {
            last = s;
            Menu.log(new StringBuffer("bt: screens ").append(s).toString());
        }
    }

    private static String state() {
        StringBuffer b = new StringBuffer(96);
        for (int t = 0; t < 2; t++) {
            b.append(t == 0 ? "centre" : " | cluster");
            try {
                Object rw = getRoot.invoke(hmi, new Object[] {new Integer(t)});
                Object sc = rw == null ? null : getScreen.invoke(rw, new Object[0]);
                if (sc == null) {
                    b.append(" none");
                } else {
                    b.append(" screen=").append(String.valueOf(screenId.invoke(sc, new Object[0])));
                    b.append(" type=").append(String.valueOf(screenType.invoke(sc, new Object[0])));
                    String cn = sc.getClass().getName();
                    b.append(" (").append(cn.substring(cn.lastIndexOf('.') + 1)).append(')');
                }
            } catch (Throwable e) {
                b.append(" ?");
            }
            try {
                b.append(" app=").append(String.valueOf(focusedApp.invoke(hmi, new Object[] {new Integer(t)})));
            } catch (Throwable e) {
                b.append(" app=?");
            }
        }
        try {
            b.append(" | current=").append(String.valueOf(currentScreenId.invoke(hmi, new Object[0])));
        } catch (Throwable e) {
            b.append(" | current=?");
        }
        return b.toString();
    }

    /* HMI event thread, every job: model updates are noted (time per model id). */
    static void seen(Object payload) {
        if (!ready || payload == null || modelId == null) {
            return;
        }
        if (!payload.getClass().getName().endsWith("ModelUpdateEvent")) {
            return;
        }
        try {
            Object id = modelId.invoke(payload, new Object[0]);
            if (((Integer) id).intValue() != 0) {
                seenAt.put(id, new Long(System.currentTimeMillis()));
            }
        } catch (Throwable t) {
            // ignore
        }
    }

    /* beta3 (VuDiag): the centre screen object, the HMI service and the
     * framework, for the read-only look at the Media screen. Null when not known. */
    static Object centreScreen() {
        if (!ready) {
            return null;
        }
        try {
            Object rw = getRoot.invoke(hmi, new Object[] {new Integer(0)});
            return rw == null ? null : getScreen.invoke(rw, new Object[0]);
        } catch (Throwable t) {
            return null;
        }
    }

    /* rc5 (NaviLabel): the cluster screen object, null when none / not known. */
    static Object clusterScreenObject() {
        if (!ready) {
            return null;
        }
        try {
            Object rw = getRoot.invoke(hmi, new Object[] {new Integer(1)});
            return rw == null ? null : getScreen.invoke(rw, new Object[0]);
        } catch (Throwable t) {
            return null;
        }
    }

    static int idOf(Object screen) {
        try {
            return ((Integer) screenId.invoke(screen, new Object[0])).intValue();
        } catch (Throwable t) {
            return -2;
        }
    }

    static Object hmiService() {
        return hmi;
    }

    static Object framework() {
        return fw;
    }

    /* Cluster screen id, -1 none (trip computer), -2 not known. */
    private static int clusterScreen() {
        try {
            Object rw = getRoot.invoke(hmi, new Object[] {new Integer(1)});
            Object sc = rw == null ? null : getScreen.invoke(rw, new Object[0]);
            return sc == null ? -1 : ((Integer) screenId.invoke(sc, new Object[0])).intValue();
        } catch (Throwable t) {
            return -2;
        }
    }

    /* beta4: the cluster tab for the autostart; -2 not known yet. */
    static int clusterTab() {
        return ready ? clusterScreen() : -2;
    }

    /* P6h: true when the cluster shows the NAV tab (or it cannot be told:
     * then everything works as before). Our menu takes the roller only there. */
    static boolean clusterOnNav() {
        if (!ready) {
            return true;
        }
        int sc = clusterScreen();
        return sc == NAV_SCREEN || sc == -2;
    }

    private static boolean mediaScreen(int id) {
        for (int i = 0; i < MEDIA_SCREENS.length; i++) {
            if (MEDIA_SCREENS[i] == id) {
                return true;
            }
        }
        return false;
    }

    /* 1.0.1-beta3b, HMI event thread: next (true) / previous track, posted
     * by the worker. False: no HMI access (the button then did nothing). */
    static boolean track(boolean next) {
        if (!ready) {
            return false;
        }
        synchronized (R) {
            wantKey = next ? KEY_NEXT : KEY_PREV;
            R.notifyAll();
        }
        return true;
    }

    /* HMI event thread: a roller step the menu did not keep (it goes on to
     * the HMI as always). On the cluster's Media tab the worker checks a
     * moment later whether the HMI used it, and if not, changes the track. */
    static void roller(Object event, int direction) {
        if (!ready) {
            return;
        }
        int sc = clusterScreen();
        if (!mediaScreen(sc)) {
            return;
        }
        if (new File(OFF).exists()) {
            Menu.log("bt: roller on the Media tab, but the track change is OFF (mibdash.sh bt-roller-on)");
            return;
        }
        synchronized (R) {
            stepEvent = event;
            stepDir = direction;
            stepScreen = sc;
            R.notifyAll();
        }
    }

    public void run() {
        while (true) {
            Object ev;
            int dir = 0;
            int sc = 0;
            synchronized (R) {
                while (stepEvent == null && wantKey == 0) {
                    try {
                        R.wait();
                    } catch (InterruptedException e) {
                        return;
                    }
                }
                if (wantKey != 0) {
                    int k = wantKey;
                    wantKey = 0;
                    R.notifyAll();
                    ev = null;
                    dir = k;
                    sc = 0;
                } else {
                    ev = stepEvent;
                }
                if (ev != null) {
                    dir = stepDir;
                    sc = stepScreen;
                    stepEvent = null;
                }
            }
            if (ev == null) {
                inject(dir);   // beta3b: NAV / voice button with MIBDash open
                lastInject = System.currentTimeMillis();
                continue;
            }
            try {
                long t0 = System.currentTimeMillis();
                StringBuffer b = new StringBuffer("bt: roller ");
                b.append(dir == 1 ? "up" : "down").append(" on the Media tab (screen ").append(sc).append(")");
                if (t0 - lastInject < FOLLOW_MS) {
                    b.append(" right after our last change -> ").append(dir == 1 ? "next" : "previous");
                    Menu.log(b.toString());
                    inject(dir == 1 ? KEY_NEXT : KEY_PREV);
                    lastInject = System.currentTimeMillis();
                    continue;
                }
                // background: models updated in the seconds before the step
                java.util.Hashtable background = new java.util.Hashtable();
                java.util.Enumeration e = seenAt.keys();
                while (e.hasMoreElements()) {
                    Object k = e.nextElement();
                    Object v = seenAt.get(k);
                    if (v != null && t0 - ((Long) v).longValue() < BACKGROUND_MS) {
                        background.put(k, k);
                    }
                }
                Thread.sleep(REACT_WAIT_MS);
                StringBuffer reacted = new StringBuffer();
                e = seenAt.keys();
                while (e.hasMoreElements()) {
                    Object k = e.nextElement();
                    Object v = seenAt.get(k);
                    if (v != null && ((Long) v).longValue() >= t0 && !background.containsKey(k)) {
                        reacted.append(' ').append(String.valueOf(k));
                    }
                }
                if (reacted.length() > 0) {
                    b.append(" -> the HMI reacted itself (models").append(reacted.toString()).append("): nothing sent");
                    Menu.log(b.toString());
                } else {
                    b.append(" -> no reaction of the HMI -> ").append(dir == 1 ? "next" : "previous");
                    Menu.log(b.toString());
                    inject(dir == 1 ? KEY_NEXT : KEY_PREV);
                    lastInject = System.currentTimeMillis();
                }
            } catch (Throwable t) {
                Menu.log(new StringBuffer("bt: roller step failed: ").append(String.valueOf(t)).toString());
            }
        }
    }

    /* Console key press + release, as the HMI's keyboard listener posts it. */
    private static void inject(int code) {
        try {
            Object rw = getRoot.invoke(hmi, new Object[] {new Integer(0)});
            Object dispatcher = getDispatcher.invoke(hmi, new Object[0]);
            for (int phase = 0; phase < 2; phase++) {
                int id = phase == 0 ? 10401 : 10402;
                Object ev = build(rw, id, code);
                if (ev == null) {
                    Menu.log("bt: could not build the key event");
                    return;
                }
                post.invoke(dispatcher, new Object[] {ev});
                if (phase == 0) {
                    try {
                        Thread.sleep(150L);
                    } catch (InterruptedException e) {
                        // go on
                    }
                }
            }
            StringBuffer b = new StringBuffer("bt: posted console key ");
            b.append(code).append(code == KEY_NEXT ? " (next)" : " (previous)").append(", argument order ").append(order);
            Menu.log(b.toString());
        } catch (Throwable t) {
            Menu.log(new StringBuffer("bt: posting failed: ").append(String.valueOf(t)).toString());
        }
    }

    /* KeyEvent(listener, id, when, a, b, c): the order of key code, terminal
     * and source is taken from the HMI's own use and checked on the result. */
    private static Object build(Object rw, int id, int code) throws Throwable {
        long when = ((Long) monotonic.invoke(fw, new Object[0])).longValue();
        int[][] orders = {{code, 0, 1}, {code, 1, 0}, {0, code, 1}, {1, code, 0}, {0, 1, code}, {1, 0, code}};
        int from = order >= 0 ? order : 0;
        int to = order >= 0 ? order + 1 : orders.length;
        for (int i = from; i < to; i++) {
            int[] o = orders[i];
            Object ev = keyEvent.newInstance(new Object[] {rw, new Integer(id), new Long(when),
                new Integer(o[0]), new Integer(o[1]), new Integer(o[2])});
            int kc = ((Integer) keyCode.invoke(ev, new Object[0])).intValue();
            int ks = ((Integer) keySource.invoke(ev, new Object[0])).intValue();
            int kt = ((Integer) terminal.invoke(ev, new Object[0])).intValue();
            if (kc == code && ks == 1 && kt == 0) {
                order = i;
                return ev;
            }
        }
        return null;
    }
}
