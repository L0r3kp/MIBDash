package local.mibdash;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/*
 * rc8: while the MIBDash menu is on the cluster's NAV tab, the cockpit's own
 * street name / road / town box at the bottom of the NAV window stays empty;
 * it comes back when the menu closes.
 *
 * The navigation (de.audi.tghu.navi.app.cluster.ClusterService) sends the
 * texts to the cockpit through the DSIKOMONavInfo service it keeps in
 * Navigation.getInstance().getDSIKOMOManager() (private field
 * "dsiKOMONavInfo"). That service is wrapped in a java.lang.reflect.Proxy:
 * every call passes on as it is, but while hide is on, setCurrentStreet,
 * setTurnToStreet and setCityName go out empty; the last real texts are sent
 * again when hide ends.
 *
 * Everything is reflection: the navigation lives in its own OSGi bundle, so
 * its classes are found through the class loader of a service it registered
 * (rc7 linked them directly; the class did not load and nothing happened).
 * Every step is logged once; an error switches the feature off and puts the
 * original service back. Off: navilabel.off.
 */
public final class NaviLabel implements InvocationHandler {

    static final String OFF = Root.f("/mnt/persist/mibdash/navilabel.off");
    /* rc10 test (GEM 11-17): 1 empty text ("---" on the cluster), 2 one space,
       3/4/5 20/40/80 spaces, 6 40 no-break spaces, 7 20 em spaces - a wide
       blank should stretch the box past the dials. */
    static final String MODE = Root.f("/mnt/persist/mibdash/navilabel.mode");
    private static int mode = 7;   // 1.0: always variant 7 (20 em spaces), chosen in the car 8.12
    private static final String NAV = "de.audi.tghu.navi.app.Navigation";

    private static Object manager;        // the navigation's DSIKOMOManager
    private static Field field;           // its dsiKOMONavInfo
    private static Object proxy;          // our wrapper in that field
    private static NaviLabel handler;
    private static boolean failed;
    private static boolean offLogged;
    private static long lastCheck;
    private static int tries;

    private final Object real;
    private final Method mCurrent;
    private final Method mTurn;
    private final Method mCity;
    private int hideMode;
    private volatile boolean hide;
    /* An empty street makes the cluster draw "---" (rc8 on the car);
       a single space should leave the box blank. */
    private static final String BLANK = " ";
    private String current = "";
    private String turn = "";
    private String turn2 = "";
    private String city = "";
    private boolean cityKnown;

    private NaviLabel(Object real, Class ifc) throws Exception {
        this.real = real;
        Class s = Class.forName("java.lang.String");
        mCurrent = ifc.getMethod("setCurrentStreet", new Class[] {s});
        mTurn = ifc.getMethod("setTurnToStreet", new Class[] {s, s});
        mCity = ifc.getMethod("setCityName", new Class[] {s});
    }

    /* Menu thread, every service tick: menu shown on the cluster or not. */
    public static synchronized void set(boolean on) {
        if (failed) {
            return;
        }
        try {
            if (on && new File(OFF).exists()) {
                if (!offLogged) {
                    offLogged = true;
                    Menu.log("navi label: street name stays (navilabel.off)");
                }
                on = false;
            }
            long now = System.currentTimeMillis();
            if (on && (now - lastCheck > 3000L || now < lastCheck)) {
                lastCheck = now;
                readMode();
                install();
            }
            if (handler != null) {
                boolean was = handler.hide;
                if (on && was && handler.hideMode != mode) {
                    handler.setHide(false);
                    was = false;
                    Menu.log(new StringBuffer("navi label: mode ").append(mode).toString());
                }
                handler.setHide(on);
                if (on != was) {
                    Menu.log(on ? new StringBuffer("navi label: street name hidden (mode ").append(mode).append(')').toString()
                            : "navi label: street name back");
                }
            }
        } catch (Throwable t) {
            fail("set", t);
        }
    }

    /* 1.0.1: the empty street name is drawn differently by different
     * clusters. 4G8 920 933 F SW 0043 (author): 20 em spaces give the small
     * box (variant A, mode 7). 4G8 920 935 A SW 0225 (a tester): em spaces are
     * wider and the box stretches over the whole width - one plain space gives
     * the small box (variant F, mode 2). GEM: navilabel.mode "7" or "2" sets
     * the variant by hand; no file = automatic from kombi.txt (cluster part
     * number / SW sent by the module). Unknown cluster: by SW version - 0200
     * and newer like a tester's, older like the author's. */
    private static void readMode() {
        String s = Trip.readFile(MODE);
        if (s != null) {
            String v = s.trim();
            if (v.equals("2")) {
                mode = 2;
                return;
            }
            if (v.equals("7")) {
                mode = 7;
                return;
            }
        }
        mode = autoMode(Trip.readFile(Obd.KOMBI_FILE));
    }

    static int autoMode(String kombi) {
        if (kombi == null) {
            return 7;
        }
        String k = kombi.trim().toUpperCase();
        int slash = k.indexOf('/');
        String pn = slash < 0 ? k : k.substring(0, slash);
        String sw = slash < 0 ? "" : k.substring(slash + 1);
        if (pn.startsWith("4G8920935")) {
            return 2;
        }
        if (pn.startsWith("4G8920933")) {
            return 7;
        }
        int v = -1;
        try {
            v = Integer.parseInt(sw);
        } catch (Throwable t) {
            v = -1;
        }
        return v >= 200 ? 2 : 7;
    }

    /* Wraps the navigation's current DSIKOMONavInfo (again after a reconnect). */
    private static void install() throws Exception {
        if (!locate()) {
            return;
        }
        Object cur = field.get(manager);
        if (cur == null) {
            log("navi label: no cockpit navigation service yet");
            return;
        }
        if (cur == proxy) {
            return;
        }
        // beta4b: another program (VehLog) may have wrapped our wrapper. Both
        // re-wrapping every 3 s would grow the chain without end (each street
        // name passing through thousands of wrappers). Our filter still works
        // under theirs, so leave it.
        if (proxy != null && chainHas(cur, proxy, 6)) {
            if (!chainLogged) {
                chainLogged = true;
                Menu.log(new StringBuffer("navi label: our filter is under another wrapper (").append(cur.getClass().getName())
                        .append(") - not wrapping again").toString());
            }
            return;
        }
        Class ifc = field.getType();
        NaviLabel h = new NaviLabel(cur, ifc);
        Object p = Proxy.newProxyInstance(ifc.getClassLoader(), new Class[] {ifc}, h);
        boolean hideNow = handler != null && handler.hide;
        field.set(manager, p);
        boolean again = proxy != null;
        proxy = p;
        handler = h;
        if (hideNow) {
            h.setHide(true);
        }
        Menu.log(again ? "navi label: navigation service reconnected - filter on again" : "navi label: filter on the navigation service");
    }

    /* beta4b: true when target is o or is reachable from o through the
     * invocation handlers of reflection proxies (their fields), depth levels deep. */
    private static boolean chainHas(Object o, Object target, int depth) {
        if (o == target) {
            return true;
        }
        if (o == null || depth <= 0) {
            return false;
        }
        try {
            if (!Proxy.isProxyClass(o.getClass())) {
                return false;
            }
            Object h = Proxy.getInvocationHandler(o);
            for (Class c = h.getClass(); c != null && c.getSuperclass() != null; c = c.getSuperclass()) {   // beta4d: no Object.class (a class literal is ldc class: invalid in a v46 class, J9 refused NaviLabel)
                Field[] fs = c.getDeclaredFields();
                for (int i = 0; i < fs.length; i++) {
                    if (fs[i].getType().isPrimitive()) {
                        continue;
                    }
                    if (java.lang.reflect.Modifier.isStatic(fs[i].getModifiers())) {
                        continue;
                    }
                    fs[i].setAccessible(true);
                    Object v = fs[i].get(h);
                    if (v != null && v != o && chainHas(v, target, depth - 1)) {
                        return true;
                    }
                }
            }
        } catch (Throwable t) {
            // not readable: treat as not ours
        }
        return false;
    }

    private static boolean chainLogged;

    /* Finds the navigation's DSIKOMOManager and its field once. */
    private static boolean locate() throws Exception {
        if (manager == null) {
            Class nav = findNavigation();
            if (nav == null) {
                return false;
            }
            Object n = nav.getMethod("getInstance", new Class[0]).invoke(null, new Object[0]);
            if (n == null) {
                log("navi label: navigation not started yet");
                return false;
            }
            manager = nav.getMethod("getDSIKOMOManager", new Class[0]).invoke(n, new Object[0]);
            if (manager == null) {
                log("navi label: navigation has no cockpit manager yet");
                return false;
            }
            field = manager.getClass().getDeclaredField("dsiKOMONavInfo");
            field.setAccessible(true);
            Menu.log(new StringBuffer("navi label: navigation found (").append(nav.getClassLoader() == null ? "boot" : "bundle")
                    .append(" loader), field type ").append(field.getType().getName()).toString());
        }
        return true;
    }

    /* The Navigation class: our loader first, then the loaders of services
     * registered by the bundles (the navigation's own bundle among them). */
    private static Class findNavigation() {
        try {
            return Class.forName(NAV);
        } catch (Throwable t) {
            // not visible from here - look through the bundles
        }
        try {
            Object fw = Bt.framework();
            if (fw == null) {
                log("navi label: no framework access yet");
                return null;
            }
            Object ctx = fw.getClass().getMethod("getBundleCxt", new Class[0]).invoke(fw, new Object[0]);
            Object[] bundles = (Object[]) ctx.getClass().getMethod("getBundles", new Class[0]).invoke(ctx, new Object[0]);
            Class refC = Class.forName("org.osgi.framework.ServiceReference");
            Method getService = ctx.getClass().getMethod("getService", new Class[] {refC});
            Method unget = ctx.getClass().getMethod("ungetService", new Class[] {refC});
            for (int i = 0; bundles != null && i < bundles.length; i++) {
                Object[] refs = (Object[]) bundles[i].getClass().getMethod("getRegisteredServices", new Class[0])
                        .invoke(bundles[i], new Object[0]);
                for (int k = 0; refs != null && k < refs.length; k++) {
                    Object svc = null;
                    try {
                        svc = getService.invoke(ctx, new Object[] {refs[k]});
                        ClassLoader cl = svc == null ? null : svc.getClass().getClassLoader();
                        if (cl != null) {
                            Class c = cl.loadClass(NAV);
                            if (c != null) {
                                return c;
                            }
                        }
                    } catch (Throwable t) {
                        // not in this bundle
                    } finally {
                        if (svc != null) {
                            try {
                                unget.invoke(ctx, new Object[] {refs[k]});
                            } catch (Throwable t) {
                                // ignore
                            }
                        }
                    }
                }
            }
            if (tries++ < 3) {
                log(new StringBuffer("navi label: navigation class not found in ").append(bundles == null ? 0 : bundles.length)
                        .append(" bundles").toString());
            }
        } catch (Throwable t) {
            if (tries++ < 3) {
                Menu.log(new StringBuffer("navi label: bundle search failed: ").append(String.valueOf(t)).toString());
            }
        }
        return null;
    }

    private static void log(String s) {
        if (tries < 3) {
            Menu.log(s);
        }
    }

    /* Menu thread. */
    private synchronized void setHide(boolean on) throws Exception {
        if (on == hide) {
            return;
        }
        hide = on;
        if (on) {
            hideMode = mode;
            Screen.hintY = hideMode >= 3 ? Screen.HINT_Y_BOX : Screen.HINT_Y0;
            mTurn.invoke(real, new Object[] {"", ""});
            mCurrent.invoke(real, new Object[] {blank()});
            mCity.invoke(real, new Object[] {""});
        } else {
            Screen.hintY = Screen.HINT_Y0;
            // the same order as ClusterService.setKombiStreetInformation
            if (turn.length() > 0) {
                mTurn.invoke(real, new Object[] {turn, turn2});
            } else {
                mTurn.invoke(real, new Object[] {"", ""});
                mCurrent.invoke(real, new Object[] {current});
            }
            if (cityKnown) {
                mCity.invoke(real, new Object[] {city});
            }
        }
    }

    /* The navigation's thread: every call on the service. */
    public Object invoke(Object p, Method m, Object[] a) throws Throwable {
        String name = m.getName();
        synchronized (this) {
            if ("setCurrentStreet".equals(name) && a != null && a.length == 1) {
                current = a[0] == null ? "" : (String) a[0];
                if (hide) {
                    a = new Object[] {blank()};
                }
            } else if ("setTurnToStreet".equals(name) && a != null && a.length == 2) {
                turn = a[0] == null ? "" : (String) a[0];
                turn2 = a[1] == null ? "" : (String) a[1];
                if (hide) {
                    a = new Object[] {"", ""};
                }
            } else if ("setCityName".equals(name) && a != null && a.length == 1) {
                city = a[0] == null ? "" : (String) a[0];
                cityKnown = true;
                if (hide) {
                    a = new Object[] {""};
                }
            } else if ("equals".equals(name) && a != null && a.length == 1) {
                return a[0] == p ? Boolean.TRUE : Boolean.FALSE;
            } else if ("hashCode".equals(name) && (a == null || a.length == 0)) {
                return new Integer(System.identityHashCode(p));
            } else if ("toString".equals(name) && (a == null || a.length == 0)) {
                return new StringBuffer("MIBDash filter on ").append(String.valueOf(real)).toString();
            }
        }
        try {
            return m.invoke(real, a);
        } catch (InvocationTargetException e) {
            throw e.getTargetException();
        }
    }

    private String blank() {
        switch (hideMode) {
            case 1: return "";
            case 3: return fill(' ', 20);
            case 4: return fill(' ', 40);
            case 5: return fill(' ', 80);
            case 6: return fill('\u00A0', 40);
            case 7: return fill('\u2003', 20);
            case 8: return fill('\u2003', 10);
            case 9: return fill('\u2003', 5);
            case 10: return fill('\u2003', 1);
            case 11: return fill('\u2009', 20);
            default: return BLANK;
        }
    }

    private static String fill(char c, int n) {
        char[] b = new char[n];
        for (int i = 0; i < n; i++) {
            b[i] = c;
        }
        return new String(b);
    }

    private static void fail(String where, Throwable t) {
        failed = true;
        Menu.log(new StringBuffer("navi label: off after an error (").append(where).append("): ").append(String.valueOf(t)).toString());
        try {
            if (handler != null) {
                handler.setHide(false);
            }
            if (manager != null && field != null && handler != null && field.get(manager) == proxy) {
                field.set(manager, handler.real);
            }
        } catch (Throwable t2) {
            // nothing more to do
        }
    }
}
