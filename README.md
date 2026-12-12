# MIBDash

**Ukryte dane Twojego auta – prosto na liczniku.**

Dane silnika na żywo, stan filtra DPF, temperatura oleju skrzyni, odczyt błędów i pomiar osiągów na wirtualnym kokpicie Audi A6/A7 C7 FL z fabrycznym MMI. Moduł **MIBDash OBD** w gnieździe OBD + menu obsługiwane rolką w kierownicy – bez dodatkowych ekranów, kabli przez kabinę i aplikacji w telefonie.

> 🇬🇧 [English summary below](#english)

📥 **Pobierz:** [Releases](../../releases) · 📖 **Instrukcja (PL/EN):** [INSTRUKCJA.md](INSTRUKCJA.md)

---

## Co potrafi

| | |
|---|---|
| **Parametry na żywo** | olej silnika, płyn chłodzący, olej skrzyni, doładowanie, obroty, temperatura powietrza przed i za intercoolerem, napięcie |
| **DPF** | sadza obliczona i zmierzona, zapełnienie, różnica ciśnień, temperatury przed i za filtrem, dystans i czas od wypalania, wypalanie aktywne / pasywne |
| **Ostrzeżenie o wypalaniu** | „Nie gaś silnika” w trakcie, „Wypalanie zakończone” po |
| **Statystyki przejazdu** | dystans, czas, średnie spalanie, zużyte paliwo, maksima doładowania, obrotów i temperatur |
| **Osiągi** | 0–100 km/h, 60–120 km/h i 200 m, z rekordami |
| **Błędy** | odczyt i kasowanie: silnik, skrzynia, ABS/ESP, poduszki, bramka (kasowanie tylko na postoju) |
| **Media** | VU-metr na ekranie „Teraz odtwarzane”, zmiana utworu Bluetooth rolką na zakładce Media |
| **Język** | polski albo angielski |

Obsługa rolką w kierownicy: menu otwiera się samo po przejściu licznika na zakładkę NAV (albo kliknięciem rolki), **obrót** przełącza karty, **kliknięcie** zatwierdza, **przytrzymanie** wraca do mapy.

<p align="center">
  <img src="docs/img/dpf_silnik.png" width="800" alt="Ekrany DPF i parametrów silnika">
  <br>
  <img src="docs/img/osiagi_statystyki.png" width="800" alt="Ekrany osiągów i statystyk">
  <br><sub>Podgląd ekranów (wizualizacja)</sub>
</p>

---

## Wymagania

| | |
|---|---|
| **Auto** | Audi A6/A7 C7 FL |
| **MMI** | **MHI2_ER_AU57x_K3663** (sprawdzone na K3663 i K3663_1) – na innych wersjach instalator niczego nie zmienia |
| **Moduł** | **MIBDash OBD** – w celu zakupu skontaktuj się z autorem |
| **Nośnik** | karta SD albo pendrive (FAT32) |
| **ClusterMap** (opcjonalnie) | 1.2.18+, jeśli używasz mapy z telefonu na liczniku |

Przetestowane silniki: 3.0 TDI, 3.0 BiTDI, 2.0 TDI (diesel). Skrzynie: S tronic DL501, ZF 8HP, manualna. Silniki benzynowe – w planach.

---

## Jak to działa

```
 Auto (CAN, gniazdo OBD)
          │
   [ moduł MIBDash OBD ]  ── odczytuje parametry przez OBD-II / UDS
          │  Wi-Fi (hotspot MMI)
          ▼
   [ MMI – MIBDash ]      ── rysuje ekrany i obsługuje rolkę w kierownicy
          │
          ▼
   [ wirtualny kokpit, zakładka NAV ]
```

Moduł tylko **czyta** dane ze sterowników (kody błędów kasuje wyłącznie na Twoje polecenie i tylko na postoju). Niczego w aucie nie programuje. Aktualizuje się z poziomu MMI (zielone menu), także w czasie jazdy.

---

## Instalacja (skrót)

1. Pobierz `MIBDash_<wersja>.zip` z [Releases](../../releases) i rozpakuj na kartę SD albo pendrive (FAT32) – w głównym folderze mają być `metainfo2.txt` i folder `MIBDash`.
2. Zapłon włączony, karta do gniazda SD1 (pendrive do USB).
3. Czerwone menu (REM): przytrzymaj lewy górny przycisk przy pokrętle + BACK → Aktualizacja oprogramowania → Update → karta SD 1 (albo USB) → MIBDash → Kontynuuj.
4. Po uruchomieniu MMI zrób reset: MENU + środkowe pokrętło + prawy górny przycisk.
5. Połącz moduł z hotspotem MMI (sieć MIBDash-OBD-XXXX, strona mibdashobd.local).

Pełna instrukcja, ustawienia w zielonym menu (GEM), odinstalowanie i rozwiązywanie problemów: **[INSTRUKCJA.md](INSTRUKCJA.md)**.

---

## Zastrzeżenia

- Korzystasz na **własną odpowiedzialność**. Modyfikacja oprogramowania MMI i podłączanie urządzeń do gniazda OBD może wpłynąć na gwarancję i działanie auta.
- Projekt **nie jest powiązany z AUDI AG, grupą Volkswagen ani Harman**. Nazwy Audi, MMI, Virtual Cockpit i S tronic są znakami towarowymi ich właścicieli i służą tu wyłącznie do opisania zgodności.
- Kasowanie błędów usuwa je z pamięci sterowników – nie naprawia usterki.

---

## Podziękowania

MIBDash korzysta z pracy społeczności MIB2:
- [MacsInSpace/mib-cluster-map](https://github.com/MacsInSpace/mib-cluster-map) – wyświetlanie obrazu w oknie mapy licznika (GPLv3),
- [MQB Coding MIB2 Toolbox](https://github.com/jilleb/mib2-toolbox) – podpisany nagłówek `metainfo2.txt`, dzięki któremu instalacja z karty działa na fabrycznym oprogramowaniu (MIT),
- [M.I.B. – More Incredible Bash](https://github.com/Mr-MIBonk/M.I.B._More-Incredible-Bash) – narzędzia, z których korzystano przy pracach nad projektem.

---

## Wesprzyj projekt

Jeśli MIBDash Ci się przydaje, możesz postawić kawę – datki idą na sprzęt testowy i czas na nowe funkcje.

<a href="https://cuplink.to/l0r3k"><img src="https://img.shields.io/badge/Postaw%20kaw%C4%99-buycoffee.to-orange?style=for-the-badge" alt="Postaw kawę"></a>

---

## Licencja

[GNU GPL v3](LICENSE) – część MMI. Elementy zewnętrzne i ich licencje: [THIRD_PARTY.md](THIRD_PARTY.md).

---

<a id="english"></a>
## English

**MIBDash** shows live engine data, DPF status, gearbox oil temperature, fault codes and a performance timer on the virtual cockpit of the Audi A6/A7 C7 FL with the factory MMI. The **MIBDash OBD** module in the OBD port reads the car and sends the data over Wi-Fi to the MMI, which draws its own screens in the cluster's NAV tab. Everything is controlled with the steering wheel roller. Bonus: a VU meter on the Media screen and Bluetooth track skipping with the roller.

- **Download:** [Releases](../../releases) · **Manual (PL/EN):** [INSTRUKCJA.md](INSTRUKCJA.md)
- **Requirements:** MMI **MHI2_ER_AU57x_K3663** (K3663 or K3663_1) · **MIBDash OBD** module (contact the author) · SD card or USB stick (FAT32) · optionally ClusterMap 1.2.18+
- **Tested:** 3.0 TDI, 3.0 BiTDI, 2.0 TDI (diesel); S tronic DL501, ZF 8HP and manual gearboxes. Polish and English user interface.

Use at your own risk. Not affiliated with AUDI AG, the Volkswagen Group or Harman. Licensed under [GPLv3](LICENSE).

If you find it useful, you can [buy me a coffee](https://cuplink.to/l0r3k).
