# MIBDash 1.0 – instrukcja / manual

[Polski](#opis-wydania-pl) · [English](#release-notes-en)

## Opis wydania (PL)

MIBDash 1.0 dodaje do Audi A6 C7 z fabrycznym MMI własne menu na zakładce NAV licznika: dane silnika i filtra DPF, statystyki przejazdu, pomiar przyspieszenia, odczyt i kasowanie błędów oraz VU-metr na ekranie Media. Dane z auta czyta mały moduł MIBDash OBD wpięty w gniazdo OBD i wysyła je do MMI przez Wi-Fi.

### Wymagania

| Element | Wymaganie |
| --- | --- |
| Oprogramowanie MMI | **MHI2\_ER\_AU57x\_K3663** (sprawdzone na K3663 i K3663\_1) – inne wersje instalator odrzuca i niczego nie zmienia |
| Aktualizacja MMI | jeśli masz inną wersję zaczynającą się od MHI2\_ER\_AU57x: możliwa aktualizacja do K3663 – skontaktuj się z autorem |
| Moduł | MIBDash OBD w gnieździe OBD – bez niego menu działa, ale parametry pokazują „--” W celu zakupu modułu skontaktuj się z autorem. |
| Karta SD | do instalacji i do zapisu logów (zamiast karty może być pendrive) |

### Co jest w wersji 1.0

- **Menu na liczniku** na zakładce NAV: otwiera się samo po przejściu na NAV (autostart) albo kliknięciem rolki; przytrzymanie rolki wraca do mapy.
- **Nazwa ulicy przy menu:** gdy menu jest otwarte, licznik nie pokazuje nazwy ulicy ani numeru drogi; po zamknięciu menu nazwa wraca. Można wyłączyć w GEM.
- **Karty z danymi:** silnik (temperatura oleju i płynu, olej skrzyni, doładowanie, obroty, temperatura powietrza przed i za intercoolerem, napięcie), DPF (sadza obliczona i zmierzona, przebieg i czas od wypalania, zapełnienie, stan wypalania, różnica ciśnień, temperatury przed i za filtrem), statystyki przejazdu. Kolejne dane będą dochodzić w następnych wersjach.
- **Ostrzeżenie o wypalaniu DPF** na liczniku: „Nie gaś silnika” w trakcie i „Wypalanie zakończone” po.
- **Osiągi:** pomiar 0–100 km/h, 60–120 km/h i 200 m z rekordami.
- **Błędy:** odczyt i kasowanie w sterownikach silnika, skrzyni, ABS, poduszek i bramki (kasowanie tylko na postoju).
- **VU-metr** na ekranie Media „Teraz odtwarzane”: 10 słupków od basu do sopranu, pod tytułem utworu.
- **Ustawienia:** kolor akcentu, skórka, język (polski / English).
- **Easter egg:** w menu ukryta jest gra Tetris – działa tylko na postoju.
- **Silniki:** 3.0 TDI, 3.0 BiTDI i 2.0 TDI (dla 2.0 TDI część danych z danych producenta, zapełnienie DPF szacowane). Silnik możesz wybrać w GEM → MIBDash → MIBDash\_auto; bez wyboru moduł rozpoznaje go sam. Silniki benzynowe w planach na kolejne wersje.
- **Moduł MIBDash OBD:** aktualizacja z poziomu MMI (karta SD + GEM), usypianie po zgaszeniu MMI, żeby nie rozładować akumulatora.

### Znane ograniczenia

- **ClusterMap (mapa z telefonu na liczniku):** menu MIBDash otwiera się także wtedy, gdy na zakładce NAV jest mapa z telefonu, pod warunkiem że ClusterMap ma wersję 1.2.18 lub nowszą. Po zamknięciu menu mapa wraca. Ze starszym ClusterMap menu nie otworzy się, dopóki na liczniku jest mapa z telefonu.
- **VU-metr** działa tylko z muzyką z Bluetooth; przy USB, SD i radiu słupki stoją na zero. Obsługa wszystkich źródeł dźwięku jest w planach na kolejne wersje.
- **Ramka nazwy ulicy:** licznik rysuje ją sam, więc przy otwartym menu u dołu zostaje półprzezroczysta ramka (bez nazwy ulicy).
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

    Po resecie w GEM → MIBDash → Status powinno być „MIBDash 1.0”, a przy podłączonym module „MIBDash OBD: 1.0”.

    <img src="docs/img/instalacja/13_gem_status.jpg" width="380" alt="13_gem_status">

11. Wynik instalacji jest w pliku `MIBDash/install_result.txt` na karcie (ostatnia linia: GOTOWE). Kopia zmienionych plików MMI: folder `MIBDash_backup/<numer>`.

Ponowna instalacja i aktualizacja to ta sama procedura. Ustawienia i rekordy zostają.

**Język:** pusty plik `PL.txt` albo `EN.txt` w folderze `MIBDash` na karcie wybiera przy instalacji język zielonego menu (GEM), komunikatów i menu na liczniku. Domyślnie w paczce nie ma żadnego z tych plików i instalacja jest po polsku. Ponowna instalacja bez pliku zostawia wcześniej wybrany język. Po zmianie języka zrób reset MMI. Język samego menu na liczniku można też zmienić w jego Ustawieniach, nie zmienia to jednak języka w GEM (trzeba wykonać ponowną instalację z plikiem EN.txt albo PL.txt).

Na oprogramowaniu MMI innym niż K3663 lub K3663\_1 instalator niczego nie zmienia: zapisuje tylko wynik sprawdzenia (`install_result.txt`). Prześlij go autorowi.

### 2. Moduł MIBDash OBD – pierwsze połączenie

1. W MMI włącz hotspot Wi-Fi i zanotuj jego nazwę i hasło.
2. Wepnij moduł w gniazdo OBD (pod kierownicą). Przy pierwszym uruchomieniu i bez zapisanej sieci moduł otwiera własną sieć **MIBDash-OBD-XXXX** (bez hasła).
3. Połącz telefon z tą siecią. Strona ustawień otworzy się sama. Jeśli jednak nie, wpisz w przeglądarce mibdashobd.local.
4. Wybierz sieć MMI, wpisz hasło, naciśnij „Zapisz i połącz”.
5. Po chwili na liczniku pojawią się dane.

Zmiana sieci: wyjmij moduł z gniazda OBD i włóż go z powrotem 3 razy z rzędu, za każdym razem przed upływem 10 s. Moduł zapomni sieć i znowu wystawi MIBDash-OBD-XXXX – powtórz kroki 3–4.

Moduł zasypia ok. 1 minuty po zgaszeniu MMI i silnika (nigdy w ciągu pierwszych 2 minut po wpięciu). Śpiąc, co 30 s sprawdza, czy MMI się włączyło, więc budzi się najpóźniej ok. 30 s po włączeniu MMI (po postoju dłuższym niż 3 dni albo przy niskim napięciu akumulatora sprawdza rzadziej, co 2 minuty). Nie trzeba go wypinać na noc.

### 3. Obsługa na liczniku

<img src="docs/img/instalacja/14_licznik_silnik.jpg" width="560" alt="Menu MIBDash na liczniku – strona Silnik">

| Akcja | Gdzie | Co robi |
| --- | --- | --- |
| przejście na zakładkę NAV | licznik | menu otwiera się samo (autostart) |
| klik rolki | zakładka NAV, mapa | otwiera menu |
| obrót rolki | w menu | wybór / następna karta |
| klik rolki | w menu | otwórz / zatwierdź |
| przytrzymanie rolki | w menu | powrót do mapy |
| przycisk listy | w menu | wstecz (w grze: pauza) |

Menu ma pięć działów: **Parametry auta** (karty: silnik, DPF, statystyki), **Osiągi** (pomiary i rekordy), **Błędy** (odczyt i kasowanie), **Gry** (Tetris, tylko na postoju) i **Ustawienia** (kolor akcentu, skórka, język).

Na zakładce Media obrót rolki zmienia utwór (można wyłączyć w GEM). Na ekranie Media „Teraz odtwarzane” pod tytułem utworu działa VU-metr (muzyka z Bluetooth).

### 4. Ustawienia w zielonym menu (GEM)

GEM otwiera się przytrzymaniem razem lewego dolnego przycisku przy pokrętle i BACK → mibdash.

| Ekran | Opcje |
| --- | --- |
| MIBDash | 1. Status · 2./3. Menu na liczniku włącz / wyłącz · 4. Zapisz logi na kartę SD |
| MIBDash\_auto | skrzynia automatyczna / manualna, silnik diesel / benzyna, 3.0 TDI / 2.0 TDI / 3.0 BiTDI |
| MIBDash\_opcje | 1./2. zmiana utworu rolką · 3. włącz ponownie po błędzie startu · 4. aktualizuj MIBDash OBD · 5./6. autostart menu · 7./8. VU-metr · 9./10. nazwa ulicy przy menu: ukryj / pokaż |
| MIBDash\_odinstaluj | krok 1, potem w ciągu 60 s krok 2 |

**Aktualizacja modułu:** po zainstalowaniu nowej wersji z karty: GEM → MIBDash\_opcje → 4 (można też w czasie jazdy). Moduł wgrywa nowy program przez Wi-Fi w kilka sekund. Przy pierwszej instalacji nie trzeba tego robić – moduł ma już aktualny program. Najprościej sprawdzić w GEM → MIBDash → 1. Status: jeśli jest nowsza wersja dla modułu, pojawi się tam „dostępna nowsza wersja MIBDash OBD”.

### 5. Logi dla autora

GEM → MIBDash → 4. Zapisz logi na kartę SD. Na karcie powstaje folder `MIBDash_logs/<numer>` (w nim także log modułu). Logi nie zawierają numeru VIN, numeru karty SIM ani nazwy sieci Wi-Fi.

### 6. Odinstalowanie

- W MMI: GEM → MIBDash\_odinstaluj → krok 1, potem w ciągu 60 s krok 2, albo
- z karty: utwórz w folderze `MIBDash` pusty plik `UNINSTALL.txt` i zrób Update jak przy instalacji (potem usuń ten plik z karty).

### 7. Gdy coś nie działa

| Objaw | Co zrobić |
| --- | --- |
| wszędzie „--” | poczekaj do minuty po uruchomieniu silnika; jeśli nie pomoże – reset MMI (MENU + pokrętło + prawy górny przycisk); jeśli dalej „--” – GEM → MIBDash → 4. Zapisz logi i wyślij je autorowi |
| menu się nie otwiera | na zakładce NAV jest mapa z telefonu, a ClusterMap jest starszy niż 1.2.18 – zaktualizuj ClusterMap albo odłącz telefon |
| MIBDash przestał działać po nieudanym starcie MMI | zadziałał bezpiecznik startu: GEM → MIBDash\_opcje → 3, potem reset MMI |
| brak sieci MIBDash-OBD-XXXX | moduł ma zapisaną sieć MMI – wyjmij i włóż moduł 3 razy, za każdym razem przed upływem 10 s |
| aktualizacja modułu: „nie jest połączony” | moduł musi być połączony z MMI (Status) i nie może trwać odczyt błędów; wypnij i wepnij moduł do gniazda OBD i sprawdź, czy na liczniku wyświetlają się dane na żywo, potem spróbuj ponownie |

## Release notes (EN)

MIBDash 1.0 adds its own menu to the NAV tab of the instrument cluster in an Audi A6 C7 with the factory MMI: engine and DPF data, trip statistics, acceleration timing, fault reading and clearing, and a VU meter on the Media screen. A small MIBDash OBD module in the OBD port reads the car and sends the data to the MMI over Wi-Fi.

### Requirements

| Item | Requirement |
| --- | --- |
| MMI software | **MHI2\_ER\_AU57x\_K3663** (tested on K3663 and K3663\_1) – the installer refuses other versions and changes nothing |
| MMI update | on another version starting with MHI2\_ER\_AU57x: an update to K3663 is available – contact the author |
| Module | MIBDash OBD in the OBD port – without it the menu works, values show "--" To buy the module, contact the author. |
| SD card | for installing and for saving logs (a USB stick works too) |

### What's in 1.0

- **Cluster menu** on the NAV tab: opens by itself when the cluster switches to NAV (autostart) or with a click of the roller; holding the roller goes back to the map.
- **Street name while the menu is open:** the cluster does not show the street name or road number; it comes back when the menu closes. Can be switched off in GEM.
- **Data pages:** engine (oil and coolant temperature, gearbox oil, boost, rpm, air temperature before and after the intercooler, voltage), DPF (soot calculated and measured, distance and time since regeneration, load, regeneration state, differential pressure, temperatures before and after the filter), trip statistics. More data will come in future versions.
- **DPF regeneration warning** in the cluster: "Do not switch off" during it and "Regeneration finished" after.
- **Performance:** 0–100 km/h, 60–120 km/h and 200 m timing with records.
- **Faults:** read and clear in engine, gearbox, ABS, airbag and gateway control units (clearing only when the car stands).
- **VU meter** on the Media "Now playing" screen: 10 bars from bass to treble, under the track title.
- **Settings:** accent colour, skin, language (Polski / English).
- **Easter egg:** a game of Tetris is hidden in the menu – it works only while the car stands.
- **Engines:** 3.0 TDI, 3.0 BiTDI and 2.0 TDI (on 2.0 TDI part of the data comes from manufacturer data, DPF load is estimated). You can choose the engine in GEM → MIBDash → MIBDash\_auto; without a choice the module recognises it by itself. Petrol engines are planned for future versions.
- **MIBDash OBD module:** updated from the MMI (SD card + GEM); sleeps after the MMI switches off so the battery is not drained.

### Known limitations

- **ClusterMap (phone map in the cluster):** the MIBDash menu also opens while the phone's map is on the NAV tab, provided ClusterMap is version 1.2.18 or newer. The map comes back when the menu closes. With an older ClusterMap the menu does not open while the phone's map is shown.
- **VU meter** works with Bluetooth music only; with USB, SD and radio the bars stay at zero. Support for all audio sources is planned for future versions.
- **Street name box:** the cluster draws it itself, so a half-transparent box (without the street name) stays at the bottom while the menu is open.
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

    After the restart GEM → MIBDash → Status should show "MIBDash 1.0" and, with the module connected, "MIBDash OBD: 1.0".

    <img src="docs/img/instalacja/13_gem_status.jpg" width="380" alt="13_gem_status">

9. After the restart check `install_result.txt` on the SD card. The installer also saves a copy of the original files in the `MIBDash_backup` folder – keep it.

On any MMI version other than K3663 or K3663\_1 the installer stops and changes nothing.

**Language:** to get the green menu (GEM), the messages and the cluster menu in English, create an empty file `EN.txt` in the `MIBDash` folder on the card before installing (`PL.txt` switches back to Polish). By default the package contains neither file and installs in Polish. A reinstall without the file keeps the language chosen before. Restart the MMI after changing the language. The cluster menu's language can also be changed in its Settings, but that does not change the GEM language (reinstall with EN.txt or PL.txt for that).

### 2. Connecting the MIBDash OBD module (first time)

1. Turn on the MMI Wi-Fi hotspot (Settings → Wi-Fi hotspot).
2. Plug the module into the OBD port and switch the ignition on. On its first start, or with no saved network, it opens its own network MIBDash-OBD-XXXX.
3. On your phone, connect to the open network **MIBDash-OBD-XXXX** (no password) and open **mibdashobd.local** in the browser.
4. Choose the MMI hotspot from the list, enter its password and press **Save and connect** (Zapisz i połącz). The module restarts and connects to the MMI by itself from now on.
5. To make the module forget the saved network, unplug it from the OBD port and plug it back in 3 times in a row, each time within 10 seconds.

The module goes to sleep about a minute after the MMI and the engine are switched off (never in the first 2 minutes after plugging in). While asleep it checks every 30 s whether the MMI is on, so it wakes up at most about 30 s after the MMI starts (after more than 3 days parked, or with a low battery voltage, it checks less often, every 2 minutes). There is no need to unplug it overnight.

### 3. Controls

<img src="docs/img/instalacja/14_licznik_silnik.jpg" width="560" alt="MIBDash menu on the cluster – Engine page">

| Action | Effect |
| --- | --- |
| Click the roller on the NAV tab | opens the MIBDash menu |
| Turn the roller | moves between pages / items |
| Click the roller in the menu | selects / enters |
| Hold the roller | closes the menu and returns to the map |
| Switching the cluster to NAV | opens the menu automatically (autostart, can be switched off) |

### 4. Options in GEM

Open the green engineering menu (GEM): hold the **lower-left button** next to the knob and **BACK** together for a few seconds, then choose **mibdash**.

| Screen (installed with EN.txt) | Options |
| --- | --- |
| MIBDash | 1. Status · 2./3. cluster menu on / off · 4. save logs to the SD card |
| MIBDash\_car | 1. show the car settings · 2./3. automatic / manual gearbox · 4./5. diesel / petrol engine · 6./7. 3.0 TDI / 2.0 TDI · 8. 3.0 BiTDI |
| MIBDash\_options | 1./2. track change with the roller (Media tab) on / off · 3. re-enable after a failed start · 4. update MIBDash OBD · 5./6. menu autostart on / off · 7./8. VU meter on / off · 9./10. street name with the menu: hide / show |
| MIBDash\_uninstall | step 1, then step 2 within 60 s |

**Updating the module:** after installing a new version from the card, choose MIBDash\_options → 4 (also while driving); the module gets the new program over Wi-Fi in a few seconds. Not needed on the first install – the module already has the current program. The easiest check is MIBDash → 1. Status: when a newer module version is available, it says so there.

### 5. Logs

If something does not work, insert the SD card and use **Save logs** in GEM. A `MIBDash_logs` folder with the MMI and module logs appears on the card – send it to the author together with a short description of what happened.

### 6. Uninstalling

1. In GEM choose **uninstall – step 1** (arm).
2. Within 60 seconds choose **uninstall – step 2** (confirm). The MMI restores the original files and restarts.

If GEM is not available, create an empty `UNINSTALL.txt` file in the MIBDash folder on the SD card and run the update as in section 1 (delete the file from the card afterwards).

### 7. Troubleshooting

| Problem | What to do |
| --- | --- |
| Values show "--" | wait up to a minute after starting the engine; if that does not help, restart the MMI (MENU + knob + upper-right button); if it still shows "--", save the logs in GEM (MIBDash → 4) and send them to the author |
| Menu does not open on NAV | check autostart in GEM (5); a phone map on the NAV tab blocks the menu with ClusterMap older than 1.2.18 – update ClusterMap |
| MIBDash disappeared after an MMI restart | the start-up fuse switched it off – use GEM option 3 |
| VU meter does not move | works with Bluetooth music only; check GEM option 7 |
| Module does not connect after changing the hotspot password | unplug and replug the module 3 times, each within 10 s, then set up the network again (section 2) |
| DPF load marked "est." | normal on 2.0 TDI; it becomes accurate after the first regeneration |
| Module update: "not connected" | the module must be connected to the MMI and no fault reading may be running; unplug and replug the module in the OBD port, check that live data shows in the cluster, then try again |
