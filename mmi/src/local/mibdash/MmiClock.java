package local.mibdash;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

final class MmiClock
implements InvocationHandler {
    private static final String IFC = "org.dsi.ifc.cartimeunitslanguage.DSICarTimeUnitsLanguage";
    private static final String LIS = "org.dsi.ifc.cartimeunitslanguage.DSICarTimeUnitsLanguageListener";
    private static volatile int baseSec = -1;
    private static volatile long baseAt;
    private static boolean started;
    private static long triedAt;
    private static int tries;
    private static Object keep;
    private static volatile int baseDay;
    private static volatile long dayAt;
    private static volatile int daySec;
    private static boolean sysLogged;

    private MmiClock() {
    }

    static void service(long l) {
        block9: {
            if (started || tries >= 10 || triedAt != 0L && l - triedAt < 20000L && l >= triedAt) {
                return;
            }
            triedAt = l;
            ++tries;
            try {
                Class clazz;
                Object object = Bt.framework();
                if (object == null) {
                    return;
                }
                Object object2 = object.getClass().getMethod("getBundleCxt", new Class[0]).invoke(object, new Object[0]);
                Method method = object2.getClass().getMethod("getServiceReferences", Class.forName("java.lang.String"), Class.forName("java.lang.String"));
                method.setAccessible(true);
                Object[] objectArray = (Object[])method.invoke(object2, IFC, null);
                if (objectArray == null || objectArray.length == 0) {
                    return;
                }
                Object object3 = null;
                Method[] methodArray = object2.getClass().getMethods();
                for (int i = 0; i < methodArray.length && object3 == null; ++i) {
                    if (!methodArray[i].getName().equals("getService") || methodArray[i].getParameterTypes().length != 1) continue;
                    methodArray[i].setAccessible(true);
                    object3 = methodArray[i].invoke(object2, objectArray[0]);
                }
                Class clazz2 = clazz = object3 == null ? null : MmiClock.find(object3.getClass(), IFC);
                if (clazz == null) {
                    return;
                }
                ClassLoader classLoader = clazz.getClassLoader();
                Class<?> clazz3 = classLoader == null ? Class.forName(LIS) : classLoader.loadClass(LIS);
                Object object4 = Proxy.newProxyInstance(clazz3.getClassLoader(), new Class[]{clazz3}, (InvocationHandler)new MmiClock());
                int[] nArray = new int[]{clazz.getField("ATTR_CLOCKTIME").getInt(null), clazz.getField("ATTR_CLOCKDATE").getInt(null)};
                Method method2 = null;
                Method[] methodArray2 = clazz.getMethods();
                for (int i = 0; i < methodArray2.length; ++i) {
                    Class<?>[] classArray = methodArray2[i].getParameterTypes();
                    if (!methodArray2[i].getName().equals("setNotification") || classArray.length != 2 || !classArray[0].getName().equals("[I")) continue;
                    method2 = methodArray2[i];
                }
                if (method2 == null) {
                    Menu.log("mmi clock: no setNotification");
                    tries = 10;
                    return;
                }
                method2.setAccessible(true);
                method2.invoke(object3, nArray, object4);
                keep = object4;
                started = true;
                Menu.log("mmi clock: listening to the MMI time");
            }
            catch (Throwable throwable) {
                if (tries < 10) break block9;
                Menu.log(new StringBuffer("mmi clock: not available: ").append(throwable).toString());
            }
        }
    }

    static int minutes() {
        int n = baseSec;
        if (n < 0) {
            return -1;
        }
        long l = (System.currentTimeMillis() - baseAt) / 1000L;
        if (l < 0L) {
            return -1;
        }
        return (int)(((long)n + l) / 60L % 1440L);
    }

    static int today() {
        int n = baseDay;
        if (n < 0) {
            return MmiClock.systemDay();
        }
        long l = (long)daySec + (System.currentTimeMillis() - dayAt) / 1000L;
        return n + (int)(l / 86400L);
    }

    static int systemDay() {
        long l = System.currentTimeMillis();
        if (l < 1767225600000L) {
            return -1;
        }
        int n = (int)(l / 60000L % 1440L);
        int n2 = MmiClock.minutes();
        int n3 = 0;
        if (n2 >= 0) {
            n3 = n2 - n;
            if (n3 > 720) {
                n3 -= 1440;
            } else if (n3 < -720) {
                n3 += 1440;
            }
            n3 = (n3 + (n3 >= 0 ? 7 : -7)) / 15 * 15;
        }
        int n4 = (int)((l + (long)n3 * 60000L) / 86400000L);
        if (!sysLogged) {
            sysLogged = true;
            int[] nArray = MmiClock.date(n4);
            Menu.log(new StringBuffer("mmi clock: no MMI date - unit clock ").append(nArray[2]).append('.').append(nArray[1]).append('.').append(nArray[0]).append(", offset ").append(n3).append(" min").toString());
        }
        return n4;
    }

    static int days(int n, int n2, int n3) {
        int n4 = n2 <= 2 ? n - 1 : n;
        int n5 = (n4 >= 0 ? n4 : n4 - 399) / 400;
        int n6 = n4 - n5 * 400;
        int n7 = (153 * (n2 + (n2 > 2 ? -3 : 9)) + 2) / 5 + n3 - 1;
        int n8 = n6 * 365 + n6 / 4 - n6 / 100 + n7;
        return n5 * 146097 + n8 - 719468;
    }

    static int[] date(int n) {
        int n2 = ((n += 719468) >= 0 ? n : n - 146096) / 146097;
        int n3 = n - n2 * 146097;
        int n4 = (n3 - n3 / 1460 + n3 / 36524 - n3 / 146096) / 365;
        int n5 = n4 + n2 * 400;
        int n6 = n3 - (365 * n4 + n4 / 4 - n4 / 100);
        int n7 = (5 * n6 + 2) / 153;
        int n8 = n6 - (153 * n7 + 2) / 5 + 1;
        int n9 = n7 + (n7 < 10 ? 3 : -9);
        return new int[]{n9 <= 2 ? n5 + 1 : n5, n9, n8};
    }

    public Object invoke(Object object, Method method, Object[] objectArray) throws Throwable {
        boolean bl;
        byte by;
        byte by2;
        short s;
        Object object2;
        String string = method.getName();
        if (string.equals("hashCode")) {
            return new Integer(System.identityHashCode(object));
        }
        if (string.equals("equals")) {
            return objectArray != null && objectArray.length == 1 && objectArray[0] == object ? Boolean.TRUE : Boolean.FALSE;
        }
        if (string.equals("toString")) {
            return "MIBDash clock";
        }
        if (string.equals("updateClockDate") && objectArray != null && objectArray.length > 0 && objectArray[0] != null) {
            try {
                object2 = objectArray[0];
                s = object2.getClass().getField("year").getShort(object2);
                by2 = object2.getClass().getField("month").getByte(object2);
                by = object2.getClass().getField("day").getByte(object2);
                if (s >= 2020 && s < 2100 && by2 >= 1 && by2 <= 12 && by >= 1 && by <= 31) {
                    bl = baseDay < 0;
                    int n = MmiClock.minutes();
                    daySec = n < 0 ? 0 : n * 60;
                    dayAt = System.currentTimeMillis();
                    baseDay = MmiClock.days(s, by2, by);
                    if (bl) {
                        Menu.log(new StringBuffer("mmi clock: MMI date ").append(by).append('.').append(by2).append('.').append(s).toString());
                    }
                }
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        if (string.equals("updateClockTime") && objectArray != null && objectArray.length > 0 && objectArray[0] != null) {
            try {
                object2 = objectArray[0];
                s = object2.getClass().getField("hours").getByte(object2);
                by2 = object2.getClass().getField("minutes").getByte(object2);
                by = object2.getClass().getField("seconds").getByte(object2);
                if (s >= 0 && s < 24 && by2 >= 0 && by2 < 60 && by >= 0 && by < 60) {
                    bl = baseSec < 0;
                    baseAt = System.currentTimeMillis();
                    baseSec = s * 3600 + by2 * 60 + by;
                    if (bl) {
                        Menu.log(new StringBuffer("mmi clock: MMI time ").append(s).append(':').append(by2 < 10 ? "0" : "").append(by2).toString());
                    }
                }
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        return null;
    }

    private static Class find(Class clazz, String string) {
        while (clazz != null) {
            Class<?>[] classArray = clazz.getInterfaces();
            for (int i = 0; i < classArray.length; ++i) {
                if (classArray[i].getName().equals(string)) {
                    return classArray[i];
                }
                Class clazz2 = MmiClock.find(classArray[i], string);
                if (clazz2 == null) continue;
                return clazz2;
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    static {
        baseDay = -1;
    }
}

