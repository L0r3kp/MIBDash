package local.mibdash;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

final class Tiles {
    static final String FILE = Root.f("/mnt/persist/mibdash/tiles.txt");
    static final int NONE = Integer.MIN_VALUE;
    static final int MAX = 7;
    static final int BIG = 3;
    static final int ENGINE = 0;
    static final int DPF = 1;
    static final int BATT = 2;
    static final String[] CARD_KEY = new String[]{"engine", "dpf", "batt"};
    static final String[] CARD_PL = new String[]{"Silnik", "DPF", "Akumulator"};
    static final String[] CARD_EN = new String[]{"Engine", "DPF", "Battery"};
    static final int P_OIL = 0;
    static final int P_COOL = 1;
    static final int P_GBX = 2;
    static final int P_BST = 3;
    static final int P_RPM = 4;
    static final int P_AIR = 5;
    static final int P_VOLT = 6;
    static final int P_SPD = 7;
    static final int P_FUEL = 8;
    static final int P_SOOTC = 9;
    static final int P_SOOTS = 10;
    static final int P_DPFKM = 11;
    static final int P_FILL = 12;
    static final int P_DPFDP = 13;
    static final int P_EGT1 = 14;
    static final int P_EGT2 = 15;
    static final int P_GSYS = 16;
    static final int P_GBATT = 17;
    static final int P_GALTSET = 18;
    static final int P_GCUR = 19;
    static final int P_GALT = 20;
    static final int P_GSOC = 21;
    static final int P_GCOND = 22;
    static final int P_GRES = 23;
    static final int P_GBAL = 24;
    static final int P_OILMM = 25;
    static final int P_TANK = 26;
    static final int P_SCRL = 27;
    static final int COUNT = 28;
    static final String[] KEY = new String[]{"oil", "cool", "gbx", "bst", "rpm", "air", "volt", "spd", "fuel", "sootc", "soots", "dpfkm", "fill", "dpfdp", "egt1", "egt2", "gsys", "gbatt", "galtset", "gcur", "galt", "gsoc", "gcond", "gres", "gbal", "oilmm", "tank", "scrl"};
    static final String[] PL = new String[]{"OLEJ SILNIKA", "P\u0141YN CH\u0141ODZ\u0104CY", "OLEJ SKRZYNI", "DO\u0141ADOWANIE", "OBROTY", "PRZED/ZA IC", "NAPI\u0118CIE", "PR\u0118DKO\u015a\u0106", "SPALANIE", "SADZA OBLICZONA", "SADZA ZMIERZONA", "OD WYPALANIA", "ZAPE\u0141NIENIE DPF", "R\u00d3\u017bNICA CI\u015aNIE\u0143", "TEMP. PRZED DPF", "TEMP. ZA DPF", "NAPI\u0118CIE SYSTEMU", "NAPI\u0118CIE AKUMULATORA", "NAPI\u0118CIE ALTERNATORA", "NAT\u0118\u017bENIE SYSTEMU", "NAT\u0118\u017bENIE ALTERNATORA", "NA\u0141ADOWANIE", "KONDYCJA", "KONDYCJA RAW", "BILANS JAZDY", "POZIOM OLEJU", "PALIWO", "ADBLUE"};
    static final String[] EN = new String[]{"ENGINE OIL", "COOLANT", "GEARBOX OIL", "BOOST", "ENGINE RPM", "PRE/POST IC", "VOLTAGE", "SPEED", "CONSUMPTION", "SOOT CALCULATED", "SOOT MEASURED", "SINCE REGEN", "DPF LOAD", "PRESSURE DIFF.", "TEMP. BEFORE DPF", "TEMP. AFTER DPF", "SYSTEM VOLTAGE", "BATTERY VOLTAGE", "ALTERNATOR VOLTAGE", "SYSTEM CURRENT", "ALTERNATOR CURRENT", "CHARGE", "CONDITION", "CONDITION RAW", "DRIVE BALANCE", "OIL LEVEL", "FUEL", "ADBLUE"};
    static final String[] UNIT = new String[]{"\u00b0C", "\u00b0C", "\u00b0C", "bar", "/min", "\u00b0C", "V", "km/h", "l/h", "g", "g", "km", "%", "mbar", "\u00b0C", "\u00b0C", "V", "V", "V", "A", "A", "%", "%", "mOhm", "Ah", "mm", "l", "%"};
    static final int[] GROUP = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3};
    static final String[] GROUP_PL = new String[]{"SILNIK", "DPF", "AKUMULATOR", "SERWIS"};
    static final String[] GROUP_EN = new String[]{"ENGINE", "DPF", "BATTERY", "SERVICE"};
    static final int[] MM = new int[]{0, 1, 2, 3, 4, 5, 6, -1, 17, 7, 8, -1, -1, 9, 10, 11, 12, 13, 14, 15, 16, -1, -1, -1, -1, -1, -1, -1};
    static final int[] SCALE = new int[]{1, 1, 1, 10, 1, 1, 100, 1, 10, 10, 10, 1, 1, 1, 1, 1, 100, 100, 100, 10, 10, 1, 1, 10, 10, 100, 1, 1};
    static final int[] DEC = new int[]{0, 0, 0, 1, 0, 0, 1, 0, 1, 1, 1, 0, 0, 0, 0, 0, 1, 2, 1, 1, 1, 0, 0, 1, 1, 2, 0, 0};
    private static final int[][] DEFAULT = new int[][]{{0, 1, 2, 3, 4, 5, 6}, {9, 10, 11, 13, 14, 15}, {16, 17, 18, 19, 20}};
    private static final Object T = new Object();
    private static int[][] cards;
    private static int version;
    private static boolean loaded;
    static final int X0 = 163;
    static final int TW = 150;
    static final int GAP = 12;
    static final int STRIP_W = 474;
    static final int CELL = 118;

    private Tiles() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int version() {
        Object object = T;
        synchronized (object) {
            Tiles.load();
            return version;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int[] get(int n) {
        Object object = T;
        synchronized (object) {
            Tiles.load();
            int[] nArray = cards[n];
            int[] nArray2 = new int[nArray.length];
            System.arraycopy(nArray, 0, nArray2, 0, nArray.length);
            return nArray2;
        }
    }

    static int[] shown(int n) {
        int[] nArray = Tiles.get(n);
        if (!Car.manual()) {
            return nArray;
        }
        int n2 = 0;
        for (int i = 0; i < nArray.length; ++i) {
            if (nArray[i] == 2) continue;
            ++n2;
        }
        if (n2 == nArray.length || n2 == 0) {
            return nArray;
        }
        int[] nArray2 = new int[n2];
        int n3 = 0;
        for (int i = 0; i < nArray.length; ++i) {
            if (nArray[i] == 2) continue;
            nArray2[n3++] = nArray[i];
        }
        return nArray2;
    }

    static boolean isDefault(int n) {
        int[] nArray;
        int[] nArray2 = Tiles.get(n);
        if (nArray2.length != (nArray = DEFAULT[n]).length) {
            return false;
        }
        for (int i = 0; i < nArray2.length; ++i) {
            if (nArray2[i] == nArray[i]) continue;
            return false;
        }
        return true;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void set(int n, int n2, int n3) {
        Object object = T;
        synchronized (object) {
            int n4;
            Tiles.load();
            int[] nArray = cards[n];
            int n5 = -1;
            for (n4 = 0; n4 < nArray.length; ++n4) {
                if (nArray[n4] != n3) continue;
                n5 = n4;
            }
            if (n2 >= nArray.length) {
                if (n5 >= 0 || nArray.length >= 7) {
                    return;
                }
                int[] nArray2 = new int[nArray.length + 1];
                System.arraycopy(nArray, 0, nArray2, 0, nArray.length);
                nArray2[nArray.length] = n3;
                Tiles.cards[n] = nArray2;
            } else if (n5 >= 0) {
                n4 = nArray[n2];
                nArray[n2] = n3;
                nArray[n5] = n4;
            } else {
                nArray[n2] = n3;
            }
            Tiles.changed();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void hide(int n, int n2) {
        Object object = T;
        synchronized (object) {
            Tiles.load();
            int[] nArray = cards[n];
            if (nArray.length <= 1 || n2 < 0 || n2 >= nArray.length) {
                return;
            }
            int[] nArray2 = new int[nArray.length - 1];
            int n3 = 0;
            for (int i = 0; i < nArray.length; ++i) {
                if (i == n2) continue;
                nArray2[n3++] = nArray[i];
            }
            Tiles.cards[n] = nArray2;
            Tiles.changed();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void reset(int n) {
        Object object = T;
        synchronized (object) {
            Tiles.load();
            Tiles.cards[n] = Tiles.copy(DEFAULT[n]);
            Tiles.changed();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void resetAll() {
        Object object = T;
        synchronized (object) {
            Tiles.load();
            for (int i = 0; i < DEFAULT.length; ++i) {
                Tiles.cards[i] = Tiles.copy(DEFAULT[i]);
            }
            Tiles.changed();
        }
    }

    private static int[] copy(int[] nArray) {
        int[] nArray2 = new int[nArray.length];
        System.arraycopy(nArray, 0, nArray2, 0, nArray.length);
        return nArray2;
    }

    private static void changed() {
        ++version;
        Tiles.save();
        Menu.log(new StringBuffer("tiles: ").append(Tiles.line(0)).append(" / ").append(Tiles.line(1)).append(" / ").append(Tiles.line(2)).toString());
    }

    private static String line(int n) {
        StringBuffer stringBuffer = new StringBuffer(CARD_KEY[n]).append('=');
        int[] nArray = cards[n];
        for (int i = 0; i < nArray.length; ++i) {
            if (i > 0) {
                stringBuffer.append(',');
            }
            stringBuffer.append(KEY[nArray[i]]);
        }
        return stringBuffer.toString();
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        cards = new int[DEFAULT.length][];
        for (int i = 0; i < DEFAULT.length; ++i) {
            Tiles.cards[i] = Tiles.copy(DEFAULT[i]);
        }
        try {
            int n;
            int n2;
            File file = new File(FILE);
            if (!file.exists()) {
                return;
            }
            FileInputStream fileInputStream = new FileInputStream(file);
            byte[] byArray = new byte[(int)file.length()];
            for (n = 0; n < byArray.length && (n2 = fileInputStream.read(byArray, n, byArray.length - n)) > 0; n += n2) {
            }
            fileInputStream.close();
            String[] stringArray = Tiles.split(new String(byArray, 0, n, "UTF8"), '\n');
            for (int i = 0; i < stringArray.length; ++i) {
                String string = stringArray[i].trim();
                int n3 = string.indexOf(61);
                if (n3 <= 0) continue;
                int n4 = -1;
                for (int j = 0; j < CARD_KEY.length; ++j) {
                    if (!CARD_KEY[j].equals(string.substring(0, n3))) continue;
                    n4 = j;
                }
                if (n4 < 0) continue;
                String[] stringArray2 = Tiles.split(string.substring(n3 + 1), ',');
                int[] nArray = new int[7];
                int n5 = 0;
                for (int j = 0; j < stringArray2.length && n5 < 7; ++j) {
                    int n6 = Tiles.index(stringArray2[j].trim());
                    boolean bl = false;
                    for (int k = 0; k < n5; ++k) {
                        bl |= nArray[k] == n6;
                    }
                    if (n6 < 0 || bl) continue;
                    nArray[n5++] = n6;
                }
                if (n5 <= 0) continue;
                int[] nArray2 = new int[n5];
                System.arraycopy(nArray, 0, nArray2, 0, n5);
                Tiles.cards[n4] = nArray2;
            }
        }
        catch (Throwable throwable) {
            for (int i = 0; i < DEFAULT.length; ++i) {
                Tiles.cards[i] = Tiles.copy(DEFAULT[i]);
            }
            Menu.log(new StringBuffer("tiles: file not read, default layout: ").append(throwable).toString());
        }
    }

    private static int index(String string) {
        for (int i = 0; i < KEY.length; ++i) {
            if (!KEY[i].equals(string)) continue;
            return i;
        }
        return -1;
    }

    private static void save() {
        try {
            StringBuffer stringBuffer = new StringBuffer();
            for (int i = 0; i < cards.length; ++i) {
                stringBuffer.append(Tiles.line(i)).append('\n');
            }
            FileOutputStream fileOutputStream = new FileOutputStream(FILE);
            fileOutputStream.write(stringBuffer.toString().getBytes("UTF8"));
            fileOutputStream.close();
        }
        catch (Throwable throwable) {
            Menu.log(new StringBuffer("tiles: could not save: ").append(throwable).toString());
        }
    }

    static int bigBottom(int n) {
        return n == 1 ? 136 : 178;
    }

    static int[][] rects(int n, int n2) {
        int n3;
        int n4;
        int n5 = n2 < 3 ? n2 : 3;
        int n6 = n2 - n5;
        int[][] nArrayArray = new int[n2][];
        int n7 = 163 + (3 - n5) * 162 / 2;
        for (n4 = 0; n4 < n5; ++n4) {
            n3 = n7 + n4 * 162;
            nArrayArray[n4] = new int[]{n3, 54, n3 + 150, Tiles.bigBottom(n), 1};
        }
        if (n6 > 0) {
            n4 = n6 >= 4 ? 118 : 158;
            n3 = 400 - n6 * n4 / 2;
            for (int i = 0; i < n6; ++i) {
                int n8 = n3 + i * n4;
                nArrayArray[n5 + i] = new int[]{n8, 182, n8 + n4, 232, 0};
            }
        }
        return nArrayArray;
    }

    static int raw(int n) {
        switch (n) {
            case 0: {
                return Obd.get(0);
            }
            case 1: {
                return Obd.get(1);
            }
            case 2: {
                return Obd.get(2);
            }
            case 3: {
                return Obd.get(3);
            }
            case 4: {
                return Obd.get(4);
            }
            case 5: {
                return Obd.get(20);
            }
            case 6: {
                return Obd.get(18);
            }
            case 7: {
                return Obd.get(5);
            }
            case 8: {
                return Obd.get(21);
            }
            case 9: {
                return Obd.get(6);
            }
            case 10: {
                return Obd.get(7);
            }
            case 11: {
                return Obd.get(8);
            }
            case 12: {
                return Obd.get(9);
            }
            case 13: {
                return Obd.get(12);
            }
            case 14: {
                return Obd.get(13);
            }
            case 15: {
                return Obd.get(15);
            }
            case 16: {
                int n2 = GW.sys();
                if (n2 == Integer.MIN_VALUE) {
                    int n3 = Obd.get(24);
                    return n3 == Integer.MIN_VALUE ? Integer.MIN_VALUE : n3 * 10;
                }
                return n2;
            }
            case 17: {
                return GW.batt();
            }
            case 18: {
                return GW.altSet();
            }
            case 19: {
                return GW.current();
            }
            case 20: {
                return GW.altCurrent();
            }
            case 21: {
                return GW.soc();
            }
            case 22: {
                return GW.condition();
            }
            case 23: {
                return GW.resistance();
            }
            case 24: {
                return GW.balance();
            }
            case 25: {
                int n4 = Obd.get(41);
                return n4 == Integer.MIN_VALUE ? Integer.MIN_VALUE : (n4 * 4 + 5) / 10;
            }
            case 26: {
                return MmiCar.tankL();
            }
            case 27: {
                return MmiCar.scrPct();
            }
        }
        return Integer.MIN_VALUE;
    }

    static String text(int n) {
        return Tiles.fmt(Tiles.raw(n), SCALE[n], DEC[n]);
    }

    static String fmt(int n, int n2, int n3) {
        if (n == Integer.MIN_VALUE) {
            return "--";
        }
        if (n2 == 1) {
            return String.valueOf(n);
        }
        if (n2 == 100 && n3 == 1) {
            n = n >= 0 ? (n + 5) / 10 : -((-n + 5) / 10);
            n2 = 10;
        }
        int n4 = n < 0 ? -n : n;
        StringBuffer stringBuffer = new StringBuffer(8);
        if (n < 0) {
            stringBuffer.append('-');
        }
        stringBuffer.append(n4 / n2).append('.');
        int n5 = n4 % n2;
        if (n2 == 100 && n5 < 10) {
            stringBuffer.append('0');
        }
        stringBuffer.append(n5);
        return stringBuffer.toString();
    }

    static boolean temperature(int n) {
        return n == 0 || n == 1 || n == 2 || n == 14 || n == 15;
    }

    static String small(int n, boolean bl) {
        if (n == 5) {
            return bl ? "PRE/POST IC" : "PRZED/ZA IC";
        }
        return bl ? EN[n] : PL[n];
    }

    static String label(int n, boolean bl) {
        return bl ? EN[n] : PL[n];
    }

    /* Splits at c (1.0.2: here, so the cluster part needs no MmiSettings). */
    static String[] split(String string, char c) {
        int n = 1;
        for (int i = 0; i < string.length(); ++i) {
            if (string.charAt(i) != c) continue;
            ++n;
        }
        String[] stringArray = new String[n];
        int n2 = 0;
        int n3 = 0;
        for (int i = 0; i <= string.length(); ++i) {
            if (i != string.length() && string.charAt(i) != c) continue;
            stringArray[n2++] = string.substring(n3, i);
            n3 = i + 1;
        }
        return stringArray;
    }
}
