package local.mibdash;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;

/*
 * Fault codes read by the ESP32 (P5): the state of each module, the codes,
 * and the clearing. The ESP32 does the diagnostics; this class only keeps
 * what it reports ("DTC1 ..." packets, see Obd) and sends it the commands
 * ("DTC READ", "DTC CLEAR").
 *
 * Modules (as in the ESP32): 0 engine, 1 transmission, 2 ABS, 3 airbags,
 * 4 gateway. A code is 3 bytes: 2 bytes SAE code (P/C/B/U) + failure type.
 *
 * P6i: VAG modules report codes in their own format (19 01 -> format 1):
 * the 3 bytes are the VAG fault number VCDS shows ("28490"), not an SAE
 * code. For the engine and gearbox the ESP32 also reads OBD modes 03/07,
 * which give the SAE P-codes; they are listed after the UDS entries.
 *
 * Descriptions: /mnt/persist/mibdash/dtc.txt, lines "P0401;Polish;English".
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Dtc {
    static final int MODULES = 5;
    static final int MAX = 24;
    static final String TEXTS = Root.f("/mnt/persist/mibdash/dtc.txt");

    /* Module states. */
    static final int UNKNOWN = 0;
    static final int OK = 1;
    static final int NO_RESPONSE = 2;
    static final int ERROR = 3;
    static final int READING = 4;

    /* Clearing result. */
    static final int CLR_NONE = 0;
    static final int CLR_RUNNING = 1;
    static final int CLR_OK = 2;
    static final int CLR_BLOCKED = 3;
    static final int CLR_PARTIAL = 4;
    static final int CLR_COND = 5;

    /* Kind of an entry (P6i). */
    static final int K_SAE = 0;
    static final int K_VAG = 1;
    static final int K_OBD3 = 2;
    static final int K_OBD7 = 3;

    private static final Object D = new Object();
    /* Guarded by D. */
    private static final int[] state = new int[MODULES];
    private static final int[] count = new int[MODULES];
    private static final int[][] code = new int[MODULES][MAX];
    private static final int[][] status = new int[MODULES][MAX];
    private static final int[][] kind = new int[MODULES][MAX];
    private static final int[] fmt = new int[MODULES];
    private static boolean reading;
    private static boolean everRead;
    private static int clear = CLR_NONE;
    /* beta3a: modules whose clearing failed (bit per module). */
    private static int clearFail;
    private static int version;
    private static long askedAt;

    /* Descriptions, loaded once: sorted keys (16-bit SAE code), texts. */
    private static int[] descKey;
    private static String[][] descText;

    private Dtc() {
    }

    static int version() {
        synchronized (D) {
            return version;
        }
    }

    /* ------------------------------------------------------- commands */

    static void read() {
        synchronized (D) {
            if (reading || clear == CLR_RUNNING) {
                return;
            }
            reading = true;
            askedAt = System.currentTimeMillis();
            for (int i = 0; i < MODULES; i++) {
                state[i] = READING;
            }
            version++;
        }
        if (!Obd.sendToEsp("DTC READ")) {
            failed();
        }
    }

    static void clearAll() {
        synchronized (D) {
            if (reading || clear == CLR_RUNNING) {
                return;
            }
            clear = CLR_RUNNING;
            askedAt = System.currentTimeMillis();
            version++;
        }
        if (!Obd.sendToEsp("DTC CLEAR")) {
            failed();
        }
    }

    /* The command could not be sent: end the job at once. */
    private static void failed() {
        synchronized (D) {
            askedAt = 0;
        }
        service(System.currentTimeMillis());
    }

    /* Called often (probe thread): a job the ESP32 never answered ends. */
    static void service(long now) {
        synchronized (D) {
            if ((reading || clear == CLR_RUNNING) && now - askedAt > 30000L) {
                if (reading) {
                    for (int i = 0; i < MODULES; i++) {
                        if (state[i] == READING) {
                            state[i] = NO_RESPONSE;
                        }
                    }
                }
                reading = false;
                if (clear == CLR_RUNNING) {
                    clear = CLR_PARTIAL;
                }
                version++;
            }
        }
    }

    /* ------------------------------------------------- packets from ESP */

    /* One "DTC1 ..." line. */
    static void parse(String text) {
        int m = -1;
        int c = -1;
        String st = null;
        String d = null;
        String done = null;
        String busy = null;
        String o3 = null;
        String o7 = null;
        int f = -1;
        int i = 0;
        int len = text.length();
        while (i < len) {
            while (i < len && text.charAt(i) <= ' ') {
                i++;
            }
            int start = i;
            while (i < len && text.charAt(i) > ' ') {
                i++;
            }
            if (i == start) {
                continue;
            }
            String tok = text.substring(start, i);
            int eq = tok.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String k = tok.substring(0, eq);
            String v = tok.substring(eq + 1);
            if (k.equals("m")) {
                m = toInt(v);
            } else if (k.equals("c")) {
                c = toInt(v);
            } else if (k.equals("st")) {
                st = v;
            } else if (k.equals("d")) {
                d = v;
            } else if (k.equals("done")) {
                done = v;
            } else if (k.equals("busy")) {
                busy = v;
            } else if (k.equals("f")) {
                f = toInt(v);
            } else if (k.equals("o3")) {
                o3 = v;
            } else if (k.equals("o7")) {
                o7 = v;
            }
        }
        synchronized (D) {
            if (busy != null) {
                if (busy.equals("read")) {
                    reading = true;
                    for (int j = 0; j < MODULES; j++) {
                        state[j] = READING;
                    }
                } else if (busy.equals("clear")) {
                    clear = CLR_RUNNING;
                    clearFail = 0;
                }
                askedAt = System.currentTimeMillis();
            }
            if (c >= 0 && c < MODULES && st != null && !st.equals("ok")) {
                clearFail |= 1 << c;
            }
            if (m >= 0 && m < MODULES && st != null) {
                count[m] = 0;
                if (st.equals("ok")) {
                    state[m] = OK;
                    fmt[m] = f;
                    if (d != null) {
                        parseCodes(m, d, f == 0 ? K_SAE : K_VAG);   // P6j: VAG answers 19 01 with NRC 12 (f=-1) - numbers
                    }
                } else if (st.equals("nr")) {
                    state[m] = NO_RESPONSE;
                } else {
                    state[m] = ERROR;
                }
            }
            if (m >= 0 && m < MODULES && st == null) {
                if (o3 != null) {
                    addObd(m, o3, K_OBD3);
                }
                if (o7 != null) {
                    addObd(m, o7, K_OBD7);
                }
            }
            if (done != null) {
                if (done.equals("read")) {
                    reading = false;
                    everRead = true;
                } else if (done.equals("clear")) {
                    if (st != null && st.equals("ok")) {
                        clear = CLR_OK;
                    } else if (st != null && st.equals("blocked")) {
                        clear = CLR_BLOCKED;
                    } else if (st != null && st.equals("cond")) {
                        clear = CLR_COND;
                    } else if (Car.manual() && clearFail == 2) {
                        // beta3a: manual gearbox - no gearbox module, its "fail" does not count
                        clear = CLR_OK;
                    } else {
                        clear = CLR_PARTIAL;
                    }
                }
            }
            version++;
        }
    }

    /* "040100:2F,200200:28"; caller holds D. */
    private static void parseCodes(int m, String d, int k) {
        int n = 0;
        int i = 0;
        while (i < d.length() && n < MAX) {
            int end = d.indexOf(',', i);
            if (end < 0) {
                end = d.length();
            }
            String one = d.substring(i, end);
            i = end + 1;
            int colon = one.indexOf(':');
            if (colon != 6) {
                continue;
            }
            try {
                code[m][n] = Integer.parseInt(one.substring(0, 6), 16);
                status[m][n] = Integer.parseInt(one.substring(7), 16);
                kind[m][n] = k;
                n++;
            } catch (NumberFormatException e) {
                // skip it
            }
        }
        count[m] = n;
    }

    /* P6i: "20E9,204B" from OBD mode 03 (stored) or 07 (pending), appended
     * after the UDS entries; a code already listed (SAE format, or 03 before 07)
     * is not repeated. Caller holds D. */
    private static void addObd(int m, String list, int k) {
        int i = 0;
        while (i < list.length() && count[m] < MAX) {
            int end = list.indexOf(',', i);
            if (end < 0) {
                end = list.length();
            }
            String one = list.substring(i, end);
            i = end + 1;
            if (one.length() != 4) {
                continue;
            }
            int c;
            try {
                c = Integer.parseInt(one, 16) << 8;
            } catch (NumberFormatException e) {
                continue;
            }
            boolean dup = false;
            for (int j = 0; j < count[m]; j++) {
                if (kind[m][j] != K_VAG && (code[m][j] >> 8) == (c >> 8)) {
                    dup = true;
                    break;
                }
            }
            if (dup) {
                continue;
            }
            int n = count[m];
            code[m][n] = c;
            status[m][n] = k == K_OBD3 ? 0x08 : 0x04;
            kind[m][n] = k;
            count[m] = n + 1;
        }
    }

    private static int toInt(String v) {
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /* ------------------------------------------------------- for Screen */

    static int state(int m) {
        synchronized (D) {
            return state[m];
        }
    }

    static int count(int m) {
        synchronized (D) {
            return count[m];
        }
    }

    static int code(int m, int k) {
        synchronized (D) {
            return k < count[m] ? code[m][k] : 0;
        }
    }

    static int status(int m, int k) {
        synchronized (D) {
            return k < count[m] ? status[m][k] : 0;
        }
    }

    static int kind(int m, int k) {
        synchronized (D) {
            return k < count[m] ? kind[m][k] : K_SAE;
        }
    }

    /* What the list shows: "P0401" or, for a VAG number, "28490" (as VCDS). */
    static String label(int m, int k) {
        int c = code(m, k);
        if (kind(m, k) == K_VAG) {
            return String.valueOf(c & 0xffffff);
        }
        return name(c);
    }

    /* Description, or null (none for VAG numbers). */
    static String describeAt(int m, int k, int lang) {
        if (kind(m, k) == K_VAG) {
            return null;
        }
        return describe(code(m, k), lang);
    }

    static boolean reading() {
        synchronized (D) {
            return reading;
        }
    }

    static boolean everRead() {
        synchronized (D) {
            return everRead;
        }
    }

    static int clearState() {
        synchronized (D) {
            return clear;
        }
    }

    static void clearSeen() {
        synchronized (D) {
            if (clear != CLR_RUNNING) {
                clear = CLR_NONE;
                version++;
            }
        }
    }

    static int total() {
        synchronized (D) {
            int t = 0;
            for (int i = 0; i < MODULES; i++) {
                if (i == 1 && Car.manual()) {
                    continue;   // beta3a: manual gearbox, no gearbox module
                }
                t += count[i];
            }
            return t;
        }
    }

    /* "P0401" from the first two bytes. */
    static String name(int c) {
        int hi = (c >> 16) & 0xff;
        int lo = (c >> 8) & 0xff;
        char[] letters = {'P', 'C', 'B', 'U'};
        StringBuffer b = new StringBuffer(5);
        b.append(letters[hi >> 6]);
        b.append((char) ('0' + ((hi >> 4) & 3)));
        b.append(hex(hi & 15));
        b.append(hex(lo >> 4));
        b.append(hex(lo & 15));
        return b.toString();
    }

    /* Failure type byte as two hex digits ("00"). */
    static String ftbHex(int c) {
        StringBuffer b = new StringBuffer(2);
        b.append(hex((c >> 4) & 15)).append(hex(c & 15));
        return b.toString();
    }

    private static char hex(int v) {
        return (char) (v < 10 ? '0' + v : 'A' + v - 10);
    }

    /* Description of the SAE code in the language (0 Polish, 1 English), or null. */
    static String describe(int c, int lang) {
        loadTexts();
        int key = (c >> 8) & 0xffff;
        int lo = 0;
        int hi = descKey.length - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (descKey[mid] < key) {
                lo = mid + 1;
            } else if (descKey[mid] > key) {
                hi = mid - 1;
            } else {
                String[] t = descText[mid];
                return lang < t.length && t[lang].length() > 0 ? t[lang] : t[0];
            }
        }
        return null;
    }

    private static synchronized void loadTexts() {
        if (descKey != null) {
            return;
        }
        int[] keys = new int[0];
        String[][] texts = new String[0][];
        BufferedReader in = null;
        try {
            in = new BufferedReader(new InputStreamReader(new FileInputStream(TEXTS), "UTF8"));
            int n = 0;
            keys = new int[512];
            texts = new String[512][];
            String line;
            while ((line = in.readLine()) != null && n < keys.length) {
                if (line.length() < 7 || line.charAt(0) == '#') {
                    continue;
                }
                int a = line.indexOf(';');
                if (a != 5) {
                    continue;
                }
                int k = key(line.substring(0, 5));
                if (k < 0) {
                    continue;
                }
                int b = line.indexOf(';', a + 1);
                String pl = b < 0 ? line.substring(a + 1) : line.substring(a + 1, b);
                String en = b < 0 ? "" : line.substring(b + 1);
                // insertion keeps the keys sorted
                int at = n;
                while (at > 0 && keys[at - 1] > k) {
                    keys[at] = keys[at - 1];
                    texts[at] = texts[at - 1];
                    at--;
                }
                keys[at] = k;
                texts[at] = new String[] {pl.trim(), en.trim()};
                n++;
            }
            int[] k2 = new int[n];
            String[][] t2 = new String[n][];
            System.arraycopy(keys, 0, k2, 0, n);
            System.arraycopy(texts, 0, t2, 0, n);
            keys = k2;
            texts = t2;
        } catch (Throwable t) {
            keys = new int[0];
            texts = new String[0][];
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable t) {
                    // ignore
                }
            }
        }
        descText = texts;
        descKey = keys;
    }

    /* "P0401" -> 0x0401 (16-bit SAE form), -1 if not a code. */
    private static int key(String s) {
        String letters = "PCBU";
        int l = letters.indexOf(s.charAt(0));
        if (l < 0) {
            return -1;
        }
        try {
            int d = s.charAt(1) - '0';
            int rest = Integer.parseInt(s.substring(2), 16);
            if (d < 0 || d > 3) {
                return -1;
            }
            return (l << 14) | (d << 12) | rest;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /* Failure type texts (ISO 15031-6 / SAE J2012), [lang][]. */
    private static final int[] FTB = {
        0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08, 0x09,
        0x11, 0x12, 0x13, 0x14, 0x15, 0x16, 0x17, 0x18, 0x19, 0x1A, 0x1B, 0x1C, 0x1F,
        0x21, 0x22, 0x23, 0x24, 0x26, 0x27, 0x28, 0x29, 0x2F, 0x31,
        0x41, 0x42, 0x44, 0x45, 0x46, 0x47, 0x49, 0x4B, 0x51, 0x54, 0x55,
        0x61, 0x62, 0x63, 0x64, 0x68,
        0x71, 0x72, 0x73, 0x74, 0x77, 0x78, 0x79, 0x7A, 0x7B,
        0x81, 0x82, 0x83, 0x84, 0x85, 0x86, 0x87, 0x88,
        0x92, 0x93, 0x94, 0x96, 0x97, 0x98,
    };
    private static final String[][] FTB_TEXT = {
        {
            "brak dodatkowych informacji", "ogólna usterka elektryczna", "ogólna usterka sygnału",
            "usterka sygnału PWM / częstotliwości", "usterka wewnętrzna", "błąd programowania",
            "usterka wykryta algorytmem", "usterka mechaniczna", "usterka komunikatu na magistrali",
            "usterka podzespołu",
            "zwarcie do masy", "zwarcie do plusa", "przerwa w obwodzie", "zwarcie do masy lub przerwa",
            "zwarcie do plusa lub przerwa", "napięcie poniżej progu", "napięcie powyżej progu",
            "prąd poniżej progu", "prąd powyżej progu", "rezystancja poniżej progu",
            "rezystancja powyżej progu", "napięcie poza zakresem", "przerywany kontakt",
            "sygnał za niski", "sygnał za wysoki", "sygnał zablokowany nisko", "sygnał zablokowany wysoko",
            "sygnał zmienia się za wolno", "sygnał zmienia się za szybko", "błąd punktu zerowego",
            "sygnał nieprawidłowy", "sygnał niestabilny", "brak sygnału",
            "błąd sumy kontrolnej", "błąd pamięci", "błąd pamięci danych", "błąd pamięci programu",
            "błąd pamięci kalibracji", "błąd układu nadzoru (watchdog)", "wewnętrzna usterka elektroniki",
            "przegrzanie", "nie zaprogramowany", "brak kalibracji", "nie skonfigurowany",
            "błąd obliczenia sygnału", "błąd porównania sygnałów", "przekroczony czas ochrony obwodu",
            "sygnał niewiarygodny", "informacja o zdarzeniu",
            "element wykonawczy zablokowany", "zablokowany w pozycji otwartej",
            "zablokowany w pozycji zamkniętej", "poślizg elementu wykonawczego",
            "nie osiąga zadanej pozycji", "błędne ustawienie / regulacja", "usterka połączenia mechanicznego",
            "wyciek płynu / uszczelnienia", "za niski poziom płynu",
            "nieprawidłowe dane z magistrali", "błędny licznik komunikatów", "błędna suma kontrolna komunikatu",
            "sygnał poniżej dopuszczalnego zakresu", "sygnał powyżej dopuszczalnego zakresu",
            "nieprawidłowa wartość sygnału", "brak komunikatu", "magistrala wyłączona (bus off)",
            "nieprawidłowe działanie", "brak działania", "nieoczekiwane działanie",
            "wewnętrzna usterka podzespołu", "działanie zablokowane", "przegrzanie podzespołu",
        },
        {
            "no additional information", "general electrical failure", "general signal failure",
            "PWM / frequency signal failure", "system internal failure", "programming failure",
            "algorithm based failure", "mechanical failure", "bus signal / message failure",
            "component failure",
            "short to ground", "short to battery", "circuit open", "short to ground or open",
            "short to battery or open", "voltage below threshold", "voltage above threshold",
            "current below threshold", "current above threshold", "resistance below threshold",
            "resistance above threshold", "voltage out of range", "circuit intermittent",
            "signal amplitude too low", "signal amplitude too high", "signal stuck low", "signal stuck high",
            "signal changes too slowly", "signal changes too fast", "zero adjustment failure",
            "signal invalid", "signal erratic", "no signal",
            "checksum failure", "memory failure", "data memory failure", "program memory failure",
            "calibration memory failure", "watchdog failure", "internal electronic failure",
            "over temperature", "not programmed", "missing calibration", "not configured",
            "signal calculation failure", "signal compare failure", "circuit protection time-out",
            "signal plausibility failure", "event information",
            "actuator stuck", "actuator stuck open", "actuator stuck closed", "actuator slipping",
            "commanded position not reachable", "alignment or adjustment incorrect",
            "mechanical linkage failure", "fluid leak or seal failure", "low fluid level",
            "invalid serial data received", "alive / sequence counter incorrect", "message checksum incorrect",
            "signal below allowable range", "signal above allowable range", "signal invalid",
            "missing message", "bus off",
            "performance or incorrect operation", "no operation", "unexpected operation",
            "component internal failure", "operation obstructed or blocked", "component over temperature",
        },
    };

    /* Failure type text, or null. */
    static String failureType(int c, int lang) {
        int f = c & 0xff;
        for (int i = 0; i < FTB.length; i++) {
            if (FTB[i] == f) {
                return FTB_TEXT[lang][i];
            }
        }
        return null;
    }
}
