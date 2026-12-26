package local.mibdash;

import java.util.Hashtable;

final class L {
    private static final Hashtable EN = new Hashtable();

    private L() {
    }

    static boolean en() {
        return Settings.get(2) == 1;
    }

    static String t(String string) {
        if (string == null || !L.en()) {
            return string;
        }
        String string2 = (String)EN.get(string);
        return string2 == null ? string : string2;
    }

    static String p(String string, String string2) {
        return L.en() ? string2 : string;
    }

    static int accent() {
        int n = Settings.get(0);
        if (n < 0 || n >= Settings.ACCENT_RGB.length) {
            n = 0;
        }
        int[] nArray = Settings.ACCENT_RGB[n];
        return nArray[0] << 16 | nArray[1] << 8 | nArray[2];
    }

    static int accentIndex() {
        int n = Settings.get(0);
        return n < 0 || n >= Settings.ACCENT_RGB.length ? 0 : n;
    }

    static int selBg() {
        int n = L.accent();
        int n2 = 10 + (n >> 16 & 0xFF) * 12 / 100;
        int n3 = 13 + (n >> 8 & 0xFF) * 12 / 100;
        int n4 = 20 + (n & 0xFF) * 12 / 100;
        return 0xD9000000 | n2 << 16 | n3 << 8 | n4;
    }

    private static void a(String string, String string2) {
        EN.put(string, string2);
    }

    static {
        L.a("Licznik", "Cluster");
        L.a("Wygl\u0105d", "Appearance");
        L.a("Media", "Media");
        L.a("Auto", "Car");
        L.a("Informacje", "Information");
        L.a("KATEGORIE", "CATEGORIES");
        L.a("LICZNIK", "CLUSTER");
        L.a("WYGL\u0104D", "APPEARANCE");
        L.a("MEDIA", "MEDIA");
        L.a("AUTO", "CAR");
        L.a("INFORMACJE", "INFORMATION");
        L.a("Menu na liczniku", "Menu on the cluster");
        L.a("Autostart po przej\u015bciu na NAV", "Autostart on the NAV tab");
        L.a("Otwieranie menu na mapie", "Opening the menu on the map");
        L.a("Nazwa ulicy przy menu", "Street name with the menu");
        L.a("Ramka nazwy ulicy", "Street name frame");
        L.a("Kolor akcentu", "Accent colour");
        L.a("Sk\u00f3rka licznika", "Cluster skin");
        L.a("J\u0119zyk", "Language");
        L.a("Zmiana utworu rolk\u0105", "Track change with the roller");
        L.a("Muzyka przyciskami NAV / mowy", "Music with the NAV / voice keys");
        L.a("VU-meter na ekranie Media", "VU meter on the Media screen");
        L.a("Skrzynia bieg\u00f3w", "Gearbox");
        L.a("Paliwo", "Fuel");
        L.a("Silnik", "Engine");
        L.a("D\u017awi\u0119k przy starcie wypalania", "Sound when regeneration starts");
        L.a("Pilnowanie hotspotu Wi-Fi", "Keep the Wi-Fi hotspot on");
        L.a("Sprawd\u017a hotspot (tylko odczyt)", "Check the hotspot (read only)");
        L.a("Nazwa i has\u0142o sieci MMI", "MMI network name and password");
        L.a("Aktualizuj MIBDash OBD", "Update MIBDash OBD");
        L.a("Status MIBDash", "MIBDash status");
        L.a("Zapisz logi na kart\u0119 SD", "Save logs to the SD card");
        L.a("Ikona MIBDash w menu MMI", "MIBDash icon in the MMI menu");
        L.a("W\u0142\u0105czone", "On");
        L.a("Wy\u0142\u0105czone", "Off");
        L.a("W\u0142\u0105czony", "On");
        L.a("Wy\u0142\u0105czony", "Off");
        L.a("W\u0142\u0105czona", "On");
        L.a("Wy\u0142\u0105czona", "Off");
        L.a("Klikni\u0119cie rolki", "Roller click");
        L.a("Przytrzymanie rolki", "Roller hold");
        L.a("Ukryta", "Hidden");
        L.a("Pokazana", "Shown");
        L.a("Automatycznie", "Automatic");
        L.a("A \u2013 szerokie spacje", "A \u2013 wide spaces");
        L.a("F \u2013 jedna spacja", "F \u2013 one space");
        L.a("Czerwony", "Red");
        L.a("Niebieski", "Blue");
        L.a("Zielony", "Green");
        L.a("Pomara\u0144czowy", "Orange");
        L.a("Bia\u0142y", "White");
        L.a("Czysta czer\u0144", "Pure black");
        L.a("Polski", "Polski");
        L.a("Automatyczna", "Automatic");
        L.a("Manualna", "Manual");
        L.a("Benzyna", "Petrol");
        L.a("Rozpoznawany sam", "Detected automatically");
        L.a("prosz\u0119 czeka\u0107\u2026", "please wait\u2026");
        L.a("pokr\u0119t\u0142o: przewijanie \u00b7 BACK: wstecz", "knob: scroll \u00b7 BACK: back");
        L.a("pokr\u0119t\u0142o: zmiana \u00b7 naci\u015bnij: zapisz \u00b7 BACK: anuluj", "knob: change \u00b7 press: save \u00b7 BACK: cancel");
        L.a("naci\u015bnij: zmie\u0144 / uruchom \u00b7 BACK: kategorie", "press: change / run \u00b7 BACK: categories");
        L.a("naci\u015bnij: wejd\u017a \u00b7 BACK: strony", "press: enter \u00b7 BACK: pages");
        L.a("naci\u015bnij pokr\u0119t\u0142o: wejd\u017a w ustawienia", "press the knob: enter the settings");
        L.a("PR\u0118DKO\u015a\u0106 MAX", "TOP SPEED");
        L.a("DO\u0141ADOWANIE MAX", "MAX BOOST");
        L.a("OBROTY MAX", "MAX RPM");
        L.a("Dystans", "Distance");
        L.a("Czas jazdy", "Driving time");
        L.a("\u015arednia pr\u0119dko\u015b\u0107", "Average speed");
        L.a("Wypalanie DPF", "DPF regeneration");
        L.a("\u015arednie spalanie", "Average consumption");
        L.a("Olej silnika max", "Engine oil max");
        L.a("Olej skrzyni max", "Gearbox oil max");
        L.a("brak", "none");
        L.a("TEN PRZEJAZD \u2013 PR\u0118DKO\u015a\u0106 I SPALANIE", "THIS TRIP \u2013 SPEED AND CONSUMPTION");
        L.a("wykres pojawi si\u0119 po kilku sekundach jazdy", "the chart appears after a few seconds of driving");
        L.a("naci\u015bnij: zeruj statystyki \u00b7 MENU: menu MMI", "press: reset the statistics \u00b7 MENU: MMI menu");
        L.a("naci\u015bnij pokr\u0119t\u0142o: wejd\u017a \u00b7 MENU: menu MMI", "press the knob: enter \u00b7 MENU: MMI menu");
        L.a("pokr\u0119t\u0142o: wyb\u00f3r \u00b7 naci\u015bnij: wybierz \u00b7 BACK: strony", "knob: choose \u00b7 press: select \u00b7 BACK: pages");
        L.a("pokr\u0119t\u0142o: Tak / Nie \u00b7 naci\u015bnij: potwierd\u017a \u00b7 BACK: anuluj", "knob: Yes / No \u00b7 press: confirm \u00b7 BACK: cancel");
        L.a("pokr\u0119t\u0142o: litera \u00b7 naci\u015bnij: dodaj \u00b7 tabliczka: pisz \u00b7 BACK: wstecz", "knob: letter \u00b7 press: add \u00b7 touchpad: write \u00b7 BACK: back");
        L.a("pokr\u0119t\u0142o: cyfra \u00b7 naci\u015bnij: dalej \u00b7 BACK: wstecz", "knob: digit \u00b7 press: next \u00b7 BACK: back");
        L.a("pokr\u0119t\u0142o: wyb\u00f3r \u00b7 naci\u015bnij: dalej \u00b7 BACK: wstecz", "knob: choose \u00b7 press: next \u00b7 BACK: back");
        L.a("naci\u015bnij / BACK: lista", "press / BACK: list");
        L.a("pokr\u0119t\u0142o: sterownik \u00b7 naci\u015bnij: jego b\u0142\u0119dy \u00b7 BACK: strony", "knob: control unit \u00b7 press: its faults \u00b7 BACK: pages");
        L.a("Zerowa\u0107 statystyki trasy?", "Reset the trip statistics?");
        L.a("Skasowa\u0107 wszystkie b\u0142\u0119dy?", "Clear all faults?");
        L.a("Skasowa\u0107 rekordy osi\u0105g\u00f3w?", "Clear the performance records?");
        L.a("Usun\u0105\u0107 przypomnienie?", "Delete the reminder?");
        L.a("Zap\u0142on w\u0142\u0105czony, silnik wy\u0142\u0105czony", "Ignition on, engine off");
        L.a("Tego nie da si\u0119 cofn\u0105\u0107", "This cannot be undone");
        L.a("Tak", "Yes");
        L.a("Nie", "No");
        L.a("Skrzynia", "Gearbox");
        L.a("Poduszki", "Airbags");
        L.a("Bramka", "Gateway");
        L.a("aktywny", "active");
        L.a("zapisany", "stored");
        L.a("oczekuj\u0105cy", "pending");
        L.a("sporadyczny", "intermittent");
        L.a("Kod producenta (VAG) \u2013 opis w VCDS / ODIS.", "Manufacturer code (VAG) \u2013 description in VCDS / ODIS.");
        L.a("Brak opisu tego kodu.", "No description for this code.");
        L.a("Odczytuj\u0119 b\u0142\u0119dy ze sterownik\u00f3w\u2026", "Reading the faults from the control units\u2026");
        L.a("Brak b\u0142\u0119d\u00f3w w sterownikach.", "No faults in the control units.");
        L.a("Brak b\u0142\u0119d\u00f3w w tym sterowniku.", "No faults in this control unit.");
        L.a("B\u0142\u0119dy nie by\u0142y jeszcze odczytane \u2013 naci\u015bnij pokr\u0119t\u0142o.", "Faults not read yet \u2013 press the knob.");
        L.a("Odczyt trwa\u2026", "Reading\u2026");
        L.a("Odczytaj ponownie", "Read again");
        L.a("Skasuj wszystkie", "Clear all");
        L.a(" \u00b7 kasowanie\u2026", " \u00b7 clearing\u2026");
        L.a(" \u00b7 skasowane", " \u00b7 cleared");
        L.a(" \u00b7 kasowanie niemo\u017cliwe (zap\u0142on / silnik)", " \u00b7 cannot clear (ignition / engine)");
        L.a(" \u00b7 skasowane cz\u0119\u015bciowo", " \u00b7 partly cleared");
        L.a(" \u00b7 kontrolka", " \u00b7 warning lamp");
        L.a("Zatrzymaj auto", "Stop the car");
        L.a("Gotowy \u2013 ruszaj", "Ready \u2013 go");
        L.a("Pomiar\u2026", "Measuring\u2026");
        L.a("Wynik", "Result");
        L.a("Brak po\u0142\u0105czenia z MIBDash OBD", "No connection to MIBDash OBD");
        L.a("Naci\u015bnij \u201eStart pomiaru\u201d, zatrzymaj auto i ruszaj", "Press \u201cStart\u201d, stop the car and drive off");
        L.a("nowy rekord!", "new record!");
        L.a("brak rekordu", "no record");
        L.a("Zatrzymaj pomiar", "Stop measuring");
        L.a("Nowy pomiar", "New run");
        L.a("Start pomiaru", "Start");
        L.a("Skasuj rekordy", "Clear records");
        L.a("Zatrzymaj auto, naci\u015bnij Start, ruszaj gdy pojawi si\u0119 \u201eGotowy\u201d. Mierzy MIBDash OBD (pr\u0119dko\u015b\u0107 ok. 25 razy na sekund\u0119). Tylko na zamkni\u0119tym terenie.", "Stop the car, press Start, drive off when \u201cReady\u201d shows. MIBDash OBD measures (speed about 25 times a second). Closed areas only.");
        L.a("PALIWO", "FUEL");
        L.a("OLEJ SILNIKA", "ENGINE OIL");
        L.a("ADBLUE", "ADBLUE");
        L.a("w normie", "OK");
        L.a("za niski", "too low");
        L.a("za wysoki", "too high");
        L.a("po rozgrzaniu", "when warm");
        L.a("auto pochylone", "car tilted");
        L.a("b\u0142\u0105d czujnika", "sensor fault");
        L.a("brak pomiaru", "no reading");
        L.a("dolej oleju", "add oil");
        L.a("dolewka: nie trzeba", "no top-up needed");
        L.a("b\u0142\u0105d systemu", "system fault");
        L.a("zamarzni\u0119ty", "frozen");
        L.a("uzupe\u0142nij AdBlue", "refill AdBlue");
        L.a("Wymiana oleju", "Oil change");
        L.a("Przegl\u0105d", "Inspection");
        L.a("\u015aredni dzienny przebieg", "Average daily mileage");
        L.a("MOJE PRZYPOMNIENIA", "MY REMINDERS");
        L.a("+ Dodaj przypomnienie", "+ Add a reminder");
        L.a("(najwy\u017cej 12 przypomnie\u0144)", "(12 reminders at most)");
        L.a("PRZYPOMNIENIE", "REMINDER");
        L.a("NOWE PRZYPOMNIENIE", "NEW REMINDER");
        L.a("W\u0142asna nazwa \u2013 pisz palcem na tabliczce MMI albo wybieraj litery pokr\u0119t\u0142em", "Own name \u2013 write on the MMI touchpad or choose the letters with the knob");
        L.a("\u201e\u2039\u201d usuwa ostatni\u0105 liter\u0119, \u201eOK\u201d ko\u0144czy nazw\u0119", "\u201c\u2039\u201d deletes the last letter, \u201cOK\u201d ends the name");
        L.a("1 \u00b7 Nazwa", "1 \u00b7 Name");
        L.a("2 \u00b7 Kiedy", "2 \u00b7 When");
        L.a("3 \u00b7 Warto\u015b\u0107", "3 \u00b7 Value");
        L.a("W\u0142asna nazwa\u2026", "Own name\u2026");
        L.a("Zapisz", "Save");
        L.a("Usu\u0144", "Delete");
        L.a("Anuluj", "Cancel");
        L.a("Ubezpieczenie OC", "Insurance");
        L.a("Przegl\u0105d rejestracyjny", "Roadworthiness test");
        L.a("Olej skrzyni", "Gearbox oil");
        L.a("P\u0142yn hamulcowy", "Brake fluid");
        L.a("Rozrz\u0105d", "Timing belt");
        L.a("Opony", "Tyres");
        L.a("Filtr kabinowy", "Cabin filter");
        L.a("Data", "Date");
        L.a("Przebieg", "Mileage");
        L.a("Co X km", "Every X km");
        L.a("Co X miesi\u0119cy", "Every X months");
        L.a("czekam na przebieg", "waiting for the mileage");
        L.a("czekam na dat\u0119", "waiting for the date");
        L.a("teraz", "now");
        L.a("dzi\u015b", "today");
        L.a("Przypomnienie", "Reminder");
        L.a("PRZYPOMNIENIE MIBDASH", "MIBDASH REMINDER");
    }
}

