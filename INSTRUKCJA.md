# MIBDash 1.0.2 – instrukcja / manual

[Polski](#opis-wydania-pl) · [English](#release-notes-en)

## Opis wydania (PL)

MIBDash dodaje do Audi A6 C7 z fabrycznym MMI własne menu na zakładce NAV licznika: dane silnika i filtra DPF, statystyki przejazdu, pomiar przyspieszenia, odczyt i kasowanie błędów oraz VU-metr na ekranie Media. Dane z auta czyta mały moduł MIBDash OBD wpięty w gniazdo OBD i wysyła je do MMI przez Wi-Fi.

### Wymagania

| Element | Wymaganie |
| --- | --- |
| Oprogramowanie MMI | **MHI2\_ER\_AU57x\_K3663** (sprawdzone na K3663 i K3663\_1) – inne wersje instalator odrzuca i niczego nie zmienia |
| Aktualizacja MMI | jeśli masz inną wersję zaczynającą się od MHI2\_ER\_AU57x: możliwa aktualizacja do K3663 – skontaktuj się z autorem |
| Moduł | MIBDash OBD w gnieździe OBD – bez niego menu działa, ale parametry pokazują „--” W celu zakupu modułu skontaktuj się z autorem. |
| Karta SD | do instalacji i do zapisu logów (zamiast karty może być pendrive) |

### Co nowego w 1.0.2

**Na liczniku**
- **Karta AKUMULATOR i AKUMULATOR – STATYSTYKI** w Parametrach auta: naładowanie i kondycja akumulatora, napięcie i prąd systemu oraz alternatora, bilans jazdy i ostatni postój (dane z bramki auta). Karta pojawia się, gdy moduł zmierzy napięcie.
- **Ustawienia → Informacje:** numer **SN** modułu MIBDash OBD (przy module 1.0.2).
- **Okno „USTAW MIBDash OBD”** przy pierwszym podłączeniu modułu od razu pokazuje nazwę i hasło sieci Wi-Fi MMI, do której trzeba go połączyć.
- **Małe kafelki:** jednostka za wartością, tak jak na dużych („14.1 V”, „1800 /min”).
- **Średnia prędkość** bez postojów – czas jazdy rośnie tylko w ruchu (od pierwszego nowego przejazdu po aktualizacji modułu). Statystyki nie zerują się już przy długim postoju z włączonym zapłonem.
- **Wersja angielska:** wszystkie napisy i wartości mieszczą się w ramkach.

**GEM**
- **MIBDash\_auto → 9./10. DPF: jest / usunięty** – przy usuniętym DPF karta DPF nie jest pokazywana (pozostałe dane bez zmian).
- **MIBDash\_opcje → W1./W2./W3.** – hotspot Wi-Fi MMI: sprawdź / włącz / wyłącz. MIBDash pilnuje hotspotu i włącza go sam, gdy jest wyłączony; W3 wyłącza hotspot i to pilnowanie.

**Moduł MIBDash OBD**
- Wysyła numer SN do MMI.
- Pomija błędny odczyt prędkości ze sterownika (np. „prędkość maks. 255 km/h” w statystykach).
- Poprawnie zasypia, gdy pomiar napięcia w module jest uszkodzony.

### Co nowego w 1.0.1

**Poprawki**
- **Bezpiecznik startu:** krótkie włączenia MMI (np. otwarcie i zamknięcie auta) nie liczą się już jako nieudany start. W 1.0 kilka takich włączeń z rzędu potrafiło wyłączyć MIBDash i trzeba było włączać go ponownie w GEM.
- **Aktualizacja przez istniejącą instalację:** instalator sprawdza tylko miejsce faktycznie potrzebne na zmienione pliki. Nowa wersja instaluje się na poprzednią, bez odinstalowywania.

**Na liczniku**
- **Komunikat o wypalaniu DPF:** gdy sterownik zaczyna aktywne wypalanie, na liczniku na kilka sekund pojawia się „WYPALANIE DPF – Rozpoczęło się wypalanie filtra DPF” z sygnałem dźwiękowym z głośników MMI (muzyka przycisza się na czas sygnału). Komunikat pojawia się także w czasie jazdy, a krótkie, fałszywe sygnały wypalania są pomijane. Dźwięk można wyłączyć w GEM.
- **Okna stanu modułu:** „CZEKAM NA MODUŁ”, dopóki MIBDash OBD nie przyśle danych (po ok. 20 s z podpowiedzią „Uruchom silnik – moduł obudzi się szybciej”, po 2 minutach „BRAK MODUŁU”), oraz „UTRACONO POŁĄCZENIE”, gdy dane znikną na dłużej niż 5 s w czasie pracy. Okna znikają same, gdy dane wrócą; można je też zamknąć kliknięciem rolki.
- **Statystyki przejazdu** sumują się przez krótkie postoje (np. tankowanie, zakupy) i zaczynają od zera dopiero po postoju dłuższym niż 2 godziny. Nowy przycisk „Wyzeruj statystyki” (z potwierdzeniem) zeruje je ręcznie.
- **Gry:** do Tetrisa doszły **Arkanoid** i **Pong** z wyborem wyglądu piłki. Jak dotąd – tylko na postoju.
- **Ustawienia → Informacje:** wersje MIBDash, MIBDash OBD i MMI, adres strony i GitHuba.
- **Muzyka przyciskami kierownicy:** przy otwartym MIBDash przycisk NAV przełącza na poprzedni utwór, a przycisk mowy na następny (można wyłączyć w GEM).
- **Otwieranie menu na mapie:** do wyboru w GEM kliknięcie rolki (domyślnie) albo przytrzymanie ponad 1 s – wtedy zwykłe kliknięcie zostaje dla mapy.
- **Ramka nazwy ulicy** dobierana automatycznie do licznika; w GEM można ją też wybrać ręcznie (A albo F).

**GEM**
- **GEM → MIBDash → 5:** nazwa i hasło sieci Wi-Fi MMI, do której łączy się moduł – przydatne przy pierwszym połączeniu modułu, także w MMI bez menu Wi-Fi/hotspotu. Dane są tylko na ekranie, nie trafiają do logów.
- Nowe opcje w MIBDash\_opcje 11–19 (opis w rozdziale 4).

**Moduł MIBDash OBD**
- Szybsze dane po włączeniu zapłonu: moduł sprawdza MMI co 15 s (było 30 s), a w trybie oszczędnym co minutę (było co 2 minuty); tryb oszczędny włącza się dopiero poniżej 11,6 V albo po postoju dłuższym niż 3 dni.
- Dokładniejsze spalanie (liczone też od odpalenia do ruszenia i przy krótkich przerwach odczytu).
- Pewniejszy odczyt doładowania i stanu filtra DPF (3.0 BiTDI: zapełnienie liczone z ilości sadzy).
- Dokładniejszy pomiar napięcia akumulatora na postoju (bez spadków przy odblokowaniu auta i rozruchu).

**Logi:** „Zapisz logi” zabiera też zapis przejazdu (co sekundę, ostatnie ok. 1–2 godziny jazdy) – łatwiej znaleźć przyczynę zgłoszonego problemu.

### Co potrafi MIBDash

- **Menu na liczniku** na zakładce NAV: otwiera się samo po przejściu na NAV (autostart) albo kliknięciem rolki; przytrzymanie rolki wraca do mapy.
- **Nazwa ulicy przy menu:** gdy menu jest otwarte, licznik nie pokazuje nazwy ulicy ani numeru drogi; po zamknięciu menu nazwa wraca. Można wyłączyć w GEM.
- **Karty z danymi:** silnik (temperatura oleju i płynu, olej skrzyni, doładowanie, obroty, temperatura powietrza przed i za intercoolerem, napięcie, spalanie chwilowe), DPF (sadza obliczona i zmierzona, przebieg i czas od wypalania, zapełnienie, stan wypalania, różnica ciśnień, temperatury przed i za filtrem), statystyki przejazdu.
- **Wypalanie DPF na liczniku:** komunikat i dźwięk na starcie, „Nie gaś silnika” na postoju w trakcie i „Wypalanie zakończone” po.
- **Osiągi:** pomiar 0–100 km/h, 60–120 km/h i 200 m z rekordami.
- **Błędy:** odczyt i kasowanie w sterownikach silnika, skrzyni, ABS, poduszek i bramki (kasowanie tylko na postoju).
- **VU-metr** na ekranie Media „Teraz odtwarzane”: 10 słupków od basu do sopranu, pod tytułem utworu.
- **Gry:** Tetris, Arkanoid, Pong – tylko na postoju.
- **Ustawienia:** kolor akcentu, skórka, język (polski / English), Informacje.
- **Silniki:** 3.0 TDI, 3.0 BiTDI i 2.0 TDI (dla 2.0 TDI część danych z danych producenta, zapełnienie DPF szacowane). Silnik możesz wybrać w GEM → MIBDash → MIBDash\_auto; bez wyboru moduł rozpoznaje go sam. Silniki benzynowe w planach na kolejne wersje.
- **Moduł MIBDash OBD:** aktualizacja z poziomu MMI (karta SD + GEM), usypianie po zgaszeniu MMI, żeby nie rozładować akumulatora.

### Znane ograniczenia

- **ClusterMap (mapa z telefonu na liczniku):** menu MIBDash otwiera się także wtedy, gdy na zakładce NAV jest mapa z telefonu, pod warunkiem że ClusterMap ma wersję 1.2.18 lub nowszą. Po zamknięciu menu mapa wraca. Ze starszym ClusterMap menu nie otworzy się, dopóki na liczniku jest mapa z telefonu.
- **VU-metr** działa tylko z muzyką z Bluetooth; przy USB, SD i radiu słupki stoją na zero. Obsługa wszystkich źródeł dźwięku jest w planach na kolejne wersje.
- **Ramka nazwy ulicy:** licznik rysuje ją sam, więc przy otwartym menu u dołu zostaje półprzezroczysta ramka (bez nazwy ulicy). Jeśli w ramce widać kropki albo kreski, wybierz w GEM → MIBDash\_opcje wariant 14 (A) albo 15 (F) – zależnie od licznika lepiej wygląda jeden z nich.
- **2.0 TDI:** zapełnienie DPF jest szacowane z ilości sadzy; dokładne staje się po pierwszym wypalaniu z podłączonym modułem. Średni dystans między wypalaniami liczy moduł; pierwsza wartość pojawia się po drugim wypalaniu.
- **Temperatura oleju skrzyni:** sprawdzona na skrzyniach S tronic 0B5 (DL501) i tiptronic ZF 8HP. Na innych skrzyniach (np. S tronic DL382) może pokazywać „--”. Numer części skrzyni jest w logu modułu – prześlij logi autorowi, a obsługa zostanie dodana.
- **Benzyna i skrzynie inne niż testowane:** nie sprawdzone na testowanych pojazdach.
- **Błąd 1555 / B201A w 5F (Informacja elektr.) po instalacji:** „Check Software Version Management” pojawia się po instalacji przez menu aktualizacji MMI. MMI i MIBDash działają normalnie, błąd można usunąć diagnostyką (VCDS albo OBDeleven; sprawdzone w VCDS):
    1. 5F → Adaptacja → kanał „Confirmation of installation change” (Potwierdzenie zmiany instalacji) – odczytaj i zapisz sobie obecną wartość.
    2. Wpisz tę wartość na stronie [mib-helper.com/im-so-xory](https://mib-helper.com/im-so-xory/) – strona wyliczy nową wartość.
    3. Zapisz nową wartość w tym samym kanale.
    4. Skasuj błędy w 5F.

### Zastrzeżenia

- MIBDash zmienia oprogramowanie MMI (dodaje własny program uruchamiany razem z systemem). Instalujesz go na własną odpowiedzialność. Wbudowany bezpiecznik startu wyłącza MIBDash, jeśli MMI trzy razy z rzędu nie uruchomi się poprawnie.
- Kasowanie błędów usuwa kody z pamięci sterowników, także te, które mogą być ważne dla serwisu. Usterka, która nadal występuje, wróci.
- Moduł MIBDash OBD tylko odczytuje dane z auta i niczego w nim nie zmienia. Jedyny wyjątek to kasowanie błędów, gdy wywołasz opcję kasowania.

## Instrukcja (PL)

Instalacja zajmuje ok. 10 minut: karta SD w MMI, jedno uruchomienie z menu serwisowego, reset MMI, potem jednorazowe połączenie modułu z siecią MMI.

**Aktualizacja z 1.0 / 1.0.1 do 1.0.2:** to ta sama procedura co instalacja (rozdział 1), bez odinstalowywania. Ustawienia, rekordy i statystyki zostają. Po instalacji zaktualizuj moduł (GEM → MIBDash\_opcje → 4).

### 1. Instalacja z karty SD

1. Rozpakuj paczkę na kartę SD albo pendrive sformatowane jako FAT32. Bezpośrednio na karcie (pendrivie) mają się znajdować plik `metainfo2.txt` i folder `MIBDash`.
2. Włącz zapłon (najlepiej silnik pracuje albo podłączony prostownik).
3. Włóż kartę do gniazda SD1 (pendrive do gniazda USB).
4. Otwórz czerwone menu (REM): przytrzymaj razem lewy górny przycisk przy pokrętle i BACK przez kilka sekund. W zakładce Engineering → Aktualna wersja sprawdź „Wersja ciągu”: musi zaczynać się od MHI2\_ER\_AU57x\_K3663 (np. MHI2\_ER\_AU57x\_K3663 albo MHI2\_ER\_AU57x\_K3663\_1). Potem wybierz „Aktualizacja” (prawy dolny róg).

    <img src="docs/img/instalacja/01_wersja_mmi.jpg" width="380" alt="01_wersja_mmi">

5. Wybierz źródło: SD 1 (pendrive: USB), potem „Standard”.

    <img src="docs/img/instalacja/02_wybor_zrodla.jpg" width="380" alt="02_wybor_zrodla"> <img src="docs/img/instalacja/03_standard.jpg" width="380" alt="03_standard">

6. Przewiń listę na sam dół, wybierz „Rozpocznij aktualizację”, potem „Start”.

    <img src="docs/img/instalacja/04_rozpocznij.jpg" width="380" alt="04_rozpocznij"> <img src="docs/img/instalacja/05_start.jpg" width="380" alt="05_start">

7. Poczekaj do końca. MIBDash dochodzi do 100%, MMI uruchamia się ponownie i kończy instalację („Final Script”). Nie wyłączaj zapłonu.

    <img src="docs/img/instalacja/06_postep.jpg" width="380" alt="06_postep"> <img src="docs/img/instalacja/07_restart.jpg" width="380" alt="07_restart">
    <img src="docs/img/instalacja/08_final_script.jpg" width="380" alt="08_final_script">

8. W podsumowaniu przy MIBDash ma być „OK”. Przewiń listę na sam dół i wybierz „Kontynuuj”.

    <img src="docs/img/instalacja/09_podsumowanie_ok.jpg" width="380" alt="09_podsumowanie_ok"> <img src="docs/img/instalacja/10_kontynuuj.jpg" width="380" alt="10_kontynuuj">

9. Przy „Rozpocznij porównanie wersji” wybierz „Przerwij porównanie wersji”. MMI uruchomi się ponownie.

    <img src="docs/img/instalacja/11_przerwij.jpg" width="380" alt="11_przerwij"> <img src="docs/img/instalacja/12_restart_koniec.jpg" width="380" alt="12_restart_koniec">

10. Gdy MMI w pełni się uruchomi, zrób reset MMI: przytrzymaj razem MENU, środkowe pokrętło i prawy górny przycisk przy pokrętle, aż ekran zgaśnie. Dopiero po tym MIBDash zaczyna działać.

    Po resecie w GEM → MIBDash → Status powinno być „MIBDash 1.0.2”, a przy podłączonym module „MIBDash OBD: 1.0.2” (moduł ze starszą wersją zaktualizuj: GEM → MIBDash\_opcje → 4).

    <img src="docs/img/instalacja/13_gem_status.jpg" width="380" alt="13_gem_status">

11. Wynik instalacji jest w pliku `MIBDash/install_result.txt` na karcie (ostatnia linia: GOTOWE). Kopia zmienionych plików MMI: folder `MIBDash_backup/<numer>`.

**Ważne:** menu aktualizacji MMI pokazuje „OK” także wtedy, gdy instalator MIBDash coś odrzucił (np. inna wersja MMI albo za mało miejsca w pamięci MMI). Jeśli po resecie Status pokazuje poprzednią wersję, sprawdź `MIBDash/install_result.txt` na karcie i prześlij go autorowi.

Ponowna instalacja i aktualizacja to ta sama procedura. Ustawienia i rekordy zostają.

**Język:** pusty plik `PL.txt` albo `EN.txt` w folderze `MIBDash` na karcie wybiera przy instalacji język zielonego menu (GEM), komunikatów i menu na liczniku. Domyślnie w paczce nie ma żadnego z tych plików i instalacja jest po polsku. Ponowna instalacja bez pliku zostawia wcześniej wybrany język. Po zmianie języka zrób reset MMI. Język samego menu na liczniku można też zmienić w jego Ustawieniach, nie zmienia to jednak języka w GEM (trzeba wykonać ponowną instalację z plikiem EN.txt albo PL.txt).

Na oprogramowaniu MMI innym niż K3663 lub K3663\_1 instalator niczego nie zmienia: zapisuje tylko wynik sprawdzenia (`install_result.txt`). Prześlij go autorowi.

### 2. Moduł MIBDash OBD – pierwsze połączenie

1. W MMI włącz hotspot Wi-Fi i zanotuj jego nazwę i hasło. Nazwę i hasło pokazuje też GEM → MIBDash → 5 (także w MMI, które nie ma w menu ustawień Wi-Fi/hotspotu).
2. Wepnij moduł w gniazdo OBD (pod kierownicą). Przy pierwszym uruchomieniu i bez zapisanej sieci moduł otwiera własną sieć **MIBDash-OBD-XXXX** (bez hasła).
3. Połącz telefon z tą siecią. Strona ustawień otworzy się sama. Jeśli jednak nie, wpisz w przeglądarce mibdashobd.local.
4. Wybierz sieć MMI, wpisz hasło, naciśnij „Zapisz i połącz”. Jeśli sieć MMI jest ukryta (GEM 5 pokazuje „UKRYTA”), wpisz jej nazwę ręcznie.
5. Po chwili na liczniku pojawią się dane.

Zmiana sieci: wyjmij moduł z gniazda OBD i włóż go z powrotem 3 razy z rzędu, za każdym razem przed upływem 10 s. Moduł zapomni sieć i znowu wystawi MIBDash-OBD-XXXX – powtórz kroki 3–4.

Moduł zasypia ok. 1 minuty po zgaszeniu MMI i silnika (nigdy w ciągu pierwszych 2 minut po wpięciu). Śpiąc, co 15 s sprawdza, czy MMI się włączyło, więc budzi się najpóźniej ok. 15 s po włączeniu MMI. Po postoju dłuższym niż 3 dni albo przy napięciu akumulatora poniżej 11,6 V sprawdza rzadziej, co minutę. Uruchomienie silnika budzi go od razu przy najbliższym sprawdzeniu. Nie trzeba go wypinać na noc.

### 3. Obsługa na liczniku

<img src="docs/img/instalacja/14_licznik_silnik.jpg" width="560" alt="Menu MIBDash na liczniku – strona Silnik">

| Akcja | Gdzie | Co robi |
| --- | --- | --- |
| przejście na zakładkę NAV | licznik | menu otwiera się samo (autostart) |
| klik rolki (albo przytrzymanie ponad 1 s – ustawienie w GEM) | zakładka NAV, mapa | otwiera menu |
| obrót rolki | w menu | wybór / następna karta |
| klik rolki | w menu | otwórz / zatwierdź |
| przytrzymanie rolki | w menu | powrót do mapy |
| przycisk listy | w menu | wstecz (w grze: pauza) |
| przycisk NAV / przycisk mowy | przy otwartym MIBDash | poprzedni / następny utwór (można wyłączyć w GEM) |

Menu ma pięć działów: **Parametry auta** (karty: silnik, DPF, statystyki, akumulator), **Osiągi** (pomiary i rekordy), **Błędy** (odczyt i kasowanie), **Gry** (Tetris, Arkanoid, Pong – tylko na postoju) i **Ustawienia** (kolor akcentu, skórka, język, Informacje).

**Statystyki:** karta statystyk pokazuje bieżący przejazd razem z poprzednimi, jeśli postój między nimi był krótszy niż 2 godziny. Po dłuższym postoju liczą się od zera. Na końcu karty jest przycisk „Wyzeruj statystyki” – po kliknięciu MIBDash pyta o potwierdzenie.

**Komunikaty na liczniku:**

| Komunikat | Kiedy | Co zrobić |
| --- | --- | --- |
| CZEKAM NA MODUŁ | menu jest otwarte, a moduł jeszcze nie przysłał danych | nic – po ok. 20 s pojawi się podpowiedź „Uruchom silnik”; uruchomiony silnik budzi moduł szybciej |
| USTAW MIBDash OBD | moduł jeszcze nigdy nie połączył się z tym MMI | połącz moduł z pokazaną siecią Wi-Fi MMI (nazwa i hasło są w oknie) |
| BRAK MODUŁU | 2 minuty bez danych | sprawdź, czy moduł jest w gnieździe OBD; odłącz go na co najmniej 15 s i podłącz ponownie |
| UTRACONO POŁĄCZENIE | dane z modułu zniknęły na dłużej niż 5 s | okno zniknie samo, gdy dane wrócą |
| WYPALANIE DPF | sterownik zaczął aktywne wypalanie filtra (z sygnałem dźwiękowym) | jeśli możesz, jedź dalej do końca wypalania |
| NIE GAŚ SILNIKA | postój w trakcie wypalania | odczekaj do końca albo jedź dalej |
| WYPALANIE ZAKOŃCZONE | koniec wypalania na postoju | silnik można zgasić |

Każde okno można zamknąć kliknięciem rolki.

Na zakładce Media obrót rolki zmienia utwór (można wyłączyć w GEM). Na ekranie Media „Teraz odtwarzane” pod tytułem utworu działa VU-metr (muzyka z Bluetooth).

### 4. Ustawienia w zielonym menu (GEM)

GEM otwiera się przytrzymaniem razem lewego dolnego przycisku przy pokrętle i BACK → mibdash.

| Ekran | Opcje |
| --- | --- |
| MIBDash | 1. Status · 2./3. Menu na liczniku włącz / wyłącz · 4. Zapisz logi na kartę SD · 5. Sieć Wi-Fi MMI do MIBDash OBD (nazwa i hasło) |
| MIBDash\_auto | 1. pokaż ustawienia auta · 2./3. skrzynia automatyczna / manualna · 4./5. silnik diesel / benzyna · 6. 3.0 TDI · 7. 2.0 TDI · 8. 3.0 BiTDI · 9./10. DPF: jest / usunięty (bez karty DPF) |
| MIBDash\_opcje | 1./2. zmiana utworu rolką · 3. włącz ponownie po błędzie startu · 4. aktualizuj MIBDash OBD · 5./6. autostart menu · 7./8. VU-metr · 9./10. nazwa ulicy przy menu: ukryj / pokaż · 11./12. otwieranie menu na mapie: kliknięcie / przytrzymanie ponad 1 s · 13./14./15. ramka nazwy ulicy: automatycznie / A / F · 16./17. muzyka przyciskami NAV i mowy: włącz / wyłącz · 18./19. dźwięk startu wypalania DPF: włącz / wyłącz · W1. hotspot Wi-Fi MMI: sprawdź · W2. włącz (i pilnuj) · W3. wyłącz (MIBDash przestaje go pilnować) |
| MIBDash\_odinstaluj | krok 1, potem w ciągu 60 s krok 2 |

**Aktualizacja modułu:** po zainstalowaniu nowej wersji z karty: GEM → MIBDash\_opcje → 4 (można też w czasie jazdy). Moduł wgrywa nowy program przez Wi-Fi w kilka sekund; na liczniku na chwilę może mignąć „UTRACONO POŁĄCZENIE”, gdy moduł się restartuje. Przy pierwszej instalacji nie trzeba tego robić – moduł ma już aktualny program. Najprościej sprawdzić w GEM → MIBDash → 1. Status: jeśli jest nowsza wersja dla modułu, pojawi się tam „dostępna nowsza wersja MIBDash OBD”.

### 5. Logi dla autora

GEM → MIBDash → 4. Zapisz logi na kartę SD. Na karcie powstaje folder `MIBDash_logs/<numer>` (w nim także log modułu i zapis ostatnich przejazdów). Logi nie zawierają numeru VIN, numeru karty SIM ani nazwy i hasła sieci Wi-Fi.

### 6. Odinstalowanie

- W MMI: GEM → MIBDash\_odinstaluj → krok 1, potem w ciągu 60 s krok 2, albo
- z karty: utwórz w folderze `MIBDash` pusty plik `UNINSTALL.txt` i zrób Update jak przy instalacji (potem usuń ten plik z karty).

### 7. Gdy coś nie działa

| Objaw | Co zrobić |
| --- | --- |
| wszędzie „--” albo okno „CZEKAM NA MODUŁ” | uruchom silnik i poczekaj do minuty; jeśli nie pomoże – reset MMI (MENU + pokrętło + prawy górny przycisk); jeśli dalej brak danych – GEM → MIBDash → 4. Zapisz logi i wyślij je autorowi |
| nie znam nazwy albo hasła sieci MMI | GEM → MIBDash → 5 |
| po instalacji Status pokazuje starą wersję | instalator coś odrzucił – sprawdź `MIBDash/install_result.txt` na karcie i prześlij go autorowi |
| menu się nie otwiera | na zakładce NAV jest mapa z telefonu, a ClusterMap jest starszy niż 1.2.18 – zaktualizuj ClusterMap albo odłącz telefon; przy ustawieniu „przytrzymanie” (GEM 12) samo kliknięcie nie otwiera menu |
| MIBDash przestał działać po nieudanym starcie MMI | zadziałał bezpiecznik startu: GEM → MIBDash\_opcje → 3, potem reset MMI |
| w ramce nazwy ulicy widać kropki albo kreski | GEM → MIBDash\_opcje → 14 (A) albo 15 (F) |
| przyciski NAV / mowy nie działają jak fabrycznie przy otwartym MIBDash | to zmiana utworu – wyłącz w GEM → MIBDash\_opcje → 17 |
| brak sieci MIBDash-OBD-XXXX | moduł ma zapisaną sieć MMI – wyjmij i włóż moduł 3 razy, za każdym razem przed upływem 10 s |
| aktualizacja modułu: „nie jest połączony” | moduł musi być połączony z MMI (Status) i nie może trwać odczyt błędów; wypnij i wepnij moduł do gniazda OBD i sprawdź, czy na liczniku wyświetlają się dane na żywo, potem spróbuj ponownie |

## Release notes (EN)

MIBDash adds its own menu to the NAV tab of the instrument cluster in an Audi A6 C7 with the factory MMI: engine and DPF data, trip statistics, acceleration timing, fault reading and clearing, and a VU meter on the Media screen. A small MIBDash OBD module in the OBD port reads the car and sends the data to the MMI over Wi-Fi.

### Requirements

| Item | Requirement |
| --- | --- |
| MMI software | **MHI2\_ER\_AU57x\_K3663** (tested on K3663 and K3663\_1) – the installer refuses other versions and changes nothing |
| MMI update | on another version starting with MHI2\_ER\_AU57x: an update to K3663 is available – contact the author |
| Module | MIBDash OBD in the OBD port – without it the menu works, values show "--" To buy the module, contact the author. |
| SD card | for installing and for saving logs (a USB stick works too) |

### What's new in 1.0.2

**In the cluster**
- **BATTERY and BATTERY STATISTICS pages** in Car data: battery charge and condition, system and alternator voltage and current, drive balance and last stop (data from the car's gateway). The page appears once the module has measured the voltage.
- **Settings → About:** the **SN** (serial number) of the MIBDash OBD module (with module 1.0.2).
- **"SET UP MIBDash OBD" window** shown when the module is connected for the first time now shows the name and password of the MMI Wi-Fi network to connect it to.
- **Small tiles:** the unit follows the value, like on the large tiles ("14.1 V", "1800 /min").
- **Average speed** without stops – driving time counts only while the car moves (from the first new trip after the module update). Statistics are no longer reset during a long stop with the ignition on.
- **English:** all labels and values fit their boxes.

**GEM**
- **MIBDash\_car → 9./10. DPF: fitted / removed** – with the DPF removed, the DPF page is not shown (all other data unchanged).
- **MIBDash\_options → W1./W2./W3.** – MMI Wi-Fi hotspot: check / on / off. MIBDash keeps the hotspot on and switches it on when it is off; W3 switches the hotspot off and stops that.

**MIBDash OBD module**
- Sends its SN to the MMI.
- Ignores a bad speed reading from the engine control unit (e.g. "max speed 255 km/h" in the statistics).
- Sleeps properly when the module's voltage measurement is faulty.

### What's new in 1.0.1

**Fixes**
- **Start-up fuse:** short MMI sessions (e.g. unlocking and locking the car) no longer count as failed starts. In 1.0 a few of them in a row could switch MIBDash off until it was re-enabled in GEM.
- **Updating over an existing install:** the installer checks only the space actually needed for the changed files. A new version installs over the previous one, without uninstalling.

**In the cluster**
- **DPF regeneration message:** when the engine control unit starts an active regeneration, the cluster shows "DPF REGENERATION – A DPF regeneration has started" for a few seconds, with a tone from the MMI speakers (the music is lowered for the tone). It also shows while driving; short false regeneration flags are ignored. The sound can be switched off in GEM.
- **Module status windows:** "WAITING FOR THE MODULE" until MIBDash OBD sends data (after about 20 s with the hint "Start the engine – the module wakes up sooner", after 2 minutes "NO MODULE"), and "CONNECTION LOST" when the data stop for more than 5 s. The windows close by themselves when the data come back; a roller click also closes them.
- **Trip statistics** add up over short stops (refuelling, shopping) and start from zero only after a stop longer than 2 hours. A new "Reset statistics" button (with a confirmation) resets them by hand.
- **Games:** **Arkanoid** and **Pong** join Tetris, with a choice of ball style. As before – only while the car stands.
- **Settings → About:** MIBDash, MIBDash OBD and MMI versions, website and GitHub address.
- **Music with the steering wheel buttons:** while MIBDash is open, the NAV button goes to the previous track and the voice button to the next one (can be switched off in GEM).
- **Opening the menu on the map:** choose in GEM between a roller click (default) and holding the roller for over 1 s – then a plain click stays with the map.
- **Street name box** chosen automatically for the cluster; it can also be set by hand in GEM (A or F).

**GEM**
- **GEM → MIBDash → 5:** name and password of the MMI Wi-Fi network the module connects to – handy when connecting the module for the first time, also on an MMI without a Wi-Fi/hotspot settings menu. Shown on screen only, never written to the logs.
- New options in MIBDash\_options 11–19 (see section 4).

**MIBDash OBD module**
- Data sooner after switching the ignition on: the module checks for the MMI every 15 s (was 30 s), in power-saving mode every minute (was every 2 minutes); power-saving starts only below 11.6 V or after more than 3 days parked.
- More accurate fuel consumption (also counted from engine start to driving off and over short reading gaps).
- More reliable boost and DPF readings (3.0 BiTDI: DPF load calculated from the soot mass).
- More accurate parked battery voltage (no dips from unlocking the car and cranking).

**Logs:** "Save logs" now also takes a trip recording (one line per second, roughly the last 1–2 hours of driving), which makes reported problems easier to track down.

### What MIBDash does

- **Cluster menu** on the NAV tab: opens by itself when the cluster switches to NAV (autostart) or with a click of the roller; holding the roller goes back to the map.
- **Street name while the menu is open:** the cluster does not show the street name or road number; it comes back when the menu closes. Can be switched off in GEM.
- **Data pages:** engine (oil and coolant temperature, gearbox oil, boost, rpm, air temperature before and after the intercooler, voltage, current consumption), DPF (soot calculated and measured, distance and time since regeneration, load, regeneration state, differential pressure, temperatures before and after the filter), trip statistics.
- **DPF regeneration in the cluster:** a message and a tone at the start, "Do not switch off" when standing during it and "Regeneration finished" after.
- **Performance:** 0–100 km/h, 60–120 km/h and 200 m timing with records.
- **Faults:** read and clear in engine, gearbox, ABS, airbag and gateway control units (clearing only when the car stands).
- **VU meter** on the Media "Now playing" screen: 10 bars from bass to treble, under the track title.
- **Games:** Tetris, Arkanoid, Pong – only while the car stands.
- **Settings:** accent colour, skin, language (Polski / English), About.
- **Engines:** 3.0 TDI, 3.0 BiTDI and 2.0 TDI (on 2.0 TDI part of the data comes from manufacturer data, DPF load is estimated). You can choose the engine in GEM → MIBDash → MIBDash\_car; without a choice the module recognises it by itself. Petrol engines are planned for future versions.
- **MIBDash OBD module:** updated from the MMI (SD card + GEM); sleeps after the MMI switches off so the battery is not drained.

### Known limitations

- **ClusterMap (phone map in the cluster):** the MIBDash menu also opens while the phone's map is on the NAV tab, provided ClusterMap is version 1.2.18 or newer. The map comes back when the menu closes. With an older ClusterMap the menu does not open while the phone's map is shown.
- **VU meter** works with Bluetooth music only; with USB, SD and radio the bars stay at zero. Support for all audio sources is planned for future versions.
- **Street name box:** the cluster draws it itself, so a half-transparent box (without the street name) stays at the bottom while the menu is open. If dots or dashes show in the box, choose variant 14 (A) or 15 (F) in GEM → MIBDash\_options – depending on the cluster one of them looks better.
- **2.0 TDI:** DPF load is estimated from the soot mass and becomes accurate after the first regeneration with the module connected. The average distance between regenerations is calculated by the module; the first value appears after the second regeneration.
- **Gearbox oil temperature:** checked on the S tronic 0B5 (DL501) and ZF 8HP tiptronic gearboxes. Other gearboxes (e.g. S tronic DL382) may show "--". The gearbox part number is in the module log – send the logs to the author and support will be added.
- **Petrol engines and gearboxes other than tested:** not checked on the tested vehicles yet.
- **Fault 1555 / B201A in 5F (Information Electronics) after installing:** "Check Software Version Management" appears after installing through the MMI update menu. The MMI and MIBDash work normally; the fault can be removed with a diagnostic tool (VCDS or OBDeleven; tested with VCDS):
    1. 5F → Adaptation → channel "Confirmation of installation change" – read the current value and write it down.
    2. Enter that value at [mib-helper.com/im-so-xory](https://mib-helper.com/im-so-xory/) – the page calculates the new value.
    3. Save the new value in the same channel.
    4. Clear the fault codes in 5F.

### Disclaimer

- MIBDash changes the MMI software (it adds its own program started with the system). You install it at your own risk. A built-in start-up fuse disables MIBDash if the MMI fails to start properly three times in a row.
- Clearing faults removes codes from the control units' memory, including ones a workshop may need. A fault that is still present comes back.
- The MIBDash OBD module only reads data from the car and changes nothing in it. The only exception is clearing faults when you use that option.

## User guide (EN)

**Updating from 1.0 / 1.0.1 to 1.0.2:** the same procedure as installing (section 1), without uninstalling. Settings, records and statistics stay. After installing, update the module (GEM → MIBDash\_options → 4).

### 1. Installing on the MMI

1. Unpack the MIBDash package onto an empty SD card or USB stick formatted as FAT32 and insert it into slot SD1 (a stick into a USB port). The metainfo2.txt file and the MIBDash folder must be directly on the card (stick).
2. With the engine running (or the MMI on and a charger connected), open the red menu: hold the **upper-left button** next to the knob and **BACK** together for a few seconds. In the Engineering tab → Current version check the train version: it must start with MHI2\_ER\_AU57x\_K3663 (e.g. MHI2\_ER\_AU57x\_K3663 or MHI2\_ER\_AU57x\_K3663\_1). Then choose **Update** (bottom right). The photos below show a Polish MMI; the menu items are in the same places in every language.

    <img src="docs/img/instalacja/01_wersja_mmi.jpg" width="380" alt="01_wersja_mmi">

3. Choose the source **SD 1** (with a stick: **USB**), then **Standard**.

    <img src="docs/img/instalacja/02_wybor_zrodla.jpg" width="380" alt="02_wybor_zrodla"> <img src="docs/img/instalacja/03_standard.jpg" width="380" alt="03_standard">

4. Scroll to the bottom of the list, choose **Start update** (Rozpocznij aktualizację), then **Start**.

    <img src="docs/img/instalacja/04_rozpocznij.jpg" width="380" alt="04_rozpocznij"> <img src="docs/img/instalacja/05_start.jpg" width="380" alt="05_start">

5. Wait until it finishes. MIBDash reaches 100%, the MMI restarts once and finishes the installation ("Final Script"). Keep the ignition on.

    <img src="docs/img/instalacja/06_postep.jpg" width="380" alt="06_postep"> <img src="docs/img/instalacja/07_restart.jpg" width="380" alt="07_restart">
    <img src="docs/img/instalacja/08_final_script.jpg" width="380" alt="08_final_script">

6. In the device summary MIBDash must show **OK**. Scroll to the very bottom and choose **Continue** (Kontynuuj).

    <img src="docs/img/instalacja/09_podsumowanie_ok.jpg" width="380" alt="09_podsumowanie_ok"> <img src="docs/img/instalacja/10_kontynuuj.jpg" width="380" alt="10_kontynuuj">

7. At **Start version comparison** choose **Cancel version comparison** (Przerwij porównanie wersji). The MMI restarts.

    <img src="docs/img/instalacja/11_przerwij.jpg" width="380" alt="11_przerwij"> <img src="docs/img/instalacja/12_restart_koniec.jpg" width="380" alt="12_restart_koniec">

8. Restart the MMI: hold **MENU + knob + upper-right button** together until the screen goes dark.

    After the restart GEM → MIBDash → Status should show "MIBDash 1.0.2" and, with the module connected, "MIBDash OBD: 1.0.2" (update a module on an older version: GEM → MIBDash\_options → 4).

    <img src="docs/img/instalacja/13_gem_status.jpg" width="380" alt="13_gem_status">

9. After the restart check `install_result.txt` on the SD card. The installer also saves a copy of the original files in the `MIBDash_backup` folder – keep it.

**Important:** the MMI update menu shows "OK" even when the MIBDash installer refused something (e.g. another MMI version or too little space in the MMI memory). If Status still shows the previous version after the restart, check `MIBDash/install_result.txt` on the card and send it to the author.

On any MMI version other than K3663 or K3663\_1 the installer stops and changes nothing.

**Language:** to get the green menu (GEM), the messages and the cluster menu in English, create an empty file `EN.txt` in the `MIBDash` folder on the card before installing (`PL.txt` switches back to Polish). By default the package contains neither file and installs in Polish. A reinstall without the file keeps the language chosen before. Restart the MMI after changing the language. The cluster menu's language can also be changed in its Settings, but that does not change the GEM language (reinstall with EN.txt or PL.txt for that).

### 2. Connecting the MIBDash OBD module (first time)

1. Turn on the MMI Wi-Fi hotspot (Settings → Wi-Fi hotspot) and note its name and password. GEM → MIBDash → 5 also shows them (including on an MMI without a Wi-Fi/hotspot settings menu).
2. Plug the module into the OBD port and switch the ignition on. On its first start, or with no saved network, it opens its own network MIBDash-OBD-XXXX.
3. On your phone, connect to the open network **MIBDash-OBD-XXXX** (no password) and open **mibdashobd.local** in the browser.
4. Choose the MMI hotspot from the list, enter its password and press **Save and connect** (Zapisz i połącz). If the MMI network is hidden (GEM 5 says "HIDDEN"), type its name by hand. The module restarts and connects to the MMI by itself from now on.
5. To make the module forget the saved network, unplug it from the OBD port and plug it back in 3 times in a row, each time within 10 seconds.

The module goes to sleep about a minute after the MMI and the engine are switched off (never in the first 2 minutes after plugging in). While asleep it checks every 15 s whether the MMI is on, so it wakes up at most about 15 s after the MMI starts. After more than 3 days parked, or below 11.6 V battery voltage, it checks less often, every minute. Starting the engine wakes it at the next check. There is no need to unplug it overnight.

### 3. Controls

<img src="docs/img/instalacja/14_licznik_silnik.jpg" width="560" alt="MIBDash menu on the cluster – Engine page">

| Action | Effect |
| --- | --- |
| Click the roller on the NAV tab (or hold it for over 1 s – GEM setting) | opens the MIBDash menu |
| Turn the roller | moves between pages / items |
| Click the roller in the menu | selects / enters |
| Hold the roller | closes the menu and returns to the map |
| List button in the menu | back (in a game: pause) |
| NAV button / voice button with MIBDash open | previous / next track (can be switched off in GEM) |
| Switching the cluster to NAV | opens the menu automatically (autostart, can be switched off) |

The menu has five sections: **Car data** (pages: engine, DPF, statistics, battery), **Performance** (timing and records), **Faults** (read and clear), **Games** (Tetris, Arkanoid, Pong – only while the car stands) and **Settings** (accent colour, skin, language, About).

**Statistics:** the statistics page shows the current trip together with the previous ones if the stop between them was shorter than 2 hours. After a longer stop they start from zero. At the end of the page is a "Reset statistics" button – MIBDash asks for a confirmation.

**Messages in the cluster:**

| Message | When | What to do |
| --- | --- | --- |
| WAITING FOR THE MODULE | the menu is open and the module has not sent data yet | nothing – after about 20 s a "Start the engine" hint appears; a running engine wakes the module sooner |
| SET UP MIBDash OBD | the module has never connected to this MMI | connect the module to the MMI Wi-Fi network shown (name and password are in the window) |
| NO MODULE | 2 minutes without data | check that the module sits in the OBD port; unplug it for at least 15 s and plug it in again |
| CONNECTION LOST | the module's data stopped for more than 5 s | the window closes by itself when the data come back |
| DPF REGENERATION | the engine control unit started an active filter regeneration (with a tone) | if you can, keep driving until it ends |
| DO NOT SWITCH OFF | standing during a regeneration | wait until it ends or drive on |
| REGENERATION FINISHED | the regeneration ended while standing | you can switch the engine off |

A roller click closes any of these windows.

On the Media tab turning the roller changes the track (can be switched off in GEM). On the Media "Now playing" screen a VU meter runs under the track title (Bluetooth music).

### 4. Options in GEM

Open the green engineering menu (GEM): hold the **lower-left button** next to the knob and **BACK** together for a few seconds, then choose **mibdash**.

| Screen (installed with EN.txt) | Options |
| --- | --- |
| MIBDash | 1. Status · 2./3. cluster menu on / off · 4. save logs to the SD card · 5. MMI Wi-Fi network for MIBDash OBD (name and password) |
| MIBDash\_car | 1. show the car settings · 2./3. automatic / manual gearbox · 4./5. diesel / petrol engine · 6. 3.0 TDI · 7. 2.0 TDI · 8. 3.0 BiTDI · 9./10. DPF: fitted / removed (no DPF page) |
| MIBDash\_options | 1./2. track change with the roller (Media tab) on / off · 3. re-enable after a failed start · 4. update MIBDash OBD · 5./6. menu autostart on / off · 7./8. VU meter on / off · 9./10. street name with the menu: hide / show · 11./12. opening the menu on the map: click / hold for over 1 s · 13./14./15. street name box: automatic / A / F · 16./17. music with the NAV and voice buttons: on / off · 18./19. DPF regeneration start sound: on / off · W1. MMI Wi-Fi hotspot: check · W2. on (and keep it on) · W3. off (MIBDash stops keeping it on) |
| MIBDash\_uninstall | step 1, then step 2 within 60 s |

**Updating the module:** after installing a new version from the card, choose MIBDash\_options → 4 (also while driving); the module gets the new program over Wi-Fi in a few seconds, and "CONNECTION LOST" may flash briefly while it restarts. Not needed on the first install – the module already has the current program. The easiest check is MIBDash → 1. Status: when a newer module version is available, it says so there.

### 5. Logs

If something does not work, insert the SD card and use **Save logs** in GEM. A `MIBDash_logs` folder with the MMI and module logs and a recording of the last trips appears on the card – send it to the author together with a short description of what happened. The logs contain no VIN, no SIM card number and no Wi-Fi name or password.

### 6. Uninstalling

1. In GEM choose **uninstall – step 1** (arm).
2. Within 60 seconds choose **uninstall – step 2** (confirm). The MMI restores the original files and restarts.

If GEM is not available, create an empty `UNINSTALL.txt` file in the MIBDash folder on the SD card and run the update as in section 1 (delete the file from the card afterwards).

### 7. Troubleshooting

| Problem | What to do |
| --- | --- |
| Values show "--" or "WAITING FOR THE MODULE" | start the engine and wait up to a minute; if that does not help, restart the MMI (MENU + knob + upper-right button); if there is still no data, save the logs in GEM (MIBDash → 4) and send them to the author |
| I don't know the MMI network name or password | GEM → MIBDash → 5 |
| Status shows the old version after installing | the installer refused something – check `MIBDash/install_result.txt` on the card and send it to the author |
| Menu does not open on NAV | check autostart in GEM (5); a phone map on the NAV tab blocks the menu with ClusterMap older than 1.2.18 – update ClusterMap; with the "hold" setting (GEM 12) a plain click does not open the menu |
| MIBDash disappeared after an MMI restart | the start-up fuse switched it off – use GEM option 3 |
| Dots or dashes in the street name box | GEM → MIBDash\_options → 14 (A) or 15 (F) |
| NAV / voice buttons do not work as stock with MIBDash open | that is the track change – switch it off in GEM → MIBDash\_options → 17 |
| VU meter does not move | works with Bluetooth music only; check GEM option 7 |
| Module does not connect after changing the hotspot password | unplug and replug the module 3 times, each within 10 s, then set up the network again (section 2) |
| DPF load marked "est." | normal on 2.0 TDI; it becomes accurate after the first regeneration |
| Module update: "not connected" | the module must be connected to the MMI and no fault reading may be running; unplug and replug the module in the OBD port, check that live data shows in the cluster, then try again |
