package local.mibdash;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

final class WlanProbe
implements InvocationHandler {
    static final String TRIGGER = Root.f("/tmp/mibdash.wlanprobe");
    static final String ON_TRIGGER = Root.f("/tmp/mibdash.wlanon");
    static final String OFF_TRIGGER = Root.f("/tmp/mibdash.wlanoff");
    static final String OUT = Root.f("/tmp/mibdash_wlan.txt");
    static final String KEY = Root.f("/tmp/mibdash_wlan_key.txt");
    static final String FLAG = Root.f("/mnt/persist/mibdash/wlan_on");
    static final String NO_AUTO = Root.f("/mnt/persist/mibdash/wlan_off");
    private static final String IFC = "org.dsi.ifc.networking.DSIWLAN";
    private static final String LIS = "org.dsi.ifc.networking.DSIWLANListener";
    private static final String APP = "de.audi.atip.interapp.WlanService";
    private static final String[] ATTRS = new String[]{"ATTR_ROLE", "ATTR_RFACTIVE", "ATTR_WLANENABLED", "ATTR_STARTUPSTATE", "ATTR_PROFILE"};
    private static final int READ = 0;
    private static final int ON = 1;
    private static final int OFF = 2;
    private static final int BOOT = 3;
    private static final long BOOT_DELAY_MS = 25000L;
    private static final long AUTO_EVERY_MS = 120000L;
    private static final long MODULE_QUIET_MS = 60000L;
    private static volatile String apSsid;
    private static volatile String apKey;
    private static volatile boolean apHidden;
    private static long autoAt;
    private static long nameAt;
    private static int nameTries;
    private static int refusals;
    private static String lastAutoLog;
    private static long checkAt;
    private static long firstAt;
    private static boolean bootDone;
    private static boolean running;
    private final StringBuffer out;
    private final boolean quiet;
    int role = -1;
    int rf = -1;
    int enabled = -1;
    int respRf = Integer.MIN_VALUE;
    int respRole = Integer.MIN_VALUE;
    Object profile;
    private final boolean silent;

    static String apSsid() {
        return apSsid;
    }

    static String apKey() {
        return apKey;
    }

    static boolean apHidden() {
        return apHidden;
    }

    private WlanProbe(StringBuffer stringBuffer, boolean bl, boolean bl2) {
        this.out = stringBuffer;
        this.quiet = bl;
        this.silent = bl2;
    }

    static void service(long l) {
        if (l - checkAt < 1000L && l >= checkAt) {
            return;
        }
        checkAt = l;
        if (firstAt == 0L) {
            firstAt = l;
        }
        if (running) {
            return;
        }
        int n = -1;
        if (WlanProbe.take(TRIGGER)) {
            n = 0;
        } else if (WlanProbe.take(ON_TRIGGER)) {
            n = 1;
        } else if (WlanProbe.take(OFF_TRIGGER)) {
            n = 2;
        } else if (l - firstAt >= 25000L && Bt.framework() != null && WlanProbe.autoDue(l)) {
            autoAt = l;
            n = 3;
        } else if (apSsid == null && l - firstAt >= 10000L && Bt.framework() != null && !Obd.moduleSeen()
                && (nameAt == 0L || l - nameAt >= 30000L || l < nameAt) && nameTries < 10) {
            // 1.0.2-rc4 (author 25.12: "chciałbym żeby każdemu wyświetlała się sieć wifi"):
            // module not set up yet -> read the hotspot's name and password for the
            // set-up window, also with the hotspot guard off (W3); only reads, changes nothing
            nameAt = l;
            ++nameTries;
            n = 4;
        }
        if (n < 0) {
            return;
        }
        final int n2 = n;
        running = true;
        Thread thread = new Thread(new Runnable(){

            @Override
            public void run() {
                try {
                    WlanProbe.work(n2);
                }
                finally {
                    running = false;
                }
            }
        }, "mibdash-wlan");
        thread.setDaemon(true);
        thread.start();
    }

    private static boolean autoDue(long l) {
        if (refusals >= 3 || new File(NO_AUTO).exists()) {
            return false;
        }
        if (!bootDone) {
            bootDone = true;
            new File(FLAG).delete();
            return true;
        }
        if (l - autoAt < 120000L && l >= autoAt) {
            return false;
        }
        long l2 = Obd.lastPacketAt();
        return l2 == 0L || l - l2 > 60000L || l < l2;
    }

    private static boolean take(String string) {
        File file = new File(string);
        if (file.exists()) {
            file.delete();
            return true;
        }
        return false;
    }


    private static void work(int n) {
        StringBuffer stringBuffer = new StringBuffer();
        stringBuffer.append(n == 0 ? "MIBDash - Wi-Fi MMI (tylko odczyt)\n" : (n == 2 ? "MIBDash - Wi-Fi MMI: WYLACZANIE hotspotu\n" : "MIBDash - Wi-Fi MMI: WLACZANIE hotspotu\n"));
        WlanProbe wlanProbe = null;
        Object object5 = null;
        Object object4 = null;
        int[] nArray = null;
        Method method = null;
        try {
            Object object3 = Bt.framework();
            if (object3 == null) {
                stringBuffer.append("brak dostepu do systemu MMI (MIBDash jeszcze startuje) - sprobuj za minute\n");
                return;
            }
            Object object2 = object3.getClass().getMethod("getBundleCxt", new Class[0]).invoke(object3, new Object[0]);
            Object[] objectArray = WlanProbe.refs(object2, IFC);
            if (n == 0) {
                Object[] app = WlanProbe.refs(object2, APP);
                stringBuffer.append("aplikacja Wi-Fi MMI (menu): ").append(app == null ? "BRAK" : "jest").append('\n');
                stringBuffer.append("usluga DSIWLAN: ").append(objectArray == null ? "BRAK" : String.valueOf(objectArray.length)).append('\n');
                for (int i = 0; objectArray != null && i < objectArray.length; ++i) {
                    stringBuffer.append("  ").append(i).append(": DEVICE_NAME=").append(WlanProbe.prop(objectArray[i], "DEVICE_NAME")).append(" DEVICE_INSTANCE=").append(WlanProbe.prop(objectArray[i], "DEVICE_INSTANCE")).append('\n');
                }
            }
            if (objectArray == null) {
                stringBuffer.append("WYNIK: brak uslugi Wi-Fi w MMI\n");
                return;
            }
            object5 = WlanProbe.getService(object2, objectArray[0]);
            Class ifc = object5 == null ? null : WlanProbe.find(object5.getClass(), IFC);
            if (ifc == null) {
                stringBuffer.append("WYNIK: usluga Wi-Fi niedostepna\n");
                return;
            }
            ClassLoader classLoader = ifc.getClassLoader();
            Class clazz = classLoader == null ? Class.forName(LIS) : classLoader.loadClass(LIS);
            wlanProbe = new WlanProbe(stringBuffer, n != 0, n == 3 || n == 4);
            object4 = Proxy.newProxyInstance(clazz.getClassLoader(), new Class[]{clazz}, (InvocationHandler) wlanProbe);
            nArray = new int[ATTRS.length];
            for (int i = 0; i < ATTRS.length; ++i) {
                nArray[i] = ifc.getField(ATTRS[i]).getInt(null);
            }
            Method method2 = null;
            Method[] methodArray = ifc.getMethods();
            for (int k = 0; k < methodArray.length; ++k) {
                Class[] pt = methodArray[k].getParameterTypes();
                if (pt.length != 2 || !pt[0].getName().equals("[I")) {
                    continue;
                }
                if (methodArray[k].getName().equals("setNotification")) {
                    method2 = methodArray[k];
                } else if (methodArray[k].getName().equals("clearNotification")) {
                    method = methodArray[k];
                }
            }
            if (method2 == null) {
                stringBuffer.append("WYNIK: brak setNotification\n");
                return;
            }
            method2.setAccessible(true);
            if (method != null) {
                method.setAccessible(true);
            }
            stringBuffer.append(n == 0 ? "odczyt stanu (8 s):\n" : "stan przed:\n");
            method2.invoke(object5, new Object[] {nArray, object4});
            if (n == 0) {
                WlanProbe.pause(8000L);
                stringBuffer.append("koniec odczytu\n");
                return;
            }
            WlanProbe.waitFor(wlanProbe, 4000L);
            WlanProbe.remember(wlanProbe.profile);
            if (n == 4) {
                return;
            }
            stringBuffer.append("  ").append(wlanProbe.state()).append('\n');
            if (n == 2) {
                new File(FLAG).delete();
                WlanProbe.touch(NO_AUTO);
                WlanProbe.call(ifc, object5, "setRFActive", Boolean.FALSE);
                stringBuffer.append("wyslano: radio Wi-Fi WYLACZ\n");
                WlanProbe.waitResp(wlanProbe, true, 5000L);
                WlanProbe.pause(1500L);
                stringBuffer.append("odpowiedz MMI: ").append(WlanProbe.resp(wlanProbe.respRf)).append('\n');
                stringBuffer.append("stan po: ").append(wlanProbe.state()).append('\n');
                stringBuffer.append("pilnowanie hotspotu przez MIBDash: WYLACZONE (W2 wlacza ponownie)\n");
                return;
            }
            int n2 = ifc.getField("ROLES_ROLE_AP").getInt(null);
            if (n == 3 && wlanProbe.role != n2) {
                stringBuffer.append("AUTO: MMI nie jest w trybie hotspotu (rola ").append(wlanProbe.role).append(") - nie zmieniam\n");
                return;
            }
            if (n == 1) {
                new File(NO_AUTO).delete();
            }
            if (wlanProbe.role != n2 && wlanProbe.role != -1) {
                WlanProbe.call(ifc, object5, "setRole", new Integer(n2));
                stringBuffer.append("wyslano: rola = hotspot\n");
                WlanProbe.waitResp(wlanProbe, false, 5000L);
                stringBuffer.append("odpowiedz MMI (rola): ").append(WlanProbe.resp(wlanProbe.respRole)).append('\n');
            }
            if (wlanProbe.rf != 1) {
                WlanProbe.call(ifc, object5, "setRFActive", Boolean.TRUE);
                stringBuffer.append("wyslano: radio Wi-Fi WLACZ\n");
                WlanProbe.waitResp(wlanProbe, true, 5000L);
                WlanProbe.pause(2000L);
                stringBuffer.append("odpowiedz MMI: ").append(WlanProbe.resp(wlanProbe.respRf)).append('\n');
            } else {
                stringBuffer.append("radio Wi-Fi juz wlaczone - nic nie zmieniam\n");
            }
            stringBuffer.append("stan po: ").append(wlanProbe.state()).append('\n');
            stringBuffer.append(wlanProbe.rf == 1 ? "WYNIK: hotspot WLACZONY - modul MIBDash OBD powinien sie polaczyc w ciagu ok. 30 s\n" : "WYNIK: MMI nie wlaczylo radia Wi-Fi (odpowiedz wyzej)\n");
            if (n == 3 && wlanProbe.rf != 1) {
                ++refusals;
            }
            if (n != 3 && wlanProbe.rf == 1) {
                stringBuffer.append("automatyczne pilnowanie hotspotu przez MIBDash: WLACZONE (wylaczenie: W3)\n");
                WlanProbe.keyFile(wlanProbe.profile);
            } else if (n != 3) {
                stringBuffer.append("automatyczne pilnowanie hotspotu: bez zmian (MMI odmowilo)\n");
            }
        } catch (Throwable throwable) {
            stringBuffer.append("blad: ").append(String.valueOf(throwable)).append('\n');
        } finally {
            if (method != null && object4 != null && object5 != null && nArray != null) {
                try {
                    method.invoke(object5, new Object[] {nArray, object4});
                } catch (Throwable throwable) {
                    stringBuffer.append("clearNotification: ").append(String.valueOf(throwable)).append('\n');
                }
            }
            if (n == 4) {
                // the name itself never goes to the log
                Menu.log(apSsid != null ? "wlan: hotspot name read for the set-up window" : new StringBuffer("wlan: hotspot name not given by the MMI (try ").append(nameTries).append(")").toString());
            } else if (n == 3) {
                StringBuffer b = new StringBuffer("wlan auto: ");
                String string = stringBuffer.toString();
                int k = string.indexOf("AUTO:");
                if (k >= 0) {
                    b.append(string.substring(k + 6).replace('\n', ' ').trim());
                } else if (wlanProbe == null) {
                    b.append(string.replace('\n', ' '));
                } else if (string.indexOf("wyslano: radio") >= 0) {
                    b.append(wlanProbe.rf == 1 ? "radio was off, switched on: " : "radio is off, MMI refused to switch it on: ").append(wlanProbe.state()).append(", reply ").append(WlanProbe.resp(wlanProbe.respRf));
                } else {
                    b.append("ok ").append(wlanProbe.state());
                }
                String s2 = b.toString();
                if (!s2.equals(lastAutoLog) || string.indexOf("wyslano") >= 0) {
                    Menu.log(s2);
                    lastAutoLog = s2;
                }
            } else {
                WlanProbe.write(stringBuffer);
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public Object invoke(Object object, Method method, Object[] objectArray) throws Throwable {
        String string = method.getName();
        if (string.equals("hashCode")) {
            return new Integer(System.identityHashCode(object));
        }
        if (string.equals("equals")) {
            return objectArray != null && objectArray.length == 1 && objectArray[0] == object ? Boolean.TRUE : Boolean.FALSE;
        }
        if (string.equals("toString")) {
            return "MIBDash WLAN";
        }
        int n = objectArray != null && objectArray.length > 0 && objectArray[0] instanceof Integer ? (Integer)objectArray[0] : Integer.MIN_VALUE;
        Object object2 = this;
        synchronized (object2) {
            if (string.equals("updateRole")) {
                this.role = n;
            } else if (string.equals("updateRFActive")) {
                this.rf = n;
            } else if (string.equals("updateWlanEnabled") && objectArray != null && objectArray.length > 0) {
                this.enabled = Boolean.TRUE.equals(objectArray[0]) ? 1 : 0;
            } else if (string.equals("updateProfile") && objectArray != null && objectArray.length > 0) {
                this.profile = objectArray[0];
            } else if (string.equals("responseSetRFActive")) {
                this.respRf = n;
            } else if (string.equals("responseSetRole")) {
                this.respRole = n;
            }
            this.notifyAll();
        }
        if (this.quiet) {
            if (!this.silent && (string.startsWith("response") || string.equals("updateRFActive") || string.equals("updateWlanEnabled"))) {
                object2 = new StringBuffer("wlan ").append(string);
                for (int i = 0; objectArray != null && i < objectArray.length; ++i) {
                    ((StringBuffer)object2).append(' ').append(objectArray[i]);
                }
                Menu.log(((StringBuffer)object2).toString());
            }
            return null;
        }
        object2 = new StringBuffer("  ").append(string).append(':');
        if (string.equals("updateProfile") && objectArray != null && objectArray.length > 0) {
            Object object3 = objectArray[0];
            if (object3 == null) {
                ((StringBuffer)object2).append(" BRAK PROFILU");
            } else {
                ((StringBuffer)object2).append(" id=").append(WlanProbe.field(object3, "identifier")).append(" nazwa sieci=").append(WlanProbe.len(WlanProbe.field(object3, "sSID"))).append(" haslo=").append(WlanProbe.keys(WlanProbe.field(object3, "keys"))).append(" widoczna=").append(WlanProbe.field(object3, "sSIDBroadcast")).append(" aktywny=").append(WlanProbe.field(object3, "active")).append(" szyfrowanie=").append(WlanProbe.field(object3, "cryptoModel")).append(" uwierzytelnianie=").append(WlanProbe.field(object3, "authenticationModel")).append(" kanal=").append(WlanProbe.field(object3, "channel"));
            }
            if (objectArray.length > 1) {
                ((StringBuffer)object2).append(" (validFlag ").append(objectArray[1]).append(')');
            }
        } else if (string.equals("updateRole") || string.equals("updateRFActive") || string.equals("updateWlanEnabled") || string.equals("updateStartupState")) {
            for (int i = 0; objectArray != null && i < objectArray.length; ++i) {
                ((StringBuffer)object2).append(' ').append(objectArray[i]);
            }
        } else {
            ((StringBuffer)object2).append(" (pominiete)");
        }
        StringBuffer stringBuffer = this.out;
        synchronized (stringBuffer) {
            this.out.append((StringBuffer)object2).append('\n');
        }
        Menu.log(new StringBuffer("wlan probe ").append(((StringBuffer)object2).toString().trim()).toString());
        return null;
    }

    synchronized String state() {
        return new StringBuffer("rola=").append(this.role).append(" radio=").append(this.rf).append(" wifi=").append(this.enabled < 0 ? "?" : (this.enabled == 1 ? "true" : "false")).append(" profil=").append(this.profile == null ? "brak" : "jest").toString();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void waitFor(WlanProbe wlanProbe, long l) {
        long l2 = System.currentTimeMillis() + l;
        WlanProbe wlanProbe2 = wlanProbe;
        synchronized (wlanProbe2) {
            while ((wlanProbe.role == -1 || wlanProbe.rf == -1 || wlanProbe.enabled == -1 || wlanProbe.profile == null) && System.currentTimeMillis() < l2) {
                try {
                    wlanProbe.wait(200L);
                }
                catch (InterruptedException interruptedException) {
                    return;
                }
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void waitResp(WlanProbe wlanProbe, boolean bl, long l) {
        long l2 = System.currentTimeMillis() + l;
        WlanProbe wlanProbe2 = wlanProbe;
        synchronized (wlanProbe2) {
            while ((bl ? wlanProbe.respRf : wlanProbe.respRole) == Integer.MIN_VALUE && System.currentTimeMillis() < l2) {
                try {
                    wlanProbe.wait(200L);
                }
                catch (InterruptedException interruptedException) {
                    return;
                }
            }
        }
    }

    private static String resp(int n) {
        if (n == Integer.MIN_VALUE) {
            return "brak odpowiedzi";
        }
        String[] stringArray = new String[]{"OK", "NIE OBSLUGIWANE", "ZLY PARAMETR", "ZA WCZESNIE", "ZLE HASLO", "PRZERWANE", "BLAD OGOLNY", "WYMAGANE HASLO", "CZAS MINAL", "BLAD BEZPIECZENSTWA"};
        return new StringBuffer(n >= 0 && n < stringArray.length ? stringArray[n] : "kod").append(" (").append(n).append(')').toString();
    }

    private static void call(Class clazz, Object object, String string, Object object2) throws Exception {
        Method[] methodArray = clazz.getMethods();
        for (int i = 0; i < methodArray.length; ++i) {
            if (!methodArray[i].getName().equals(string) || methodArray[i].getParameterTypes().length != 1) continue;
            methodArray[i].setAccessible(true);
            methodArray[i].invoke(object, object2);
            return;
        }
        throw new NoSuchMethodException(string);
    }

    private static void remember(Object object) {
        if (object == null) {
            return;
        }
        Object object2 = WlanProbe.field(object, "sSID");
        Object object3 = WlanProbe.field(object, "keys");
        String string = null;
        if (object3 instanceof String[]) {
            String[] stringArray = (String[])object3;
            for (int i = 0; i < stringArray.length; ++i) {
                if (stringArray[i] == null || stringArray[i].length() <= 0) continue;
                string = stringArray[i];
                break;
            }
        }
        if (object2 != null && String.valueOf(object2).length() > 0) {
            apSsid = String.valueOf(object2);
            apKey = string;
            apHidden = Boolean.FALSE.equals(WlanProbe.field(object, "sSIDBroadcast"));
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void keyFile(Object object) {
        Object object2;
        if (object == null) {
            return;
        }
        Object object3 = WlanProbe.field(object, "sSID");
        Object object4 = WlanProbe.field(object, "keys");
        Object object5 = WlanProbe.field(object, "sSIDBroadcast");
        Object object6 = "";
        if (object4 instanceof String[]) {
            String[] keys = (String[])object4;
            for (int i = 0; i < keys.length; ++i) {
                if (keys[i] == null || keys[i].length() <= 0) continue;
                object6 = keys[i];
                break;
            }
        }
        object2 = new StringBuffer();
        ((StringBuffer)object2).append("Nazwa sieci MMI: ").append(object3 == null ? "" : String.valueOf(object3)).append('\n');
        ((StringBuffer)object2).append("Haslo: ").append((String)object6).append('\n');
        if (Boolean.FALSE.equals(object5)) {
            ((StringBuffer)object2).append("Siec UKRYTA - nazwe wpisz recznie w ustawieniach modulu\n");
        }
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(KEY);
            try {
                fileOutputStream.write(((StringBuffer)object2).toString().getBytes());
            }
            finally {
                fileOutputStream.close();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static String len(Object object) {
        if (object == null) {
            return "brak";
        }
        String string = String.valueOf(object);
        return string.length() == 0 ? "pusta" : new StringBuffer("ustawiona (").append(string.length()).append(" znakow)").toString();
    }

    private static String keys(Object object) {
        if (!(object instanceof String[])) {
            return "brak";
        }
        String[] stringArray = (String[])object;
        for (int i = 0; i < stringArray.length; ++i) {
            if (stringArray[i] == null || stringArray[i].length() <= 0) continue;
            return "ustawione";
        }
        return "brak";
    }

    private static Object field(Object object, String string) {
        try {
            return object.getClass().getField(string).get(object);
        }
        catch (Throwable throwable) {
            return "?";
        }
    }

    private static Class find(Class clazz, String string) {
        for (Class clazz2 = clazz; clazz2 != null; clazz2 = clazz2.getSuperclass()) {
            Class<?>[] classArray = clazz2.getInterfaces();
            for (int i = 0; i < classArray.length; ++i) {
                if (classArray[i].getName().equals(string)) {
                    return classArray[i];
                }
                Class clazz3 = WlanProbe.find(classArray[i], string);
                if (clazz3 == null) continue;
                return clazz3;
            }
        }
        return null;
    }

    private static Object[] refs(Object object, String string) throws Exception {
        Method method = object.getClass().getMethod("getServiceReferences", Class.forName("java.lang.String"), Class.forName("java.lang.String"));
        method.setAccessible(true);
        Object object2 = method.invoke(object, string, null);
        return object2 == null ? null : (Object[])object2;
    }

    private static String prop(Object object, String string) {
        try {
            Method method = object.getClass().getMethod("getProperty", Class.forName("java.lang.String"));
            method.setAccessible(true);
            return String.valueOf(method.invoke(object, string));
        }
        catch (Throwable throwable) {
            return "?";
        }
    }

    private static Object getService(Object object, Object object2) throws Exception {
        Method[] methodArray = object.getClass().getMethods();
        for (int i = 0; i < methodArray.length; ++i) {
            if (!methodArray[i].getName().equals("getService") || methodArray[i].getParameterTypes().length != 1) continue;
            methodArray[i].setAccessible(true);
            return methodArray[i].invoke(object, object2);
        }
        return null;
    }

    private static void touch(String string) {
        try {
            new FileOutputStream(string).close();
        }
        catch (Throwable throwable) {
            Menu.log(new StringBuffer("wlan: cannot write ").append(string).toString());
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void write(StringBuffer stringBuffer) {
        String string;
        Object object = stringBuffer;
        synchronized (object) {
            string = stringBuffer.toString();
        }
        try {
            object = new FileOutputStream(OUT);
            try {
                ((FileOutputStream)object).write(string.getBytes());
            }
            finally {
                ((FileOutputStream)object).close();
            }
        }
        catch (Throwable throwable) {
            Menu.log(new StringBuffer("wlan: cannot write the result: ").append(String.valueOf(throwable)).toString());
        }
        Menu.log("wlan probe done");
    }

    private static void pause(long l) {
        try {
            Thread.sleep(l);
        }
        catch (InterruptedException interruptedException) {
            // empty catch block
        }
    }

    static {
        lastAutoLog = "";
    }
}

