package local.mibdash;

import java.io.DataInputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

/*
 * Draws every menu view on the unit (P4) and codes it with H264.
 *
 * Views:
 *   MAIN    three main screens (arg 0..2): vehicle data, games, settings;
 *           each with an icon and a description; the roller slides between
 *           them (the old screen moves out, the new one in), a click opens
 *   ENGINE  vehicle data pages (arg: 0 engine, 1 DPF), values from the ESP32
 *           (Obd); the roller slides between them, a click goes back
 *   GAMES   list: Tetris, Back (arg: highlighted row)
 *   TETRIS  the game; when not running a box with Start / Back (arg)
 *   SET     settings lists (arg: Menu.listState())
 *
 * Files in /mnt/persist/cmmenu:
 *   skin0.yuv.gz  Audi, skin1.yuv.gz  Carbon, skin2.yuv.gz  black:
 *                 backgrounds only, 800x304 YUV 4:2:0, gzip'd
 *   font.bin      glyphs and icons ('CMF1', see gen_p4.py)
 * Panels, titles, labels and hints are drawn here in the chosen accent
 * colour and language (Settings).
 *
 * A view's fixed part is drawn once into "base" when the view, its arg or a
 * setting changes; each picture copies base and writes the live values on top.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Screen {
    static final String DIR = Root.f("/mnt/persist/mibdash/");
    static final String FONT_FILE = Root.f("/mnt/persist/mibdash/font.bin");

    static final int MAIN = 0;
    static final int ENGINE = 1;
    static final int GAMES = 2;
    static final int TETRIS = 3;
    static final int SET = 4;
    static final int ERR = 5;
    static final int PERF = 6;
    static final int WARN = 7;
    /* Main screens. */
    static final int M_CAR = 0;
    static final int M_PERF = 1;
    static final int M_ERR = 2;
    static final int M_GAMES = 3;
    static final int M_SET = 4;
    static final int MAINS = 5;
    /* Per main screen: icon in font.bin (icons.ALL order) and its texts
     * (-1 fault codes, -2 performance: own text ids). */
    private static final int[] MAIN_ICON = {0, 4, 3, 1, 2};
    private static final int[] MAIN_TEXT = {0, -2, -1, 1, 2};

    /* Performance view, arg = level * 4096 + highlighted row. */
    static final int P_MENU = 0;
    static final int P_RUN = 1;
    static final int P_CONFIRM = 2;

    /* Fault codes view, arg = level * 4096 + module * 256 + highlighted row. */
    static final int E_MODULES = 0;
    static final int E_CODES = 1;
    static final int E_DETAIL = 2;
    static final int E_CONFIRM = 3;
    static final int E_RESULT = 4;
    /* Module list rows after the modules. */
    static final int E_ROW_READ = Dtc.MODULES;
    static final int E_ROW_CLEAR = Dtc.MODULES + 1;
    static final int E_ROW_BACK = Dtc.MODULES + 2;
    static final int E_ROWS = Dtc.MODULES + 3;
    /* Rows a list shows at once. */
    static final int LIST_ROWS = 6;

    /* Fonts in font.bin (gen_p4.py). */
    static final int F_TITLE = 0;
    static final int F_LABEL = 1;
    static final int F_UNIT = 2;
    static final int F_SMALL = 3;
    static final int F_HINT = 4;
    static final int F_VALUE = 5;
    static final int F_BIG = 6;
    static final int F_MID = 7;
    static final int F_PAGE = 8;
    static final int F_CHECK = 9;
    static final int F_HEAD = 10;
    static final int F_ICON = 11;
    static final int F_BIG2 = 12;

    /* Vehicle data pages. */
    static final int CAR_ENGINE = 0;
    static final int CAR_DPF = 1;
    static final int CAR_STATS = 2;
    /* beta3: hint line 3 px higher - the cockpit draws its street name label
     * over the bottom centre of the NAV window, from about y 253 down. */
    static final int HINT_Y0 = 241;
    /* rc10: with a wide blank street name (NaviLabel modes 3-7) the cockpit's
     * half-transparent box should run past the dials; the hint goes into it. */
    static final int HINT_Y_BOX = 270;
    static volatile int hintY = HINT_Y0;

    static final int CAR_PAGES = 3;

    /* beta2: a petrol engine has no DPF page; dots and numbers count 2 pages. */
    static int carPages() {
        return Car.petrol() ? CAR_PAGES - 1 : CAR_PAGES;
    }

    static int carPos(int page) {
        return Car.petrol() && page > CAR_DPF ? page - 1 : page;
    }

    /* Texts, [language][id]: 0 Polish, 1 English. */
    static final int T_ENGINE = 0;
    static final int T_GAME = 1;
    static final int T_SETTINGS = 2;
    static final int T_OIL = 3;
    static final int T_COOL = 4;
    static final int T_GBX = 5;
    static final int T_BOOST = 6;
    static final int T_RPM = 7;
    static final int T_SPEED = 8;
    static final int T_HINT_MAIN = 9;
    static final int T_HINT_GAME = 10;
    static final int T_HINT_VIEW = 11;
    static final int T_HINT_LIST = 12;
    static final int T_SCORE = 13;
    static final int T_LINES = 14;
    static final int T_LEVEL = 15;
    static final int T_START = 16;
    static final int T_OVER = 17;
    static final int T_BEST = 18;
    static final int T_ACCENT = 19;
    static final int T_SKIN = 20;
    static final int T_LANG = 21;
    static final int T_BACK = 22;
    static final int T_COLOURS = 23;   // 5 colours
    static final int T_SKINS = 28;     // 3 skins
    static final int T_LANGS = 31;     // 2 languages
    static final int T_DEGC = 33;
    static final int T_MENU = 34;
    static final int T_MAIN_TITLE = 35;  // 3 titles
    static final int T_MAIN_D1 = 38;     // 3 first description lines
    static final int T_MAIN_D2 = 41;     // car: second line (games and settings: made here)
    static final int T_OPEN = 42;
    static final int T_GAMES = 43;
    static final int T_BEST_SHORT = 44;
    static final int T_DPF = 45;
    static final int T_SOOT_CALC = 46;
    static final int T_SOOT_MEAS = 47;
    static final int T_SINCE = 48;
    static final int T_FILL = 49;
    static final int T_DP = 50;
    static final int T_EGT = 51;
    static final int T_ASH = 52;
    static final int T_REGEN_NONE = 53;   // 3 states: none, requested, active
    static final int T_HINT_CAR = 56;
    static final int T_AVG = 57;
    static final int T_ERRORS = 58;
    static final int T_ERR_MAIN = 59;
    static final int T_ERR_D1 = 60;
    static final int T_MODS = 61;       // 5 modules
    static final int T_REREAD = 66;
    static final int T_CLEAR_ALL = 67;
    static final int T_ONLY_STOP = 68;
    static final int T_READING = 69;
    static final int T_NO_FAULTS = 70;
    static final int T_NO_RESP = 71;
    static final int T_READ_ERR = 72;
    static final int T_NOT_READ = 73;
    static final int T_FAULT_1 = 74;    // 1, 2-4, 5+ (Polish plural)
    static final int T_ACTIVE = 77;
    static final int T_STORED = 78;
    static final int T_PENDING = 79;
    static final int T_MIL = 80;
    static final int T_STATUS = 81;
    static final int T_TYPE = 82;
    static final int T_NO_DESC = 83;
    static final int T_CONFIRM_Q = 84;
    static final int T_CONFIRM_N = 85;
    static final int T_NO = 86;
    static final int T_YES = 87;
    static final int T_CLEARING = 88;
    static final int T_CLR_OK = 89;
    static final int T_CLR_BLOCKED = 90;
    static final int T_CLR_PARTIAL = 91;
    static final int T_CLR_AFTER = 92;
    static final int T_ERR_NOT_READ = 93;
    static final int T_ERR_LAST = 94;
    static final int T_NO_FAULTS_MOD = 95;
    static final int T_MODULE = 96;
    static final int T_CODE = 97;
    static final int T_SPORADIC = 98;
    static final int T_STATS = 99;
    static final int T_VMAX = 100;      // 3 tiles: speed, boost, rpm
    static final int T_DIST = 103;      // 8 rows: dist, time, avg speed, DPF, avg fuel, fuel, oil, gearbox
    static final int T_REGEN_NO = 111;
    static final int T_PERF_MAIN = 112;
    static final int T_PERF_D1 = 113;
    static final int T_NO_REC = 114;
    static final int T_REC_100 = 115;
    static final int T_P_LABEL = 116;   // 3: 0-100, 60-120, 200 m
    static final int T_P_START = 119;
    static final int T_P_CLEAR = 120;
    static final int T_P_Q = 121;
    static final int T_P_NOTE = 122;
    static final int T_PS_WAIT = 123;   // 5: wait, ready, run, done, no ESP
    static final int T_NEW_REC = 128;
    static final int T_REC = 129;
    static final int T_HINT_RUN = 130;
    static final int T_HINT_DONE = 131;
    static final int T_REC_TILE = 132;
    static final int T_W_HEAD = 133;
    static final int T_W_LINE = 134;
    static final int T_W_NOTE = 135;
    static final int T_W_PROGRESS = 136;
    static final int T_W_EGT = 137;
    static final int T_W_DONE = 138;
    static final int T_W_DONE2 = 139;
    static final int T_W_HINT = 140;
    static final int T_VOLT = 141;
    static final int T_BATT = 142;
    static final int T_REGT = 143;      // 2: passive, active
    static final int T_PASSIVE = 145;
    static final int T_VAG_SHORT = 146;
    static final int T_VAG_DESC = 147;
    static final int T_TYPE_VAG = 148;
    static final int T_TYPE_OBD3 = 149;
    static final int T_TYPE_OBD7 = 150;
    static final int T_CLR_COND = 151;
    static final int T_CLR_COND2 = 152;
    static final int T_PETROL_D1 = 153;  // beta2: petrol engine, no DPF
    static final int T_PETROL_D2 = 154;
    static final int T_PAUSE = 155;      // beta3b: Tetris pause / driving
    static final int T_PAUSE_HINT = 156;
    static final int T_DRIVE = 157;
    static final int T_DRIVE2 = 158;
    static final int T_LEAVE_HINT = 159;
    static final int T_ERR_D1_MAN = 160;   // beta3a: manual gearbox, no gearbox module
    static final int T_IAT = 161;          // beta4b: in place of oil when the engine gives none
    static final int T_FUEL_LH = 162;      // beta4b: in place of the DPF pressure when there is none
    static final int T_FILL_EST = 163;     // beta5d: DPF fill estimated, threshold not learned yet
    static final int T_IAT_STRIP = 164;    // rc3: air before / after the intercooler, in place of speed
    static final int T_AIR_STRIP = 165;    // rc4: only the air drawn in (no sensor after the intercooler)

    private static final String[][] TEXT = {
        {
            "SILNIK", "TETRIS", "USTAWIENIA",
            "OLEJ SILNIKA", "PŁYN CHŁODZĄCY", "OLEJ SKRZYNI",
            "DOŁADOWANIE bar", "OBROTY /min", "PRĘDKOŚĆ km/h",
            "rolka: wybór   ·   klik: otwórz   ·   przytrzymaj: mapa",
            "rolka: ruch   ·   klik: obrót   ·   przycisk listy: pauza",
            "klik: wstecz   ·   przytrzymaj: mapa",
            "rolka: wybór   ·   klik: zatwierdź   ·   przytrzymaj: mapa",
            "PUNKTY", "LINIE", "POZIOM",
            "Start", "KONIEC GRY", "REKORD",
            "Kolor akcentu", "Skórka", "Język", "Wstecz",
            "Czerwony", "Niebieski", "Zielony", "Pomarańczowy", "Biały",
            "Audi", "Carbon", "Czysta czerń",
            "Polski", "English",
            "°C",
            "MENU",
            "PARAMETRY AUTA", "GRY", "USTAWIENIA",
            "Silnik i DPF: temperatury, doładowanie, filtr",
            "Tetris na boku – klocki lecą w prawo",
            "Kolor akcentu, skórka, język",
            "Karty: silnik, DPF, statystyki",
            "Otwórz",
            "GRY",
            "Rekord",
            "DPF",
            "SADZA OBLICZONA", "SADZA ZMIERZONA", "OD WYPALANIA",
            "ZAPEŁNIENIE",
            "RÓŻNICA CIŚNIEŃ mbar", "TEMP. PRZED DPF °C", "TEMP. ZA DPF °C",
            "Brak regeneracji", "Żądanie wypalania", "WYPALANIE",
            "rolka: następna karta   ·   klik: wstecz   ·   przytrzymaj: mapa",
            "średnio co ",
            "BŁĘDY", "ODCZYT BŁĘDÓW", "Silnik, skrzynia, ABS, poduszki, bramka",
            "Silnik", "Skrzynia biegów", "ABS / ESP", "Poduszki powietrzne", "Bramka (gateway)",
            "Odczytaj ponownie", "Skasuj wszystkie błędy", "tylko na postoju",
            "odczyt…", "brak błędów", "brak odpowiedzi", "błąd odczytu", "nie odczytano",
            "błąd", "błędy", "błędów",
            "aktywny", "zapisany", "oczekujący", "kontrolka",
            "Status", "Rodzaj",
            "Brak opisu na liście – pełny opis w VCDS.",
            "Skasować błędy we wszystkich modułach?",
            "Auto musi stać. Kody znikną z pamięci sterowników; usterka, która nadal występuje, wróci.",
            "Nie, wróć", "Tak, skasuj",
            "Kasowanie błędów…", "Błędy skasowane", "Nie skasowano – auto nie stoi",
            "Nie wszystkie moduły skasowały błędy",
            "Ponowny odczyt: ",
            "Jeszcze nie odczytano", "Ostatni odczyt: ",
            "Brak zapisanych błędów w tym module",
            "Moduł", "Kod",
            "sporadyczny",
            "STATYSTYKI",
            "PRĘDKOŚĆ MAKS.", "DOŁADOWANIE MAKS.", "OBROTY MAKS.",
            "Dystans", "Czas jazdy", "Średnia prędkość", "Wypalanie DPF",
            "Średnie spalanie", "Zużyte paliwo", "Olej silnika maks.", "Olej skrzyni maks.",
            "nie było",
            "OSIĄGI", "0–100, 60–120 km/h i 200 m", "Brak rekordów", "Rekord 0–100: ",
            "0–100 KM/H", "60–120 KM/H", "200 M",
            "Start pomiaru", "Kasuj rekordy",
            "Skasować wszystkie rekordy?",
            "Najlepsze czasy 0–100, 60–120 km/h i 200 m zostaną usunięte.",
            "Zatrzymaj auto", "Gotowy – ruszaj!", "Pomiar…", "Wynik", "Brak połączenia z MIBDash OBD",
            "NOWY REKORD", "rekord ",
            "klik: anuluj   ·   przytrzymaj: mapa",
            "klik: nowy pomiar   ·   przytrzymaj: mapa",
            "REKORD ",
            "NIE GAŚ SILNIKA", "Trwa wypalanie filtra DPF",
            "Zgaszenie przerwie regenerację. Odczekaj do końca albo jedź dalej.",
            "Postęp ", "Przed DPF ",
            "WYPALANIE ZAKOŃCZONE", "Można zgasić silnik",
            "klik: ukryj",
            "NAPIĘCIE V", "Akumulator ",
            "typ: pasywne", "typ: aktywne",
            "Dopalanie pasywne",
            "numer VAG – opis w VCDS",
            "Sterownik podaje numer błędu VAG (ten sam co VCDS), a nie kod P. Opis znajdziesz w VCDS pod tym numerem.",
            "Numer błędu VAG (UDS)",
            "Kod OBD – zapisany (tryb 03)",
            "Kod OBD – oczekujący (tryb 07)",
            "Zgaś silnik i skasuj ponownie",
            "Silnik i skrzynia kasują błędy tylko przy zgaszonym silniku (zapłon włączony).",
            "Silnik: temperatury, doładowanie, obroty",
            "Karty: silnik, statystyki",
            "PAUZA", "klik: wznów   ·   przycisk listy: wyjdź",
            "TYLKO NA POSTOJU", "Zatrzymaj auto, żeby grać",
            "przycisk listy: wyjdź",
            "Silnik, ABS, poduszki, bramka",
            "TEMP. DOLOTU", "SPALANIE l/h", "szac.",
            "PRZED/ZA IC °C",
            "POWIETRZE °C",
        },
        {
            "ENGINE", "TETRIS", "SETTINGS",
            "ENGINE OIL", "COOLANT", "GEARBOX OIL",
            "BOOST bar", "ENGINE rpm", "SPEED km/h",
            "roller: choose   ·   click: open   ·   hold: map",
            "roller: move   ·   click: rotate   ·   list button: pause",
            "click: back   ·   hold: map",
            "roller: select   ·   click: confirm   ·   hold: map",
            "SCORE", "LINES", "LEVEL",
            "Start", "GAME OVER", "BEST",
            "Accent colour", "Skin", "Language", "Back",
            "Red", "Blue", "Green", "Orange", "White",
            "Audi", "Carbon", "Pure black",
            "Polski", "English",
            "°C",
            "MENU",
            "VEHICLE DATA", "GAMES", "SETTINGS",
            "Engine and DPF: temperatures, boost, filter",
            "Sideways Tetris – pieces fly to the right",
            "Accent colour, skin, language",
            "Pages: engine, DPF, trip stats",
            "Open",
            "GAMES",
            "Best",
            "DPF",
            "SOOT CALCULATED", "SOOT MEASURED", "SINCE REGEN",
            "LOAD",
            "DIFF. PRESSURE mbar", "TEMP. BEFORE DPF °C", "TEMP. AFTER DPF °C",
            "No regeneration", "Regeneration requested", "REGENERATING",
            "roller: next page   ·   click: back   ·   hold: map",
            "on average every ",
            "FAULTS", "FAULT CODES", "Engine, gearbox, ABS, airbags, gateway",
            "Engine", "Gearbox", "ABS / ESP", "Airbags", "Gateway",
            "Read again", "Clear all faults", "only when stopped",
            "reading…", "no faults", "no response", "read error", "not read",
            "fault", "faults", "faults",
            "active", "stored", "pending", "warning lamp",
            "Status", "Type",
            "Not in the description list – full text in VCDS.",
            "Clear the faults in all modules?",
            "The car must stand still. Codes are erased from the control units; a fault still present comes back.",
            "No, go back", "Yes, clear",
            "Clearing faults…", "Faults cleared", "Not cleared – the car is not standing",
            "Not every module cleared its faults",
            "New read: ",
            "Not read yet", "Last read: ",
            "No stored faults in this module",
            "Module", "Code",
            "intermittent",
            "TRIP STATS",
            "TOP SPEED", "MAX BOOST", "MAX RPM",
            "Distance", "Driving time", "Average speed", "DPF regeneration",
            "Average consumption", "Fuel used", "Max engine oil", "Max gearbox oil",
            "none",
            "PERFORMANCE", "0–100, 60–120 km/h and 200 m", "No records yet", "Best 0–100: ",
            "0–100 KM/H", "60–120 KM/H", "200 M",
            "Start a run", "Clear records",
            "Clear all records?",
            "The best 0–100, 60–120 km/h and 200 m times will be deleted.",
            "Bring the car to a stop", "Ready – go!", "Measuring…", "Result", "No connection to MIBDash OBD",
            "NEW RECORD", "best ",
            "click: cancel   ·   hold: map",
            "click: new run   ·   hold: map",
            "BEST ",
            "DO NOT SWITCH OFF", "DPF regeneration in progress",
            "Switching off interrupts the regeneration. Wait until it ends or drive on.",
            "Progress ", "Before DPF ",
            "REGENERATION FINISHED", "You can switch the engine off",
            "click: hide",
            "VOLTAGE V", "Battery ",
            "type: passive", "type: active",
            "Passive burn-off",
            "VAG number – see VCDS",
            "The module reports a VAG fault number (the same as VCDS), not a P-code. Look it up in VCDS.",
            "VAG fault number (UDS)",
            "OBD code – stored (mode 03)",
            "OBD code – pending (mode 07)",
            "Switch the engine off and clear again",
            "Engine and gearbox clear codes only with the engine off (ignition on).",
            "Engine: temperatures, boost, rpm",
            "Pages: engine, trip stats",
            "PAUSED", "click: resume   ·   list button: leave",
            "ONLY WHEN STOPPED", "Stop the car to play",
            "list button: leave",
            "Engine, ABS, airbags, gateway",
            "INTAKE AIR", "FUEL l/h", "est.",
            "PRE/POST IC °C",
            "AIR °C",
        },
    };

    /* Colours as {Y, Cb, Cr}. */
    private static final int[] C_TEXT = yuv(235, 238, 245);
    private static final int[] C_DIM = yuv(165, 173, 188);
    private static final int[] C_HINT = yuv(150, 158, 175);
    private static final int[] C_TITLE = yuv(205, 212, 225);
    private static final int[] C_ROW = yuv(200, 206, 218);
    private static final int[] C_LINE = yuv(190, 200, 215);
    private static final int[] C_DOT = yuv(110, 118, 135);
    private static final int[] C_SEP = yuv(80, 88, 105);
    private static final int[] C_PANEL = yuv(8, 11, 19);
    private static final int[] C_PANEL_HI = yuv(28, 34, 48);
    private static final int[] C_BLACK_PANEL = yuv(10, 10, 12);
    private static final int[] C_BLACK_HI = yuv(26, 26, 30);
    private static final int[] C_BOARD = yuv(7, 9, 15);
    private static final int[] C_CELL = yuv(16, 20, 30);
    private static final int[] C_AMBER = yuv(245, 170, 40);
    private static final int[] C_TRACK = yuv(45, 52, 68);
    private static final int[] C_GOOD = yuv(110, 210, 120);
    private static final int[] C_BAD = yuv(240, 85, 75);
    /* Piece colours (I O T S Z J L). */
    private static final int[][] PIECE = {
        yuv(60, 200, 230), yuv(240, 210, 60), yuv(180, 90, 220), yuv(90, 210, 100),
        yuv(230, 80, 80), yuv(70, 120, 235), yuv(245, 150, 50),
    };

    /* Tetris board: 20 x 10 cells of 16 px, on whole macroblocks. */
    static final int BX = 160;
    static final int BY = 64;
    static final int CELL = 16;

    /* Lists, as in the mock-up. */
    static final int LIST_X0 = 200;
    static final int LIST_X1 = 600;

    /* Main screen card = slide window, on whole macroblocks: 176..623 x 48..239. */
    static final int WIN_MX0 = 11;
    static final int WIN_MY0 = 3;
    static final int WIN_MX1 = 39;
    static final int WIN_MY1 = 15;
    static final int CARD_X0 = WIN_MX0 * 16;
    static final int CARD_Y0 = WIN_MY0 * 16;
    static final int CARD_X1 = WIN_MX1 * 16 - 1;
    static final int CARD_Y1 = WIN_MY1 * 16 - 1;
    /* Vehicle data pages slide inside this window: 160..639 x 48..239. */
    static final int CWIN_MX0 = 10;
    static final int CWIN_MX1 = 40;
    /* Slide: pixels per picture (even; sum 192 = the window), ease in/out. */
    // beta3: 9 pictures instead of 13 (same 192 px), ~0.4 s instead of ~0.6 s on the car
    private static final int[] SLIDE = {8, 16, 24, 32, 32, 32, 24, 16, 8};

    /* ------------------------------------------------------------ state */

    private final byte[] skin = new byte[H264.FRAME_SIZE];
    private final byte[] base = new byte[H264.FRAME_SIZE];
    private final byte[] work = new byte[H264.FRAME_SIZE];
    /* Slide: the old picture, and the picture being built. */
    private final byte[] old = new byte[H264.FRAME_SIZE];
    private byte[] canvas;
    private int skinLoaded = -1;
    /* What base holds: view, its arg, settings version. */
    private int baseView = -1;
    private int baseArg = -2;
    private int baseVersion = -1;
    private int slideDir;
    private int slideMx0;
    private int slideMx1;
    private int slideStep;
    private int slideDone;

    private final H264 enc = new H264();
    private final int[][] cells = new int[Game.COLS][Game.ROWS];
    private final int[] numbers = new int[5];

    /* Font data. */
    private final char[] chars;
    private final int[] lineH;
    private final int[][] gw;
    private final int[][] gx;
    private final int[][] adv16;
    private final byte[][][] alpha;

    private Screen(char[] chars, int[] lineH, int[][] gw, int[][] gx, int[][] adv16, byte[][][] alpha) {
        this.chars = chars;
        this.lineH = lineH;
        this.gw = gw;
        this.gx = gx;
        this.adv16 = adv16;
        this.alpha = alpha;
    }

    static Screen load() throws Exception {
        DataInputStream in = new DataInputStream(new FileInputStream(FONT_FILE));
        try {
            if (in.readInt() != 0x434d4631) { // "CMF1"
                throw new Exception("font.bin: bad header");
            }
            int n = in.readUnsignedShort();
            char[] chars = new char[n];
            for (int i = 0; i < n; i++) {
                chars[i] = (char) in.readUnsignedShort();
            }
            int fonts = in.readUnsignedByte();
            if (fonts < 12) {
                throw new Exception("font.bin: 12 fonts expected");
            }
            int[] lineH = new int[fonts];
            int[][] gw = new int[fonts][n];
            int[][] gx = new int[fonts][n];
            int[][] adv = new int[fonts][n];
            byte[][][] alpha = new byte[fonts][n][];
            for (int f = 0; f < fonts; f++) {
                lineH[f] = in.readUnsignedShort();
                for (int i = 0; i < n; i++) {
                    int w = in.readUnsignedShort();
                    gx[f][i] = in.readShort();
                    adv[f][i] = in.readUnsignedShort();
                    gw[f][i] = w;
                    if (w > 0) {
                        byte[] a = new byte[w * lineH[f]];
                        in.readFully(a);
                        alpha[f][i] = a;
                    }
                }
            }
            Screen s = new Screen(chars, lineH, gw, gx, adv, alpha);
            s.loadSkin(Settings.get(Settings.SKIN));
            return s;
        } finally {
            in.close();
        }
    }

    private void loadSkin(int which) throws Exception {
        if (which == skinLoaded) {
            return;
        }
        StringBuffer name = new StringBuffer(DIR);
        name.append("skin").append(which).append(".yuv.gz");
        InputStream in = new GZIPInputStream(new FileInputStream(name.toString()));
        try {
            int off = 0;
            while (off < skin.length) {
                int r = in.read(skin, off, skin.length - off);
                if (r < 0) {
                    StringBuffer b = new StringBuffer(name.toString());
                    b.append(": too short");
                    throw new Exception(b.toString());
                }
                off += r;
            }
        } finally {
            in.close();
        }
        skinLoaded = which;
    }

    byte[] out() {
        return enc.out();
    }

    int changedBlocks() {
        return enc.changedBlocks();
    }

    /* ------------------------------------------------------------ views */

    /* One picture of a view. whole: IDR (after another view or a start). */
    int picture(int view, int arg, boolean whole) throws Exception {
        // a redrawn base needs no IDR: a P picture codes whatever changed
        compose(view, arg);
        canvas = work;
        System.arraycopy(base, 0, work, 0, work.length);
        values(view, arg);
        return whole ? enc.idr(work) : enc.p(work);
    }

    /* The live part of a view, drawn on canvas. */
    private void values(int view, int arg) {
        if (view == ENGINE) {
            if (arg == CAR_DPF) {
                dpfValues();
            } else if (arg == CAR_STATS) {
                statsValues();
            } else {
                engineValues();
            }
        } else if (view == PERF) {
            perfValues(arg);
        } else if (view == WARN) {
            warnValues(arg);
        } else if (view == TETRIS) {
            gameValues(arg);
        } else if (view == ERR) {
            errValues(arg);
        }
    }

    /* Draws a view's fixed part into base when it changed. True: redrawn. */
    private boolean compose(int view, int arg) throws Exception {
        int version = Settings.version();
        if (view == MAIN && arg == M_ERR) {
            version += Dtc.version() << 12; // the card shows the last read
        }
        if (view == MAIN && arg == M_PERF || view == PERF && (arg >> 12) == P_MENU) {
            version += Perf.version() << 12; // records
        }
        version += (Car.manual() ? 1 : 0) << 24;   // beta2: car setting changed in GEM
        version += (Car.petrol() ? 1 : 0) << 25;
        int key = view == TETRIS ? 0 : arg;
        if (view == baseView && key == baseArg && version == baseVersion) {
            return false;
        }
        int sk = Settings.get(Settings.SKIN);
        try {
            loadSkin(sk);
        } catch (Exception e) {
            if (skinLoaded < 0) {
                throw e;
            }
            StringBuffer b = new StringBuffer("skin not loaded: ");
            b.append(String.valueOf(e));
            Menu.log(b.toString());
        }
        canvas = base;
        System.arraycopy(skin, 0, base, 0, base.length);
        if (view == MAIN) {
            mainBase(arg);
        } else if (view == ENGINE) {
            if (arg == CAR_DPF) {
                dpfBase();
            } else if (arg == CAR_STATS) {
                statsBase();
            } else {
                engineBase();
            }
        } else if (view == PERF) {
            perfBase(arg);
        } else if (view == WARN) {
            warnBase(arg);
        } else if (view == GAMES) {
            gamesBase(arg);
        } else if (view == TETRIS) {
            gameBase();
        } else if (view == ERR) {
            frame(t(T_ERRORS), -1, T_HINT_LIST);
        } else {
            settingsBase(arg);
        }
        baseView = view;
        baseArg = key;
        baseVersion = version;
        return true;
    }

    /* Slide from the picture on the cluster to main screen "to": only the
     * card moves, the background stays. dir 1 = the cards move down (the new
     * one comes in from the top), -1 = up. Then call slideNext() until it
     * returns -1. False: no picture to slide from. */
    boolean slideStart(int view, int to, int dir) throws Exception {
        byte[] r = enc.ref();
        if (r == null) {
            return false;
        }
        System.arraycopy(r, 0, old, 0, old.length);
        compose(view, to);
        if (view == ENGINE) {
            // the new page comes in with its values; base is redrawn after
            canvas = base;
            values(view, to);
            baseView = -1;
            slideMx0 = CWIN_MX0;
            slideMx1 = CWIN_MX1;
        } else {
            slideMx0 = WIN_MX0;
            slideMx1 = WIN_MX1;
        }
        slideDir = dir;
        slideStep = 0;
        slideDone = 0;
        return true;
    }

    /* Next slide picture; its length in out(), or -1 when done. */
    int slideNext() {
        if (slideStep >= SLIDE.length) {
            return -1;
        }
        int dy = SLIDE[slideStep++];
        slideDone += dy;
        System.arraycopy(base, 0, work, 0, work.length);
        int x0 = slideMx0 * 16;
        int w = (slideMx1 - slideMx0) * 16;
        int h = CARD_Y1 + 1 - CARD_Y0;
        window(0, H264.W, x0, CARD_Y0, w, h, slideDone);
        int cw = H264.W / 2;
        window(H264.Y_SIZE, cw, x0 / 2, CARD_Y0 / 2, w / 2, h / 2, slideDone / 2);
        window(H264.Y_SIZE + H264.C_SIZE, cw, x0 / 2, CARD_Y0 / 2, w / 2, h / 2, slideDone / 2);
        return enc.slide(work, slideMx0, WIN_MY0, slideMx1, WIN_MY1, slideDir * dy);
    }

    /* Window rows of one plane: old moved by o (down for dir 1) with the
     * new card (base) coming in behind it. */
    private void window(int plane, int stride, int x0, int y0, int w, int h, int o) {
        for (int r = 0; r < h; r++) {
            int src;
            byte[] from;
            if (slideDir > 0) {
                from = r < o ? base : old;
                src = r < o ? r + h - o : r - o;
            } else {
                from = r < h - o ? old : base;
                src = r < h - o ? r + o : r - (h - o);
            }
            System.arraycopy(from, plane + (y0 + src) * stride + x0, work, plane + (y0 + r) * stride + x0, w);
        }
    }

    private int lang() {
        return Settings.get(Settings.LANG);
    }

    private String t(int id) {
        return TEXT[lang()][id];
    }

    private int[] accent() {
        int[] c = Settings.ACCENT_RGB[Settings.get(Settings.ACCENT)];
        return yuv(c[0], c[1], c[2]);
    }

    private boolean black() {
        return Settings.get(Settings.SKIN) == 2;
    }

    /* Title, and on the main screens the dots and number; hint (-1: none). */
    private void frame(String title, int mainIdx, int hint) {
        frame(title, mainIdx, MAINS, hint);
    }

    /* Title, dots and number (idx of count; idx -1: none), hint (-1: none). */
    private void frame(String title, int mainIdx, int count, int hint) {
        int[] acc = accent();
        centre(title, F_TITLE, 400, 14, C_TITLE);
        if (mainIdx >= 0) {
            for (int i = 0; i < count; i++) {
                int cx = 400 + (2 * i - (count - 1)) * 8;
                if (i == mainIdx) {
                    rect(cx - 6, 41, 13, 3, acc, 255);
                } else {
                    rect(cx - 4, 42, 9, 1, C_DOT, 255);
                }
            }
            StringBuffer n = new StringBuffer(4);
            n.append(mainIdx + 1).append('/').append(count);
            left(n.toString(), F_PAGE, 170, 14, acc);
        } else {
            rect(392, 41, 17, 3, acc, 255);
        }
        if (hint >= 0) {
            centre(t(hint), F_HINT, 400, hintY, C_HINT);
        }
    }

    /* Main screen: card with icon, title, two description lines, "Open". */
    private void mainBase(int idx) {
        int[] acc = accent();
        frame(t(T_MENU), idx, T_HINT_MAIN);
        panel(CARD_X0, CARD_Y0, CARD_X1, CARD_Y1, true, false);
        char ic = (char) (0xE000 + 2 * MAIN_ICON[idx]);
        left(String.valueOf(ic), F_ICON, 206, 94, C_TEXT);
        left(String.valueOf((char) (ic + 1)), F_ICON, 206, 94, acc);
        int x = 326;
        int tx = MAIN_TEXT[idx];
        left(tx == -2 ? t(T_PERF_MAIN) : tx < 0 ? t(T_ERR_MAIN) : t(T_MAIN_TITLE + tx), F_HEAD, x, 84, C_TEXT);
        left(tx == -2 ? t(T_PERF_D1) : tx < 0 ? t(Car.manual() ? T_ERR_D1_MAN : T_ERR_D1) : tx == 0 && Car.petrol() ? t(T_PETROL_D1) : t(T_MAIN_D1 + tx), F_VALUE, x, 124, C_DIM);
        String d2;
        if (idx == M_PERF) {
            int b = Perf.record(Perf.B100);
            if (b > 0) {
                StringBuffer r = new StringBuffer(t(T_REC_100));
                r.append(secs(b)).append(" s");
                d2 = r.toString();
            } else {
                d2 = t(Perf.anyRecord() ? T_PERF_D1 : T_NO_REC);
            }
        } else if (idx == M_ERR) {
            d2 = errSummary();
        } else if (idx == M_CAR) {
            d2 = t(Car.petrol() ? T_PETROL_D2 : T_MAIN_D2);
        } else if (idx == M_GAMES) {
            StringBuffer b = new StringBuffer(t(T_BEST_SHORT));
            b.append(": ").append(Game.best());
            d2 = b.toString();
        } else {
            StringBuffer b = new StringBuffer(valueName(Settings.ACCENT, Settings.get(Settings.ACCENT)));
            b.append("  ·  ").append(valueName(Settings.SKIN, Settings.get(Settings.SKIN)));
            b.append("  ·  ").append(valueName(Settings.LANG, Settings.get(Settings.LANG)));
            d2 = b.toString();
        }
        left(d2, F_VALUE, x, 144, C_DIM);
        StringBuffer open = new StringBuffer(t(T_OPEN));
        open.append("  ›");
        left(open.toString(), F_TITLE, x, 186, acc);
    }

    /* Engine view: three temperature tiles, a strip with boost, rpm, speed. */
    static final int TILE_X0 = 163;
    static final int TILE_W = 150;
    static final int TILE_GAP = 12;

    /* MIBDash: a manual gearbox has no oil temperature - two tiles, centred. */
    private static int tiles() {
        return Car.manual() ? 2 : 3;
    }

    private static int tileX(int i, int n) {
        return TILE_X0 + (3 - n) * (TILE_W + TILE_GAP) / 2 + i * (TILE_W + TILE_GAP);
    }

    private void engineBase() {
        frame(t(T_ENGINE), carPos(CAR_ENGINE), carPages(), T_HINT_CAR);
        int n = tiles();
        for (int i = 0; i < n; i++) {
            int x = tileX(i, n);
            panel(x, 54, x + TILE_W, 178, true, false);
            int cx = x + TILE_W / 2;
            if (i > 0) {
                centre(t(T_OIL + i), F_LABEL, cx, 64, C_DIM);   // tile 0: label with its value
            }
            centre(t(T_DEGC), F_UNIT, cx, 152, C_DIM);
        }
        panel(TILE_X0, 182, TILE_X0 + 3 * TILE_W + 2 * TILE_GAP, 232, false, false);
        int[] lab = {T_BOOST, T_RPM, airPair() ? T_IAT_STRIP : T_AIR_STRIP, T_VOLT};   // rc4: one or two air temperatures
        for (int i = 0; i < 4; i++) {
            centre(t(lab[i]), F_SMALL, STRIP4[i], 186, C_DIM);
            if (i > 0) {
                rect((STRIP4[i - 1] + STRIP4[i]) / 2, 190, 1, 37, C_SEP, 255);
            }
        }
    }

    /* Column centres of the engine strip (boost, rpm, speed, voltage). */
    private static final int[] STRIP4 = {222, 340, 458, 576};

    private void engineValues() {
        int n = tiles();
        for (int i = 0; i < n; i++) {
            int cx = tileX(i, n) + TILE_W / 2;
            int v = Obd.get(Obd.OIL + i);
            if (i == 0) {
                centre(t(T_OIL), F_LABEL, cx, 64, C_DIM);   // rc1: always oil (intake air has its own place)
            }
            centre(number(v), F_BIG, cx, 80, C_TEXT);
        }
        int b = Obd.get(Obd.BST);
        String boost;
        if (b == Integer.MIN_VALUE) {
            boost = "--";
        } else {
            int a = b < 0 ? -b : b;
            StringBuffer s = new StringBuffer(8);
            if (b < 0) {
                s.append('-');
            }
            s.append(a / 10).append('.').append(a % 10);
            boost = s.toString();
        }
        centre(boost, F_MID, STRIP4[0], 200, C_TEXT);
        centre(number(Obd.get(Obd.RPM)), F_MID, STRIP4[1], 200, C_TEXT);
        // rc3: two air temperatures in one cell: before / after the intercooler
        // (F_MID has digits only: two numbers, the slash in the label font)
        if (airPair()) {
            centre(number(Obd.get(Obd.IAT)), F_MID, STRIP4[2] - 30, 200, C_TEXT);
            centre("/", F_LABEL, STRIP4[2], 206, C_DIM);
            centre(number(Obd.get(Obd.IAT2)), F_MID, STRIP4[2] + 30, 200, C_TEXT);
        } else {
            centre(number(Obd.get(Obd.IAT)), F_MID, STRIP4[2], 200, C_TEXT);
        }
        int u = Obd.get(Obd.VOLT);
        centre(u == Integer.MIN_VALUE ? "--" : tenthsOf(u, 10), F_MID, STRIP4[3], 200,
            u != Integer.MIN_VALUE && (u < 1200 || u > 1500) ? C_AMBER : C_TEXT);
    }

    /* DPF page: soot calculated / measured (manufacturer data, later), the
     * average distance between regenerations, the load bar (standard OBD
     * "normalised regeneration trigger") with the regeneration state,
     * differential pressure, temperatures before and after the filter.
     * Values the ESP32 does not send show "--". */
    private void dpfBase() {
        frame(t(T_DPF), carPos(CAR_DPF), carPages(), T_HINT_CAR);
        for (int i = 0; i < 3; i++) {
            int x = TILE_X0 + i * (TILE_W + TILE_GAP);
            panel(x, 54, x + TILE_W, 136, true, false);
            centre(t(T_SOOT_CALC + i), F_LABEL, x + TILE_W / 2, 62, C_DIM);
        }
        int x1 = TILE_X0 + 3 * TILE_W + 2 * TILE_GAP;
        panel(TILE_X0, 140, x1, 178, false, false);
        left(t(T_FILL), F_SMALL, TILE_X0 + 16, 143, C_DIM);
        rect(TILE_X0 + 16, 158, 244, 8, C_TRACK, 255);
        panel(TILE_X0, 182, x1, 232, false, false);
        centre(t(T_EGT), F_SMALL, 400, 186, C_DIM);   // T_DP: with its value
        centre(t(T_ASH), F_SMALL, 550, 186, C_DIM);
        rect(325, 190, 1, 37, C_SEP, 255);
        rect(475, 190, 1, 37, C_SEP, 255);
    }

    private void dpfValues() {
        String[] units = {"g", "g", "km"};
        int[] keys = {Obd.SOOTC, Obd.SOOTS, Obd.DPFKM};
        for (int i = 0; i < 3; i++) {
            int cx = TILE_X0 + i * (TILE_W + TILE_GAP) + TILE_W / 2;
            int v = Obd.get(keys[i]);
            String s = i < 2 ? tenths(v) : number(v);
            if (v == Integer.MIN_VALUE) {
                centre(s, F_BIG2, cx, 78, C_TEXT);
                continue;
            }
            int w = width(s, F_BIG2) + 4 + width(units[i], F_UNIT);
            int x = cx - w / 2;
            int y = i == 2 ? 72 : 78;
            left(s, F_BIG2, x, y, C_TEXT);
            left(units[i], F_UNIT, x + width(s, F_BIG2) + 4, y + 22, C_DIM);
        }
        // time since the regeneration under the km: "4 h 05 min"
        int mins = Obd.get(Obd.DPFT);
        if (mins != Integer.MIN_VALUE && mins >= 0) {
            StringBuffer tm = new StringBuffer(16);
            tm.append(mins / 60).append(" h ");
            if (mins % 60 < 10) {
                tm.append('0');
            }
            tm.append(mins % 60).append(" min");
            centre(tm.toString(), F_SMALL, TILE_X0 + 2 * (TILE_W + TILE_GAP) + TILE_W / 2, 118, C_DIM);
        }
        int regen = Obd.get(Obd.REGEN);
        int kind = regenKind();
        boolean active = kind == 2;
        int fill = Obd.get(Obd.FILL);
        if (fill != Integer.MIN_VALUE) {
            int f = fill < 0 ? 0 : fill > 100 ? 100 : fill;
            rect(TILE_X0 + 16, 158, 244 * f / 100, 8, active ? C_AMBER : C_TEXT, 255);
            StringBuffer p = new StringBuffer(String.valueOf(f));
            left(p.toString(), F_MID, TILE_X0 + 270, 147, C_TEXT);
            left("%", F_VALUE, TILE_X0 + 274 + width(p.toString(), F_MID), 153, C_DIM);
            // beta5d: estimated from soot with the default threshold (2.0 TDI, not learned yet)
            if (Obd.get(Obd.FILLEST) == 1) {
                left(t(T_FILL_EST), F_SMALL, TILE_X0 + 22 + width(t(T_FILL), F_SMALL), 143, C_DIM);
            }
        } else {
            left("--", F_MID, TILE_X0 + 270, 147, C_TEXT);
        }
        int x1 = TILE_X0 + 3 * TILE_W + 2 * TILE_GAP;
        if (kind == 1) {
            right(t(T_PASSIVE), F_VALUE, x1 - 14, 144, C_DIM);
        } else if (regen != Integer.MIN_VALUE && regen >= 0 && regen <= 2) {
            StringBuffer st = new StringBuffer(t(T_REGEN_NONE + regen));
            int pr = Obd.get(Obd.REGP);
            if (active && pr != Integer.MIN_VALUE) {
                st.append(' ').append(pr).append(" %");
            }
            right(st.toString(), F_VALUE, x1 - 14, 144, regen == 0 ? C_DIM : C_AMBER);
        }
        int avg = Obd.get(Obd.DPFAVG);
        int rt = Obd.get(Obd.REGT);
        if (active && rt == 1) {
            right(t(T_REGT + rt), F_SMALL, x1 - 14, 161, C_AMBER);
        } else if (avg != Integer.MIN_VALUE) {
            StringBuffer a = new StringBuffer(t(T_AVG));
            a.append(avg).append(" km");
            right(a.toString(), F_SMALL, x1 - 14, 161, C_DIM);
        }
        // beta4b: no DPF pressure from this engine (2.0 TDI) -> fuel flow
        int dp = Obd.get(Obd.DPFDP);
        int fl = Obd.get(Obd.FUEL);
        if (dp == Integer.MIN_VALUE && fl != Integer.MIN_VALUE) {
            centre(t(T_FUEL_LH), F_SMALL, 250, 186, C_DIM);
            centre(tenths(fl), F_MID, 250, 200, C_TEXT);
        } else {
            centre(t(T_DP), F_SMALL, 250, 186, C_DIM);
            centre(number(dp), F_MID, 250, 200, C_TEXT);
        }
        centre(number(Obd.get(Obd.EGT1)), F_MID, 400, 200, active ? C_AMBER : C_TEXT);
        centre(number(Obd.get(Obd.EGT2)), F_MID, 550, 200, active ? C_AMBER : C_TEXT);
    }

    /* Tenths as "12.3"; "--" when not known. */
    private static String tenths(int v) {
        if (v == Integer.MIN_VALUE) {
            return "--";
        }
        int a = v < 0 ? -v : v;
        StringBuffer s = new StringBuffer(8);
        if (v < 0) {
            s.append('-');
        }
        s.append(a / 10).append('.').append(a % 10);
        return s.toString();
    }

    /* ------------------------------------------- DPF regeneration warning */

    private void warnBase(int arg) {
        boolean done = arg == 1;
        int[] c = done ? C_GOOD : C_AMBER;
        panel(150, 30, 650, 232, false, false);
        rect(150, 30, 500, 4, c, 255);
        rect(150, 229, 500, 3, c, 255);
        // warning triangle (faults icon, both layers in the warning colour)
        char ic = (char) (0xE000 + 2 * 3);
        left(String.valueOf(ic), F_ICON, 176, 72, c);
        left(String.valueOf((char) (ic + 1)), F_ICON, 176, 72, c);
        int x = 290;
        left(t(done ? T_W_DONE : T_W_HEAD), F_HEAD, x, 62, c);
        left(t(done ? T_W_DONE2 : T_W_LINE), F_TITLE, x, 98, C_TEXT);
        if (!done) {
            String[] lines = wrap(t(T_W_NOTE), F_VALUE, 340, 2);
            for (int i = 0; i < lines.length; i++) {
                left(lines[i], F_VALUE, x, 124 + i * 18, C_DIM);
            }
        }
        centre(t(T_W_HINT), F_HINT, 400, hintY, C_HINT);
    }

    private void warnValues(int arg) {
        if (arg == 1) {
            return;
        }
        int x = 290;
        int pr = Obd.get(Obd.REGP);
        int egt = Obd.get(Obd.EGT1);
        StringBuffer b = new StringBuffer(48);
        if (pr != Integer.MIN_VALUE) {
            b.append(t(T_W_PROGRESS)).append(pr).append(" %");
        }
        if (egt != Integer.MIN_VALUE) {
            if (b.length() > 0) {
                b.append("   ·   ");
            }
            b.append(t(T_W_EGT)).append(egt).append(" °C");
        }
        if (b.length() > 0) {
            left(b.toString(), F_TITLE, x, 178, C_TEXT);
        }
        int fill = Obd.get(Obd.FILL);
        if (fill != Integer.MIN_VALUE) {
            int f = fill < 0 ? 0 : fill > 100 ? 100 : fill;
            rect(x, 204, 330, 8, C_TRACK, 255);
            rect(x, 204, 330 * f / 100, 8, C_AMBER, 255);
        }
    }

    /* -------------------------------------------------- trip statistics */

    private void statsBase() {
        frame(t(T_STATS), carPos(CAR_STATS), carPages(), T_HINT_CAR);
        for (int i = 0; i < 3; i++) {
            int x = TILE_X0 + i * (TILE_W + TILE_GAP);
            panel(x, 54, x + TILE_W, 126, true, false);
            centre(t(T_VMAX + i), F_LABEL, x + TILE_W / 2, 60, C_DIM);
        }
        int x1 = TILE_X0 + 3 * TILE_W + 2 * TILE_GAP;
        panel(TILE_X0, 130, x1, 232, false, false);
        rect(400, 136, 1, 90, C_SEP, 255);
        for (int r = 0; r < 4; r++) {
            int y = 136 + r * 24;
            if (r < 3 || !Car.petrol()) {
                left(t(T_DIST + r), F_VALUE, TILE_X0 + 14, y + 2, C_DIM);
            }
            if (r < 3 || !Car.manual()) {
                left(t(T_DIST + 4 + r), F_VALUE, 414, y + 2, C_DIM);
            }
            if (r < 3) {
                rect(TILE_X0 + 14, y + 22, 400 - TILE_X0 - 28, 1, C_TRACK, 255);
                rect(414, y + 22, x1 - 428, 1, C_TRACK, 255);
            }
        }
    }

    private void statsValues() {
        int x1 = TILE_X0 + 3 * TILE_W + 2 * TILE_GAP;
        int b = Trip.get(Trip.BST);
        String[] big = {
            number(Trip.get(Trip.VMAX)),
            b == Trip.NONE ? "--" : hundredths(b < 0 ? 0 : b / 10),
            number(Trip.get(Trip.RPM)),
        };
        String[] units = {"km/h", "bar", "/min"};
        for (int i = 0; i < 3; i++) {
            int cx = TILE_X0 + i * (TILE_W + TILE_GAP) + TILE_W / 2;
            int w = width(big[i], F_BIG2) + 4 + width(units[i], F_UNIT);
            int x = cx - w / 2;
            left(big[i], F_BIG2, x, 74, C_TEXT);
            left(units[i], F_UNIT, x + width(big[i], F_BIG2) + 4, 96, C_DIM);
        }
        int dist = Trip.get(Trip.DIST);
        int time = Trip.get(Trip.TIME);
        int fuel = Trip.get(Trip.FUEL);
        int regen = Trip.get(Trip.REGEN);
        String[] v = new String[8];
        v[0] = dist == Trip.NONE ? "--" : join(tenthsOf(dist, 100), " km");
        if (time == Trip.NONE) {
            v[1] = "--";
        } else {
            StringBuffer tm = new StringBuffer(16);
            int m = time / 60;
            tm.append(m / 60).append(" h ");
            if (m % 60 < 10) {
                tm.append('0');
            }
            tm.append(m % 60).append(" min");
            v[1] = tm.toString();
        }
        v[2] = dist == Trip.NONE || time == Trip.NONE || time < 60 ? "--"
            : join(String.valueOf((int) ((long) dist * 36L / 10L / time)), " km/h");
        if (regen == Trip.NONE) {
            v[3] = "--";
        } else if (regen < 30) {
            v[3] = t(T_REGEN_NO);
        } else {
            v[3] = join(String.valueOf((regen + 30) / 60), " min");
        }
        v[4] = fuel == Trip.NONE || dist == Trip.NONE || dist < 500 ? "--"
            : join(tenthsOf((int) ((long) fuel * 1000L / dist), 1), " l/100 km");
        v[5] = fuel == Trip.NONE ? "--" : join(hundredths(fuel / 10), " l");
        v[6] = degrees(Trip.get(Trip.OIL));
        v[7] = degrees(Trip.get(Trip.GBX));
        for (int r = 0; r < 4; r++) {
            int y = 136 + r * 24;
            if (r < 3 || !Car.petrol()) {
                right(v[r], F_TITLE, 386, y, C_TEXT);
            }
            if (r < 3 || !Car.manual()) {
                right(v[4 + r], F_TITLE, x1 - 14, y, C_TEXT);
            }
        }
        if (regen != Trip.NONE && regen >= 30 && !Car.petrol()) {
            right(v[3], F_TITLE, 386, 136 + 3 * 24, C_AMBER);
        }
    }

    private String degrees(int v) {
        return v == Trip.NONE ? "--" : join(String.valueOf(v), " °C");
    }

    private static String join(String a, String b) {
        StringBuffer s = new StringBuffer(a);
        s.append(b);
        return s.toString();
    }

    /* v / div with one decimal ("48.2"), v >= 0. */
    private static String tenthsOf(int v, int div) {
        int t = (v + div / 2) / div;
        StringBuffer s = new StringBuffer(8);
        s.append(t / 10).append('.').append(t % 10);
        return s.toString();
    }

    /* Hundredths as "1.62". */
    private static String hundredths(int v) {
        StringBuffer s = new StringBuffer(8);
        if (v < 0) {
            s.append('-');
            v = -v;
        }
        s.append(v / 100).append('.');
        if (v % 100 < 10) {
            s.append('0');
        }
        s.append(v % 100);
        return s.toString();
    }

    /* Milliseconds as seconds with hundredths ("7.12"). */
    private static String secs(int ms) {
        return hundredths((ms + 5) / 10);
    }

    /* ------------------------------------------------------ performance */

    private void perfBase(int arg) {
        int level = arg >> 12;
        frame(t(T_PERF_MAIN), -1, level == P_RUN ? -1 : T_HINT_LIST);
        if (level == P_MENU) {
            // big live speed on top (perfValues), records, three buttons in a row
            int sel = arg & 255;
            int[] keys = {Perf.B100, Perf.B60, Perf.B200};
            for (int i = 0; i < 3; i++) {
                int x = TILE_X0 + i * (TILE_W + TILE_GAP);
                int cx = x + TILE_W / 2;
                panel(x, 122, x + TILE_W, 188, true, false);
                centre(join(t(T_REC_TILE), t(T_P_LABEL + i)), F_LABEL, cx, 127, C_DIM);
                int ms = Perf.record(keys[i]);
                timeValue(ms, cx, 143, F_MID, C_TEXT);
                if (i == 2 && ms > 0 && Perf.record(Perf.BV200) > 0) {
                    centre(join(String.valueOf(Perf.record(Perf.BV200)), " km/h"), F_SMALL, cx, 171, C_DIM);
                }
                boolean hi = i == sel;
                panel(x, 196, x + TILE_W, 224, false, hi);
                String l = i == 0 ? t(T_P_START) : i == 1 ? t(T_P_CLEAR) : backLabel();
                int[] col = hi ? C_TEXT : C_ROW;
                if (i == 0 && !hi) {
                    col = accent();
                }
                if (i == 1 && !Perf.anyRecord()) {
                    col = C_DOT;
                }
                centre(l, F_TITLE, cx, 200, col);
            }
        } else if (level == P_CONFIRM) {
            int sel = arg & 255;
            panel(LIST_X0 - 24, 54, LIST_X1 + 24, 160, true, false);
            centre(t(T_P_Q), F_TITLE, 400, 68, C_TEXT);
            String[] lines = wrap(t(T_P_NOTE), F_VALUE, LIST_X1 - LIST_X0 + 20, 3);
            int y = 98;
            for (int i = 0; i < lines.length; i++) {
                centre(lines[i], F_VALUE, 400, y, C_DIM);
                y += 18;
            }
            for (int i = 0; i < 2; i++) {
                boolean hi = i == sel;
                int ry = 170 + i * 32;
                panel(LIST_X0 + 60, ry, LIST_X1 - 60, ry + ROW_H, false, hi);
                int[] col = i == 1 ? (hi ? C_TEXT : C_BAD) : (hi ? C_TEXT : C_ROW);
                centre(i == 0 ? t(T_NO) : t(T_YES), F_TITLE, 400, ry + ROW_H / 2 - 10, col);
            }
        } else {
            for (int i = 0; i < 3; i++) {
                int x = TILE_X0 + i * (TILE_W + TILE_GAP);
                panel(x, 162, x + TILE_W, 234, true, false);
            }
        }
    }

    /* "7.12 s" centred (digits in font f, unit small); "--" when 0. */
    private void timeValue(int ms, int cx, int y, int f, int[] c) {
        if (ms <= 0) {
            centre("--", f, cx, y, c);
            return;
        }
        String v = secs(ms);
        int w = width(v, f) + 4 + width("s", F_UNIT);
        int x = cx - w / 2;
        left(v, f, x, y, c);
        left("s", F_UNIT, x + width(v, f) + 4, y + (f == F_BIG2 ? 22 : 4), C_DIM);
    }

    /* Big speed centred at y (live; "--" when not known). */
    private void bigSpeed(int v, int y) {
        String sv = v == Integer.MIN_VALUE ? "--" : String.valueOf(v);
        int w = width(sv, F_BIG) + 6 + width("km/h", F_UNIT);
        int x = 400 - w / 2;
        left(sv, F_BIG, x, y, C_TEXT);
        left("km/h", F_UNIT, x + width(sv, F_BIG) + 6, y + 34, C_DIM);
    }

    private void perfValues(int arg) {
        if ((arg >> 12) == P_MENU) {
            bigSpeed(Obd.get(Obd.SPD), 52);
            return;
        }
        if ((arg >> 12) != P_RUN) {
            return;
        }
        int st = Perf.state();
        int[] acc = accent();
        String head;
        int[] hc = C_TEXT;
        if (st == Perf.NO_ESP) {
            head = t(T_PS_WAIT + 4);
            hc = C_BAD;
        } else if (st == Perf.READY) {
            head = t(T_PS_WAIT + 1);
            hc = C_GOOD;
        } else if (st == Perf.RUN) {
            head = t(T_PS_WAIT + 2);
            hc = acc;
        } else if (st == Perf.DONE) {
            head = t(T_PS_WAIT + 3);
        } else {
            head = t(T_PS_WAIT);
            hc = C_AMBER;
        }
        centre(head, F_TITLE, 400, 50, hc);
        // speed (the ESP32's fast readings during the run)
        bigSpeed(Perf.get(Perf.V), 70);
        // time and distance since the start
        if (st == Perf.RUN || st == Perf.DONE) {
            StringBuffer b = new StringBuffer(24);
            b.append(secs(Perf.get(Perf.T))).append(" s   ·   ").append(Perf.get(Perf.D) / 10).append(" m");
            centre(b.toString(), F_TITLE, 400, 136, C_DIM);
        }
        int[] keys = {Perf.T100, Perf.T60, Perf.T200};
        int[] recKeys = {Perf.B100, Perf.B60, Perf.B200};
        int nr = st == Perf.DONE ? Perf.newRecords() : 0;
        for (int i = 0; i < 3; i++) {
            int x0 = TILE_X0 + i * (TILE_W + TILE_GAP);
            int cx = x0 + TILE_W / 2;
            boolean isNew = (nr & (1 << i)) != 0;
            if (isNew) {
                panel(x0, 162, x0 + TILE_W, 234, true, true);
            }
            centre(t(T_P_LABEL + i), F_LABEL, cx, 168, isNew ? acc : C_DIM);
            timeValue(Perf.get(keys[i]), cx, 186, F_MID, isNew ? C_AMBER : C_TEXT);
            String below;
            int[] bc = C_DIM;
            if (isNew) {
                below = t(T_NEW_REC);
                bc = C_AMBER;
            } else if (i == 2 && Perf.get(Perf.V200) > 0) {
                below = join(String.valueOf(Perf.get(Perf.V200)), " km/h");
            } else {
                int r = Perf.record(recKeys[i]);
                below = r > 0 ? join(join(t(T_REC), secs(r)), " s") : "";
            }
            if (below.length() > 0) {
                centre(below, F_SMALL, cx, 214, bc);
            }
        }
        centre(t(st == Perf.DONE || st == Perf.NO_ESP ? T_HINT_DONE : T_HINT_RUN), F_HINT, 400, hintY, C_HINT);
    }

    /* ------------------------------------------------------ fault codes */

    /* Main card, second line: what the last read found. */
    private String errSummary() {
        if (!Dtc.everRead()) {
            return t(Dtc.reading() ? T_READING : T_ERR_NOT_READ);
        }
        StringBuffer b = new StringBuffer(t(T_ERR_LAST));
        int n = Dtc.total();
        if (n == 0) {
            b.append(t(T_NO_FAULTS));
        } else {
            b.append(n).append(' ').append(faultWord(n));
        }
        return b.toString();
    }

    /* "błąd / błędy / błędów" for n. */
    private String faultWord(int n) {
        int k;
        if (n == 1) {
            k = 0;
        } else if (n % 10 >= 2 && n % 10 <= 4 && (n % 100 < 12 || n % 100 > 14)) {
            k = 1;
        } else {
            k = 2;
        }
        return t(T_FAULT_1 + k);
    }

    /* P6b DPF regeneration from OBD 0x8B: -1 not known, 0 none, 1 passive
     * (bit "in progress" with type passive - seen in the car several minutes
     * at a time while driving at ~350 degC with the soot still rising),
     * 2 active (type active; with the type not reported: also 450 degC or
     * more before the DPF). */
    /* rc4: both air temperatures once the engine has given one after the
     * intercooler (3.0 TDI: none over OBD - then just the air drawn in). */
    private static boolean iat2Seen;

    static boolean airPair() {
        if (!iat2Seen && Obd.get(Obd.IAT2) != Integer.MIN_VALUE) {
            iat2Seen = true;
        }
        return iat2Seen;
    }

    static int regenKind() {
        int regen = Obd.get(Obd.REGEN);
        if (regen == Integer.MIN_VALUE) {
            return -1;
        }
        if (regen != 2) {
            return 0;
        }
        int rt = Obd.get(Obd.REGT);
        if (rt == 1) {
            return 2;
        }
        if (rt == 0) {
            return 1;
        }
        int egt = Obd.get(Obd.EGT1);
        return egt != Integer.MIN_VALUE && egt >= 450 ? 2 : 1;
    }

    /* Clearing is offered only with the car known to stand. */
    static boolean standing() {
        int v = Obd.get(Obd.SPD);
        return v == 0;
    }

    private void errValues(int arg) {
        int u = Obd.get(Obd.VOLT);
        if (u != Integer.MIN_VALUE) {
            right(join(join(t(T_BATT), tenthsOf(u, 10)), " V"), F_SMALL, 630, 16,
                u < 1200 || u > 1500 ? C_AMBER : C_DIM);
        }
        int level = arg >> 12;
        int mod = (arg >> 8) & 15;
        int sel = arg & 255;
        if (level == E_MODULES) {
            errModules(sel);
        } else if (level == E_CODES) {
            errCodes(mod, sel);
        } else if (level == E_DETAIL) {
            errDetail(mod, sel);
        } else if (level == E_CONFIRM) {
            errConfirm(sel);
        } else {
            errResult();
        }
    }

    static final int ROW_STEP = 30;
    static final int ROW_H = 26;
    /* The list being drawn: top and rows shown at once. */
    private int rowTop = 56;
    private int rowsShown = LIST_ROWS;

    private void list(int top, int rows) {
        rowTop = top;
        rowsShown = rows;
    }

    /* First row shown so that sel is visible. */
    private int firstRow(int sel, int n) {
        if (n <= rowsShown) {
            return 0;
        }
        int f = sel - rowsShown / 2 + 1;
        if (f < 0) {
            f = 0;
        }
        if (f > n - rowsShown) {
            f = n - rowsShown;
        }
        return f;
    }

    /* Row frame; returns the text y. */
    private int row(int i, int first, boolean hi) {
        int y = rowTop + (i - first) * ROW_STEP;
        panel(LIST_X0, y, LIST_X1, y + ROW_H, false, hi);
        return y + ROW_H / 2 - 10;
    }

    /* Scroll bar right of the list when it does not fit. */
    private void scrollBar(int first, int n) {
        if (n <= rowsShown) {
            return;
        }
        int h = rowsShown * ROW_STEP - (ROW_STEP - ROW_H);
        int x = LIST_X1 + 8;
        rect(x, rowTop, 3, h, C_TRACK, 255);
        int th = h * rowsShown / n;
        int ty = rowTop + (h - th) * first / (n - rowsShown);
        rect(x, ty, 3, th, accent(), 255);
    }

    /* beta3a: a manual gearbox has no gearbox module: its row (1) is left out.
     * pos = place on the screen, row = E_ROW_* / module number. */
    static int errRows() {
        return Car.manual() ? E_ROWS - 1 : E_ROWS;
    }

    static int errRowAt(int pos) {
        return Car.manual() && pos >= 1 ? pos + 1 : pos;
    }

    static int errPosOf(int row) {
        return Car.manual() && row >= 1 ? row - 1 : row;
    }

    private void errModules(int sel) {
        list(56, LIST_ROWS);
        int rows = errRows();
        int first = firstRow(errPosOf(sel), rows);
        boolean busy = Dtc.reading() || Dtc.clearState() == Dtc.CLR_RUNNING;
        for (int p = first; p < rows && p < first + LIST_ROWS; p++) {
            int i = errRowAt(p);
            boolean hi = i == sel;
            int y = row(p, first, hi);
            int[] col = hi ? C_TEXT : C_ROW;
            if (i == E_ROW_BACK) {
                left(backLabel(), F_TITLE, LIST_X0 + 18, y, col);
            } else if (i == E_ROW_READ) {
                left(t(T_REREAD), F_TITLE, LIST_X0 + 18, y, busy ? C_DOT : col);
                if (busy) {
                    right(t(T_READING), F_VALUE, LIST_X1 - 16, y + 2, C_DIM);
                }
            } else if (i == E_ROW_CLEAR) {
                boolean can = standing() && !busy;
                left(t(T_CLEAR_ALL), F_TITLE, LIST_X0 + 18, y, can ? (hi ? C_TEXT : C_BAD) : C_DOT);
                if (!standing()) {
                    right(t(T_ONLY_STOP), F_VALUE, LIST_X1 - 16, y + 2, C_DIM);
                }
            } else {
                left(t(T_MODS + i), F_TITLE, LIST_X0 + 18, y, col);
                int st = Dtc.state(i);
                String v;
                int[] vc = C_DIM;
                if (st == Dtc.READING) {
                    v = t(T_READING);
                } else if (st == Dtc.OK) {
                    int n = Dtc.count(i);
                    if (n == 0) {
                        v = t(T_NO_FAULTS);
                        vc = C_GOOD;
                    } else {
                        StringBuffer b = new StringBuffer();
                        b.append(n).append(' ').append(faultWord(n)).append("  ›");
                        v = b.toString();
                        vc = C_AMBER;
                    }
                } else if (st == Dtc.NO_RESPONSE) {
                    v = t(T_NO_RESP);
                } else if (st == Dtc.ERROR) {
                    v = t(T_READ_ERR);
                } else {
                    v = t(T_NOT_READ);
                }
                right(v, F_VALUE, LIST_X1 - 16, y + 2, vc);
            }
        }
        scrollBar(first, rows);
    }

    /* Codes of one module, then Back. */
    private void errCodes(int mod, int sel) {
        crumb(t(T_MODS + mod));
        int n = Dtc.count(mod);
        int rows = n + 1;
        if (n == 0) {
            centre(t(Dtc.state(mod) == Dtc.READING ? T_READING : T_NO_FAULTS_MOD), F_VALUE, 400, 120, C_DIM);
            int y = 160;
            panel(LIST_X0, y, LIST_X1, y + ROW_H, false, true);
            left(backLabel(), F_TITLE, LIST_X0 + 18, y + ROW_H / 2 - 10, C_TEXT);
            return;
        }
        list(64, 5);
        int first = firstRow(sel, rows);
        for (int i = first; i < rows && i < first + LIST_ROWS; i++) {
            boolean hi = i == sel;
            int y = row(i, first, hi);
            int[] col = hi ? C_TEXT : C_ROW;
            if (i == n) {
                left(backLabel(), F_TITLE, LIST_X0 + 18, y, col);
                continue;
            }
            int st = Dtc.status(mod, i);
            String lab = Dtc.label(mod, i);
            left(lab, F_TITLE, LIST_X0 + 18, y, (st & 1) != 0 ? C_AMBER : col);
            String stText = statusShort(st);
            int sw = width(stText, F_SMALL);
            right(stText, F_SMALL, LIST_X1 - 14, y + 4, (st & 1) != 0 ? C_AMBER : C_DIM);
            String d = Dtc.describeAt(mod, i, lang());
            if (d == null && Dtc.kind(mod, i) == Dtc.K_VAG) {
                d = t(T_VAG_SHORT);
            }
            if (d != null) {
                int x = LIST_X0 + 30 + Math.max(50, width(lab, F_TITLE));
                left(fit(d, F_VALUE, LIST_X1 - 26 - sw - x), F_VALUE, x, y + 2, C_DIM);
            }
        }
        scrollBar(first, rows);
    }

    private String statusShort(int st) {
        if ((st & 1) != 0) {
            return t(T_ACTIVE);
        }
        if ((st & 0x08) != 0) {
            return t(T_STORED);
        }
        if ((st & 0x04) != 0) {
            return t(T_PENDING);
        }
        return t(T_SPORADIC);
    }

    private void crumb(String what) {
        StringBuffer b = new StringBuffer(t(T_ERRORS));
        b.append("  ›  ").append(what);
        left(b.toString(), F_SMALL, LIST_X0, 46, C_DIM);
    }

    /* One code: name, module, status, failure type, description, Back. */
    private void errDetail(int mod, int k) {
        int c = Dtc.code(mod, k);
        int st = Dtc.status(mod, k);
        crumb(t(T_MODS + mod));
        panel(LIST_X0 - 24, 60, LIST_X1 + 24, 200, true, false);
        int x = LIST_X0 - 6;
        boolean active = (st & 1) != 0;
        int kd = Dtc.kind(mod, k);
        left(Dtc.label(mod, k), F_HEAD, x, 70, active ? C_AMBER : C_TEXT);
        StringBuffer stb = new StringBuffer(statusShort(st));
        if ((st & 0x80) != 0) {
            stb.append("  ·  ").append(t(T_MIL));
        }
        right(stb.toString(), F_TITLE, LIST_X1 + 8, 76, active ? C_AMBER : C_DIM);
        int y = 106;
        String d = Dtc.describeAt(mod, k, lang());
        String none = kd == Dtc.K_VAG ? t(T_VAG_DESC) : t(T_NO_DESC);
        String[] lines = wrap(d != null ? d : none, F_VALUE, LIST_X1 - LIST_X0 + 30, 3);
        for (int i = 0; i < lines.length; i++) {
            left(lines[i], F_VALUE, x, y, d != null ? C_TEXT : C_DIM);
            y += 18;
        }
        StringBuffer ty = new StringBuffer();
        if (kd == Dtc.K_VAG) {
            ty.append(t(T_TYPE_VAG));
        } else if (kd == Dtc.K_OBD3) {
            ty.append(t(T_TYPE_OBD3));
        } else if (kd == Dtc.K_OBD7) {
            ty.append(t(T_TYPE_OBD7));
        } else {
            ty.append(t(T_TYPE)).append(": ");
            String f = Dtc.failureType(c, lang());
            if (f != null && (c & 0xff) != 0) {
                ty.append(f).append("  ");
            }
            ty.append('(').append(Dtc.ftbHex(c)).append(')');
        }
        StringBuffer sb = new StringBuffer(t(T_STATUS));
        sb.append(": 0x").append(Dtc.ftbHex(st));
        left(fit(ty.toString(), F_SMALL, LIST_X1 - LIST_X0 - 60), F_SMALL, x, 172, C_DIM);
        right(sb.toString(), F_SMALL, LIST_X1 + 8, 172, C_DIM);
        int by = 208;
        panel(LIST_X0, by, LIST_X1, by + ROW_H, false, true);
        left(backLabel(), F_TITLE, LIST_X0 + 18, by + ROW_H / 2 - 10, C_TEXT);
    }

    private void errConfirm(int sel) {
        panel(LIST_X0 - 24, 54, LIST_X1 + 24, 160, true, false);
        centre(t(T_CONFIRM_Q), F_TITLE, 400, 68, C_TEXT);
        String[] lines = wrap(t(T_CONFIRM_N), F_VALUE, LIST_X1 - LIST_X0 + 20, 3);
        int y = 98;
        for (int i = 0; i < lines.length; i++) {
            centre(lines[i], F_VALUE, 400, y, C_DIM);
            y += 18;
        }
        for (int i = 0; i < 2; i++) {
            boolean hi = i == sel;
            int ry = 170 + i * 32;
            panel(LIST_X0 + 60, ry, LIST_X1 - 60, ry + ROW_H, false, hi);
            int[] col = i == 1 ? (hi ? C_TEXT : C_BAD) : (hi ? C_TEXT : C_ROW);
            centre(i == 0 ? t(T_NO) : t(T_YES), F_TITLE, 400, ry + ROW_H / 2 - 10, col);
        }
    }

    private void errResult() {
        panel(LIST_X0 - 24, 60, LIST_X1 + 24, 170, true, false);
        int cs = Dtc.clearState();
        String head;
        int[] col = C_TEXT;
        if (cs == Dtc.CLR_RUNNING || cs == Dtc.CLR_NONE) {
            head = t(T_CLEARING);
        } else if (cs == Dtc.CLR_OK) {
            head = t(T_CLR_OK);
            col = C_GOOD;
        } else if (cs == Dtc.CLR_BLOCKED) {
            head = t(T_CLR_BLOCKED);
            col = C_BAD;
        } else if (cs == Dtc.CLR_COND) {
            head = t(T_CLR_COND);
            col = C_AMBER;
        } else {
            head = t(T_CLR_PARTIAL);
            col = C_AMBER;
        }
        centre(head, F_HEAD, 400, 82, col);
        if (cs != Dtc.CLR_RUNNING && cs != Dtc.CLR_NONE) {
            StringBuffer b = new StringBuffer();
            if (Dtc.reading()) {
                b.append(t(T_READING));
            } else {
                b.append(t(T_CLR_AFTER));
                int n = Dtc.total();
                if (n == 0) {
                    b.append(t(T_NO_FAULTS));
                } else {
                    b.append(n).append(' ').append(faultWord(n));
                }
            }
            centre(b.toString(), F_VALUE, 400, 128, C_DIM);
            if (cs == Dtc.CLR_COND) {
                centre(fit(t(T_CLR_COND2), F_SMALL, LIST_X1 - LIST_X0 + 40), F_SMALL, 400, 150, C_DIM);
            }
        }
        int by = 190;
        panel(LIST_X0, by, LIST_X1, by + ROW_H, false, true);
        left(backLabel(), F_TITLE, LIST_X0 + 18, by + ROW_H / 2 - 10, C_TEXT);
    }

    /* The text cut to w pixels with "…". */
    private String fit(String s, int f, int w) {
        if (width(s, f) <= w) {
            return s;
        }
        int n = s.length();
        while (n > 0) {
            n--;
            StringBuffer b = new StringBuffer(s.substring(0, n));
            while (b.length() > 0 && b.charAt(b.length() - 1) == ' ') {
                b.setLength(b.length() - 1);
            }
            b.append('…');
            if (width(b.toString(), f) <= w) {
                return b.toString();
            }
        }
        return "";
    }

    /* Word wrap into at most max lines of w pixels (the last one cut). */
    private String[] wrap(String s, int f, int w, int max) {
        String[] out = new String[max];
        int n = 0;
        int i = 0;
        int len = s.length();
        while (i < len && n < max) {
            while (i < len && s.charAt(i) == ' ') {
                i++;
            }
            if (i >= len) {
                break;
            }
            if (n == max - 1) {
                out[n++] = fit(s.substring(i), f, w);
                break;
            }
            int end = i;
            int lastFit = -1;
            while (end <= len) {
                if (end == len || s.charAt(end) == ' ') {
                    if (width(s.substring(i, end), f) <= w) {
                        lastFit = end;
                    } else {
                        break;
                    }
                    if (end == len) {
                        break;
                    }
                }
                end++;
            }
            if (lastFit < 0) {
                out[n++] = fit(s.substring(i), f, w);
                break;
            }
            out[n++] = s.substring(i, lastFit);
            i = lastFit;
        }
        String[] r = new String[n];
        System.arraycopy(out, 0, r, 0, n);
        return r;
    }

    /* Games list: Tetris (with the best score), Back. */
    private void gamesBase(int sel) {
        frame(t(T_GAMES), -1, T_HINT_LIST);
        for (int i = 0; i < 2; i++) {
            int y = 56 + i * 36;
            panel(LIST_X0, y, LIST_X1, y + 32, false, i == sel);
            int cy = y + 16;
            int[] col = i == sel ? C_TEXT : C_ROW;
            if (i == 1) {
                left(backLabel(), F_TITLE, LIST_X0 + 18, cy - 10, col);
                continue;
            }
            left("Tetris", F_TITLE, LIST_X0 + 18, cy - 10, col);
            StringBuffer v = new StringBuffer(t(T_BEST_SHORT));
            v.append(": ").append(Game.best()).append("  ›");
            right(v.toString(), F_VALUE, LIST_X1 - 16, cy - 8, C_DIM);
        }
    }

    private void gameBase() {
        frame(t(T_GAME), -1, -1);
        panel(BX - 4, BY - 4, BX + Game.COLS * CELL + 3, BY + Game.ROWS * CELL + 3, true, false);
        panel(506, BY - 4, 626, BY + Game.ROWS * CELL + 3, true, false);
        rect(BX, BY, Game.COLS * CELL, Game.ROWS * CELL, C_BOARD, 255);
        for (int x = 0; x < Game.COLS; x++) {
            for (int y = 0; y < Game.ROWS; y++) {
                rect(BX + x * CELL + 1, BY + y * CELL + 1, CELL - 2, CELL - 2, C_CELL, 255);
            }
        }
        centre(t(T_SCORE), F_SMALL, 566, 66, C_DIM);
        centre(t(T_LINES), F_SMALL, 566, 116, C_DIM);
        centre(t(T_LEVEL), F_SMALL, 566, 166, C_DIM);
    }

    /* sel: highlighted row of the box when the game is not running
     * (0 Start, 1 Back). */
    private void gameValues(int sel) {
        int st = Game.snapshot(cells, numbers);
        for (int x = 0; x < Game.COLS; x++) {
            for (int y = 0; y < Game.ROWS; y++) {
                int v = cells[x][y];
                if (v > 0) {
                    int[] c = PIECE[v - 1];
                    rect(BX + x * CELL + 1, BY + y * CELL + 1, CELL - 2, CELL - 2, c, 255);
                    int lift = c[0] + 40 > 235 ? 235 : c[0] + 40;
                    rect(BX + x * CELL + 1, BY + y * CELL + 1, CELL - 2, 2, new int[] {lift, c[1], c[2]}, 255);
                }
            }
        }
        centre(String.valueOf(numbers[0]), F_MID, 566, 80, C_TEXT);
        centre(String.valueOf(numbers[1]), F_MID, 566, 130, C_TEXT);
        centre(String.valueOf(numbers[2]), F_MID, 566, 180, C_TEXT);
        if (st == Game.RUNNING) {
            centre(t(T_HINT_GAME), F_HINT, 400, hintY, C_HINT);
            return;
        }
        boolean drive = Menu.driving();
        if (st == Game.PAUSED) {
            // beta3b: pause box (list button, or the car moves)
            int pw = 272;
            int ph = 76;
            int px0 = BX + (Game.COLS * CELL - pw) / 2;
            int py0 = (BY + (Game.ROWS * CELL - ph) / 2) & ~1;
            panel(px0, py0, px0 + pw, py0 + ph, true, false);
            int pcx = BX + Game.COLS * CELL / 2;
            if (drive) {
                centre(t(T_DRIVE), F_TITLE, pcx, py0 + 12, C_AMBER);
                centre(t(T_DRIVE2), F_SMALL, pcx, py0 + 44, C_DIM);
                centre(t(T_LEAVE_HINT), F_HINT, 400, hintY, C_HINT);
            } else {
                centre(t(T_PAUSE), F_TITLE, pcx, py0 + 26, C_TEXT);
                centre(t(T_PAUSE_HINT), F_HINT, 400, hintY, C_HINT);
            }
            return;
        }
        centre(t(drive ? T_DRIVE2 : T_HINT_LIST), F_HINT, 400, hintY, drive ? C_AMBER : C_HINT);
        int boxW = 272;
        int boxH = st == Game.OVER ? 146 : 116;
        int bx = BX + (Game.COLS * CELL - boxW) / 2;
        int by = (BY + (Game.ROWS * CELL - boxH) / 2) & ~1;
        panel(bx, by, bx + boxW, by + boxH, true, false);
        int cx = BX + Game.COLS * CELL / 2;
        int y = by + 10;
        if (st == Game.OVER) {
            centre(t(T_OVER), F_TITLE, cx, y, C_TEXT);
            y += 30;
        }
        for (int i = 0; i < 2; i++) {
            int ry = y + i * 30;
            panel(cx - 100, ry, cx + 100, ry + 26, false, i == sel);
            String label = i == 0 ? t(T_START) : backLabel();
            centre(label, F_TITLE, cx, ry + 3, i == sel ? C_TEXT : C_ROW);
        }
        y += 64;
        StringBuffer b = new StringBuffer(t(T_BEST));
        b.append("  ");
        String best = String.valueOf(numbers[3] < 0 ? 0 : numbers[3]);
        int w = width(b.toString(), F_SMALL) + width(best, F_MID);
        int x = cx - w / 2;
        left(b.toString(), F_SMALL, x, y + 8, C_DIM);
        left(best, F_MID, x + width(b.toString(), F_SMALL), y, C_TEXT);
    }

    /* Settings lists. list: level * 256 + sub * 16 + selected row
     * (Menu.listState()); level 0 = top list. */
    private void settingsBase(int list) {
        int level = list / 256;
        int sub = (list / 16) % 16;
        int sel = list % 16;
        frame(t(T_SETTINGS), -1, T_HINT_LIST);
        int[] acc = accent();
        if (level == 0) {
            int top = 56;
            int rh = 32;
            for (int i = 0; i < 4; i++) {
                int y = top + i * 36;
                panel(LIST_X0, y, LIST_X1, y + rh, false, i == sel);
                int cy = y + rh / 2;
                int[] col = i == sel ? C_TEXT : C_ROW;
                if (i == 3) {
                    left(backLabel(), F_TITLE, LIST_X0 + 18, cy - 10, col);
                    continue;
                }
                left(t(T_ACCENT + i), F_TITLE, LIST_X0 + 18, cy - 10, col);
                StringBuffer v = new StringBuffer(valueName(i, Settings.get(i)));
                v.append("  ›");
                right(v.toString(), F_VALUE, LIST_X1 - 16, cy - 8, C_DIM);
            }
            return;
        }
        // crumb: SETTINGS > Accent colour
        StringBuffer crumb = new StringBuffer(t(T_SETTINGS));
        crumb.append("  ›  ").append(t(T_ACCENT + sub));
        left(crumb.toString(), F_SMALL, LIST_X0, 54, C_DIM);
        int n = Settings.COUNT[sub] + 1;
        int top = 70;
        int rh = n > 4 ? 24 : 28;
        int step = n > 4 ? 28 : 32;
        int current = Settings.get(sub);
        for (int i = 0; i < n; i++) {
            int y = top + i * step;
            panel(LIST_X0, y, LIST_X1, y + rh, false, i == sel);
            int cy = y + rh / 2;
            int[] col = i == sel ? C_TEXT : C_ROW;
            if (i == n - 1) {
                left(backLabel(), F_TITLE, LIST_X0 + 18, cy - 10, col);
                continue;
            }
            int tx = LIST_X0 + 18;
            if (sub == Settings.ACCENT) {
                int[] c = Settings.ACCENT_RGB[i];
                rect(tx, cy - 6, 12, 12, yuv(c[0], c[1], c[2]), 255);
                tx += 22;
            }
            left(valueName(sub, i), F_TITLE, tx, cy - 10, col);
            if (i == current) {
                left("✓", F_CHECK, LIST_X1 - 30, cy - 11, acc);
            }
        }
    }

    private String backLabel() {
        StringBuffer b = new StringBuffer("‹  ");
        b.append(t(T_BACK));
        return b.toString();
    }

    private String valueName(int setting, int v) {
        int id = setting == Settings.ACCENT ? T_COLOURS : setting == Settings.SKIN ? T_SKINS : T_LANGS;
        return t(id + v);
    }

    /* ------------------------------------------------------------ drawing */

    /* Audi-like panel: dark translucent fill (opaque on the black skin),
     * thin light border with rounded corners, accent bar top left.
     * hi: highlighted row (lighter fill, accent border, accent bar left).
     * Corners inclusive, as in the mock-up. */
    private void panel(int x0, int y0, int x1, int y1, boolean bar, boolean hi) {
        int[] acc = accent();
        boolean bl = black();
        int[] fill = bl ? (hi ? C_BLACK_HI : C_BLACK_PANEL) : (hi ? C_PANEL_HI : C_PANEL);
        int fa = bl ? 255 : hi ? 235 : 205;
        int[] edge = hi ? acc : C_LINE;
        int ea = hi ? 200 : 95;
        int[] inset = {2, 1, 0, 0};
        for (int y = y0; y <= y1; y++) {
            int dy = y - y0 < y1 - y ? y - y0 : y1 - y;
            int in = dy < 4 ? inset[dy] : 0;
            int xs = x0 + in;
            int xe = x1 - in;
            boolean edgeRow = dy == 0;
            for (int x = xs; x <= xe; x++) {
                boolean border = edgeRow || x == xs || x == xe;
                if (border) {
                    luma(x, y, edge, ea);
                } else {
                    luma(x, y, fill, fa);
                }
            }
        }
        chromaRect(x0 + 2, y0 + 2, x1 - x0 - 3, y1 - y0 - 3, fill, fa);
        if (bar) {
            rect(x0 + 1, y0, 26, 2, acc, 255);
        }
        if (hi) {
            rect(x0 + 1, y0 + 4, 3, y1 - y0 - 7, acc, 255);
        }
    }

    /* Rectangle, alpha 0..255; chroma for every 2x2 block inside. */
    private void rect(int x0, int y0, int w, int h, int[] c, int a) {
        for (int y = y0; y < y0 + h; y++) {
            for (int x = x0; x < x0 + w; x++) {
                luma(x, y, c, a);
            }
        }
        chromaRect(x0, y0, w, h, c, a);
    }

    private void luma(int x, int y, int[] c, int a) {
        if (x < 0 || x >= H264.W || y < 0 || y >= H264.H) {
            return;
        }
        int i = y * H264.W + x;
        int v = canvas[i] & 0xff;
        canvas[i] = (byte) (v + (c[0] - v) * a / 255);
    }

    private void chromaRect(int x0, int y0, int w, int h, int[] c, int a) {
        int cw = H264.W / 2;
        int ch = H264.H / 2;
        for (int y = (y0 + 1) / 2; y < (y0 + h) / 2 && y < ch; y++) {
            if (y < 0) {
                continue;
            }
            for (int x = (x0 + 1) / 2; x < (x0 + w) / 2 && x < cw; x++) {
                if (x < 0) {
                    continue;
                }
                int i = H264.Y_SIZE + y * cw + x;
                int u = canvas[i] & 0xff;
                canvas[i] = (byte) (u + (c[1] - u) * a / 255);
                int j = i + H264.C_SIZE;
                int v = canvas[j] & 0xff;
                canvas[j] = (byte) (v + (c[2] - v) * a / 255);
            }
        }
    }

    private int slot(char c) {
        int lo = 0;
        int hi = chars.length - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (chars[mid] < c) {
                lo = mid + 1;
            } else if (chars[mid] > c) {
                hi = mid - 1;
            } else {
                return mid;
            }
        }
        return -1;
    }

    /* Width in pixels. */
    int width(String s, int f) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            int k = slot(s.charAt(i));
            if (k >= 0 && gw[f][k] > 0) {
                w += adv16[f][k];
            }
        }
        return (w + 8) >> 4;
    }

    private void centre(String s, int f, int cx, int y, int[] c) {
        left(s, f, cx - width(s, f) / 2, y, c);
    }

    private void right(String s, int f, int rx, int y, int[] c) {
        left(s, f, rx - width(s, f), y, c);
    }

    /* Text with its line box's top left at (x, y). */
    private void left(String s, int f, int x, int y, int[] c) {
        int x16 = x << 4;
        int h = lineH[f];
        for (int i = 0; i < s.length(); i++) {
            int k = slot(s.charAt(i));
            if (k < 0 || gw[f][k] == 0) {
                continue;
            }
            glyph(alpha[f][k], gw[f][k], h, ((x16 + 8) >> 4) + gx[f][k], y, c);
            x16 += adv16[f][k];
        }
    }

    /* Luma towards the colour by the glyph's alpha; chroma at even pixels. */
    private void glyph(byte[] a, int w, int h, int x0, int y0, int[] c) {
        int W = H264.W;
        int cw = W / 2;
        for (int r = 0; r < h; r++) {
            int y = y0 + r;
            if (y < 0 || y >= H264.H) {
                continue;
            }
            for (int k = 0; k < w; k++) {
                int x = x0 + k;
                if (x < 0 || x >= W) {
                    continue;
                }
                int al = a[r * w + k] & 0xff;
                if (al == 0) {
                    continue;
                }
                int i = y * W + x;
                int v = canvas[i] & 0xff;
                canvas[i] = (byte) (v + (c[0] - v) * al / 255);
                if ((x & 1) == 0 && (y & 1) == 0) {
                    int ci = H264.Y_SIZE + (y / 2) * cw + x / 2;
                    int u = canvas[ci] & 0xff;
                    canvas[ci] = (byte) (u + (c[1] - u) * al / 255);
                    int cj = ci + H264.C_SIZE;
                    int vv = canvas[cj] & 0xff;
                    canvas[cj] = (byte) (vv + (c[2] - vv) * al / 255);
                }
            }
        }
    }

    static int[] yuv(int r, int g, int b) {
        // BT.709, limited range, integer
        int y = 16 + (47 * r + 157 * g + 16 * b) / 256;
        int cb = 128 + (-26 * r - 87 * g + 112 * b) / 256;
        int cr = 128 + (112 * r - 102 * g - 10 * b) / 256;
        return new int[] {y, cb, cr};
    }

    private static String number(int v) {
        return v == Integer.MIN_VALUE ? "--" : String.valueOf(v);
    }
}
