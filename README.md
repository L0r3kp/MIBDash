# MIBDash

**Ukryte dane Twojego auta – prosto na liczniku.**

Dane silnika na żywo, stan filtra DPF, odczyt błędów i pomiar osiągów na wirtualnym liczniku aut z systemem MIB2 (Audi A6/A7 C7). Mały moduł ESP32 w gnieździe OBD + menu obsługiwane rolką w kierownicy – bez dodatkowych ekranów, kabli przez kabinę i aplikacji w telefonie.

> 🇬🇧 [English summary below](#english)

> ⚠️ **Projekt w fazie testów.** Gotowy instalator i paczki do pobrania pojawią się w zakładce [Releases](../../releases) po zakończeniu testów.

---

## Co potrafi

| | |
|---|---|
| **Parametry na żywo** | olej silnika, płyn chłodzący, olej skrzyni, doładowanie, obroty, prędkość, napięcie akumulatora |
| **DPF** | sadza obliczona i zmierzona, zapełnienie, różnica ciśnień, temperatury przed i za filtrem, km od ostatniego wypalania, rozróżnienie wypalania aktywnego i pasywnego |
| **Ostrzeżenie „NIE GAŚ SILNIKA”** | gdy trwa aktywne wypalanie DPF, a auto stoi |
| **Statystyki przejazdu** | prędkość, doładowanie i obroty maks., dystans, czas, średnie spalanie, zużyte paliwo, maks. temperatury olejów, czas wypalania DPF |
| **Osiągi** | 0–100 km/h, 60–120 km/h i 200 m ze startu zatrzymanego, rekordy z możliwością kasowania |
| **Odczyt błędów** | silnik, skrzynia, ABS/ESP, poduszki, bramka – z opisem kodu; kasowanie tylko na postoju |
| **Muzyka przez Bluetooth** | rolka w kierownicy zmienia utwór na zakładce Media licznika – bez żadnych ustawień w telefonie |

Wszystko obsługujesz rolką w kierownicy: **przytrzymanie** na zakładce NAV otwiera menu, **obrót** przełącza karty, **kliknięcie** zatwierdza, przycisk **☰** cofa.

<p align="center">
  <img src="docs/img/dpf_silnik.png" width="800" alt="Ekrany DPF i parametrów silnika">
  <br>
  <img src="docs/img/osiagi_statystyki.png" width="800" alt="Ekrany osiągów i statystyk">
  <br><sub>Podgląd ekranów (wizualizacja)</sub>
</p>

---

## Wymagania

| | Przetestowane | Do sprawdzenia przez testerów |
|---|---|---|
| **Auto** | Audi A6 C7 FL 2015 | A7 C7, A6 C7 przedlift |
| **MMI** | MHI2_ER_AU57x, oprogramowanie K3663 | inne wersje MHI2 |
| **Silnik** | 3.0 TDI CRTD | 2.0 TDI, silniki benzynowe |
| **Skrzynia** | S tronic 0B5 | skrzynia manualna, inne automaty |

Potrzebne części do modułu OBD:
- ESP32-C3 (np. SuperMini),
- transceiver CAN SN65HVD230,
- wtyk OBD-II,
- przetwornica 12 V → 5 V (np. MP1584) z zabezpieczeniami.

Schemat podłączenia i pełna instrukcja pojawią się w dokumentacji przed pierwszym wydaniem.

---

## Jak to działa

```
 Auto (CAN, gniazdo OBD)
          │
   [ moduł ESP32 + CAN ]  ── odczytuje parametry przez OBD-II / UDS
          │  Wi-Fi (hotspot MMI)
          ▼
   [ MMI – MIBDash ]      ── rysuje ekrany i obsługuje rolkę w kierownicy
          │
          ▼
   [ wirtualny licznik, zakładka NAV ]
```

Moduł tylko **czyta** dane ze sterowników (oraz kasuje błędy na wyraźne polecenie, wyłącznie na postoju). Niczego nie programuje i nie zmienia w sterownikach.

---

## Instalacja

Będzie gotowa po zakończeniu testów:
1. **MMI** – z karty SD przez menu aktualizacji (Red Engineering Menu → Update), z możliwością odinstalowania w menu GEM.
2. **Moduł ESP32** – program dla Windows wgrywa oprogramowanie przez USB; kolejne aktualizacje bez kabla, z karty SD przez MMI.

---

## Zastrzeżenia

- Korzystasz na **własną odpowiedzialność**. Modyfikacja oprogramowania MMI i podłączanie urządzeń do gniazda OBD może wpłynąć na gwarancję i działanie auta.
- Projekt **nie jest powiązany z AUDI AG ani grupą Volkswagen**. Nazwy Audi, MMI, Virtual Cockpit i S tronic są znakami towarowymi ich właścicieli i służą tu wyłącznie do opisania zgodności.
- Kasowanie błędów usuwa je z pamięci sterowników – nie naprawia usterki.

---

## Podziękowania

MIBDash korzysta z pracy społeczności MIB2:
- [MacsInSpace/mib-cluster-map](https://github.com/MacsInSpace/mib-cluster-map) – wyświetlanie obrazu w oknie mapy licznika (GPLv3),
- [mib2-toolbox](https://github.com/jilleb/mib2-toolbox) i [M.I.B. – More Incredible Bash](https://github.com/Mr-MIBonk/M.I.B._More-Incredible-Bash) – narzędzia do MMI.

---

## Wesprzyj projekt

Jeśli MIBDash Ci się przydaje, możesz postawić kawę – datki idą na sprzęt testowy i czas na nowe funkcje.

<a href="https://cuplink.to/l0r3k"><img src="https://img.shields.io/badge/Postaw%20kaw%C4%99-buycoffee.to-orange?style=for-the-badge" alt="Postaw kawę"></a>

---

## Licencja

[GNU GPL v3](LICENSE) – możesz używać, zmieniać i rozpowszechniać projekt, pod warunkiem że zmienione wersje również udostępnisz na tej samej licencji.

---

<a id="english"></a>
## English

**MIBDash** shows live engine data, DPF status, fault codes and a performance timer on the virtual instrument cluster of MIB2 cars (Audi A6/A7 C7). A small ESP32 module in the OBD port reads the data and sends it over Wi-Fi to the MMI, which draws its own screens in the cluster's NAV window. Everything is controlled with the steering wheel roller. Bonus: the roller skips Bluetooth tracks on the cluster's Media tab, with no phone settings needed.

**Status:** in testing. Tested on Audi A6 C7 FL 2015, MMI MHI2_ER_AU57x K3663, 3.0 TDI CRTD, S tronic 0B5. The user interface is currently in Polish.

Use at your own risk. Not affiliated with AUDI AG or the Volkswagen Group. Licensed under [GPLv3](LICENSE).

If you find it useful, you can [buy me a coffee](https://cuplink.to/l0r3k).
