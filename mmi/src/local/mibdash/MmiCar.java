package local.mibdash;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.Hashtable;
import java.util.Vector;

final class MmiCar
implements InvocationHandler {
    static final int NONE = Integer.MIN_VALUE;
    private static final String[][] IFC = new String[][]{{"org.dsi.ifc.carkombi.DSICarKombi", "org.dsi.ifc.carkombi.DSICarKombiListener"}, {"org.dsi.ifc.carvehiclestates.DSICarVehicleStates", "org.dsi.ifc.carvehiclestates.DSICarVehicleStatesListener"}};
    private static final String[][] ATTRS = new String[][]{{"ATTR_SIASERVICEDATA", "ATTR_SIAOILINSPECTION", "ATTR_SIADAILYAVERAGEMILEAGE", "ATTR_BCCURRENTRANGE1", "ATTR_BCTOTALDISTANCE", "ATTR_BCTANKLEVEL1"}, {"ATTR_OILLEVELDATA", "ATTR_DYNAMICVEHICLEINFOSCR"}};
    static volatile int tank = Integer.MIN_VALUE;
    static volatile int range = Integer.MIN_VALUE;
    static volatile int odo = Integer.MIN_VALUE;
    static volatile int svcKm = Integer.MIN_VALUE;
    static volatile int svcDays = Integer.MIN_VALUE;
    static volatile int oilKm = Integer.MIN_VALUE;
    static volatile int oilDays = Integer.MIN_VALUE;
    static volatile int daily = Integer.MIN_VALUE;
    static volatile int oilLevel = Integer.MIN_VALUE;
    static volatile int oilWarn = Integer.MIN_VALUE;
    static volatile int oilRefill = Integer.MIN_VALUE;
    static volatile int oilRefillUnit = Integer.MIN_VALUE;
    static volatile int scrRange = Integer.MIN_VALUE;
    static volatile int scrLevel = Integer.MIN_VALUE;
    static volatile int scrStatus = Integer.MIN_VALUE;
    static volatile int scrTank = Integer.MIN_VALUE;
    static volatile int version;
    static final int W_MIN = 0;
    static final int W_UNDER = 1;
    static final int W_OVER = 2;
    static final int W_SENSOR = 3;
    static final int W_OK = 4;
    static final int W_CHECK = 5;
    static final int W_TILT = 6;
    static final int W_HOT = 7;
    static final int W_RUNNING = 8;
    static final int W_NOTDEF = 9;
    static final int W_NA = 10;
    static final int W_ERROR = 11;
    private static final boolean[] started;
    private static long triedAt;
    private static int tries;
    private static final Object[] keep;
    private static final Vector extra;
    private static final Hashtable logged;
    private static volatile int lastOdo;

    private MmiCar() {
    }

    static void service(long l) {
        int n;
        boolean bl = true;
        for (n = 0; n < started.length; ++n) {
            bl = bl && started[n];
        }
        if (bl || tries >= 10 || triedAt != 0L && l - triedAt < 20000L && l >= triedAt) {
            return;
        }
        triedAt = l;
        ++tries;
        for (n = 0; n < IFC.length; ++n) {
            if (started[n]) continue;
            try {
                MmiCar.listen(n);
                continue;
            }
            catch (Throwable throwable) {
                if (tries < 10) continue;
                Menu.log(new StringBuffer("mmi car: ").append(IFC[n][0]).append(" not available: ").append(throwable).toString());
            }
        }
    }

    private static void listen(int n) throws Throwable {
        int n2;
        Object object = Bt.framework();
        if (object == null) {
            return;
        }
        Object object2 = object.getClass().getMethod("getBundleCxt", new Class[0]).invoke(object, new Object[0]);
        Method method = object2.getClass().getMethod("getServiceReferences", Class.forName("java.lang.String"), Class.forName("java.lang.String"));
        method.setAccessible(true);
        Object[] objectArray = (Object[])method.invoke(object2, IFC[n][0], null);
        if (objectArray == null || objectArray.length == 0) {
            return;
        }
        Method method2 = null;
        Method[] methodArray = object2.getClass().getMethods();
        for (n2 = 0; n2 < methodArray.length; ++n2) {
            if (!methodArray[n2].getName().equals("getService") || methodArray[n2].getParameterTypes().length != 1) continue;
            method2 = methodArray[n2];
        }
        if (method2 == null) {
            return;
        }
        method2.setAccessible(true);
        for (n2 = 0; n2 < objectArray.length && n2 < 3; ++n2) {
            Class clazz;
            Object object3 = method2.invoke(object2, objectArray[n2]);
            Class clazz2 = clazz = object3 == null ? null : MmiCar.find(object3.getClass(), IFC[n][0]);
            if (clazz == null) continue;
            ClassLoader classLoader = clazz.getClassLoader();
            Class<?> clazz3 = classLoader == null ? Class.forName(IFC[n][1]) : classLoader.loadClass(IFC[n][1]);
            Object object4 = Proxy.newProxyInstance(clazz3.getClassLoader(), new Class[]{clazz3}, (InvocationHandler)new MmiCar());
            int n3 = 0;
            int[] nArray = new int[ATTRS[n].length];
            for (int i = 0; i < ATTRS[n].length; ++i) {
                try {
                    nArray[n3] = clazz.getField(ATTRS[n][i]).getInt(null);
                    ++n3;
                    continue;
                }
                catch (Throwable throwable) {
                    // empty catch block
                }
            }
            int[] nArray2 = new int[n3];
            System.arraycopy(nArray, 0, nArray2, 0, n3);
            Method method3 = null;
            Method[] methodArray2 = clazz.getMethods();
            for (int i = 0; i < methodArray2.length; ++i) {
                Class<?>[] classArray = methodArray2[i].getParameterTypes();
                if (!methodArray2[i].getName().equals("setNotification") || classArray.length != 2 || !classArray[0].getName().equals("[I")) continue;
                method3 = methodArray2[i];
            }
            if (method3 == null) continue;
            method3.setAccessible(true);
            method3.invoke(object3, nArray2, object4);
            if (n2 == 0) {
                MmiCar.keep[n] = object4;
            } else {
                extra.addElement(object4);
            }
            MmiCar.started[n] = true;
        }
        if (!started[n]) {
            return;
        }
        Menu.log(new StringBuffer("mmi car: ").append(objectArray.length).append(objectArray.length == 1 ? " instance of " : " instances of ").append(IFC[n][0].substring(IFC[n][0].lastIndexOf(46) + 1)).toString());
        Menu.log(new StringBuffer("mmi car: listening to ").append(IFC[n][0].substring(IFC[n][0].lastIndexOf(46) + 1)).toString());
    }

    public Object invoke(Object object, Method method, Object[] objectArray) throws Throwable {
        String string = method.getName();
        if (string.equals("hashCode")) {
            return new Integer(System.identityHashCode(object));
        }
        if (string.equals("equals")) {
            return objectArray != null && objectArray.length == 1 && objectArray[0] == object ? Boolean.TRUE : Boolean.FALSE;
        }
        if (string.equals("toString")) {
            return "MIBDash car data";
        }
        if (!string.startsWith("update") || objectArray == null || objectArray.length == 0) {
            return null;
        }
        try {
            MmiCar.take(string, objectArray);
        }
        catch (Throwable throwable) {
            MmiCar.logOnce(string, new StringBuffer("error ").append(throwable).toString());
        }
        return null;
    }

    private static void take(String string, Object[] objectArray) throws Throwable {
        Object object = objectArray[0];
        if (string.equals("updateSIADailyAverageMileage")) {
            int n = (Integer)objectArray[0];
            daily = n > 0 ? n : Integer.MIN_VALUE;
            MmiCar.logOnce(string, MmiCar.describe(objectArray));
        } else {
            if (object == null) {
                return;
            }
            if (string.equals("updateSIAServiceData")) {
                svcKm = MmiCar.km(MmiCar.geti(object, "distance"), MmiCar.geti(object, "distanceUnit"));
                svcDays = MmiCar.geti(object, "time");
                MmiCar.logOnce(string, MmiCar.dump(object));
            } else if (string.equals("updateSIAOilInspection")) {
                oilKm = MmiCar.km(MmiCar.geti(object, "distance"), MmiCar.geti(object, "distanceUnit"));
                oilDays = MmiCar.geti(object, "time");
                MmiCar.logOnce(string, MmiCar.dump(object));
            } else if (string.equals("updateBCCurrentRange1")) {
                range = MmiCar.km(MmiCar.geti(object, "currentRangeValue"), MmiCar.geti(object, "currentRangeUnit"));
                MmiCar.logOnce(string, MmiCar.dump(object));
            } else if (string.equals("updateBCTotalDistance")) {
                double d = object.getClass().getField("distanceValue").getDouble(object);
                odo = MmiCar.km((int)d, MmiCar.geti(object, "distanceUnit"));
                MmiCar.logOnce(string, MmiCar.dump(object));
            } else if (string.equals("updateBCTankLevel1")) {
                tank = MmiCar.geti(object, "tankLevelValue");
                MmiCar.logOnce(string, MmiCar.dump(object));
            } else if (string.equals("updateOilLevelData")) {
                oilLevel = MmiCar.geti(object, "level");
                oilWarn = MmiCar.geti(object, "warnings");
                Object object2 = object.getClass().getField("refillVolume").get(object);
                if (object2 != null) {
                    oilRefill = MmiCar.geti(object2, "value");
                    oilRefillUnit = MmiCar.geti(object2, "unit");
                }
                MmiCar.logOnce(string, new StringBuffer(MmiCar.dump(object)).append(object2 == null ? "" : " refill ").append(object2 == null ? "" : MmiCar.dump(object2)).toString());
            } else if (string.equals("updateDynamicVehicleInfoSCR")) {
                scrRange = MmiCar.km(MmiCar.geti(object, "range"), MmiCar.geti(object, "rangeUnit"));
                scrLevel = object.getClass().getField("level").getByte(object) & 0xFF;
                scrStatus = MmiCar.geti(object, "status");
                scrTank = (int)(object.getClass().getField("tankVolume").getFloat(object) * 10.0f);
                MmiCar.logOnce(string, MmiCar.dump(object));
            } else {
                return;
            }
        }
        ++version;
    }

    static int tankL() {
        int n = tank;
        if (n != Integer.MIN_VALUE) {
            return n;
        }
        int n2 = Obd.get(43);
        return n2 == Integer.MIN_VALUE ? Integer.MIN_VALUE : (n2 + 50) / 100;
    }

    static int scrPct() {
        int n = scrLevel;
        if (n != Integer.MIN_VALUE) {
            return n;
        }
        int n2 = Obd.get(45);
        return n2 == Integer.MIN_VALUE ? Integer.MIN_VALUE : n2;
    }

    static int scrRangeKm() {
        int n = scrRange;
        if (n != Integer.MIN_VALUE) {
            return n;
        }
        int n2 = Obd.get(44);
        return n2 == Integer.MIN_VALUE ? Integer.MIN_VALUE : n2;
    }

    static int odoKm() {
        int n = odo;
        if (n != Integer.MIN_VALUE) {
            return n;
        }
        int n2 = Obd.get(46);
        return n2 == Integer.MIN_VALUE ? lastOdo : (lastOdo = n2);
    }

    static int dipLevel() {
        int n = oilLevel;
        int n2 = oilWarn;
        if (n == Integer.MIN_VALUE || n2 != 4 && n2 != 1 && n2 != 2 && n2 != 0 && n2 != 5) {
            return Integer.MIN_VALUE;
        }
        return n > 10 ? n : n * 100 / 8;
    }

    private static int km(int n, int n2) {
        return n2 == 1 ? (int)((long)n * 1609L / 1000L) : n;
    }

    private static int geti(Object object, String string) throws Throwable {
        return object.getClass().getField(string).getInt(object);
    }

    private static String dump(Object object) {
        StringBuffer stringBuffer = new StringBuffer();
        Field[] fieldArray = object.getClass().getFields();
        for (int i = 0; i < fieldArray.length; ++i) {
            if (Modifier.isStatic(fieldArray[i].getModifiers())) continue;
            try {
                stringBuffer.append(fieldArray[i].getName()).append('=').append(String.valueOf(fieldArray[i].get(object))).append(' ');
                continue;
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        return stringBuffer.toString();
    }

    private static String describe(Object[] objectArray) {
        StringBuffer stringBuffer = new StringBuffer();
        for (int i = 0; i < objectArray.length; ++i) {
            stringBuffer.append(String.valueOf(objectArray[i])).append(' ');
        }
        return stringBuffer.toString();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void logOnce(String string, String string2) {
        Hashtable hashtable = logged;
        synchronized (hashtable) {
            if (logged.get(string) != null) {
                return;
            }
            logged.put(string, string);
        }
        Menu.log(new StringBuffer("mmi car: ").append(string).append(": ").append(string2).toString());
    }

    private static Class find(Class clazz, String string) {
        while (clazz != null) {
            Class<?>[] classArray = clazz.getInterfaces();
            for (int i = 0; i < classArray.length; ++i) {
                if (classArray[i].getName().equals(string)) {
                    return classArray[i];
                }
                Class clazz2 = MmiCar.find(classArray[i], string);
                if (clazz2 == null) continue;
                return clazz2;
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    static {
        started = new boolean[IFC.length];
        keep = new Object[IFC.length];
        extra = new Vector();
        logged = new Hashtable();
        lastOdo = Integer.MIN_VALUE;
    }
}

