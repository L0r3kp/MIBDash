package local.mibdash;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;

final class Dtc {
    static final int MODULES = 5;
    static final int MAX = 24;
    static final String TEXTS = Root.f("/mnt/persist/mibdash/dtc.txt");
    static final int UNKNOWN = 0;
    static final int OK = 1;
    static final int NO_RESPONSE = 2;
    static final int ERROR = 3;
    static final int READING = 4;
    static final int CLR_NONE = 0;
    static final int CLR_RUNNING = 1;
    static final int CLR_OK = 2;
    static final int CLR_BLOCKED = 3;
    static final int CLR_PARTIAL = 4;
    static final int CLR_COND = 5;
    static final int K_SAE = 0;
    static final int K_VAG = 1;
    static final int K_OBD3 = 2;
    static final int K_OBD7 = 3;
    private static final Object D = new Object();
    private static final int[] state = new int[5];
    private static final int[] count = new int[5];
    private static final int[][] code = new int[5][24];
    private static final int[][] status = new int[5][24];
    private static final int[][] kind = new int[5][24];
    private static final int[] fmt = new int[5];
    private static boolean reading;
    private static boolean everRead;
    private static int clear;
    private static int clearFail;
    private static int version;
    private static long askedAt;
    private static int[] descKey;
    private static String[][] descText;
    private static int clearOnly;
    private static final int[] FTB;
    private static final String[][] FTB_TEXT;

    private Dtc() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int version() {
        Object object = D;
        synchronized (object) {
            return version;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void read() {
        Object object = D;
        synchronized (object) {
            if (reading || clear == 1) {
                return;
            }
            reading = true;
            askedAt = System.currentTimeMillis();
            for (int i = 0; i < 5; ++i) {
                Dtc.state[i] = 4;
            }
            ++version;
        }
        if (!Obd.sendToEsp("DTC READ")) {
            Dtc.failed();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void clearModule(int n) {
        Object object = D;
        synchronized (object) {
            if (reading || clear == 1 || n < 0 || n >= 5) {
                return;
            }
            clear = 1;
            clearOnly = n;
            askedAt = System.currentTimeMillis();
            ++version;
        }
        if (!Obd.sendToEsp("DTC CLEAR ".concat(String.valueOf(n)))) {
            Dtc.failed();
        }
    }

    static boolean oneModuleClear() {
        String string = Obd.espVersion();
        if (string == null) {
            return false;
        }
        if (string.startsWith("1.0.2-beta")) {
            int n = 0;
            for (int i = 10; i < string.length() && string.charAt(i) >= '0' && string.charAt(i) <= '9'; ++i) {
                n = n * 10 + (string.charAt(i) - 48);
            }
            return n >= 12;
        }
        return !string.equals("1.0") && !string.startsWith("1.0.0") && !string.startsWith("1.0.1") && !string.startsWith("1.0-");
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int clearOnly() {
        Object object = D;
        synchronized (object) {
            return clearOnly;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void clearAll() {
        Object object = D;
        synchronized (object) {
            clearOnly = -1;
            if (reading || clear == 1) {
                return;
            }
            clear = 1;
            askedAt = System.currentTimeMillis();
            ++version;
        }
        if (!Obd.sendToEsp("DTC CLEAR")) {
            Dtc.failed();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void failed() {
        Object object = D;
        synchronized (object) {
            askedAt = 0L;
        }
        Dtc.service(System.currentTimeMillis());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void service(long l) {
        Object object = D;
        synchronized (object) {
            if ((reading || clear == 1) && l - askedAt > 30000L) {
                if (reading) {
                    for (int i = 0; i < 5; ++i) {
                        if (state[i] != 4) continue;
                        Dtc.state[i] = 2;
                    }
                }
                reading = false;
                if (clear == 1) {
                    clear = 4;
                }
                ++version;
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void parse(String string) {
        int n = -1;
        int n2 = -1;
        String string2 = null;
        String string3 = null;
        String string4 = null;
        String string5 = null;
        String string6 = null;
        String string7 = null;
        int n3 = -1;
        int n4 = 0;
        int n5 = string.length();
        while (n4 < n5) {
            String string8;
            int n6;
            while (n4 < n5 && string.charAt(n4) <= ' ') {
                ++n4;
            }
            int n7 = n4;
            while (n4 < n5 && string.charAt(n4) > ' ') {
                ++n4;
            }
            if (n4 == n7 || (n6 = (string8 = string.substring(n7, n4)).indexOf(61)) <= 0) continue;
            String string9 = string8.substring(0, n6);
            String string10 = string8.substring(n6 + 1);
            if (string9.equals("m")) {
                n = Dtc.toInt(string10);
                continue;
            }
            if (string9.equals("c")) {
                n2 = Dtc.toInt(string10);
                continue;
            }
            if (string9.equals("st")) {
                string2 = string10;
                continue;
            }
            if (string9.equals("d")) {
                string3 = string10;
                continue;
            }
            if (string9.equals("done")) {
                string4 = string10;
                continue;
            }
            if (string9.equals("busy")) {
                string5 = string10;
                continue;
            }
            if (string9.equals("f")) {
                n3 = Dtc.toInt(string10);
                continue;
            }
            if (string9.equals("o3")) {
                string6 = string10;
                continue;
            }
            if (!string9.equals("o7")) continue;
            string7 = string10;
        }
        Object object = D;
        synchronized (object) {
            if (string5 != null) {
                if (string5.equals("read")) {
                    reading = true;
                    for (int i = 0; i < 5; ++i) {
                        Dtc.state[i] = 4;
                    }
                } else if (string5.equals("clear")) {
                    clear = 1;
                    clearFail = 0;
                }
                askedAt = System.currentTimeMillis();
            }
            if (n2 >= 0 && n2 < 5 && string2 != null && !string2.equals("ok")) {
                clearFail |= 1 << n2;
            }
            if (n >= 0 && n < 5 && string2 != null) {
                Dtc.count[n] = 0;
                if (string2.equals("ok")) {
                    Dtc.state[n] = 1;
                    Dtc.fmt[n] = n3;
                    if (string3 != null) {
                        Dtc.parseCodes(n, string3, n3 == 0 ? 0 : 1);
                    }
                } else {
                    Dtc.state[n] = string2.equals("nr") ? 2 : 3;
                }
            }
            if (n >= 0 && n < 5 && string2 == null) {
                if (string6 != null) {
                    Dtc.addObd(n, string6, 2);
                }
                if (string7 != null) {
                    Dtc.addObd(n, string7, 3);
                }
            }
            if (string4 != null) {
                if (string4.equals("read")) {
                    reading = false;
                    everRead = true;
                } else if (string4.equals("clear")) {
                    clear = string2 != null && string2.equals("ok") ? 2 : (string2 != null && string2.equals("blocked") ? 3 : (string2 != null && string2.equals("cond") ? 5 : (Car.manual() && clearFail == 2 && clearOnly < 0 ? 2 : 4)));
                }
            }
            ++version;
        }
    }

    private static void parseCodes(int n, String string, int n2) {
        int n3 = 0;
        int n4 = 0;
        while (n4 < string.length() && n3 < 24) {
            int n5 = string.indexOf(44, n4);
            if (n5 < 0) {
                n5 = string.length();
            }
            String string2 = string.substring(n4, n5);
            n4 = n5 + 1;
            int n6 = string2.indexOf(58);
            if (n6 != 6) continue;
            try {
                Dtc.code[n][n3] = Integer.parseInt(string2.substring(0, 6), 16);
                Dtc.status[n][n3] = Integer.parseInt(string2.substring(7), 16);
                Dtc.kind[n][n3] = n2;
                ++n3;
            }
            catch (NumberFormatException numberFormatException) {}
        }
        Dtc.count[n] = n3;
    }

    private static void addObd(int n, String string, int n2) {
        int n3 = 0;
        while (n3 < string.length() && count[n] < 24) {
            int n4;
            int n5;
            int n6 = string.indexOf(44, n3);
            if (n6 < 0) {
                n6 = string.length();
            }
            String string2 = string.substring(n3, n6);
            n3 = n6 + 1;
            if (string2.length() != 4) continue;
            try {
                n5 = Integer.parseInt(string2, 16) << 8;
            }
            catch (NumberFormatException numberFormatException) {
                continue;
            }
            boolean bl = false;
            for (n4 = 0; n4 < count[n]; ++n4) {
                if (kind[n][n4] == 1 || code[n][n4] >> 8 != n5 >> 8) continue;
                bl = true;
                break;
            }
            if (bl) continue;
            n4 = count[n];
            Dtc.code[n][n4] = n5;
            Dtc.status[n][n4] = n2 == 2 ? 8 : 4;
            Dtc.kind[n][n4] = n2;
            Dtc.count[n] = n4 + 1;
        }
    }

    private static int toInt(String string) {
        try {
            return Integer.parseInt(string);
        }
        catch (NumberFormatException numberFormatException) {
            return -1;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int state(int n) {
        Object object = D;
        synchronized (object) {
            return state[n];
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int count(int n) {
        Object object = D;
        synchronized (object) {
            return count[n];
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int code(int n, int n2) {
        Object object = D;
        synchronized (object) {
            return n2 < count[n] ? code[n][n2] : 0;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int status(int n, int n2) {
        Object object = D;
        synchronized (object) {
            return n2 < count[n] ? status[n][n2] : 0;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int kind(int n, int n2) {
        Object object = D;
        synchronized (object) {
            return n2 < count[n] ? kind[n][n2] : 0;
        }
    }

    static String label(int n, int n2) {
        int n3 = Dtc.code(n, n2);
        if (Dtc.kind(n, n2) == 1) {
            return String.valueOf(n3 & 0xFFFFFF);
        }
        return Dtc.name(n3);
    }

    static String describeAt(int n, int n2, int n3) {
        if (Dtc.kind(n, n2) == 1) {
            return null;
        }
        return Dtc.describe(Dtc.code(n, n2), n3);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static boolean reading() {
        Object object = D;
        synchronized (object) {
            return reading;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static boolean everRead() {
        Object object = D;
        synchronized (object) {
            return everRead;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int clearState() {
        Object object = D;
        synchronized (object) {
            return clear;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void clearSeen() {
        Object object = D;
        synchronized (object) {
            if (clear != 1) {
                clear = 0;
                ++version;
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int total() {
        Object object = D;
        synchronized (object) {
            int n = 0;
            for (int i = 0; i < 5; ++i) {
                if (i == 1 && Car.manual()) continue;
                n += count[i];
            }
            return n;
        }
    }

    static String name(int n) {
        int n2 = n >> 16 & 0xFF;
        int n3 = n >> 8 & 0xFF;
        char[] cArray = new char[]{'P', 'C', 'B', 'U'};
        StringBuffer stringBuffer = new StringBuffer(5);
        stringBuffer.append(cArray[n2 >> 6]);
        stringBuffer.append((char)(48 + (n2 >> 4 & 3)));
        stringBuffer.append(Dtc.hex(n2 & 0xF));
        stringBuffer.append(Dtc.hex(n3 >> 4));
        stringBuffer.append(Dtc.hex(n3 & 0xF));
        return stringBuffer.toString();
    }

    static String ftbHex(int n) {
        StringBuffer stringBuffer = new StringBuffer(2);
        stringBuffer.append(Dtc.hex(n >> 4 & 0xF)).append(Dtc.hex(n & 0xF));
        return stringBuffer.toString();
    }

    private static char hex(int n) {
        return (char)(n < 10 ? 48 + n : 65 + n - 10);
    }

    static String describe(int n, int n2) {
        Dtc.loadTexts();
        int n3 = n >> 8 & 0xFFFF;
        int n4 = 0;
        int n5 = descKey.length - 1;
        while (n4 <= n5) {
            int n6 = n4 + n5 >>> 1;
            if (descKey[n6] < n3) {
                n4 = n6 + 1;
                continue;
            }
            if (descKey[n6] > n3) {
                n5 = n6 - 1;
                continue;
            }
            String[] stringArray = descText[n6];
            return n2 < stringArray.length && stringArray[n2].length() > 0 ? stringArray[n2] : stringArray[0];
        }
        return null;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static synchronized void loadTexts() {
        if (descKey != null) {
            return;
        }
        int[] nArray = new int[]{};
        String[][] stringArrayArray = new String[][]{};
        BufferedReader bufferedReader = null;
        try {
            String string;
            bufferedReader = new BufferedReader(new InputStreamReader((InputStream)new FileInputStream(TEXTS), "UTF8"));
            int n = 0;
            nArray = new int[512];
            stringArrayArray = new String[512][];
            while ((string = bufferedReader.readLine()) != null && n < nArray.length) {
                int n2;
                int n3;
                if (string.length() < 7 || string.charAt(0) == '#' || (n3 = string.indexOf(59)) != 5 || (n2 = Dtc.key(string.substring(0, 5))) < 0) continue;
                int n4 = string.indexOf(59, n3 + 1);
                String string2 = n4 < 0 ? string.substring(n3 + 1) : string.substring(n3 + 1, n4);
                String string3 = n4 < 0 ? "" : string.substring(n4 + 1);
                int i;
                for (i = n; i > 0 && nArray[i - 1] > n2; --i) {
                    nArray[i] = nArray[i - 1];
                    stringArrayArray[i] = stringArrayArray[i - 1];
                }
                nArray[i] = n2;
                stringArrayArray[i] = new String[]{string2.trim(), string3.trim()};
                ++n;
            }
            int[] nArray2 = new int[n];
            String[][] stringArrayArray2 = new String[n][];
            System.arraycopy(nArray, 0, nArray2, 0, n);
            System.arraycopy(stringArrayArray, 0, stringArrayArray2, 0, n);
            nArray = nArray2;
            stringArrayArray = stringArrayArray2;
        }
        catch (Throwable throwable) {
            nArray = new int[]{};
            stringArrayArray = new String[][]{};
        }
        finally {
            if (bufferedReader != null) {
                try {
                    bufferedReader.close();
                }
                catch (Throwable throwable) {}
            }
        }
        descText = stringArrayArray;
        descKey = nArray;
    }

    private static int key(String string) {
        String string2 = "PCBU";
        int n = string2.indexOf(string.charAt(0));
        if (n < 0) {
            return -1;
        }
        try {
            int n2 = string.charAt(1) - 48;
            int n3 = Integer.parseInt(string.substring(2), 16);
            if (n2 < 0 || n2 > 3) {
                return -1;
            }
            return n << 14 | n2 << 12 | n3;
        }
        catch (NumberFormatException numberFormatException) {
            return -1;
        }
    }

    static String failureType(int n, int n2) {
        int n3 = n & 0xFF;
        for (int i = 0; i < FTB.length; ++i) {
            if (FTB[i] != n3) continue;
            return FTB_TEXT[n2][i];
        }
        return null;
    }

    static {
        clear = 0;
        clearOnly = -1;
        FTB = new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 31, 33, 34, 35, 36, 38, 39, 40, 41, 47, 49, 65, 66, 68, 69, 70, 71, 73, 75, 81, 84, 85, 97, 98, 99, 100, 104, 113, 114, 115, 116, 119, 120, 121, 122, 123, 129, 130, 131, 132, 133, 134, 135, 136, 146, 147, 148, 150, 151, 152};
        FTB_TEXT = new String[][]{{"brak dodatkowych informacji", "og\u00f3lna usterka elektryczna", "og\u00f3lna usterka sygna\u0142u", "usterka sygna\u0142u PWM / cz\u0119stotliwo\u015bci", "usterka wewn\u0119trzna", "b\u0142\u0105d programowania", "usterka wykryta algorytmem", "usterka mechaniczna", "usterka komunikatu na magistrali", "usterka podzespo\u0142u", "zwarcie do masy", "zwarcie do plusa", "przerwa w obwodzie", "zwarcie do masy lub przerwa", "zwarcie do plusa lub przerwa", "napi\u0119cie poni\u017cej progu", "napi\u0119cie powy\u017cej progu", "pr\u0105d poni\u017cej progu", "pr\u0105d powy\u017cej progu", "rezystancja poni\u017cej progu", "rezystancja powy\u017cej progu", "napi\u0119cie poza zakresem", "przerywany kontakt", "sygna\u0142 za niski", "sygna\u0142 za wysoki", "sygna\u0142 zablokowany nisko", "sygna\u0142 zablokowany wysoko", "sygna\u0142 zmienia si\u0119 za wolno", "sygna\u0142 zmienia si\u0119 za szybko", "b\u0142\u0105d punktu zerowego", "sygna\u0142 nieprawid\u0142owy", "sygna\u0142 niestabilny", "brak sygna\u0142u", "b\u0142\u0105d sumy kontrolnej", "b\u0142\u0105d pami\u0119ci", "b\u0142\u0105d pami\u0119ci danych", "b\u0142\u0105d pami\u0119ci programu", "b\u0142\u0105d pami\u0119ci kalibracji", "b\u0142\u0105d uk\u0142adu nadzoru (watchdog)", "wewn\u0119trzna usterka elektroniki", "przegrzanie", "nie zaprogramowany", "brak kalibracji", "nie skonfigurowany", "b\u0142\u0105d obliczenia sygna\u0142u", "b\u0142\u0105d por\u00f3wnania sygna\u0142\u00f3w", "przekroczony czas ochrony obwodu", "sygna\u0142 niewiarygodny", "informacja o zdarzeniu", "element wykonawczy zablokowany", "zablokowany w pozycji otwartej", "zablokowany w pozycji zamkni\u0119tej", "po\u015blizg elementu wykonawczego", "nie osi\u0105ga zadanej pozycji", "b\u0142\u0119dne ustawienie / regulacja", "usterka po\u0142\u0105czenia mechanicznego", "wyciek p\u0142ynu / uszczelnienia", "za niski poziom p\u0142ynu", "nieprawid\u0142owe dane z magistrali", "b\u0142\u0119dny licznik komunikat\u00f3w", "b\u0142\u0119dna suma kontrolna komunikatu", "sygna\u0142 poni\u017cej dopuszczalnego zakresu", "sygna\u0142 powy\u017cej dopuszczalnego zakresu", "nieprawid\u0142owa warto\u015b\u0107 sygna\u0142u", "brak komunikatu", "magistrala wy\u0142\u0105czona (bus off)", "nieprawid\u0142owe dzia\u0142anie", "brak dzia\u0142ania", "nieoczekiwane dzia\u0142anie", "wewn\u0119trzna usterka podzespo\u0142u", "dzia\u0142anie zablokowane", "przegrzanie podzespo\u0142u"}, {"no additional information", "general electrical failure", "general signal failure", "PWM / frequency signal failure", "system internal failure", "programming failure", "algorithm based failure", "mechanical failure", "bus signal / message failure", "component failure", "short to ground", "short to battery", "circuit open", "short to ground or open", "short to battery or open", "voltage below threshold", "voltage above threshold", "current below threshold", "current above threshold", "resistance below threshold", "resistance above threshold", "voltage out of range", "circuit intermittent", "signal amplitude too low", "signal amplitude too high", "signal stuck low", "signal stuck high", "signal changes too slowly", "signal changes too fast", "zero adjustment failure", "signal invalid", "signal erratic", "no signal", "checksum failure", "memory failure", "data memory failure", "program memory failure", "calibration memory failure", "watchdog failure", "internal electronic failure", "over temperature", "not programmed", "missing calibration", "not configured", "signal calculation failure", "signal compare failure", "circuit protection time-out", "signal plausibility failure", "event information", "actuator stuck", "actuator stuck open", "actuator stuck closed", "actuator slipping", "commanded position not reachable", "alignment or adjustment incorrect", "mechanical linkage failure", "fluid leak or seal failure", "low fluid level", "invalid serial data received", "alive / sequence counter incorrect", "message checksum incorrect", "signal below allowable range", "signal above allowable range", "signal invalid", "missing message", "bus off", "performance or incorrect operation", "no operation", "unexpected operation", "component internal failure", "operation obstructed or blocked", "component over temperature"}};
    }
}

