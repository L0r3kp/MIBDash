package local.mibdash;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.Vector;

final class Remind {
    static final String FILE = Root.f("/mnt/persist/mibdash/remind.txt");
    static final int DATE = 0;
    static final int KM = 1;
    static final int EVERY_KM = 2;
    static final int EVERY_MONTHS = 3;
    static final int MAX = 12;
    static final int AHEAD_KM = 500;
    static final int AHEAD_DAYS = 7;
    static final int NONE = Integer.MIN_VALUE;
    static final String[] PRESETS = new String[]{"Ubezpieczenie OC", "Przegl\u0105d rejestracyjny", "Olej skrzyni", "P\u0142yn hamulcowy", "Rozrz\u0105d", "Opony", "Filtr kabinowy"};
    static final String[] KINDS = new String[]{"Data", "Przebieg", "Co X km", "Co X miesi\u0119cy"};
    private static final Object LK = new Object();
    private static Vector list;
    private static int version;
    private static boolean dirty;

    private Remind() {
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int version() {
        Object object = LK;
        synchronized (object) {
            return version;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int count() {
        Object object = LK;
        synchronized (object) {
            Remind.load();
            return list.size();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static R get(int n) {
        Object object = LK;
        synchronized (object) {
            Remind.load();
            if (n < 0 || n >= list.size()) {
                return null;
            }
            R r = (R)list.elementAt(n);
            R r2 = new R();
            r2.name = r.name;
            r2.kind = r.kind;
            r2.value = r.value;
            r2.base = r.base;
            r2.snooze = r.snooze;
            return r2;
        }
    }

    static boolean distance(int n) {
        return n == 1 || n == 2;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void put(int n, String string, int n2, int n3) {
        Object object = LK;
        synchronized (object) {
            R r;
            Remind.load();
            if (n < 0 || n >= list.size()) {
                if (list.size() >= 12) {
                    return;
                }
                r = new R();
                list.addElement(r);
            } else {
                r = (R)list.elementAt(n);
            }
            r.name = Remind.clean(string);
            r.kind = n2;
            r.value = n3;
            r.base = n2 == 2 ? MmiCar.odoKm() : (n2 == 3 ? MmiClock.today() : Integer.MIN_VALUE);
            r.snooze = Integer.MIN_VALUE;
            dirty = true;
            ++version;
        }
        Menu.log(new StringBuffer("reminders: saved '").append(string).append("' kind ").append(n2).append(" value ").append(n3).toString());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void remove(int n) {
        Object object = LK;
        synchronized (object) {
            Remind.load();
            if (n >= 0 && n < list.size()) {
                list.removeElementAt(n);
                dirty = true;
                ++version;
            }
        }
    }

    static int due(R r) {
        if (r.kind == 0 || r.kind == 1) {
            return r.value;
        }
        if (r.base == Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        if (r.kind == 2) {
            return r.base + r.value;
        }
        int[] nArray = MmiClock.date(r.base);
        int n = nArray[1] - 1 + r.value;
        int n2 = nArray[0] + n / 12;
        n = n % 12 + 1;
        int n3 = nArray[2];
        int n4 = MmiClock.days(n == 12 ? n2 + 1 : n2, n == 12 ? 1 : n + 1, 1) - MmiClock.days(n2, n, 1);
        return MmiClock.days(n2, n, n3 > n4 ? n4 : n3);
    }

    static int left(R r) {
        int n;
        int n2 = Remind.due(r);
        if (n2 == Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        int n3 = n = Remind.distance(r.kind) ? MmiCar.odoKm() : MmiClock.today();
        if (n == Integer.MIN_VALUE || n < 0) {
            return Integer.MIN_VALUE;
        }
        return n2 - n;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static int dueNow() {
        Object object = LK;
        synchronized (object) {
            Remind.load();
            for (int i = 0; i < list.size(); ++i) {
                int n;
                int n2;
                R r = (R)list.elementAt(i);
                if (r.base == Integer.MIN_VALUE && (r.kind == 2 || r.kind == 3)) {
                    int n3 = n2 = r.kind == 2 ? MmiCar.odoKm() : MmiClock.today();
                    if (n2 != Integer.MIN_VALUE && n2 >= 0) {
                        r.base = n2;
                        dirty = true;
                    }
                }
                if ((n2 = Remind.left(r)) == Integer.MIN_VALUE) continue;
                boolean bl = Remind.distance(r.kind);
                int n4 = n = bl ? MmiCar.odoKm() : MmiClock.today();
                if (r.snooze != Integer.MIN_VALUE && n < r.snooze || n2 > (bl ? 500 : 7)) continue;
                return i;
            }
            return -1;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void done(int n) {
        String string = null;
        Object object = LK;
        synchronized (object) {
            Remind.load();
            if (n < 0 || n >= list.size()) {
                return;
            }
            R r = (R)list.elementAt(n);
            string = r.name;
            if (r.kind == 2 || r.kind == 3) {
                int n2 = r.kind == 2 ? MmiCar.odoKm() : MmiClock.today();
                int n3 = Remind.due(r);
                r.base = n3 != Integer.MIN_VALUE && n2 != Integer.MIN_VALUE && n2 < n3 ? (r.kind == 2 ? n3 : Remind.nextBase(r)) : n2;
                r.snooze = Integer.MIN_VALUE;
            } else {
                list.removeElementAt(n);
            }
            dirty = true;
            ++version;
        }
        Menu.log(new StringBuffer("reminders: '").append(string).append("' confirmed").toString());
    }

    private static int nextBase(R r) {
        return Remind.due(r);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void later(int n) {
        Object object = LK;
        synchronized (object) {
            Remind.load();
            if (n < 0 || n >= list.size()) {
                return;
            }
            R r = (R)list.elementAt(n);
            r.snooze = Remind.distance(r.kind) ? (MmiCar.odoKm() == Integer.MIN_VALUE ? Integer.MIN_VALUE : MmiCar.odoKm() + 500) : MmiClock.today() + 3;
            dirty = true;
            ++version;
        }
        Menu.log("reminders: put off");
    }

    static String leftText(R r) {
        int n = Remind.left(r);
        if (n == Integer.MIN_VALUE) {
            return Remind.distance(r.kind) ? "czekam na przebieg" : "czekam na dat\u0119";
        }
        boolean bl = Remind.distance(r.kind);
        if (n == 0) {
            return L.t(bl ? "teraz" : "dzi\u015b");
        }
        StringBuffer stringBuffer = new StringBuffer();
        if (n > 0) {
            stringBuffer.append(L.p("za ", "in ")).append(bl ? Remind.thousands(n) : String.valueOf(n)).append(bl ? " km" : (n == 1 ? L.p(" dzie\u0144", " day") : L.p(" dni", " days")));
        } else {
            stringBuffer.append(bl ? Remind.thousands(-n) : String.valueOf(-n)).append(bl ? " km" : (-n == 1 ? L.p(" dzie\u0144", " day") : L.p(" dni", " days"))).append(L.p(" po terminie", " overdue"));
        }
        return stringBuffer.toString();
    }

    static String whenText(R r) {
        if (r.kind == 0) {
            return Remind.dateText(r.value);
        }
        if (r.kind == 1) {
            return L.p("przy ", "at ").concat(Remind.thousands(r.value)).concat(" km");
        }
        if (r.kind == 2) {
            return L.p("co ", "every ").concat(Remind.thousands(r.value)).concat(" km");
        }
        return L.p("co ", "every ").concat(String.valueOf(r.value)).concat(r.value == 1 ? L.p(" miesi\u0105c", " month") : L.p(" mies.", " mo."));
    }

    static String dateText(int n) {
        int[] nArray = MmiClock.date(n);
        StringBuffer stringBuffer = new StringBuffer(10);
        if (nArray[2] < 10) {
            stringBuffer.append('0');
        }
        stringBuffer.append(nArray[2]).append('.');
        if (nArray[1] < 10) {
            stringBuffer.append('0');
        }
        stringBuffer.append(nArray[1]).append('.').append(nArray[0]);
        return stringBuffer.toString();
    }

    static String thousands(int n) {
        String string = String.valueOf(n < 0 ? -n : n);
        StringBuffer stringBuffer = new StringBuffer(12);
        if (n < 0) {
            stringBuffer.append('-');
        }
        for (int i = 0; i < string.length(); ++i) {
            if (i > 0 && (string.length() - i) % 3 == 0) {
                stringBuffer.append(' ');
            }
            stringBuffer.append(string.charAt(i));
        }
        return stringBuffer.toString();
    }

    private static String clean(String string) {
        StringBuffer stringBuffer = new StringBuffer();
        for (int i = 0; i < string.length() && stringBuffer.length() < 28; ++i) {
            char c = string.charAt(i);
            stringBuffer.append(c == '|' || c == '\n' || c == '\r' ? (char)' ' : c);
        }
        String string2 = stringBuffer.toString().trim();
        return string2.length() == 0 ? "Przypomnienie" : string2;
    }

    private static void load() {
        if (list != null) {
            return;
        }
        list = new Vector();
        try {
            int n;
            FileInputStream fileInputStream = new FileInputStream(FILE);
            InputStreamReader inputStreamReader = new InputStreamReader((InputStream)fileInputStream, "UTF8");
            StringBuffer stringBuffer = new StringBuffer();
            char[] cArray = new char[512];
            while ((n = inputStreamReader.read(cArray)) > 0) {
                stringBuffer.append(cArray, 0, n);
            }
            inputStreamReader.close();
            String[] stringArray = Tiles.split(stringBuffer.toString(), '\n');
            for (int i = 0; i < stringArray.length && list.size() < 12; ++i) {
                String[] stringArray2 = Tiles.split(stringArray[i], '|');
                if (stringArray2.length < 5) continue;
                try {
                    R r = new R();
                    r.name = stringArray2[0];
                    r.kind = Integer.parseInt(stringArray2[1].trim());
                    r.value = Integer.parseInt(stringArray2[2].trim());
                    r.base = Remind.num(stringArray2[3]);
                    r.snooze = Remind.num(stringArray2[4]);
                    if (r.kind < 0 || r.kind > 3) continue;
                    list.addElement(r);
                    continue;
                }
                catch (Throwable throwable) {
                    // empty catch block
                }
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static int num(String string) {
        return (string = string.trim()).length() == 0 || string.equals("-") ? Integer.MIN_VALUE : Integer.parseInt(string);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void save() {
        String string;
        Appendable appendable;
        Object object = LK;
        synchronized (object) {
            if (!dirty || list == null) {
                return;
            }
            dirty = false;
            appendable = new StringBuffer();
            for (int i = 0; i < list.size(); ++i) {
                R r = (R)list.elementAt(i);
                ((StringBuffer)appendable).append(r.name).append('|').append(r.kind).append('|').append(r.value).append('|').append(r.base == Integer.MIN_VALUE ? "-" : String.valueOf(r.base)).append('|').append(r.snooze == Integer.MIN_VALUE ? "-" : String.valueOf(r.snooze)).append('\n');
            }
            string = ((StringBuffer)appendable).toString();
        }
        try {
            object = new FileOutputStream(FILE);
            appendable = new OutputStreamWriter((OutputStream)object, "UTF8");
            ((Writer)appendable).write(string);
            ((OutputStreamWriter)appendable).close();
        }
        catch (Throwable throwable) {
            Menu.log(new StringBuffer("reminders: could not save: ").append(throwable).toString());
        }
    }

    static final class R {
        String name;
        int kind;
        int value;
        int base = Integer.MIN_VALUE;
        int snooze = Integer.MIN_VALUE;

        R() {
        }
    }
}

