package local.mibdash;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;
import local.mibdash.H264;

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
    static final int BALL = 8;
    static final int M_CAR = 0;
    static final int M_PERF = 1;
    static final int M_ERR = 2;
    static final int M_GAMES = 3;
    static final int M_SET = 4;
    static final int MAINS = 5;
    private static final int[] MAIN_ICON = new int[]{0, 4, 3, 1, 2};
    private static final int[] MAIN_TEXT = new int[]{0, -2, -1, 1, 2};
    static final int P_MENU = 0;
    static final int P_RUN = 1;
    static final int P_CONFIRM = 2;
    static final int E_MODULES = 0;
    static final int E_CODES = 1;
    static final int E_DETAIL = 2;
    static final int E_CONFIRM = 3;
    static final int E_RESULT = 4;
    static final int E_ROW_READ = 5;
    static final int E_ROW_CLEAR = 6;
    static final int E_ROW_BACK = 7;
    static final int E_ROWS = 8;
    static final int LIST_ROWS = 6;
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
    static final int CAR_ENGINE = 0;
    static final int CAR_DPF = 1;
    static final int CAR_STATS = 2;
    static final int CAR_BATT = 3;
    static final int CAR_BATT2 = 4;
    static final int STATS_ASK = 16;
    static final int HINT_Y0 = 241;
    static final int HINT_Y_BOX = 270;
    static volatile int hintY = 241;
    static final int CAR_PAGES = 5;
    static final boolean BATT_CARD = true;
    private static boolean gwSeen;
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
    static final int T_COLOURS = 23;
    static final int T_SKINS = 28;
    static final int T_LANGS = 31;
    static final int T_DEGC = 33;
    static final int T_MENU = 34;
    static final int T_MAIN_TITLE = 35;
    static final int T_MAIN_D1 = 38;
    static final int T_MAIN_D2 = 41;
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
    static final int T_REGEN_NONE = 53;
    static final int T_HINT_CAR = 56;
    static final int T_AVG = 57;
    static final int T_ERRORS = 58;
    static final int T_ERR_MAIN = 59;
    static final int T_ERR_D1 = 60;
    static final int T_MODS = 61;
    static final int T_REREAD = 66;
    static final int T_CLEAR_ALL = 67;
    static final int T_ONLY_STOP = 68;
    static final int T_READING = 69;
    static final int T_NO_FAULTS = 70;
    static final int T_NO_RESP = 71;
    static final int T_READ_ERR = 72;
    static final int T_NOT_READ = 73;
    static final int T_FAULT_1 = 74;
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
    static final int T_VMAX = 100;
    static final int T_DIST = 103;
    static final int T_REGEN_NO = 111;
    static final int T_PERF_MAIN = 112;
    static final int T_PERF_D1 = 113;
    static final int T_NO_REC = 114;
    static final int T_REC_100 = 115;
    static final int T_P_LABEL = 116;
    static final int T_P_START = 119;
    static final int T_P_CLEAR = 120;
    static final int T_P_Q = 121;
    static final int T_P_NOTE = 122;
    static final int T_PS_WAIT = 123;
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
    static final int T_REGT = 143;
    static final int T_PASSIVE = 145;
    static final int T_VAG_SHORT = 146;
    static final int T_VAG_DESC = 147;
    static final int T_TYPE_VAG = 148;
    static final int T_TYPE_OBD3 = 149;
    static final int T_TYPE_OBD7 = 150;
    static final int T_CLR_COND = 151;
    static final int T_CLR_COND2 = 152;
    static final int T_PETROL_D1 = 153;
    static final int T_PETROL_D2 = 154;
    static final int T_PAUSE = 155;
    static final int T_PAUSE_HINT = 156;
    static final int T_DRIVE = 157;
    static final int T_DRIVE2 = 158;
    static final int T_LEAVE_HINT = 159;
    static final int T_ERR_D1_MAN = 160;
    static final int T_IAT = 161;
    static final int T_FUEL_LH = 162;
    static final int T_FILL_EST = 163;
    static final int T_IAT_STRIP = 164;
    static final int T_AIR_STRIP = 165;
    static final int T_INFO = 166;
    static final int T_INFO_ROWS = 167;
    static final int T_NO_CONN = 172;
    static final int T_WAIT_HEAD = 173;
    static final int T_WAIT_LINE = 174;
    static final int T_WAIT_ENGINE = 175;
    static final int T_WAIT_GONE_HEAD = 176;
    static final int T_WAIT_GONE = 177;
    static final int T_RS_HEAD = 178;
    static final int T_RS_LINE = 179;
    static final int T_RS_NOTE = 180;
    static final int T_LOST_HEAD = 181;
    static final int T_LOST_LINE = 182;
    static final int T_STATS_RESET = 183;
    static final int T_STATS_Q = 184;
    static final int T_STATS_N = 185;
    static final int T_HINT_STATS = 186;
    static final int T_BATTERY = 187;
    static final int T_B_NOW = 188;
    static final int T_B_PARK = 189;
    static final int T_B_CRANK = 190;
    static final int T_B_CHARGING = 191;
    static final int T_B_LOWCHG = 192;
    static final int T_B_OFF = 193;
    static final int T_B_PARKS = 194;
    static final int T_B_RATING = 195;
    static final int T_B_GOOD = 196;
    static final int T_B_WEAK = 197;
    static final int T_B_CHECK = 198;
    static final int T_B_REST = 199;
    static final int T_B_NOCRANK = 200;
    static final int T_B_NODATA = 201;
    static final int T_B_NOPARKS = 202;
    static final int T_B_MIN = 203;
    static final int T_B_HIGHCHG = 204;
    static final int T_B_CRANKL = 205;
    static final int T_B_RANGE = 206;
    static final int T_B_CHGL = 207;
    static final int T_HINT_BALL = 208;
    static final int T_HINT_PONG = 209;
    static final int T_LIVES = 210;
    static final int T_YOU = 211;
    static final int T_WIN = 212;
    static final int T_LOSE = 213;
    static final int T_WINS = 214;
    static final int T_BALLSTYLE = 215;
    static final int T_BALLS = 216;
    static final int T_SET_HEAD = 219;
    static final int T_SET_1 = 220;
    static final int T_SET_2 = 221;
    static final int T_SET_NET = 222;
    static final int T_SET_PASS = 223;
    static final int T_SET_3 = 224;
    static final int T_SET_HIDDEN = 225;
    static final int T_SET_NOKEY = 226;
    static final int T_G_SYS = 228;
    static final int T_G_CUR = 231;
    static final int T_G_T30 = 233;
    static final int T_G_DIV = 234;
    static final int T_G_AKKU = 235;
    static final int T_G_SET = 236;
    static final int T_G_CHG = 237;
    static final int T_G_DRAW = 238;
    static final int T_G_ZERO = 239;
    static final int T_G_GEN = 240;
    static final int T_G_STATS = 241;
    static final int T_G_SOC = 242;
    static final int T_G_LOOK = 246;
    static final int T_G_RESW = 247;
    static final int T_SET_HINT = 227;
    private static final String[][] TEXT;
    private static final int[] C_TEXT;
    private static final int[] C_DIM;
    private static final int[] C_HINT;
    private static final int[] C_TITLE;
    private static final int[] C_ROW;
    private static final int[] C_LINE;
    private static final int[] C_DOT;
    private static final int[] C_SEP;
    private static final int[] C_PANEL;
    private static final int[] C_PANEL_HI;
    private static final int[] C_BLACK_PANEL;
    private static final int[] C_BLACK_HI;
    private static final int[] C_BOARD;
    private static final int[] C_CELL;
    private static final int[] C_AMBER;
    private static final int[] C_TRACK;
    private static final int[] C_TYRE;
    private static final int[] C_WELL;
    private static final int[] C_GOOD;
    private static final int[] C_BAD;
    private static final int[][] PIECE;
    static final int BX = 160;
    static final int BY = 64;
    static final int CELL = 16;
    static final int LIST_X0 = 200;
    static final int LIST_X1 = 600;
    static final int WIN_MX0 = 11;
    static final int WIN_MY0 = 3;
    static final int WIN_MX1 = 39;
    static final int WIN_MY1 = 15;
    static final int CARD_X0 = 176;
    static final int CARD_Y0 = 48;
    static final int CARD_X1 = 623;
    static final int CARD_Y1 = 239;
    static final int CWIN_MX0 = 10;
    static final int CWIN_MX1 = 40;
    private static final int[] SLIDE;
    private final byte[] skin = new byte[364800];
    private final byte[] base = new byte[364800];
    private final byte[] work = new byte[364800];
    private final byte[] old = new byte[364800];
    private byte[] canvas;
    private int skinLoaded = -1;
    private int baseView = -1;
    private int baseArg = -2;
    private int baseVersion = -1;
    private int slideDir;
    private int slideMx0;
    private int slideMx1;
    private int slideStep;
    private int slideDone;
    private final H264 enc = new H264();
    private final int[][] cells = new int[20][10];
    private final int[] numbers = new int[5];
    private final int[] ballNum = new int[8];
    private final double[] ballPos = new double[6];
    private final int[] trailX = new int[5];
    private final int[] trailY = new int[5];
    private int trailN;
    private final int[][] ballCells = new int[7][8];
    private final char[] chars;
    private final int[] lineH;
    private final int[][] gw;
    private final int[][] gx;
    private final int[][] adv16;
    private final byte[][][] alpha;
    static final int TILE_X0 = 163;
    static final int TILE_W = 150;
    static final int TILE_GAP = 12;
    private static final int[] STRIP4;
    private static final int SV_Y = 197;
    private static final int SMM_Y = 219;
    static final int ST_Y = 134;
    static final int ST_STEP = 22;
    private static final int BT3_W = 150;
    private static final int BT2_W = 231;
    private static final int BS_W = 112;
    private static final int BS_GAP = 8;
    private static boolean iat2Seen;
    static final int ROW_STEP = 30;
    static final int ROW_H = 26;
    private int rowTop = 56;
    private int rowsShown = 6;
    static final String[] GAME_NAMES;
    private static final int[][] BRICK;
    private static String train;

    static boolean carShown(int n) {
        if (n == 1) {
            return !Car.petrol() && !Car.dpfRemoved();
        }
        if (n == 3 || n == 4) {
            if (!gwSeen && GW.any()) {
                gwSeen = true;
            }
            return gwSeen || Batt.available();
        }
        return n >= 0 && n < 5;
    }

    static int carPages() {
        int n = 0;
        for (int i = 0; i < 5; ++i) {
            if (!Screen.carShown(i)) continue;
            ++n;
        }
        return n;
    }

    static int carPos(int n) {
        int n2 = 0;
        for (int i = 0; i < n && i < 5; ++i) {
            if (!Screen.carShown(i)) continue;
            ++n2;
        }
        return n2;
    }

    private Screen(char[] cArray, int[] nArray, int[][] nArray2, int[][] nArray3, int[][] nArray4, byte[][][] byArray) {
        this.chars = cArray;
        this.lineH = nArray;
        this.gw = nArray2;
        this.gx = nArray3;
        this.adv16 = nArray4;
        this.alpha = byArray;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static Screen load() throws Exception {
        DataInputStream dataInputStream = new DataInputStream(new BufferedInputStream(new FileInputStream(FONT_FILE), 65536));
        try {
            int n;
            if (dataInputStream.readInt() != 1129137713) {
                throw new Exception("font.bin: bad header");
            }
            int n2 = dataInputStream.readUnsignedShort();
            char[] cArray = new char[n2];
            for (n = 0; n < n2; ++n) {
                cArray[n] = (char)dataInputStream.readUnsignedShort();
            }
            n = dataInputStream.readUnsignedByte();
            if (n < 12) {
                throw new Exception("font.bin: 12 fonts expected");
            }
            int[] nArray = new int[n];
            int[][] nArray2 = new int[n][n2];
            int[][] nArray3 = new int[n][n2];
            int[][] nArray4 = new int[n][n2];
            byte[][][] byArray = new byte[n][n2][];
            for (int i = 0; i < n; ++i) {
                nArray[i] = dataInputStream.readUnsignedShort();
                for (int j = 0; j < n2; ++j) {
                    int n3 = dataInputStream.readUnsignedShort();
                    nArray3[i][j] = dataInputStream.readShort();
                    nArray4[i][j] = dataInputStream.readUnsignedShort();
                    nArray2[i][j] = n3;
                    if (n3 <= 0) continue;
                    byte[] byArray2 = new byte[n3 * nArray[i]];
                    dataInputStream.readFully(byArray2);
                    byArray[i][j] = byArray2;
                }
            }
            Screen screen = new Screen(cArray, nArray, nArray2, nArray3, nArray4, byArray);
            screen.loadSkin(Settings.get(1));
            Screen screen2 = screen;
            return screen2;
        }
        finally {
            dataInputStream.close();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void loadSkin(int n) throws Exception {
        if (n == this.skinLoaded) {
            return;
        }
        StringBuffer stringBuffer = new StringBuffer(DIR);
        stringBuffer.append("skin").append(n).append(".yuv.gz");
        GZIPInputStream gZIPInputStream = new GZIPInputStream(new FileInputStream(stringBuffer.toString()));
        try {
            int n2;
            for (int i = 0; i < this.skin.length; i += n2) {
                n2 = ((InputStream)gZIPInputStream).read(this.skin, i, this.skin.length - i);
                if (n2 >= 0) continue;
                StringBuffer stringBuffer2 = new StringBuffer(stringBuffer.toString());
                stringBuffer2.append(": too short");
                throw new Exception(stringBuffer2.toString());
            }
        }
        finally {
            ((InputStream)gZIPInputStream).close();
        }
        this.skinLoaded = n;
    }

    byte[] out() {
        return this.enc.out();
    }

    int changedBlocks() {
        return this.enc.changedBlocks();
    }

    int picture(int n, int n2, boolean bl) throws Exception {
        this.compose(n, n2);
        this.canvas = this.work;
        System.arraycopy(this.base, 0, this.work, 0, this.work.length);
        this.values(n, n2);
        return bl ? this.enc.idr(this.work) : this.enc.p(this.work);
    }

    byte[] preview(int n, int n2) throws Exception {
        this.compose(n, n2);
        this.canvas = this.work;
        System.arraycopy(this.base, 0, this.work, 0, this.work.length);
        this.values(n, n2);
        return this.work;
    }

    private void values(int n, int n2) {
        if (n == 1) {
            if (n2 < 16) {
                if (n2 == 1) {
                    this.dpfValues();
                } else if (n2 == 2) {
                    this.statsValues();
                } else if (n2 == 3) {
                    this.battValues();
                } else if (n2 == 4) {
                    this.batt2Values();
                } else {
                    this.engineValues();
                }
            }
        } else if (n == 6) {
            this.perfValues(n2);
        } else if (n == 7) {
            this.warnValues(n2);
        } else if (n == 3) {
            this.gameValues(n2);
        } else if (n == 8) {
            this.ballValues(n2 >> 4, n2 & 0xF);
        } else if (n == 5) {
            this.errValues(n2);
        }
    }

    private boolean compose(int n, int n2) throws Exception {
        int n3;
        int n4 = Settings.version();
        if (n == 0 && n2 == 2) {
            n4 += Dtc.version() << 12;
        }
        if (n == 0 && n2 == 1 || n == 6 && n2 >> 12 == 0) {
            n4 += Perf.version() << 12;
        }
        n4 += (Car.manual() ? 1 : 0) << 24;
        n4 += (Car.petrol() ? 1 : 0) << 25;
        n4 += (Batt.available() ? 1 : 0) << 26;
        if (n == 4 && n2 >= 512) {
            n4 += (Obd.espVersion() == null ? 0 : 1) << 27;   // 1.0.2: Informacje redrawn when the module (version, SN) is heard
            n4 += (Obd.espSn() == null ? 0 : 1) << 28;
        }
        n3 = n == 3 ? 0 : (n == 8 ? n2 >> 4 : n2);
        if (n == this.baseView && n3 == this.baseArg && (n4 += Tiles.version() * 104729) == this.baseVersion) {
            return false;
        }
        int n6 = Settings.get(1);
        try {
            this.loadSkin(n6);
        }
        catch (Exception exception) {
            if (this.skinLoaded < 0) {
                throw exception;
            }
            StringBuffer stringBuffer = new StringBuffer("skin not loaded: ");
            stringBuffer.append(String.valueOf(exception));
            Menu.log(stringBuffer.toString());
        }
        this.canvas = this.base;
        System.arraycopy(this.skin, 0, this.base, 0, this.base.length);
        if (n == 0) {
            this.mainBase(n2);
        } else if (n == 1) {
            if (n2 >= 16) {
                this.statsAsk(n2 - 16);
            } else if (n2 == 1) {
                this.dpfBase();
            } else if (n2 == 2) {
                this.statsBase();
            } else if (n2 == 3) {
                this.battBase();
            } else if (n2 == 4) {
                this.batt2Base();
            } else {
                this.engineBase();
            }
        } else if (n == 6) {
            this.perfBase(n2);
        } else if (n == 7) {
            this.warnBase(n2);
        } else if (n == 2) {
            this.gamesBase(n2);
        } else if (n == 3) {
            this.gameBase();
        } else if (n == 8) {
            this.ballBase(n2 >> 4);
        } else if (n == 5) {
            this.frame(this.t(58), -1, 12);
        } else {
            this.settingsBase(n2);
        }
        this.baseView = n;
        this.baseArg = n3;
        this.baseVersion = n4;
        return true;
    }

    boolean slideStart(int n, int n2, int n3) throws Exception {
        byte[] byArray = this.enc.ref();
        if (byArray == null) {
            return false;
        }
        System.arraycopy(byArray, 0, this.old, 0, this.old.length);
        this.compose(n, n2);
        if (n == 1) {
            this.canvas = this.base;
            this.values(n, n2);
            this.baseView = -1;
            this.slideMx0 = 10;
            this.slideMx1 = 40;
        } else {
            this.slideMx0 = 11;
            this.slideMx1 = 39;
        }
        this.slideDir = n3;
        this.slideStep = 0;
        this.slideDone = 0;
        return true;
    }

    int slideNext() {
        if (this.slideStep >= SLIDE.length) {
            return -1;
        }
        int n = SLIDE[this.slideStep++];
        this.slideDone += n;
        System.arraycopy(this.base, 0, this.work, 0, this.work.length);
        int n2 = this.slideMx0 * 16;
        int n3 = (this.slideMx1 - this.slideMx0) * 16;
        int n4 = 192;
        this.window(0, 800, n2, 48, n3, n4, this.slideDone);
        int n5 = 400;
        this.window(243200, n5, n2 / 2, 24, n3 / 2, n4 / 2, this.slideDone / 2);
        this.window(304000, n5, n2 / 2, 24, n3 / 2, n4 / 2, this.slideDone / 2);
        return this.enc.slide(this.work, this.slideMx0, 3, this.slideMx1, 15, this.slideDir * n);
    }

    private void window(int n, int n2, int n3, int n4, int n5, int n6, int n7) {
        for (int i = 0; i < n6; ++i) {
            int n8;
            byte[] byArray;
            if (this.slideDir > 0) {
                byArray = i < n7 ? this.base : this.old;
                n8 = i < n7 ? i + n6 - n7 : i - n7;
            } else {
                byArray = i < n6 - n7 ? this.old : this.base;
                n8 = i < n6 - n7 ? i + n7 : i - (n6 - n7);
            }
            System.arraycopy(byArray, n + (n4 + n8) * n2 + n3, this.work, n + (n4 + i) * n2 + n3, n5);
        }
    }

    private int lang() {
        return Settings.get(2);
    }

    static String tx(int n) {
        return TEXT[Settings.get(2)][n];
    }

    private String t(int n) {
        return TEXT[this.lang()][n];
    }

    private int[] accent() {
        int[] nArray = Settings.ACCENT_RGB[Settings.get(0)];
        return Screen.yuv(nArray[0], nArray[1], nArray[2]);
    }

    private boolean black() {
        return Settings.get(1) == 2;
    }

    private void frame(String string, int n, int n2) {
        this.frame(string, n, 5, n2);
    }

    private void frame(String string, int n, int n2, int n3) {
        int[] nArray = this.accent();
        this.centre(string, 0, 400, 14, C_TITLE);
        if (n >= 0) {
            for (int i = 0; i < n2; ++i) {
                int n4 = 400 + (2 * i - (n2 - 1)) * 8;
                if (i == n) {
                    this.rect(n4 - 6, 41, 13, 3, nArray, 255);
                    continue;
                }
                this.rect(n4 - 4, 42, 9, 1, C_DOT, 255);
            }
            StringBuffer stringBuffer = new StringBuffer(4);
            stringBuffer.append(n + 1).append('/').append(n2);
            this.left(stringBuffer.toString(), 8, 170, 14, nArray);
        } else {
            this.rect(392, 41, 17, 3, nArray, 255);
        }
        if (n3 >= 0) {
            this.centre(this.t(n3), 4, 400, hintY, C_HINT);
        }
    }

    private void mainBase(int n) {
        String string;
        int[] nArray = this.accent();
        this.frame(this.t(34), n, 9);
        this.panel(176, 48, 623, 239, true, false);
        char c = (char)(57344 + 2 * MAIN_ICON[n]);
        this.left(String.valueOf(c), 11, 206, 94, C_TEXT);
        this.left(String.valueOf((char)(c + '\u0001')), 11, 206, 94, nArray);
        int n2 = 326;
        int n3 = MAIN_TEXT[n];
        this.left(n3 == -2 ? this.t(112) : (n3 < 0 ? this.t(59) : this.t(35 + n3)), 10, n2, 84, C_TEXT);
        this.left(n3 == -2 ? this.t(113) : (n3 < 0 ? this.t(Car.manual() ? 160 : 60) : (n3 == 0 && Car.petrol() ? this.t(153) : this.t(38 + n3))), 5, n2, 124, C_DIM);
        if (n == 1) {
            int n4 = Perf.record(0);
            if (n4 > 0) {
                StringBuffer stringBuffer = new StringBuffer(this.t(115));
                stringBuffer.append(Screen.secs(n4)).append(" s");
                string = stringBuffer.toString();
            } else {
                string = this.t(Perf.anyRecord() ? 113 : 114);
            }
        } else if (n == 2) {
            string = this.errSummary();
        } else if (n == 0) {
            string = this.t(Car.petrol() ? 154 : 41);
        } else if (n == 3) {
            StringBuffer stringBuffer = new StringBuffer(this.t(44));
            stringBuffer.append(": ").append(Game.best());
            string = stringBuffer.toString();
        } else {
            StringBuffer stringBuffer = new StringBuffer(this.valueName(0, Settings.get(0)));
            stringBuffer.append("  \u00b7  ").append(this.valueName(1, Settings.get(1)));
            stringBuffer.append("  \u00b7  ").append(this.valueName(2, Settings.get(2)));
            string = stringBuffer.toString();
        }
        this.left(string, 5, n2, 144, C_DIM);
        StringBuffer stringBuffer = new StringBuffer(this.t(42));
        stringBuffer.append("  \u203a");
        this.left(stringBuffer.toString(), 0, n2, 186, nArray);
    }

    private static int tiles() {
        return Car.manual() ? 2 : 3;
    }

    private static int tileX(int n, int n2) {
        return 163 + (3 - n2) * 162 / 2 + n * 162;
    }

    private void engineBase() {
        this.tileBase(0, 0, 0);
    }

    private void engineValues() {
        this.tileValues(0);
    }

    private void tileBase(int n, int n2, int n3) {
        int[] nArray;
        int n4;
        this.frame(this.t(n2), Screen.carPos(n3), Screen.carPages(), 56);
        int[] nArray2 = Tiles.shown(n);
        int[][] nArray3 = Tiles.rects(n, nArray2.length);
        boolean bl = this.lang() == 1;
        int n5 = -1;
        int n6 = -1;
        for (n4 = 0; n4 < nArray2.length; ++n4) {
            nArray = nArray3[n4];
            if (nArray[4] == 1) {
                this.panel(nArray[0], nArray[1], nArray[2], nArray[3], true, false);
                String string = Tiles.label(nArray2[n4], bl);
                int n7 = this.width(string, 1) <= nArray[2] - nArray[0] - 14 ? 1 : 3;
                this.centre(this.fit(string, n7, nArray[2] - nArray[0] - 8), n7, (nArray[0] + nArray[2]) / 2, nArray[1] + (n == 1 ? 8 : 10), C_DIM);
                if (!Tiles.temperature(nArray2[n4]) || nArray[3] - nArray[1] < 100) continue;
                this.centre(this.t(33), 2, (nArray[0] + nArray[2]) / 2, nArray[3] - 26, C_DIM);
                continue;
            }
            n5 = n5 < 0 ? nArray[0] : n5;
            n6 = nArray[2];
        }
        if (n5 >= 0) {
            this.panel(n5, 182, n6, 232, false, false);
            for (n4 = 0; n4 < nArray2.length; ++n4) {
                nArray = nArray3[n4];
                if (nArray[4] == 0 && nArray[0] > n5) {
                    this.rect(nArray[0], 190, 1, 37, C_SEP, 255);
                }
                if (nArray[4] != 0 || nArray2[n4] == 13) continue;
                this.smallLabel(nArray2[n4], (nArray[0] + nArray[2]) / 2, nArray[2] - nArray[0], bl);
            }
        }
        if (n == 1) {
            n4 = 637;
            this.panel(163, 140, n4, 178, false, false);
            this.left(this.t(49), 3, 179, 143, C_DIM);
            this.rect(179, 158, 244, 8, C_TRACK, 255);
        }
    }

    private void smallLabel(int n, int n2, int n3, boolean bl) {
        String string = Tiles.small(n, bl);
        if (this.width(string, 3) > n3 - 6) {
            string = Tiles.label(n, bl);
        }
        this.centre(this.fit(string, 3, n3 - 6), 3, n2, 186, C_DIM);
    }

    private void tileValues(int n) {
        int[] nArray = Tiles.shown(n);
        int[][] nArray2 = Tiles.rects(n, nArray.length);
        boolean bl = this.lang() == 1;
        for (int i = 0; i < nArray.length; ++i) {
            int[] nArray3 = nArray2[i];
            if (nArray3[4] == 1) {
                this.bigTile(nArray[i], nArray3);
                continue;
            }
            this.smallTile(nArray[i], (nArray3[0] + nArray3[2]) / 2, nArray3[2] - nArray3[0], bl);
        }
        if (n == 1) {
            this.dpfFillValues();
        }
    }

    private int[] tileColour(int n) {
        if (n == 6) {
            int n2 = Obd.get(18);
            return n2 != Integer.MIN_VALUE && (n2 < 1200 || n2 > 1500) ? C_AMBER : C_TEXT;
        }
        if ((n == 14 || n == 15) && Screen.regenKind() == 2) {
            return C_AMBER;
        }
        return C_TEXT;
    }

    private void bigTile(int n, int[] nArray) {
        int n2 = (nArray[0] + nArray[2]) / 2;
        boolean bl = nArray[3] - nArray[1] >= 100;
        int n3 = bl ? nArray[3] - 22 : nArray[3] - 15;
        int[] nArray2 = this.tileColour(n);
        if (Tiles.temperature(n) && bl) {
            this.centre(Screen.number(Tiles.raw(n)), 6, n2, nArray[1] + 26, nArray2);
        } else if (n == 5 && Screen.airPair()) {
            int n4 = nArray[1] + (bl ? 36 : 24);
            this.centre(Screen.number(Obd.get(20)), 12, n2 - 34, n4, C_TEXT);
            this.centre("/", 2, n2, n4 + 14, C_DIM);
            this.centre(Screen.number(Obd.get(23)), 12, n2 + 34, n4, C_TEXT);
        } else {
            boolean bl2;
            String string = Tiles.text(n);
            String string2 = Tiles.UNIT[n];
            int n5 = nArray[1] + (bl ? 36 : 24);
            int n6 = this.width(string, 12) + 4 + this.width(string2, 2);
            if (n6 > nArray[2] - nArray[0] - 10) {
                // 1.0.2: a value too wide for its tile (e.g. "-107.7 Ah" in a small
                // tile) is drawn in the middle-size font instead of overflowing
                int f = 7;
                int m = this.width(string, f) + 3 + this.width(string2, 3);
                int x = n2 - m / 2;
                int y = n5 + 8;
                this.left(string, f, x, y, nArray2);
                this.left(string2, 3, x + this.width(string, f) + 3, y + lineH[f] - lineH[3] - 3, C_DIM);
            } else {
                int n7 = n2 - n6 / 2;
                this.left(string, 12, n7, n5, nArray2);
                this.left(string2, 2, n7 + this.width(string, 12) + 4, n5 + 22, C_DIM);
            }
            String string3 = null;
            int[] nArray3 = C_DIM;
            boolean bl3 = bl2 = Obd.get(4) != Integer.MIN_VALUE && Obd.get(4) > 300;
            if (n == 11) {
                int n8 = Obd.get(17);
                if (n8 != Integer.MIN_VALUE && n8 >= 0) {
                    StringBuffer stringBuffer = new StringBuffer(16);
                    stringBuffer.append(n8 / 60).append(" h ");
                    if (n8 % 60 < 10) {
                        stringBuffer.append('0');
                    }
                    stringBuffer.append(n8 % 60).append(" min");
                    string3 = stringBuffer.toString();
                }
            } else if (n == 16) {
                string3 = this.t(GW.sys() == Integer.MIN_VALUE && Obd.get(24) != Integer.MIN_VALUE ? 234 : 233);
            } else if (n == 17) {
                string3 = this.t(235);
            } else if (n == 18) {
                string3 = this.t(bl2 ? 236 : 193);
            } else if (n == 19) {
                int n9 = GW.current();
                if (n9 != Integer.MIN_VALUE) {
                    string3 = this.t(n9 >= 3 ? 237 : (n9 <= -3 ? 238 : 239));
                    nArray3 = n9 >= 3 ? C_GOOD : (n9 <= -3 ? C_AMBER : C_DIM);
                }
            } else if (n == 20) {
                string3 = bl2 ? this.t(240) : this.t(193);
            } else if (n == 21) {
                int n10 = GW.usableAh();
                String string4 = string3 = n10 == Integer.MIN_VALUE ? null : String.valueOf(n10).concat(" Ah");
            }
            if (string3 != null) {
                this.centre(this.fit(string3, 3, nArray[2] - nArray[0] - 8), 3, n2, bl ? n5 + 44 : n5 + 40, nArray3);
            }
        }
        if (Tiles.MM[n] >= 0) {
            this.minMax(Tiles.MM[n], nArray[0] + 8, nArray[2] - 8, n3, Tiles.DEC[n], Tiles.SCALE[n]);
        }
    }

    private void smallTile(int n, int n2, int n3, boolean bl) {
        if (n == 13) {
            int n4 = Obd.get(12);
            int n5 = Obd.get(21);
            if (n4 == Integer.MIN_VALUE && n5 != Integer.MIN_VALUE) {
                this.smallLabel(8, n2, n3, bl);
                this.stripValue(Screen.tenths(n5), Tiles.UNIT[8], n2, C_TEXT);
                this.stripMinMax(17, n2, 10, n3 / 2 - 5);
                return;
            }
            this.smallLabel(n, n2, n3, bl);
        }
        if (n == 5 && Screen.airPair()) {
            this.centre(Screen.number(Obd.get(20)), 7, n2 - 30, 197, C_TEXT);
            this.centre("/", 1, n2, 203, C_DIM);
            String string = Screen.number(Obd.get(23));
            this.centre(string, 7, n2 + 30, 197, C_TEXT);
            this.left("\u00b0C", 3, n2 + 30 + this.width(string, 7) / 2 + 3, 197 + this.lineH[7] - this.lineH[3] - 3, C_DIM);
            return;
        }
        this.stripValue(Tiles.text(n), Tiles.UNIT[n], n2, this.tileColour(n));
        if (Tiles.MM[n] >= 0) {
            this.stripMinMax(Tiles.MM[n], n2, Tiles.SCALE[n], n3 / 2 - 5);
        }
    }

    private void stripValue(String string, String string2, int n, int[] nArray) {
        if (string2 == null || string2.length() == 0 || "--".equals(string)) {
            this.centre(string, 7, n, 197, nArray);
            return;
        }
        int n2 = this.width(string, 7);
        int n3 = n - (n2 + 3 + this.width(string2, 3)) / 2;
        this.left(string, 7, n3, 197, nArray);
        this.left(string2, 3, n3 + n2 + 3, 197 + this.lineH[7] - this.lineH[3] - 3, C_DIM);
    }

    private void stripMinMax(int n, int n2, int n3) {
        this.stripMinMax(n, n2, n3, 54);
    }

    private void stripMinMax(int n, int n2, int n3, int n4) {
        int n5 = GW.min(n);
        if (n5 == Integer.MIN_VALUE) {
            return;
        }
        this.left(Screen.join("min ", Screen.mmText(n5, 1, n3)), 3, n2 - n4, 219, C_DIM);
        this.right(Screen.join("max ", Screen.mmText(GW.max(n), 1, n3)), 3, n2 + n4, 219, C_DIM);
    }

    private void dpfBase() {
        this.tileBase(1, 45, 1);
    }

    private void dpfValues() {
        this.tileValues(1);
    }

    private void dpfFillValues() {
        int n;
        StringBuffer stringBuffer;
        int n2;
        int n3 = Obd.get(10);
        int n4 = Screen.regenKind();
        boolean bl = n4 == 2;
        int n5 = Obd.get(9);
        if (n5 != Integer.MIN_VALUE) {
            n2 = n5 < 0 ? 0 : (n5 > 100 ? 100 : n5);
            this.rect(179, 158, 244 * n2 / 100, 8, bl ? C_AMBER : C_TEXT, 255);
            stringBuffer = new StringBuffer(String.valueOf(n2));
            this.left(stringBuffer.toString(), 7, 433, 147, C_TEXT);
            this.left("%", 5, 437 + this.width(stringBuffer.toString(), 7), 153, C_DIM);
            if (Obd.get(22) == 1) {
                this.left(this.t(163), 3, 185 + this.width(this.t(49), 3), 143, C_DIM);
            }
        } else {
            this.left("--", 7, 433, 147, C_TEXT);
        }
        n2 = 637;
        if (n4 == 1) {
            this.right(this.t(145), 5, n2 - 14, 144, C_DIM);
        } else if (n3 != Integer.MIN_VALUE && n3 >= 0 && n3 <= 2) {
            stringBuffer = new StringBuffer(this.t(53 + n3));
            n = Obd.get(11);
            if (bl && n != Integer.MIN_VALUE) {
                stringBuffer.append(' ').append(n).append(" %");
            }
            this.right(stringBuffer.toString(), 5, n2 - 14, 144, n3 == 0 ? C_DIM : C_AMBER);
        }
        int n6 = Obd.get(16);
        n = Obd.get(19);
        if (bl && n == 1) {
            this.right(this.t(143 + n), 3, n2 - 14, 161, C_AMBER);
        } else if (n6 != Integer.MIN_VALUE) {
            StringBuffer stringBuffer2 = new StringBuffer(this.t(57));
            stringBuffer2.append(n6).append(" km");
            this.right(stringBuffer2.toString(), 3, n2 - 14, 161, C_DIM);
        }
    }

    private static String tenths(int n) {
        if (n == Integer.MIN_VALUE) {
            return "--";
        }
        int n2 = n < 0 ? -n : n;
        StringBuffer stringBuffer = new StringBuffer(8);
        if (n < 0) {
            stringBuffer.append('-');
        }
        stringBuffer.append(n2 / 10).append('.').append(n2 % 10);
        return stringBuffer.toString();
    }

    private void warnBase(int n) {
        if (n >= 16) {
            this.reminderBase(n - 16);
            return;
        }
        if (n == 5) {
            this.regenStartBase();
            return;
        }
        if (n == 6) {
            this.lostBase();
            return;
        }
        if (n == 7) {
            this.setupBase();
            return;
        }
        if (n >= 2) {
            this.waitBase(n - 2);
            return;
        }
        boolean bl = n == 1;
        int[] nArray = bl ? C_GOOD : C_AMBER;
        this.panel(150, 30, 650, 232, false, false);
        this.rect(150, 30, 500, 4, nArray, 255);
        this.rect(150, 229, 500, 3, nArray, 255);
        char c = '\ue006';
        this.left(String.valueOf(c), 11, 176, 72, nArray);
        this.left(String.valueOf((char)(c + '\u0001')), 11, 176, 72, nArray);
        int n2 = 290;
        this.left(this.t(bl ? 138 : 133), 10, n2, 62, nArray);
        this.left(this.t(bl ? 139 : 134), 0, n2, 98, C_TEXT);
        if (!bl) {
            String[] stringArray = this.wrap(this.t(135), 5, 340, 2);
            for (int i = 0; i < stringArray.length; ++i) {
                this.left(stringArray[i], 5, n2, 124 + i * 18, C_DIM);
            }
        }
        this.centre(this.t(140), 4, 400, hintY, C_HINT);
    }

    private void waitBase(int n) {
        boolean bl = n >= 2;
        int[] nArray = bl ? C_AMBER : this.accent();
        this.panel(150, 30, 650, 232, false, false);
        this.rect(150, 30, 500, 4, nArray, 255);
        this.rect(150, 229, 500, 3, nArray, 255);
        int n2 = 200;
        this.left(this.t(bl ? 176 : 173), 10, n2, 62, nArray);
        if (bl) {
            String[] stringArray = this.wrap(this.t(177), 0, 410, 3);
            for (int i = 0; i < stringArray.length; ++i) {
                this.left(stringArray[i], 0, n2, 104 + i * 26, C_TEXT);
            }
        } else {
            this.left(this.t(174), 0, n2, 104, C_TEXT);
            if (n == 1) {
                String[] stringArray = this.wrap(this.t(175), 5, 410, 2);
                for (int i = 0; i < stringArray.length; ++i) {
                    this.left(stringArray[i], 5, n2, 140 + i * 18, C_DIM);
                }
            }
        }
        this.centre(this.t(140), 4, 400, hintY, C_HINT);
    }

    private void setupBase() {
        int[] nArray = this.accent();
        this.panel(150, 22, 650, 240, false, false);
        this.rect(150, 22, 500, 4, nArray, 255);
        this.rect(150, 237, 500, 3, nArray, 255);
        int n = 180;
        this.left(this.t(219), 10, n, 50, nArray);
        this.left(this.t(220), 5, n, 92, C_TEXT);
        this.left(this.t(221), 5, n, 114, C_TEXT);
        String string = WlanProbe.apSsid();
        if (string == null) {
            this.left(this.t(226), 0, n, 152, nArray);
        } else {
            this.panel(176, 136, 624, 194, false, false);
            this.rect(176, 136, 3, 58, nArray, 255);
            this.left(this.t(222), 3, 194, 151, C_DIM);
            this.left(string, 0, 264, 151, C_TEXT);
            this.left(this.t(223), 3, 194, 176, C_DIM);
            String string2 = WlanProbe.apKey();
            this.left(string2 == null ? "" : string2, 0, 264, 176, C_TEXT);
            if (WlanProbe.apHidden()) {
                this.left(this.t(225), 3, 430, 151, C_AMBER);
            }
        }
        this.left(this.t(224), 5, n, 214, C_TEXT);
        this.centre(this.t(227), 4, 400, hintY, C_HINT);
    }

    private void lostBase() {
        int[] nArray = this.accent();
        this.panel(150, 30, 650, 232, false, false);
        this.rect(150, 30, 500, 4, nArray, 255);
        this.rect(150, 229, 500, 3, nArray, 255);
        this.left(this.t(181), 10, 200, 62, nArray);
        this.left(this.t(182), 0, 200, 104, C_TEXT);
        this.centre(this.t(140), 4, 400, hintY, C_HINT);
    }

    private void waitValues(int n) {
        if (n >= 2) {
            return;
        }
        int n2 = (int)(System.currentTimeMillis() / 400L % 4L);
        int[] nArray = this.accent();
        for (int i = 0; i < 4; ++i) {
            this.rect(200 + i * 22, 196, 12, 12, i == n2 ? nArray : C_TRACK, 255);
        }
    }

    private void regenStartBase() {
        int[] nArray = C_AMBER;
        this.panel(150, 30, 650, 232, false, false);
        this.rect(150, 30, 500, 4, nArray, 255);
        this.rect(150, 229, 500, 3, nArray, 255);
        char c = '\ue006';
        this.left(String.valueOf(c), 11, 176, 72, nArray);
        this.left(String.valueOf((char)(c + '\u0001')), 11, 176, 72, nArray);
        int n = 290;
        this.left(this.t(178), 10, n, 62, nArray);
        this.left(this.t(179), 0, n, 98, C_TEXT);
        String[] stringArray = this.wrap(this.t(180), 5, 340, 3);
        for (int i = 0; i < stringArray.length; ++i) {
            this.left(stringArray[i], 5, n, 124 + i * 18, C_DIM);
        }
        this.centre(this.t(140), 4, 400, hintY, C_HINT);
    }

    private void reminderBase(int n) {
        Remind.R r = Remind.get(n);
        int[] nArray = C_AMBER;
        this.panel(150, 30, 650, 232, false, false);
        this.rect(150, 30, 500, 4, nArray, 255);
        this.rect(150, 229, 500, 3, nArray, 255);
        int n2 = 200;
        this.left(this.lang() == 0 ? "PRZYPOMNIENIE MIBDASH" : "MIBDASH REMINDER", 3, n2, 54, C_DIM);
        if (r == null) {
            return;
        }
        this.left(this.fit(L.t(r.name), 10, 420), 10, n2, 74, C_TEXT);
        this.left(Remind.leftText(r), 0, n2, 116, nArray);
        this.left(Remind.whenText(r), 5, n2, 142, C_DIM);
        this.centre(this.lang() == 0 ? "klik: OK  \u00b7  przytrzymaj: przypomnij p\u00f3\u017aniej" : "click: OK  \u00b7  hold: remind me later", 4, 400, hintY, C_HINT);
    }

    private void warnValues(int n) {
        int n2;
        if (n >= 16) {
            return;
        }
        if (n == 5) {
            return;
        }
        if (n == 6) {
            this.waitValues(0);
            return;
        }
        if (n >= 2) {
            this.waitValues(n - 2);
            return;
        }
        if (n == 1) {
            return;
        }
        int n3 = 290;
        int n4 = Obd.get(11);
        int n5 = Obd.get(13);
        StringBuffer stringBuffer = new StringBuffer(48);
        if (n4 != Integer.MIN_VALUE) {
            stringBuffer.append(this.t(136)).append(n4).append(" %");
        }
        if (n5 != Integer.MIN_VALUE) {
            if (stringBuffer.length() > 0) {
                stringBuffer.append("   \u00b7   ");
            }
            stringBuffer.append(this.t(137)).append(n5).append(" \u00b0C");
        }
        if (stringBuffer.length() > 0) {
            this.left(stringBuffer.toString(), 0, n3, 178, C_TEXT);
        }
        if ((n2 = Obd.get(9)) != Integer.MIN_VALUE) {
            int n6 = n2 < 0 ? 0 : (n2 > 100 ? 100 : n2);
            this.rect(n3, 204, 330, 8, C_TRACK, 255);
            this.rect(n3, 204, 330 * n6 / 100, 8, C_AMBER, 255);
        }
    }

    private void statsBase() {
        int n;
        int n2;
        int n3;
        this.frame(this.t(99), Screen.carPos(2), Screen.carPages(), hintY == 241 ? -1 : 186);
        for (n3 = 0; n3 < 3; ++n3) {
            n2 = 163 + n3 * 162;
            this.panel(n2, 54, n2 + 150, 126, true, false);
            this.centre(this.t(100 + n3), 1, n2 + 75, 60, C_DIM);
        }
        n3 = 637;
        this.panel(163, 130, n3, 222, false, false);
        this.rect(400, 134, 1, 84, C_SEP, 255);
        for (n2 = 0; n2 < 4; ++n2) {
            n = 134 + n2 * 22;
            if (n2 < 3 || !Car.petrol()) {
                this.left(this.t(103 + n2), 5, 177, n + 2, C_DIM);
            }
            if (n2 < 3 || !Car.manual()) {
                this.left(this.t(107 + n2), 5, 414, n + 2, C_DIM);
            }
            if (n2 >= 3) continue;
            this.rect(177, n + 21, 209, 1, C_TRACK, 255);
            this.rect(414, n + 21, n3 - 428, 1, C_TRACK, 255);
        }
        String string = this.t(183);
        n = this.width(string, 5) + 40;
        this.panel(400 - n / 2, 227, 400 + n / 2, 251, false, true);
        this.centre(string, 5, 400, 229, C_TEXT);
    }

    private void statsAsk(int n) {
        int n2;
        this.frame(this.t(99), -1, -1);
        this.panel(176, 54, 624, 160, true, false);
        this.centre(this.t(184), 0, 400, 68, C_TEXT);
        String[] stringArray = this.wrap(this.t(185), 5, 420, 3);
        int n3 = 98;
        for (n2 = 0; n2 < stringArray.length; ++n2) {
            this.centre(stringArray[n2], 5, 400, n3, C_DIM);
            n3 += 18;
        }
        for (n2 = 0; n2 < 2; ++n2) {
            boolean bl = n2 == n;
            int n4 = 170 + n2 * 32;
            this.panel(260, n4, 540, n4 + 26, false, bl);
            int[] nArray = n2 == 1 ? (bl ? C_TEXT : C_BAD) : (bl ? C_TEXT : C_ROW);
            this.centre(n2 == 0 ? this.t(86) : this.t(183), 0, 400, n4 + 13 - 10, nArray);
        }
    }

    private void statsValues() {
        int n;
        int n2;
        int n3;
        int n4;
        int n5;
        int n6 = 637;
        int n7 = Trip.get(5);
        String[] stringArray = new String[]{Screen.number(Trip.get(4)), n7 == Integer.MIN_VALUE ? "--" : Screen.hundredths(n7 < 0 ? 0 : n7 / 10), Screen.number(Trip.get(6))};
        String[] stringArray2 = new String[]{"km/h", "bar", "/min"};
        for (n5 = 0; n5 < 3; ++n5) {
            n4 = 163 + n5 * 162 + 75;
            n3 = this.width(stringArray[n5], 12) + 4 + this.width(stringArray2[n5], 2);
            n2 = n4 - n3 / 2;
            this.left(stringArray[n5], 12, n2, 74, C_TEXT);
            this.left(stringArray2[n5], 2, n2 + this.width(stringArray[n5], 12) + 4, 96, C_DIM);
        }
        n5 = Trip.get(1);
        n4 = Trip.get(2);
        n3 = Trip.get(3);
        n2 = Trip.get(9);
        String[] stringArray3 = new String[8];
        String string = stringArray3[0] = n5 == Integer.MIN_VALUE ? "--" : Screen.join(Screen.tenthsOf(n5, 100), " km");
        if (n4 == Integer.MIN_VALUE) {
            stringArray3[1] = "--";
        } else {
            StringBuffer stringBuffer = new StringBuffer(16);
            n = n4 / 60;
            stringBuffer.append(n / 60).append(" h ");
            if (n % 60 < 10) {
                stringBuffer.append('0');
            }
            stringBuffer.append(n % 60).append(" min");
            stringArray3[1] = stringBuffer.toString();
        }
        String string2 = stringArray3[2] = n5 == Integer.MIN_VALUE || n4 == Integer.MIN_VALUE || n4 < 60 ? "--" : Screen.join(String.valueOf((int)((long)n5 * 36L / 10L / (long)n4)), " km/h");
        stringArray3[3] = n2 == Integer.MIN_VALUE ? "--" : (n2 < 30 ? this.t(111) : Screen.join(String.valueOf((n2 + 30) / 60), " min"));
        stringArray3[4] = n3 == Integer.MIN_VALUE || n5 == Integer.MIN_VALUE || n5 < 500 ? "--" : Screen.join(Screen.tenthsOf((int)((long)n3 * 1000L / (long)n5), 1), " l/100 km");
        stringArray3[5] = n3 == Integer.MIN_VALUE ? "--" : Screen.join(Screen.hundredths(n3 / 10), " l");
        stringArray3[6] = this.degrees(Trip.get(7));
        stringArray3[7] = this.degrees(Trip.get(8));
        for (int i = 0; i < 4; ++i) {
            n = 134 + i * 22 - 1;
            if (i < 3 || !Car.petrol()) {
                this.right(stringArray3[i], 0, 386, n, C_TEXT);
            }
            if (i >= 3 && Car.manual()) continue;
            this.right(stringArray3[4 + i], 0, n6 - 14, n, C_TEXT);
        }
        if (n2 != Integer.MIN_VALUE && n2 >= 30 && !Car.petrol()) {
            this.right(stringArray3[3], 0, 386, 199, C_AMBER);
        }
    }

    private void battBase() {
        this.tileBase(2, 187, 3);
    }

    private void battValues() {
        this.tileValues(2);
    }

    private static String hundredths(int n, int n2) {
        if (n == Integer.MIN_VALUE) {
            return "--";
        }
        if (n2 == 1) {
            int n3 = n >= 0 ? (n + 5) / 10 : -((-n + 5) / 10);
            return Screen.tenths(n3);
        }
        int n4 = n < 0 ? -n : n;
        StringBuffer stringBuffer = new StringBuffer(8);
        if (n < 0) {
            stringBuffer.append('-');
        }
        stringBuffer.append(n4 / 100).append('.');
        if (n4 % 100 < 10) {
            stringBuffer.append('0');
        }
        stringBuffer.append(n4 % 100);
        return stringBuffer.toString();
    }

    private void minMax(int n, int n2, int n3, int n4, int n5, int n6) {
        int n7 = GW.min(n);
        int n8 = GW.max(n);
        if (n7 == Integer.MIN_VALUE) {
            return;
        }
        this.left(Screen.join("min ", Screen.mmText(n7, n5, n6)), 3, n2, n4, C_DIM);
        this.right(Screen.join("max ", Screen.mmText(n8, n5, n6)), 3, n3, n4, C_DIM);
    }

    private static String mmText(int n, int n2, int n3) {
        if (n3 == 1) {
            return String.valueOf(n);
        }
        if (n3 == 10) {
            return Screen.tenths(n);
        }
        return Screen.hundredths(n, n2);
    }

    private void batt2Base() {
        int n;
        this.frame(this.t(241), Screen.carPos(4), Screen.carPages(), 56);
        for (n = 0; n < 4; ++n) {
            int n2 = 163 + n * 120;
            this.panel(n2, 54, n2 + 112, 126, true, false);
            this.centre(this.t(242 + n), 1, n2 + 56, 60, C_DIM);
        }
        n = 637;
        this.panel(163, 130, n, 232, false, false);
        this.rect(400, 136, 1, 90, C_SEP, 255);
        this.left(this.t(194), 1, 177, 136, C_DIM);
        this.left(this.t(195), 1, 414, 136, C_DIM);
    }

    private void batt2Values() {
        int n;
        int n2;
        int n3;
        int n4;
        int n5 = 637;
        String[] stringArray = new String[]{"%", "%", "mOhm", "Ah"};
        int[] nArray = new int[]{GW.soc(), GW.condition(), GW.resistance(), GW.balance()};
        for (n4 = 0; n4 < 4; ++n4) {
            n3 = 163 + n4 * 120 + 56;
            String string = nArray[n4] == Integer.MIN_VALUE ? "--" : (n4 >= 2 ? Screen.tenths(nArray[n4]) : String.valueOf(nArray[n4]));
            n2 = stringArray[n4].length() > 2 ? 3 : 2;
            // 1.0.2: too wide for the 112 px tile (e.g. "-107.7 Ah", "24.6 mOhm") -> middle-size font
            int vf = this.width(string, 12) + 3 + this.width(stringArray[n4], n2) > 106 ? 7 : 12;
            int uf = vf == 12 ? n2 : 3;
            n = this.width(string, vf) + 3 + this.width(stringArray[n4], uf);
            int n6 = n3 - n / 2;
            int[] nArray2 = nArray[n4] == Integer.MIN_VALUE ? C_DIM : (n4 >= 2 ? C_TEXT : (nArray[n4] >= 70 ? C_GOOD : (nArray[n4] >= 50 ? C_AMBER : C_BAD)));
            int vy = vf == 12 ? 70 : 78;
            this.left(string, vf, n6, vy, nArray2);
            this.left(stringArray[n4], uf, n6 + this.width(string, vf) + 3, vf == 12 ? (n2 == 2 ? 90 : 95) : vy + lineH[vf] - lineH[3] - 3, C_DIM);
            if (nArray[n4] == Integer.MIN_VALUE) {
                this.centre(this.t(246), 3, n3, 111, C_DIM);
                continue;
            }
            if (n4 == 0 && GW.usableAh() != Integer.MIN_VALUE) {
                this.centre(Screen.join(String.valueOf(GW.usableAh()), " Ah"), 3, n3, 111, C_DIM);
                continue;
            }
            if (n4 < 2) continue;
            this.centre(this.t(247 + n4 - 2), 3, n3, 111, C_DIM);
        }
        n4 = Batt.crank();
        n3 = Batt.rateCrank(n4);
        int n7 = Batt.chargeMin();
        n2 = Batt.parks();
        if (n2 == 0) {
            this.left(this.t(202), 5, 177, 160, C_DIM);
        }
        for (n = 0; n < n2; ++n) {
            int[] nArray3 = Batt.park(n);
            int n8 = 154 + n * 15;
            this.left(this.parkTime(nArray3[0]), 5, 177, n8, n == 0 ? C_TEXT : C_ROW);
            int[] nArray4 = nArray3[0] >= 120 ? this.rateColour(Batt.rateRest(nArray3[2])) : C_ROW;
            this.right(Screen.volts2(nArray3[1], nArray3[2]), 5, 386, n8, nArray4 == C_GOOD ? (n == 0 ? C_TEXT : C_ROW) : nArray4);
        }
        int n9 = n = GW.rating() != Integer.MIN_VALUE ? GW.rating() : Batt.rating();
        if (n == Integer.MIN_VALUE) {
            String[] stringArray2 = this.wrap(this.t(201), 5, n5 - 428, 3);
            for (int i = 0; i < stringArray2.length; ++i) {
                this.left(stringArray2[i], 5, 414, 160 + i * 18, C_DIM);
            }
            return;
        }
        this.left(this.rateText(n), 10, 414, 154, this.rateColour(n));
        int n10 = GW.restTenths() != Integer.MIN_VALUE ? GW.restTenths() : Batt.rest();
        this.left(this.t(199), 5, 414, 190, C_DIM);
        this.right(n10 == Integer.MIN_VALUE ? "--" : Screen.join(Screen.tenthsOf(n10, 1), " V"), 0, n5 - 14, 189, n10 == Integer.MIN_VALUE ? C_DIM : this.rateColour(Batt.rateRest(n10)));
        if (n4 != Integer.MIN_VALUE) {
            this.left(this.t(205), 5, 414, 210, C_DIM);
            this.right(Screen.join(Screen.tenthsOf(n4, 1), " V"), 0, n5 - 14, 209, this.rateColour(n3));
        } else {
            this.left(this.t(207), 5, 414, 210, C_DIM);
            this.right(n7 == Integer.MIN_VALUE ? "--" : Screen.join(Screen.tenthsOf(n7, 1), " V"), 0, n5 - 14, 209, n7 == Integer.MIN_VALUE ? C_DIM : this.rateColour(Batt.rateCharge(n7)));
        }
    }

    private void tileValue(int n, String string, String string2, String string3, int[] nArray) {
        int n2 = 163 + n * 162 + 75;
        int n3 = this.width(string, 12) + (string2.length() > 0 ? 4 + this.width(string2, 2) : 0);
        int n4 = n2 - n3 / 2;
        this.left(string, 12, n4, 70, C_TEXT);
        if (string2.length() > 0) {
            this.left(string2, 2, n4 + this.width(string, 12) + 4, 90, C_DIM);
        }
        if (string3.length() > 0) {
            this.centre(string3, 3, n2, 108, nArray);
        }
    }

    private String rateText(int n) {
        return n == 0 ? this.t(196) : (n == 1 ? this.t(197) : (n == 2 ? this.t(198) : ""));
    }

    private int[] rateColour(int n) {
        return n == 0 ? C_GOOD : (n == 1 ? C_AMBER : (n == 2 ? C_BAD : C_DIM));
    }

    private static String volts2(int n, int n2) {
        if (n <= 0) {
            return "--";
        }
        StringBuffer stringBuffer = new StringBuffer(16);
        stringBuffer.append(Screen.tenthsOf(n, 1));
        if (n2 > 0 && n2 != n) {
            stringBuffer.append(" \u203a ").append(Screen.tenthsOf(n2, 1));
        }
        stringBuffer.append(" V");
        return stringBuffer.toString();
    }

    private String parkTime(int n) {
        StringBuffer stringBuffer = new StringBuffer(16);
        if (n < 60) {
            stringBuffer.append(n).append(" min");
        } else if (n < 2880) {
            stringBuffer.append(n / 60).append(" h ");
            if (n % 60 < 10) {
                stringBuffer.append('0');
            }
            stringBuffer.append(n % 60).append(" min");
        } else {
            stringBuffer.append(n / 1440).append(this.lang() == 0 ? " d " : " d ").append(n % 1440 / 60).append(" h");
        }
        return stringBuffer.toString();
    }

    private static String[] parkBig(int n) {
        StringBuffer stringBuffer = new StringBuffer(8);
        if (n < 60) {
            stringBuffer.append(n);
            String[] stringArray = new String[]{stringBuffer.toString(), "min"};
            return stringArray;
        }
        if (n < 6000) {
            stringBuffer.append(n / 60).append(':');
            if (n % 60 < 10) {
                stringBuffer.append('0');
            }
            stringBuffer.append(n % 60);
        } else {
            stringBuffer.append(n / 60);
        }
        String[] stringArray = new String[]{stringBuffer.toString(), "h"};
        return stringArray;
    }

    private String degrees(int n) {
        return n == Integer.MIN_VALUE ? "--" : Screen.join(String.valueOf(n), " \u00b0C");
    }

    private static String join(String string, String string2) {
        StringBuffer stringBuffer = new StringBuffer(string);
        stringBuffer.append(string2);
        return stringBuffer.toString();
    }

    private static String tenthsOf(int n, int n2) {
        int n3 = (n + n2 / 2) / n2;
        StringBuffer stringBuffer = new StringBuffer(8);
        stringBuffer.append(n3 / 10).append('.').append(n3 % 10);
        return stringBuffer.toString();
    }

    private static String hundredths(int n) {
        StringBuffer stringBuffer = new StringBuffer(8);
        if (n < 0) {
            stringBuffer.append('-');
            n = -n;
        }
        stringBuffer.append(n / 100).append('.');
        if (n % 100 < 10) {
            stringBuffer.append('0');
        }
        stringBuffer.append(n % 100);
        return stringBuffer.toString();
    }

    private static String secs(int n) {
        return Screen.hundredths((n + 5) / 10);
    }

    private void perfBase(int n) {
        int n2 = n >> 12;
        this.frame(this.t(112), -1, n2 == 1 ? -1 : 12);
        if (n2 == 0) {
            int n3 = n & 0xFF;
            int[] nArray = new int[]{0, 1, 2};
            for (int i = 0; i < 3; ++i) {
                int[] nArray2;
                int n4 = 163 + i * 162;
                int n5 = n4 + 75;
                this.panel(n4, 122, n4 + 150, 188, true, false);
                this.centre(Screen.join(this.t(132), this.t(116 + i)), 1, n5, 127, C_DIM);
                int n6 = Perf.record(nArray[i]);
                this.timeValue(n6, n5, 143, 7, C_TEXT);
                if (i == 2 && n6 > 0 && Perf.record(3) > 0) {
                    this.centre(Screen.join(String.valueOf(Perf.record(3)), " km/h"), 3, n5, 171, C_DIM);
                }
                boolean bl = i == n3;
                this.panel(n4, 196, n4 + 150, 224, false, bl);
                String string = i == 0 ? this.t(119) : (i == 1 ? this.t(120) : this.backLabel());
                int[] nArray3 = nArray2 = bl ? C_TEXT : C_ROW;
                if (i == 0 && !bl) {
                    nArray2 = this.accent();
                }
                if (i == 1 && !Perf.anyRecord()) {
                    nArray2 = C_DOT;
                }
                this.centre(string, 0, n5, 200, nArray2);
            }
        } else if (n2 == 2) {
            int n7;
            int n8 = n & 0xFF;
            this.panel(176, 54, 624, 160, true, false);
            this.centre(this.t(121), 0, 400, 68, C_TEXT);
            String[] stringArray = this.wrap(this.t(122), 5, 420, 3);
            int n9 = 98;
            for (n7 = 0; n7 < stringArray.length; ++n7) {
                this.centre(stringArray[n7], 5, 400, n9, C_DIM);
                n9 += 18;
            }
            for (n7 = 0; n7 < 2; ++n7) {
                boolean bl = n7 == n8;
                int n10 = 170 + n7 * 32;
                this.panel(260, n10, 540, n10 + 26, false, bl);
                int[] nArray = n7 == 1 ? (bl ? C_TEXT : C_BAD) : (bl ? C_TEXT : C_ROW);
                this.centre(n7 == 0 ? this.t(86) : this.t(87), 0, 400, n10 + 13 - 10, nArray);
            }
        } else {
            for (int i = 0; i < 3; ++i) {
                int n11 = 163 + i * 162;
                this.panel(n11, 162, n11 + 150, 234, true, false);
            }
        }
    }

    private void timeValue(int n, int n2, int n3, int n4, int[] nArray) {
        if (n <= 0) {
            this.centre("--", n4, n2, n3, nArray);
            return;
        }
        String string = Screen.secs(n);
        int n5 = this.width(string, n4) + 4 + this.width("s", 2);
        int n6 = n2 - n5 / 2;
        this.left(string, n4, n6, n3, nArray);
        this.left("s", 2, n6 + this.width(string, n4) + 4, n3 + (n4 == 12 ? 22 : 4), C_DIM);
    }

    private void bigSpeed(int n, int n2) {
        String string = n == Integer.MIN_VALUE ? "--" : String.valueOf(n);
        int n3 = this.width(string, 6) + 6 + this.width("km/h", 2);
        int n4 = 400 - n3 / 2;
        this.left(string, 6, n4, n2, C_TEXT);
        this.left("km/h", 2, n4 + this.width(string, 6) + 6, n2 + 34, C_DIM);
    }

    private void perfValues(int n) {
        Object object;
        String string;
        if (n >> 12 == 0) {
            this.bigSpeed(Obd.get(5), 52);
            return;
        }
        if (n >> 12 != 1) {
            return;
        }
        int n2 = Perf.state();
        int[] nArray = this.accent();
        int[] nArray2 = C_TEXT;
        if (n2 == 5) {
            string = this.t(127);
            nArray2 = C_BAD;
        } else if (n2 == 2) {
            string = this.t(124);
            nArray2 = C_GOOD;
        } else if (n2 == 3) {
            string = this.t(125);
            nArray2 = nArray;
        } else if (n2 == 4) {
            string = this.t(126);
        } else {
            string = this.t(123);
            nArray2 = C_AMBER;
        }
        this.centre(string, 0, 400, 50, nArray2);
        this.bigSpeed(Perf.get(1), 70);
        if (n2 == 3 || n2 == 4) {
            object = new StringBuffer(24);
            ((StringBuffer)object).append(Screen.secs(Perf.get(2))).append(" s   \u00b7   ").append(Perf.get(3) / 10).append(" m");
            this.centre(((StringBuffer)object).toString(), 0, 400, 136, C_DIM);
        }
        int[] perfIds = new int[]{4, 5, 6};
        int[] nArray3 = new int[]{0, 1, 2};
        int n3 = n2 == 4 ? Perf.newRecords() : 0;
        for (int i = 0; i < 3; ++i) {
            String string2;
            boolean bl;
            int n4 = 163 + i * 162;
            int n5 = n4 + 75;
            boolean bl2 = bl = (n3 & 1 << i) != 0;
            if (bl) {
                this.panel(n4, 162, n4 + 150, 234, true, true);
            }
            this.centre(this.t(116 + i), 1, n5, 168, bl ? nArray : C_DIM);
            this.timeValue(Perf.get(perfIds[i]), n5, 186, 7, bl ? C_AMBER : C_TEXT);
            int[] nArray4 = C_DIM;
            if (bl) {
                string2 = this.t(128);
                nArray4 = C_AMBER;
            } else if (i == 2 && Perf.get(7) > 0) {
                string2 = Screen.join(String.valueOf(Perf.get(7)), " km/h");
            } else {
                int n6 = Perf.record(nArray3[i]);
                String string3 = string2 = n6 > 0 ? Screen.join(Screen.join(this.t(129), Screen.secs(n6)), " s") : "";
            }
            if (string2.length() <= 0) continue;
            this.centre(string2, 3, n5, 214, nArray4);
        }
        this.centre(this.t(n2 == 4 || n2 == 5 ? 131 : 130), 4, 400, hintY, C_HINT);
    }

    private String errSummary() {
        if (!Dtc.everRead()) {
            return this.t(Dtc.reading() ? 69 : 93);
        }
        StringBuffer stringBuffer = new StringBuffer(this.t(94));
        int n = Dtc.total();
        if (n == 0) {
            stringBuffer.append(this.t(70));
        } else {
            stringBuffer.append(n).append(' ').append(this.faultWord(n));
        }
        return stringBuffer.toString();
    }

    private String faultWord(int n) {
        int n2 = n == 1 ? 0 : (n % 10 >= 2 && n % 10 <= 4 && (n % 100 < 12 || n % 100 > 14) ? 1 : 2);
        return this.t(74 + n2);
    }

    static boolean airPair() {
        if (!iat2Seen && Obd.get(23) != Integer.MIN_VALUE) {
            iat2Seen = true;
        }
        return iat2Seen;
    }

    static int regenKind() {
        int n = Obd.get(10);
        if (n == Integer.MIN_VALUE) {
            return -1;
        }
        if (n != 2) {
            return 0;
        }
        int n2 = Obd.get(19);
        if (n2 == 1) {
            return 2;
        }
        if (n2 == 0) {
            return 1;
        }
        int n3 = Obd.get(13);
        return n3 != Integer.MIN_VALUE && n3 >= 450 ? 2 : 1;
    }

    static boolean standing() {
        int n = Obd.get(5);
        return n == 0;
    }

    private void errValues(int n) {
        int n2 = Obd.get(18);
        if (n2 != Integer.MIN_VALUE) {
            this.right(Screen.join(Screen.join(this.t(142), Screen.tenthsOf(n2, 10)), " V"), 3, 630, 16, n2 < 1200 || n2 > 1500 ? C_AMBER : C_DIM);
        }
        int n3 = n >> 12;
        int n4 = n >> 8 & 0xF;
        int n5 = n & 0xFF;
        if (n3 == 0) {
            this.errModules(n5);
        } else if (n3 == 1) {
            this.errCodes(n4, n5);
        } else if (n3 == 2) {
            this.errDetail(n4, n5);
        } else if (n3 == 3) {
            this.errConfirm(n5);
        } else {
            this.errResult();
        }
    }

    private void list(int n, int n2) {
        this.rowTop = n;
        this.rowsShown = n2;
    }

    private int firstRow(int n, int n2) {
        if (n2 <= this.rowsShown) {
            return 0;
        }
        int n3 = n - this.rowsShown / 2 + 1;
        if (n3 < 0) {
            n3 = 0;
        }
        if (n3 > n2 - this.rowsShown) {
            n3 = n2 - this.rowsShown;
        }
        return n3;
    }

    private int row(int n, int n2, boolean bl) {
        int n3 = this.rowTop + (n - n2) * 30;
        this.panel(200, n3, 600, n3 + 26, false, bl);
        return n3 + 13 - 10;
    }

    private void scrollBar(int n, int n2) {
        if (n2 <= this.rowsShown) {
            return;
        }
        int n3 = this.rowsShown * 30 - 4;
        int n4 = 608;
        this.rect(n4, this.rowTop, 3, n3, C_TRACK, 255);
        int n5 = n3 * this.rowsShown / n2;
        int n6 = this.rowTop + (n3 - n5) * n / (n2 - this.rowsShown);
        this.rect(n4, n6, 3, n5, this.accent(), 255);
    }

    static int errRows() {
        return Car.manual() ? 7 : 8;
    }

    static int errRowAt(int n) {
        return Car.manual() && n >= 1 ? n + 1 : n;
    }

    static int errPosOf(int n) {
        return Car.manual() && n >= 1 ? n - 1 : n;
    }

    private void errModules(int n) {
        this.list(56, 6);
        int n2 = Screen.errRows();
        int n3 = this.firstRow(Screen.errPosOf(n), n2);
        boolean bl = Dtc.reading() || Dtc.clearState() == 1;
        for (int i = n3; i < n2 && i < n3 + 6; ++i) {
            String string;
            int n4;
            int[] nArray;
            int n5 = Screen.errRowAt(i);
            boolean bl2 = n5 == n;
            int n6 = this.row(i, n3, bl2);
            int[] nArray2 = nArray = bl2 ? C_TEXT : C_ROW;
            if (n5 == 7) {
                this.left(this.backLabel(), 0, 218, n6, nArray);
                continue;
            }
            if (n5 == 5) {
                this.left(this.t(66), 0, 218, n6, bl ? C_DOT : nArray);
                if (!bl) continue;
                this.right(this.t(69), 5, 584, n6 + 2, C_DIM);
                continue;
            }
            if (n5 == 6) {
                n4 = Screen.standing() && !bl ? 1 : 0;
                this.left(this.t(67), 0, 218, n6, n4 != 0 ? (bl2 ? C_TEXT : C_BAD) : C_DOT);
                if (Screen.standing()) continue;
                this.right(this.t(68), 5, 584, n6 + 2, C_DIM);
                continue;
            }
            this.left(this.t(61 + n5), 0, 218, n6, nArray);
            n4 = Dtc.state(n5);
            int[] nArray3 = C_DIM;
            if (n4 == 4) {
                string = this.t(69);
            } else if (n4 == 1) {
                int n7 = Dtc.count(n5);
                if (n7 == 0) {
                    string = this.t(70);
                    nArray3 = C_GOOD;
                } else {
                    StringBuffer stringBuffer = new StringBuffer();
                    stringBuffer.append(n7).append(' ').append(this.faultWord(n7)).append("  \u203a");
                    string = stringBuffer.toString();
                    nArray3 = C_AMBER;
                }
            } else {
                string = n4 == 2 ? this.t(71) : (n4 == 3 ? this.t(72) : this.t(73));
            }
            this.right(string, 5, 584, n6 + 2, nArray3);
        }
        this.scrollBar(n3, n2);
    }

    private void errCodes(int n, int n2) {
        int n3;
        this.crumb(this.t(61 + n));
        int n4 = Dtc.count(n);
        int n5 = n4 + 1;
        if (n4 == 0) {
            this.centre(this.t(Dtc.state(n) == 4 ? 69 : 95), 5, 400, 120, C_DIM);
            int n6 = 160;
            this.panel(200, n6, 600, n6 + 26, false, true);
            this.left(this.backLabel(), 0, 218, n6 + 13 - 10, C_TEXT);
            return;
        }
        this.list(64, 5);
        for (int i = n3 = this.firstRow(n2, n5); i < n5 && i < n3 + 6; ++i) {
            int[] nArray;
            boolean bl = i == n2;
            int n7 = this.row(i, n3, bl);
            int[] nArray2 = nArray = bl ? C_TEXT : C_ROW;
            if (i == n4) {
                this.left(this.backLabel(), 0, 218, n7, nArray);
                continue;
            }
            int n8 = Dtc.status(n, i);
            String string = Dtc.label(n, i);
            this.left(string, 0, 218, n7, (n8 & 1) != 0 ? C_AMBER : nArray);
            String string2 = this.statusShort(n8);
            int n9 = this.width(string2, 3);
            this.right(string2, 3, 586, n7 + 4, (n8 & 1) != 0 ? C_AMBER : C_DIM);
            String string3 = Dtc.describeAt(n, i, this.lang());
            if (string3 == null && Dtc.kind(n, i) == 1) {
                string3 = this.t(146);
            }
            if (string3 == null) continue;
            int n10 = 230 + Math.max(50, this.width(string, 0));
            this.left(this.fit(string3, 5, 574 - n9 - n10), 5, n10, n7 + 2, C_DIM);
        }
        this.scrollBar(n3, n5);
    }

    private String statusShort(int n) {
        if ((n & 1) != 0) {
            return this.t(77);
        }
        if ((n & 8) != 0) {
            return this.t(78);
        }
        if ((n & 4) != 0) {
            return this.t(79);
        }
        return this.t(98);
    }

    private void crumb(String string) {
        StringBuffer stringBuffer = new StringBuffer(this.t(58));
        stringBuffer.append("  \u203a  ").append(string);
        this.left(stringBuffer.toString(), 3, 200, 46, C_DIM);
    }

    private void errDetail(int n, int n2) {
        CharSequence charSequence;
        int n3 = Dtc.code(n, n2);
        int n4 = Dtc.status(n, n2);
        this.crumb(this.t(61 + n));
        this.panel(176, 60, 624, 200, true, false);
        int n5 = 194;
        boolean bl = (n4 & 1) != 0;
        int n6 = Dtc.kind(n, n2);
        this.left(Dtc.label(n, n2), 10, n5, 70, bl ? C_AMBER : C_TEXT);
        StringBuffer stringBuffer = new StringBuffer(this.statusShort(n4));
        if ((n4 & 0x80) != 0) {
            stringBuffer.append("  \u00b7  ").append(this.t(80));
        }
        this.right(stringBuffer.toString(), 0, 608, 76, bl ? C_AMBER : C_DIM);
        int n7 = 106;
        String string = Dtc.describeAt(n, n2, this.lang());
        String string2 = n6 == 1 ? this.t(147) : this.t(83);
        String[] stringArray = this.wrap(string != null ? string : string2, 5, 430, 3);
        for (int i = 0; i < stringArray.length; ++i) {
            this.left(stringArray[i], 5, n5, n7, string != null ? C_TEXT : C_DIM);
            n7 += 18;
        }
        StringBuffer stringBuffer2 = new StringBuffer();
        if (n6 == 1) {
            stringBuffer2.append(this.t(148));
        } else if (n6 == 2) {
            stringBuffer2.append(this.t(149));
        } else if (n6 == 3) {
            stringBuffer2.append(this.t(150));
        } else {
            stringBuffer2.append(this.t(82)).append(": ");
            charSequence = Dtc.failureType(n3, this.lang());
            if (charSequence != null && (n3 & 0xFF) != 0) {
                stringBuffer2.append((String)charSequence).append("  ");
            }
            stringBuffer2.append('(').append(Dtc.ftbHex(n3)).append(')');
        }
        charSequence = new StringBuffer(this.t(81));
        ((StringBuffer)charSequence).append(": 0x").append(Dtc.ftbHex(n4));
        this.left(this.fit(stringBuffer2.toString(), 3, 340), 3, n5, 172, C_DIM);
        this.right(((StringBuffer)charSequence).toString(), 3, 608, 172, C_DIM);
        int n8 = 208;
        this.panel(200, n8, 600, n8 + 26, false, true);
        this.left(this.backLabel(), 0, 218, n8 + 13 - 10, C_TEXT);
    }

    private void errConfirm(int n) {
        int n2;
        this.panel(176, 54, 624, 160, true, false);
        this.centre(this.t(84), 0, 400, 68, C_TEXT);
        String[] stringArray = this.wrap(this.t(85), 5, 420, 3);
        int n3 = 98;
        for (n2 = 0; n2 < stringArray.length; ++n2) {
            this.centre(stringArray[n2], 5, 400, n3, C_DIM);
            n3 += 18;
        }
        for (n2 = 0; n2 < 2; ++n2) {
            boolean bl = n2 == n;
            int n4 = 170 + n2 * 32;
            this.panel(260, n4, 540, n4 + 26, false, bl);
            int[] nArray = n2 == 1 ? (bl ? C_TEXT : C_BAD) : (bl ? C_TEXT : C_ROW);
            this.centre(n2 == 0 ? this.t(86) : this.t(87), 0, 400, n4 + 13 - 10, nArray);
        }
    }

    private void errResult() {
        String string;
        this.panel(176, 60, 624, 170, true, false);
        int n = Dtc.clearState();
        int[] nArray = C_TEXT;
        if (n == 1 || n == 0) {
            string = this.t(88);
        } else if (n == 2) {
            string = this.t(89);
            nArray = C_GOOD;
        } else if (n == 3) {
            string = this.t(90);
            nArray = C_BAD;
        } else if (n == 5) {
            string = this.t(151);
            nArray = C_AMBER;
        } else {
            string = this.t(91);
            nArray = C_AMBER;
        }
        this.centre(string, 10, 400, 82, nArray);
        if (n != 1 && n != 0) {
            StringBuffer stringBuffer = new StringBuffer();
            if (Dtc.reading()) {
                stringBuffer.append(this.t(69));
            } else {
                stringBuffer.append(this.t(92));
                int n2 = Dtc.total();
                if (n2 == 0) {
                    stringBuffer.append(this.t(70));
                } else {
                    stringBuffer.append(n2).append(' ').append(this.faultWord(n2));
                }
            }
            this.centre(stringBuffer.toString(), 5, 400, 128, C_DIM);
            if (n == 5) {
                this.centre(this.fit(this.t(152), 3, 440), 3, 400, 150, C_DIM);
            }
        }
        int n3 = 190;
        this.panel(200, n3, 600, n3 + 26, false, true);
        this.left(this.backLabel(), 0, 218, n3 + 13 - 10, C_TEXT);
    }

    private String fit(String string, int n, int n2) {
        if (this.width(string, n) <= n2) {
            return string;
        }
        int n3 = string.length();
        while (n3 > 0) {
            StringBuffer stringBuffer = new StringBuffer(string.substring(0, --n3));
            while (stringBuffer.length() > 0 && stringBuffer.charAt(stringBuffer.length() - 1) == ' ') {
                stringBuffer.setLength(stringBuffer.length() - 1);
            }
            stringBuffer.append('\u2026');
            if (this.width(stringBuffer.toString(), n) > n2) continue;
            return stringBuffer.toString();
        }
        return "";
    }

    private String[] wrap(String string, int n, int n2, int n3) {
        String[] stringArray = new String[n3];
        int n4 = 0;
        int n5 = 0;
        int n6 = string.length();
        while (n5 < n6 && n4 < n3) {
            while (n5 < n6 && string.charAt(n5) == ' ') {
                ++n5;
            }
            if (n5 >= n6) break;
            if (n4 == n3 - 1) {
                stringArray[n4++] = this.fit(string.substring(n5), n, n2);
                break;
            }
            int n7 = -1;
            for (int i = n5; i <= n6; ++i) {
                if (i != n6 && string.charAt(i) != ' ') continue;
                if (this.width(string.substring(n5, i), n) > n2) break;
                n7 = i;
                if (i == n6) break;
            }
            if (n7 < 0) {
                stringArray[n4++] = this.fit(string.substring(n5), n, n2);
                break;
            }
            stringArray[n4++] = string.substring(n5, n7);
            n5 = n7;
        }
        String[] stringArray2 = new String[n4];
        System.arraycopy(stringArray, 0, stringArray2, 0, n4);
        return stringArray2;
    }

    private void gamesBase(int n) {
        this.frame(this.t(43), -1, 12);
        for (int i = 0; i < 4; ++i) {
            int[] nArray;
            int n2 = 54 + i * 36;
            this.panel(200, n2, 600, n2 + 32, false, i == n);
            int n3 = n2 + 16;
            int[] nArray2 = nArray = i == n ? C_TEXT : C_ROW;
            if (i == 3) {
                this.left(this.backLabel(), 0, 218, n3 - 10, nArray);
                continue;
            }
            this.left(GAME_NAMES[i], 0, 218, n3 - 10, nArray);
            StringBuffer stringBuffer = new StringBuffer(this.t(i == 2 ? 214 : 44));
            stringBuffer.append(": ").append(i == 0 ? Game.best() : Ball.best(i == 1 ? 0 : 1)).append("  \u203a");
            this.right(stringBuffer.toString(), 5, 584, n3 - 8, C_DIM);
        }
    }

    private void ball(int n, int n2, int n3, double d, int[] nArray) {
        double d2 = 7.0;
        double d3 = (double)n + d2;
        double d4 = (double)n2 + d2;
        double d5 = n3 == 1 ? d * 3.0 : d;
        for (int i = n2 - 2; i < n2 + 14 + 2; ++i) {
            for (int j = n - 2; j < n + 14 + 2; ++j) {
                double d6;
                double d7;
                int[] nArray2;
                int n4;
                double d8;
                double d9 = (double)j + 0.5 - d3;
                double d10 = (double)i + 0.5 - d4;
                double d11 = Math.sqrt(d9 * d9 + d10 * d10);
                if (n3 == 2) {
                    d8 = d2 + 1.5 - d11;
                    if (d8 <= 0.0) continue;
                    n4 = d8 >= 2.5 ? 255 : (int)(d8 / 2.5 * 255.0);
                    this.dot(j, i, nArray, n4);
                    if (!(d11 < 3.6)) continue;
                    this.dot(j, i, C_TEXT, d11 < 2.2 ? 255 : (int)((3.6 - d11) / 1.4 * 255.0));
                    continue;
                }
                d8 = d2 - d11 + 0.5;
                if (d8 <= 0.0) continue;
                n4 = d8 >= 1.0 ? 255 : (int)(d8 * 255.0);
                double d12 = Math.atan2(d10, d9) - d5;
                if (n3 == 0) {
                    if (d11 > 5.6) {
                        nArray2 = C_TYRE;
                    } else if (d11 > 4.5) {
                        nArray2 = C_TEXT;
                    } else if (d11 < 1.6) {
                        nArray2 = nArray;
                    } else {
                        d7 = d12 * 5.0 / (Math.PI * 2);
                        d6 = d7 - Math.floor(d7);
                        double d13 = (d6 > 0.5 ? 1.0 - d6 : d6) * (Math.PI * 2) / 5.0 * d11;
                        nArray2 = d13 < 0.75 ? C_ROW : C_WELL;
                    }
                } else {
                    nArray2 = d11 > 5.6 ? C_ROW : (d11 < 1.4 ? C_TEXT : ((d6 = (d7 = (d12 - d11 * 0.35) * 7.0 / (Math.PI * 2)) - Math.floor(d7)) > 0.45 ? C_WELL : nArray));
                }
                this.dot(j, i, nArray2, n4);
            }
        }
    }

    private void trail(int n, int n2, boolean bl, int[] nArray) {
        int n3;
        int n4;
        int n5;
        if (!bl) {
            this.trailN = 0;
            return;
        }
        if (this.trailN > 0 && (n5 = n - this.trailX[0]) * n5 + (n4 = n2 - this.trailY[0]) * n4 > 3600) {
            this.trailN = 0;
        }
        double d = 7.0;
        for (n3 = this.trailN - 1; n3 >= 0; --n3) {
            this.disc((double)this.trailX[n3] + d, (double)this.trailY[n3] + d, d - 1.5 - (double)n3 * 1.0, nArray, 170 - n3 * 32);
        }
        if (this.trailN > 0 && this.trailX[0] == n && this.trailY[0] == n2) {
            return;
        }
        for (n3 = this.trailX.length - 1; n3 > 0; --n3) {
            this.trailX[n3] = this.trailX[n3 - 1];
            this.trailY[n3] = this.trailY[n3 - 1];
        }
        this.trailX[0] = n;
        this.trailY[0] = n2;
        if (this.trailN < this.trailX.length) {
            ++this.trailN;
        }
    }

    private void disc(double d, double d2, double d3, int[] nArray, int n) {
        if (d3 < 0.8 || n <= 0) {
            return;
        }
        for (int i = (int)(d2 - d3 - 1.0); i <= (int)(d2 + d3 + 1.0); ++i) {
            for (int j = (int)(d - d3 - 1.0); j <= (int)(d + d3 + 1.0); ++j) {
                double d4 = (double)j + 0.5 - d;
                double d5 = (double)i + 0.5 - d2;
                double d6 = d3 - Math.sqrt(d4 * d4 + d5 * d5) + 0.5;
                if (!(d6 > 0.0)) continue;
                this.dot(j, i, nArray, d6 >= 1.0 ? n : (int)(d6 * (double)n));
            }
        }
    }

    private void dot(int n, int n2, int[] nArray, int n3) {
        this.luma(n, n2, nArray, n3);
        int n4 = 400;
        int n5 = n >> 1;
        int n6 = n2 >> 1;
        if (n < 0 || n2 < 0 || n5 >= n4 || n6 >= 152) {
            return;
        }
        int n7 = n3 / 4;
        int n8 = 243200 + n6 * n4 + n5;
        int n9 = this.canvas[n8] & 0xFF;
        this.canvas[n8] = (byte)(n9 + (nArray[1] - n9) * n7 / 255);
        int n10 = n8 + 60800;
        int n11 = this.canvas[n10] & 0xFF;
        this.canvas[n10] = (byte)(n11 + (nArray[2] - n11) * n7 / 255);
    }

    private void ballBase(int n) {
        this.frame(n == 1 ? "PONG" : "ARKANOID", -1, -1);
        this.panel(196, 60, 643, 227, true, false);
        this.rect(200, 64, 440, 160, C_BOARD, 255);
        if (n == 1) {
            for (int i = 68; i < 220; i += 16) {
                this.rect(419, i, 2, 8, C_TRACK, 255);
            }
        }
    }

    private void ballValues(int n, int n2) {
        int n3;
        int n4;
        int n5;
        int n6;
        int n7;
        int n8;
        StringBuffer stringBuffer;
        StringBuffer stringBuffer2;
        int n9 = Ball.snapshot(this.ballNum, this.ballPos, this.ballCells);
        int[] nArray = this.accent();
        if (this.ballNum[7] != n) {
            n9 = 0;
        }
        if (n == 0) {
            stringBuffer2 = new StringBuffer(this.t(13));
            stringBuffer2.append("  ").append(this.ballNum[1]);
            this.left(stringBuffer2.toString(), 5, 200, 22, C_DIM);
            stringBuffer = new StringBuffer(this.t(15));
            stringBuffer.append(' ').append(this.ballNum[3]).append("   ").append(this.t(210)).append(' ');
            n8 = this.width(stringBuffer.toString(), 5);
            n7 = 640 - n8 - 36;
            this.left(stringBuffer.toString(), 5, n7, 22, C_DIM);
            for (n6 = 0; n6 < 3; ++n6) {
                this.rect(n7 + n8 + n6 * 12, 27, 8, 8, n6 < this.ballNum[2] && n9 != 0 ? nArray : C_TRACK, 255);
            }
            for (n6 = 0; n6 < 7; ++n6) {
                for (n5 = 0; n5 < 8; ++n5) {
                    int[] nArray2;
                    n4 = this.ballCells[n6][n5];
                    if (n4 == 0 || n9 == 0) continue;
                    n3 = 464 + n6 * 24 + 1;
                    int n10 = 64 + n5 * 20 + 1;
                    int[] nArray3 = BRICK[n5 % BRICK.length];
                    this.rect(n3, n10, 22, 18, nArray3, 255);
                    if (n4 > 1) {
                        nArray2 = C_TEXT;
                    } else {
                        int[] nArray4 = new int[3];
                        nArray4[0] = nArray3[0] + 30 > 235 ? 235 : nArray3[0] + 30;
                        nArray4[1] = nArray3[1];
                        nArray2 = nArray4;
                        nArray4[2] = nArray3[2];
                    }
                    this.rect(n3, n10, 22, 2, nArray2, 255);
                }
            }
        } else {
            stringBuffer2 = new StringBuffer(this.t(211));
            stringBuffer2.append("  ").append(this.ballNum[1]);
            this.left(stringBuffer2.toString(), 5, 200, 22, C_DIM);
            stringBuffer = new StringBuffer();
            stringBuffer.append(this.ballNum[2]).append("  MMI");
            this.right(stringBuffer.toString(), 5, 640, 22, C_DIM);
            if (n9 != 0) {
                this.centre(String.valueOf(this.ballNum[1]), 7, 310, 74, C_TRACK);
                this.centre(String.valueOf(this.ballNum[2]), 7, 530, 74, C_TRACK);
            }
            this.rect(628, (int)this.ballPos[3], 6, 36, C_ROW, 255);
        }
        this.rect(206, (int)this.ballPos[2], 6, 36, nArray, 255);
        int n11 = Settings.get(3);
        if (n9 == 1 || n9 == 3) {
            int n12 = (int)this.ballPos[0];
            n8 = (int)this.ballPos[1];
            if (n11 == 2) {
                this.trail(n12, n8, n9 == 1 && this.ballPos[5] > 0.0, nArray);
            }
            this.ball(n12, n8, n11, this.ballPos[4], nArray);
        } else {
            this.trailN = 0;
        }
        if (n9 == 1) {
            this.centre(this.t(n == 1 ? 209 : 208), 4, 400, hintY, C_HINT);
            return;
        }
        boolean bl = Menu.driving();
        n8 = 420;
        if (n9 == 3) {
            n7 = 272;
            n6 = 76;
            n5 = n8 - n7 / 2;
            n4 = 64 + (160 - n6) / 2 & 0xFFFFFFFE;
            this.panel(n5, n4, n5 + n7, n4 + n6, true, false);
            if (bl) {
                this.centre(this.t(157), 0, n8, n4 + 12, C_AMBER);
                this.centre(this.t(158), 3, n8, n4 + 44, C_DIM);
                this.centre(this.t(159), 4, 400, hintY, C_HINT);
            } else {
                this.centre(this.t(155), 0, n8, n4 + 26, C_TEXT);
                this.centre(this.t(156), 4, 400, hintY, C_HINT);
            }
            return;
        }
        this.centre(this.t(bl ? 158 : 12), 4, 400, hintY, bl ? C_AMBER : C_HINT);
        n7 = 272;
        n6 = n9 == 2 ? 154 : 124;
        n5 = n8 - n7 / 2;
        n4 = 64 + (160 - n6) / 2 & 0xFFFFFFFE;
        this.panel(n5, n4, n5 + n7, n4 + n6, true, false);
        n3 = n4 + 10;
        if (n9 == 2) {
            String string = n == 1 ? this.t(this.ballNum[5] == 1 ? 212 : 213) : this.t(17);
            this.centre(string, 0, n8, n3, n == 1 && this.ballNum[5] == 1 ? C_GOOD : C_TEXT);
            n3 += 30;
        }
        for (int i = 0; i < 3; ++i) {
            String string;
            int n13 = n3 + i * 28;
            this.panel(n8 - 100, n13, n8 + 100, n13 + 24, false, i == n2);
            if (i == 0) {
                string = this.t(16);
            } else if (i == 1) {
                StringBuffer stringBuffer3 = new StringBuffer(this.t(215));
                stringBuffer3.append(": ").append(this.t(216 + n11));
                string = stringBuffer3.toString();
            } else {
                string = this.backLabel();
            }
            this.centre(string, 0, i == 1 ? n8 - 10 : n8, n13 + 2, i == n2 ? C_TEXT : C_ROW);
            if (i != 1) continue;
            this.ball(n8 + 100 - 22, n13 + 6, n11, 0.5, nArray);
        }
        n3 += 88;
        StringBuffer stringBuffer4 = new StringBuffer(this.t(n == 1 ? 214 : 18));
        stringBuffer4.append("  ");
        String string = String.valueOf(this.ballNum[4]);
        if (n9 == 0) {
            string = String.valueOf(Ball.best(n));
        }
        int n14 = this.width(stringBuffer4.toString(), 3) + this.width(string, 7);
        int n15 = n8 - n14 / 2;
        this.left(stringBuffer4.toString(), 3, n15, n3 + 8, C_DIM);
        this.left(string, 7, n15 + this.width(stringBuffer4.toString(), 3), n3, C_TEXT);
    }

    private void gameBase() {
        this.frame(this.t(1), -1, -1);
        this.panel(156, 60, 483, 227, true, false);
        this.panel(506, 60, 626, 227, true, false);
        this.rect(160, 64, 320, 160, C_BOARD, 255);
        for (int i = 0; i < 20; ++i) {
            for (int j = 0; j < 10; ++j) {
                this.rect(160 + i * 16 + 1, 64 + j * 16 + 1, 14, 14, C_CELL, 255);
            }
        }
        this.centre(this.t(13), 3, 566, 66, C_DIM);
        this.centre(this.t(14), 3, 566, 116, C_DIM);
        this.centre(this.t(15), 3, 566, 166, C_DIM);
    }

    private void gameValues(int n) {
        int n2;
        int n3;
        int n4;
        int n5;
        int n6 = Game.snapshot(this.cells, this.numbers);
        for (n5 = 0; n5 < 20; ++n5) {
            for (n4 = 0; n4 < 10; ++n4) {
                n3 = this.cells[n5][n4];
                if (n3 <= 0) continue;
                int[] nArray = PIECE[n3 - 1];
                this.rect(160 + n5 * 16 + 1, 64 + n4 * 16 + 1, 14, 14, nArray, 255);
                n2 = nArray[0] + 40 > 235 ? 235 : nArray[0] + 40;
                this.rect(160 + n5 * 16 + 1, 64 + n4 * 16 + 1, 14, 2, new int[]{n2, nArray[1], nArray[2]}, 255);
            }
        }
        this.centre(String.valueOf(this.numbers[0]), 7, 566, 80, C_TEXT);
        this.centre(String.valueOf(this.numbers[1]), 7, 566, 130, C_TEXT);
        this.centre(String.valueOf(this.numbers[2]), 7, 566, 180, C_TEXT);
        if (n6 == 1) {
            this.centre(this.t(10), 4, 400, hintY, C_HINT);
            return;
        }
        n5 = Menu.driving() ? 1 : 0;
        if (n6 == 3) {
            n4 = 272;
            n3 = 76;
            int n7 = 160 + (320 - n4) / 2;
            n2 = 64 + (160 - n3) / 2 & 0xFFFFFFFE;
            this.panel(n7, n2, n7 + n4, n2 + n3, true, false);
            int n8 = 320;
            if (n5 != 0) {
                this.centre(this.t(157), 0, n8, n2 + 12, C_AMBER);
                this.centre(this.t(158), 3, n8, n2 + 44, C_DIM);
                this.centre(this.t(159), 4, 400, hintY, C_HINT);
            } else {
                this.centre(this.t(155), 0, n8, n2 + 26, C_TEXT);
                this.centre(this.t(156), 4, 400, hintY, C_HINT);
            }
            return;
        }
        this.centre(this.t(n5 != 0 ? 158 : 12), 4, 400, hintY, n5 != 0 ? C_AMBER : C_HINT);
        n4 = 272;
        n3 = n6 == 2 ? 146 : 116;
        int n9 = 160 + (320 - n4) / 2;
        n2 = 64 + (160 - n3) / 2 & 0xFFFFFFFE;
        this.panel(n9, n2, n9 + n4, n2 + n3, true, false);
        int n10 = 320;
        int n11 = n2 + 10;
        if (n6 == 2) {
            this.centre(this.t(17), 0, n10, n11, C_TEXT);
            n11 += 30;
        }
        for (int i = 0; i < 2; ++i) {
            int n12 = n11 + i * 30;
            this.panel(n10 - 100, n12, n10 + 100, n12 + 26, false, i == n);
            String string = i == 0 ? this.t(16) : this.backLabel();
            this.centre(string, 0, n10, n12 + 3, i == n ? C_TEXT : C_ROW);
        }
        n11 += 64;
        StringBuffer stringBuffer = new StringBuffer(this.t(18));
        stringBuffer.append("  ");
        String string = String.valueOf(this.numbers[3] < 0 ? 0 : this.numbers[3]);
        int n13 = this.width(stringBuffer.toString(), 3) + this.width(string, 7);
        int n14 = n10 - n13 / 2;
        this.left(stringBuffer.toString(), 3, n14, n11 + 8, C_DIM);
        this.left(string, 7, n14 + this.width(stringBuffer.toString(), 3), n11, C_TEXT);
    }

    private void settingsBase(int n) {
        int n2 = n / 256;
        int n3 = n / 16 % 16;
        int n4 = n % 16;
        this.frame(this.t(2), -1, 12);
        int[] nArray = this.accent();
        if (n2 == 2) {
            this.infoBase();
            return;
        }
        if (n2 == 0) {
            int n5 = 52;
            int n6 = 30;
            for (int i = 0; i < 5; ++i) {
                int[] nArray2;
                int n7 = n5 + i * 34;
                this.panel(200, n7, 600, n7 + n6, false, i == n4);
                int n8 = n7 + n6 / 2;
                int[] nArray3 = nArray2 = i == n4 ? C_TEXT : C_ROW;
                if (i == 4) {
                    this.left(this.backLabel(), 0, 218, n8 - 10, nArray2);
                    continue;
                }
                if (i == 3) {
                    this.left(this.t(166), 0, 218, n8 - 10, nArray2);
                    this.right("\u203a", 5, 584, n8 - 8, C_DIM);
                    continue;
                }
                this.left(this.t(19 + i), 0, 218, n8 - 10, nArray2);
                StringBuffer stringBuffer = new StringBuffer(this.valueName(i, Settings.get(i)));
                stringBuffer.append("  \u203a");
                this.right(stringBuffer.toString(), 5, 584, n8 - 8, C_DIM);
            }
            return;
        }
        StringBuffer stringBuffer = new StringBuffer(this.t(2));
        stringBuffer.append("  \u203a  ").append(this.t(19 + n3));
        this.left(stringBuffer.toString(), 3, 200, 54, C_DIM);
        int n9 = Settings.COUNT[n3] + 1;
        int n10 = 70;
        int n11 = n9 > 4 ? 24 : 28;
        int n12 = n9 > 4 ? 28 : 32;
        int n13 = Settings.get(n3);
        for (int i = 0; i < n9; ++i) {
            int[] nArray4;
            int n14 = n10 + i * n12;
            this.panel(200, n14, 600, n14 + n11, false, i == n4);
            int n15 = n14 + n11 / 2;
            int[] nArray5 = nArray4 = i == n4 ? C_TEXT : C_ROW;
            if (i == n9 - 1) {
                this.left(this.backLabel(), 0, 218, n15 - 10, nArray4);
                continue;
            }
            int n16 = 218;
            if (n3 == 0) {
                int[] nArray6 = Settings.ACCENT_RGB[i];
                this.rect(n16, n15 - 6, 12, 12, Screen.yuv(nArray6[0], nArray6[1], nArray6[2]), 255);
                n16 += 22;
            }
            this.left(this.valueName(n3, i), 0, n16, n15 - 10, nArray4);
            if (i != n13) continue;
            this.left("\u2713", 9, 570, n15 - 11, nArray);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static String train() {
        if (train != null) {
            return train;
        }
        String[] stringArray = new String[]{"/net/rcc/dev/shmem/version.txt", "/dev/shmem/version.txt"};
        for (int i = 0; i < stringArray.length && train == null; ++i) {
            FileInputStream fileInputStream = null;
            try {
                int n;
                int n2;
                File file = new File(Root.f(stringArray[i]));
                if (!file.exists()) continue;
                fileInputStream = new FileInputStream(file);
                byte[] byArray = new byte[65536];
                for (n = 0; n < byArray.length && (n2 = fileInputStream.read(byArray, n, byArray.length - n)) > 0; n += n2) {
                }
                String string = new String(byArray, 0, n);
                int n3 = string.indexOf("Current train");
                if (n3 < 0) continue;
                int n4 = string.indexOf(61, n3);
                int n5 = string.indexOf(10, n3);
                if (n5 < 0) {
                    n5 = string.length();
                }
                if (n4 <= 0 || n4 >= n5) continue;
                StringBuffer stringBuffer = new StringBuffer();
                for (int j = n4 + 1; j < n5; ++j) {
                    char c = string.charAt(j);
                    if (c == '\"' || c == '\'' || c == '\r' || c == ' ') continue;
                    stringBuffer.append(c);
                }
                if (stringBuffer.length() <= 0) continue;
                train = stringBuffer.toString();
                continue;
            }
            catch (Throwable throwable) {
                continue;
            }
            finally {
                if (fileInputStream != null) {
                    try {
                        fileInputStream.close();
                    }
                    catch (Throwable throwable) {}
                }
            }
        }
        if (train == null) {
            train = "?";
        }
        return train;
    }

    private void infoBase() {
        StringBuffer stringBuffer = new StringBuffer(this.t(2));
        stringBuffer.append("  \u203a  ").append(this.t(166));
        this.left(stringBuffer.toString(), 3, 200, 54, C_DIM);
        String string = Trip.readFile(Root.f("/mnt/persist/mibdash/version.txt"));
        String string2 = Obd.espVersion();
        String[] stringArray = new String[]{string == null ? "?" : string.trim(), string2 == null || string2.length() == 0 ? this.t(172) : string2, Screen.train(), "mibdash.com", "github.com/L0r3kp/MIBDash"};
        // 1.0.2: + "SN" (module serial number from its MAC, octal - author 24.12), rows 24 px
        String sn = Obd.espSn();
        String[] values = new String[]{stringArray[0], stringArray[1], sn == null ? "--" : sn, stringArray[2], stringArray[3], stringArray[4]};
        int n = 72;
        int[] nArray = this.accent();
        this.panel(200, n, 600, n + 6 * 24 + 4, true, false);
        for (int i = 0; i < 6; ++i) {
            int n2 = n + 4 + i * 24;
            this.left(i == 2 ? "SN" : this.t(167 + (i > 2 ? i - 1 : i)), 5, 218, n2 + 1, C_DIM);
            this.right(values[i], 5, 584, n2 + 1, i >= 4 ? nArray : C_TEXT);
            if (i >= 5) continue;
            this.rect(218, n2 + 22, 366, 1, C_TRACK, 255);
        }
    }

    private String backLabel() {
        StringBuffer stringBuffer = new StringBuffer("\u2039  ");
        stringBuffer.append(this.t(22));
        return stringBuffer.toString();
    }

    private String valueName(int n, int n2) {
        int n3 = n == 0 ? 23 : (n == 1 ? 28 : 31);
        return this.t(n3 + n2);
    }

    private void panel(int n, int n2, int n3, int n4, boolean bl, boolean bl2) {
        int[] nArray;
        int[] nArray2 = this.accent();
        boolean bl3 = this.black();
        nArray = bl3 ? (bl2 ? C_BLACK_HI : C_BLACK_PANEL) : (bl2 ? C_PANEL_HI : C_PANEL);
        int n5 = bl3 ? 255 : (bl2 ? 235 : 205);
        int[] nArray4 = bl2 ? nArray2 : C_LINE;
        int n6 = bl2 ? 200 : 95;
        int[] nArray5 = new int[]{2, 1, 0, 0};
        for (int i = n2; i <= n4; ++i) {
            int n7 = i - n2 < n4 - i ? i - n2 : n4 - i;
            int n8 = n7 < 4 ? nArray5[n7] : 0;
            int n9 = n + n8;
            int n10 = n3 - n8;
            boolean bl4 = n7 == 0;
            for (int j = n9; j <= n10; ++j) {
                boolean bl5;
                boolean bl6 = bl5 = bl4 || j == n9 || j == n10;
                if (bl5) {
                    this.luma(j, i, nArray4, n6);
                    continue;
                }
                this.luma(j, i, nArray, n5);
            }
        }
        this.chromaRect(n + 2, n2 + 2, n3 - n - 3, n4 - n2 - 3, nArray, n5);
        if (bl) {
            this.rect(n + 1, n2, 26, 2, nArray2, 255);
        }
        if (bl2) {
            this.rect(n + 1, n2 + 4, 3, n4 - n2 - 7, nArray2, 255);
        }
    }

    private void rect(int n, int n2, int n3, int n4, int[] nArray, int n5) {
        for (int i = n2; i < n2 + n4; ++i) {
            for (int j = n; j < n + n3; ++j) {
                this.luma(j, i, nArray, n5);
            }
        }
        this.chromaRect(n, n2, n3, n4, nArray, n5);
    }

    private void luma(int n, int n2, int[] nArray, int n3) {
        if (n < 0 || n >= 800 || n2 < 0 || n2 >= 304) {
            return;
        }
        int n4 = n2 * 800 + n;
        int n5 = this.canvas[n4] & 0xFF;
        this.canvas[n4] = (byte)(n5 + (nArray[0] - n5) * n3 / 255);
    }

    private void chromaRect(int n, int n2, int n3, int n4, int[] nArray, int n5) {
        int n6 = 400;
        int n7 = 152;
        for (int i = (n2 + 1) / 2; i < (n2 + n4) / 2 && i < n7; ++i) {
            if (i < 0) continue;
            for (int j = (n + 1) / 2; j < (n + n3) / 2 && j < n6; ++j) {
                if (j < 0) continue;
                int n8 = 243200 + i * n6 + j;
                int n9 = this.canvas[n8] & 0xFF;
                this.canvas[n8] = (byte)(n9 + (nArray[1] - n9) * n5 / 255);
                int n10 = n8 + 60800;
                int n11 = this.canvas[n10] & 0xFF;
                this.canvas[n10] = (byte)(n11 + (nArray[2] - n11) * n5 / 255);
            }
        }
    }

    private int slot(char c) {
        int n = 0;
        int n2 = this.chars.length - 1;
        while (n <= n2) {
            int n3 = n + n2 >>> 1;
            if (this.chars[n3] < c) {
                n = n3 + 1;
                continue;
            }
            if (this.chars[n3] > c) {
                n2 = n3 - 1;
                continue;
            }
            return n3;
        }
        return -1;
    }

    int width(String string, int n) {
        int n2 = 0;
        for (int i = 0; i < string.length(); ++i) {
            int n3 = this.slot(string.charAt(i));
            if (n3 < 0 || this.gw[n][n3] <= 0) continue;
            n2 += this.adv16[n][n3];
        }
        return n2 + 8 >> 4;
    }

    private void centre(String string, int n, int n2, int n3, int[] nArray) {
        this.left(string, n, n2 - this.width(string, n) / 2, n3, nArray);
    }

    private void right(String string, int n, int n2, int n3, int[] nArray) {
        this.left(string, n, n2 - this.width(string, n), n3, nArray);
    }

    private void left(String string, int n, int n2, int n3, int[] nArray) {
        int n4 = n2 << 4;
        int n5 = this.lineH[n];
        for (int i = 0; i < string.length(); ++i) {
            int n6 = this.slot(string.charAt(i));
            if (n6 < 0 || this.gw[n][n6] == 0) continue;
            this.glyph(this.alpha[n][n6], this.gw[n][n6], n5, (n4 + 8 >> 4) + this.gx[n][n6], n3, nArray);
            n4 += this.adv16[n][n6];
        }
    }

    private void glyph(byte[] byArray, int n, int n2, int n3, int n4, int[] nArray) {
        int n5 = 800;
        int n6 = n5 / 2;
        for (int i = 0; i < n2; ++i) {
            int n7 = n4 + i;
            if (n7 < 0 || n7 >= 304) continue;
            for (int j = 0; j < n; ++j) {
                int n8;
                int n9 = n3 + j;
                if (n9 < 0 || n9 >= n5 || (n8 = byArray[i * n + j] & 0xFF) == 0) continue;
                int n10 = n7 * n5 + n9;
                int n11 = this.canvas[n10] & 0xFF;
                this.canvas[n10] = (byte)(n11 + (nArray[0] - n11) * n8 / 255);
                if ((n9 & 1) != 0 || (n7 & 1) != 0) continue;
                int n12 = 243200 + n7 / 2 * n6 + n9 / 2;
                int n13 = this.canvas[n12] & 0xFF;
                this.canvas[n12] = (byte)(n13 + (nArray[1] - n13) * n8 / 255);
                int n14 = n12 + 60800;
                int n15 = this.canvas[n14] & 0xFF;
                this.canvas[n14] = (byte)(n15 + (nArray[2] - n15) * n8 / 255);
            }
        }
    }

    static int[] yuv(int n, int n2, int n3) {
        int n4 = 16 + (47 * n + 157 * n2 + 16 * n3) / 256;
        int n5 = 128 + (-26 * n - 87 * n2 + 112 * n3) / 256;
        int n6 = 128 + (112 * n - 102 * n2 - 10 * n3) / 256;
        return new int[]{n4, n5, n6};
    }

    private static String number(int n) {
        return n == Integer.MIN_VALUE ? "--" : String.valueOf(n);
    }

    static {
        TEXT = new String[][]{{"SILNIK", "TETRIS", "USTAWIENIA", "OLEJ SILNIKA", "P\u0141YN CH\u0141ODZ\u0104CY", "OLEJ SKRZYNI", "DO\u0141ADOWANIE bar", "OBROTY /min", "PR\u0118DKO\u015a\u0106 km/h", "rolka: wyb\u00f3r   \u00b7   klik: otw\u00f3rz   \u00b7   przytrzymaj: mapa", "rolka: ruch   \u00b7   klik: obr\u00f3t   \u00b7   przycisk listy: pauza", "klik: wstecz   \u00b7   przytrzymaj: mapa", "rolka: wyb\u00f3r   \u00b7   klik: zatwierd\u017a   \u00b7   przytrzymaj: mapa", "PUNKTY", "LINIE", "POZIOM", "Start", "KONIEC GRY", "REKORD", "Kolor akcentu", "Sk\u00f3rka", "J\u0119zyk", "Wstecz", "Czerwony", "Niebieski", "Zielony", "Pomara\u0144czowy", "Bia\u0142y", "Audi", "Carbon", "Czysta czer\u0144", "Polski", "English", "\u00b0C", "MENU", "PARAMETRY AUTA", "GRY", "USTAWIENIA", "Silnik i DPF: temperatury, do\u0142adowanie, filtr", "Tetris, Arkanoid i Pong \u2013 na boku", "Kolor akcentu, sk\u00f3rka, j\u0119zyk", "Karty: silnik, DPF, statystyki", "Otw\u00f3rz", "GRY", "Rekord", "DPF", "SADZA OBLICZONA", "SADZA ZMIERZONA", "OD WYPALANIA", "ZAPE\u0141NIENIE", "R\u00d3\u017bNICA CI\u015aNIE\u0143 mbar", "TEMP. PRZED DPF \u00b0C", "TEMP. ZA DPF \u00b0C", "Brak regeneracji", "\u017b\u0105danie wypalania", "WYPALANIE", "rolka: nast\u0119pna karta   \u00b7   klik: wstecz   \u00b7   przytrzymaj: mapa", "\u015brednio co ", "B\u0141\u0118DY", "ODCZYT B\u0141\u0118D\u00d3W", "Silnik, skrzynia, ABS, poduszki, bramka", "Silnik", "Skrzynia bieg\u00f3w", "ABS / ESP", "Poduszki powietrzne", "Bramka (gateway)", "Odczytaj ponownie", "Skasuj wszystkie b\u0142\u0119dy", "tylko na postoju", "odczyt\u2026", "brak b\u0142\u0119d\u00f3w", "brak odpowiedzi", "b\u0142\u0105d odczytu", "nie odczytano", "b\u0142\u0105d", "b\u0142\u0119dy", "b\u0142\u0119d\u00f3w", "aktywny", "zapisany", "oczekuj\u0105cy", "kontrolka", "Status", "Rodzaj", "Brak opisu na li\u015bcie \u2013 pe\u0142ny opis w VCDS.", "Skasowa\u0107 b\u0142\u0119dy we wszystkich modu\u0142ach?", "Auto musi sta\u0107. Kody znikn\u0105 z pami\u0119ci sterownik\u00f3w; usterka, kt\u00f3ra nadal wyst\u0119puje, wr\u00f3ci.", "Nie, wr\u00f3\u0107", "Tak, skasuj", "Kasowanie b\u0142\u0119d\u00f3w\u2026", "B\u0142\u0119dy skasowane", "Nie skasowano \u2013 auto nie stoi", "Nie wszystkie modu\u0142y skasowa\u0142y b\u0142\u0119dy", "Ponowny odczyt: ", "Jeszcze nie odczytano", "Ostatni odczyt: ", "Brak zapisanych b\u0142\u0119d\u00f3w w tym module", "Modu\u0142", "Kod", "sporadyczny", "STATYSTYKI", "PR\u0118DKO\u015a\u0106 MAKS.", "DO\u0141ADOWANIE MAKS.", "OBROTY MAKS.", "Dystans", "Czas jazdy", "\u015arednia pr\u0119dko\u015b\u0107", "Wypalanie DPF", "\u015arednie spalanie", "Zu\u017cyte paliwo", "Olej silnika maks.", "Olej skrzyni maks.", "nie by\u0142o", "OSI\u0104GI", "0\u2013100, 60\u2013120 km/h i 200 m", "Brak rekord\u00f3w", "Rekord 0\u2013100: ", "0\u2013100 KM/H", "60\u2013120 KM/H", "200 M", "Start pomiaru", "Kasuj rekordy", "Skasowa\u0107 wszystkie rekordy?", "Najlepsze czasy 0\u2013100, 60\u2013120 km/h i 200 m zostan\u0105 usuni\u0119te.", "Zatrzymaj auto", "Gotowy \u2013 ruszaj!", "Pomiar\u2026", "Wynik", "Brak po\u0142\u0105czenia z MIBDash OBD", "NOWY REKORD", "rekord ", "klik: anuluj   \u00b7   przytrzymaj: mapa", "klik: nowy pomiar   \u00b7   przytrzymaj: mapa", "REKORD ", "NIE GA\u015a SILNIKA", "Trwa wypalanie filtra DPF", "Zgaszenie przerwie regeneracj\u0119. Odczekaj do ko\u0144ca albo jed\u017a dalej.", "Post\u0119p ", "Przed DPF ", "WYPALANIE ZAKO\u0143CZONE", "Mo\u017cna zgasi\u0107 silnik", "klik: ukryj", "NAPI\u0118CIE V", "Akumulator ", "typ: pasywne", "typ: aktywne", "Dopalanie pasywne", "numer VAG \u2013 opis w VCDS", "Sterownik podaje numer b\u0142\u0119du VAG (ten sam co VCDS), a nie kod P. Opis znajdziesz w VCDS pod tym numerem.", "Numer b\u0142\u0119du VAG (UDS)", "Kod OBD \u2013 zapisany (tryb 03)", "Kod OBD \u2013 oczekuj\u0105cy (tryb 07)", "Zga\u015b silnik i skasuj ponownie", "Silnik i skrzynia kasuj\u0105 b\u0142\u0119dy tylko przy zgaszonym silniku (zap\u0142on w\u0142\u0105czony).", "Silnik: temperatury, do\u0142adowanie, obroty", "Karty: silnik, statystyki", "PAUZA", "klik: wzn\u00f3w   \u00b7   przycisk listy: wyjd\u017a", "TYLKO NA POSTOJU", "Zatrzymaj auto, \u017ceby gra\u0107", "przycisk listy: wyjd\u017a", "Silnik, ABS, poduszki, bramka", "TEMP. DOLOTU", "SPALANIE l/h", "szac.", "PRZED/ZA IC \u00b0C", "POWIETRZE \u00b0C", "Informacje", "MIBDash", "MIBDash OBD", "MMI", "Strona", "GitHub", "brak po\u0142\u0105czenia", "CZEKAM NA MODU\u0141", "MIBDash OBD jeszcze si\u0119 nie po\u0142\u0105czy\u0142", "Uruchom silnik \u2013 modu\u0142 obudzi si\u0119 szybciej.", "BRAK MODU\u0141U", "Sprawd\u017a, czy modu\u0142 jest w gnie\u017adzie OBD. Od\u0142\u0105cz go na co najmniej 15 s i pod\u0142\u0105cz ponownie.", "WYPALANIE DPF", "Rozpocz\u0119\u0142o si\u0119 wypalanie filtra DPF", "Je\u015bli mo\u017cesz, jed\u017a dalej do ko\u0144ca regeneracji i nie ga\u015b silnika.", "UTRACONO PO\u0141\u0104CZENIE", "Brak danych z MIBDash OBD \u2013 czekam na modu\u0142", "Wyzeruj statystyki", "Wyzerowa\u0107 statystyki?", "Dystans, czas, spalanie i warto\u015bci maksymalne zaczn\u0105 si\u0119 od zera.", "rolka: nast\u0119pna karta   \u00b7   klik: wyzeruj   \u00b7   przytrzymaj: mapa", "AKUMULATOR", "NAPI\u0118CIE", "OSTATNI POST\u00d3J", "\u0141ADOWANIE", "\u0142aduje", "s\u0142abe \u0142adowanie", "silnik wy\u0142\u0105czony", "Ostatnie postoje", "Stan akumulatora", "Dobry", "S\u0142abnie", "Do sprawdzenia", "spoczynek", "brak pomiaru", "Za ma\u0142o danych \u2013 potrzebny post\u00f3j ponad 2 h", "Brak zapisanych postoj\u00f3w", "najni\u017cej", "za wysokie \u0142adowanie", "rozruch", "zakres", "\u0142adowanie", "rolka: paletka   \u00b7   klik: wypu\u015b\u0107 pi\u0142k\u0119   \u00b7   przycisk listy: pauza", "rolka: paletka   \u00b7   przycisk listy: pauza", "\u017bYCIA", "TY", "WYGRANA!", "PRZEGRANA", "Wygrane", "Pi\u0142ka", "Felga", "Turbo", "Kulka", "USTAW MIBDash OBD", "1. W telefonie po\u0142\u0105cz si\u0119 z sieci\u0105 MIBDash-OBD-\u2026", "2. Otw\u00f3rz stron\u0119 mibdashobd.local i wybierz sie\u0107 MMI:", "Sie\u0107", "Has\u0142o", "3. Zapisz \u2013 modu\u0142 sam po\u0142\u0105czy si\u0119 z MMI.", "sie\u0107 ukryta \u2013 nazw\u0119 wpisz r\u0119cznie", "Nazw\u0119 i has\u0142o sieci poka\u017ce GEM > MIBDash > 5", "klik: ukryj   \u00b7   przytrzymaj: mapa", "NAPI\u0118CIE SYSTEMU", "NAPI\u0118CIE AKUMULATORA", "NAPI\u0118CIE ALTERNATORA", "NAT\u0118\u017bENIE SYSTEMU", "NAT\u0118\u017bENIE ALTERNATORA", "zacisk 30", "dzielnik modu\u0142u", "akumulator", "zadane", "do\u0142adowuje akumulator", "pob\u00f3r z akumulatora", "bez przep\u0142ywu", "generowany pr\u0105d", "AKUMULATOR STATYSTYKI", "NA\u0141ADOWANIE", "KONDYCJA", "KONDYCJA RAW", "BILANS JAZDY", "szukam w bramce", "rezyst. wewn.", "ostatni cykl jazdy"}, {"ENGINE", "TETRIS", "SETTINGS", "ENGINE OIL", "COOLANT", "GEARBOX OIL", "BOOST bar", "ENGINE rpm", "SPEED km/h", "roller: choose   \u00b7   click: open   \u00b7   hold: map", "roller: move   \u00b7   click: rotate   \u00b7   list button: pause", "click: back   \u00b7   hold: map", "roller: select   \u00b7   click: confirm   \u00b7   hold: map", "SCORE", "LINES", "LEVEL", "Start", "GAME OVER", "BEST", "Accent colour", "Skin", "Language", "Back", "Red", "Blue", "Green", "Orange", "White", "Audi", "Carbon", "Pure black", "Polski", "English", "\u00b0C", "MENU", "VEHICLE DATA", "GAMES", "SETTINGS", "Engine and DPF: temperatures, boost, filter", "Tetris, Arkanoid and Pong \u2013 sideways", "Accent colour, skin, language", "Pages: engine, DPF, trip stats", "Open", "GAMES", "Best", "DPF", "SOOT CALCULATED", "SOOT MEASURED", "SINCE REGEN", "LOAD", "DIFF. PRESSURE mbar", "TEMP. BEFORE DPF \u00b0C", "TEMP. AFTER DPF \u00b0C", "No regeneration", "Regeneration requested", "REGENERATING", "roller: next page   \u00b7   click: back   \u00b7   hold: map", "on average every ", "FAULTS", "FAULT CODES", "Engine, gearbox, ABS, airbags, gateway", "Engine", "Gearbox", "ABS / ESP", "Airbags", "Gateway", "Read again", "Clear all faults", "only when stopped", "reading\u2026", "no faults", "no response", "read error", "not read", "fault", "faults", "faults", "active", "stored", "pending", "warning lamp", "Status", "Type", "Not in the description list \u2013 full text in VCDS.", "Clear the faults in all modules?", "The car must stand still. Codes are erased from the control units; a fault still present comes back.", "No, go back", "Yes, clear", "Clearing faults\u2026", "Faults cleared", "Not cleared \u2013 the car is not standing", "Not every module cleared its faults", "New read: ", "Not read yet", "Last read: ", "No stored faults in this module", "Module", "Code", "intermittent", "TRIP STATS", "TOP SPEED", "MAX BOOST", "MAX RPM", "Distance", "Driving time", "Average speed", "DPF regeneration", "Avg. consumption", "Fuel used", "Max engine oil", "Max gearbox oil", "none", "PERFORMANCE", "0\u2013100, 60\u2013120 km/h and 200 m", "No records yet", "Best 0\u2013100: ", "0\u2013100 KM/H", "60\u2013120 KM/H", "200 M", "Start a run", "Clear records", "Clear all records?", "The best 0\u2013100, 60\u2013120 km/h and 200 m times will be deleted.", "Bring the car to a stop", "Ready \u2013 go!", "Measuring\u2026", "Result", "No connection to MIBDash OBD", "NEW RECORD", "best ", "click: cancel   \u00b7   hold: map", "click: new run   \u00b7   hold: map", "BEST ", "DO NOT SWITCH OFF", "DPF regeneration in progress", "Switching off interrupts the regeneration. Wait until it ends or drive on.", "Progress ", "Before DPF ", "REGENERATION FINISHED", "You can switch the engine off", "click: hide", "VOLTAGE V", "Battery ", "type: passive", "type: active", "Passive burn-off", "VAG number \u2013 see VCDS", "The module reports a VAG fault number (the same as VCDS), not a P-code. Look it up in VCDS.", "VAG fault number (UDS)", "OBD code \u2013 stored (mode 03)", "OBD code \u2013 pending (mode 07)", "Switch the engine off and clear again", "Engine and gearbox clear codes only with the engine off (ignition on).", "Engine: temperatures, boost, rpm", "Pages: engine, trip stats", "PAUSED", "click: resume   \u00b7   list button: leave", "ONLY WHEN STOPPED", "Stop the car to play", "list button: leave", "Engine, ABS, airbags, gateway", "INTAKE AIR", "FUEL l/h", "est.", "PRE/POST IC \u00b0C", "AIR \u00b0C", "About", "MIBDash", "MIBDash OBD", "MMI", "Website", "GitHub", "not connected", "WAITING FOR THE MODULE", "MIBDash OBD has not connected yet", "Start the engine \u2013 the module wakes up faster.", "NO MODULE", "Check that the module sits in the OBD socket. Unplug it for at least 15 s and plug it in again.", "DPF REGENERATION", "A DPF regeneration has started", "If you can, keep driving until it ends and do not switch the engine off.", "CONNECTION LOST", "No data from MIBDash OBD \u2013 waiting for the module", "Reset statistics", "Reset the statistics?", "Distance, time, fuel and maximum values will start from zero.", "roller: next page   \u00b7   click: reset   \u00b7   hold: map", "BATTERY", "VOLTAGE", "LAST PARK", "CHARGING", "charging", "low charging", "engine off", "Recent parks", "Battery condition", "Good", "Weakening", "Have it checked", "at rest", "not measured", "Not enough data \u2013 needs a park over 2 h", "No parks recorded yet", "lowest", "charging too high", "cranking", "range", "charging", "roller: paddle   \u00b7   click: launch the ball   \u00b7   list button: pause", "roller: paddle   \u00b7   list button: pause", "LIVES", "YOU", "YOU WIN!", "YOU LOSE", "Wins", "Ball", "Wheel", "Turbo", "Glow", "SET UP MIBDash OBD", "1. On the phone, join the MIBDash-OBD-\u2026 network", "2. Open mibdashobd.local and choose the MMI network:", "Network", "Password", "3. Save \u2013 the module joins the MMI by itself.", "hidden network \u2013 type the name by hand", "GEM > MIBDash > 5 shows the network name and password", "click: hide   \u00b7   hold: map", "SYSTEM VOLTAGE", "BATTERY VOLTAGE", "ALTERNATOR VOLTAGE", "SYSTEM CURRENT", "ALTERNATOR CURRENT", "terminal 30", "module divider", "battery", "requested", "charging the battery", "drawing from battery", "no flow", "generated current", "BATTERY STATISTICS", "CHARGE", "CONDITION", "CONDITION RAW", "DRIVE BALANCE", "looking in gateway", "internal resist.", "last drive cycle"}};
        C_TEXT = Screen.yuv(235, 238, 245);
        C_DIM = Screen.yuv(165, 173, 188);
        C_HINT = Screen.yuv(150, 158, 175);
        C_TITLE = Screen.yuv(205, 212, 225);
        C_ROW = Screen.yuv(200, 206, 218);
        C_LINE = Screen.yuv(190, 200, 215);
        C_DOT = Screen.yuv(110, 118, 135);
        C_SEP = Screen.yuv(80, 88, 105);
        C_PANEL = Screen.yuv(8, 11, 19);
        C_PANEL_HI = Screen.yuv(28, 34, 48);
        C_BLACK_PANEL = Screen.yuv(10, 10, 12);
        C_BLACK_HI = Screen.yuv(26, 26, 30);
        C_BOARD = Screen.yuv(7, 9, 15);
        C_CELL = Screen.yuv(16, 20, 30);
        C_AMBER = Screen.yuv(245, 170, 40);
        C_TRACK = Screen.yuv(45, 52, 68);
        C_TYRE = Screen.yuv(70, 74, 82);
        C_WELL = Screen.yuv(28, 30, 36);
        C_GOOD = Screen.yuv(110, 210, 120);
        C_BAD = Screen.yuv(240, 85, 75);
        PIECE = new int[][]{Screen.yuv(60, 200, 230), Screen.yuv(240, 210, 60), Screen.yuv(180, 90, 220), Screen.yuv(90, 210, 100), Screen.yuv(230, 80, 80), Screen.yuv(70, 120, 235), Screen.yuv(245, 150, 50)};
        SLIDE = new int[]{8, 16, 24, 32, 32, 32, 24, 16, 8};
        STRIP4 = new int[]{222, 340, 458, 576};
        GAME_NAMES = new String[]{"Tetris", "Arkanoid", "Pong"};
        BRICK = new int[][]{Screen.yuv(230, 80, 80), Screen.yuv(245, 150, 50), Screen.yuv(240, 210, 60), Screen.yuv(90, 210, 100), Screen.yuv(60, 200, 230), Screen.yuv(70, 120, 235), Screen.yuv(180, 90, 220), Screen.yuv(230, 80, 160)};
    }
}

