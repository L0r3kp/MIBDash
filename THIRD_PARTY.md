# Elementy zewnętrzne / Third-party components

| Element | Skąd | Licencja | W repozytorium |
|---|---|---|---|
| `stream-player` – odtwarzacz obrazu na licznik | [MIB Cluster Map](https://github.com/MacsInSpace/mib-cluster-map) v1.2.4, bez zmian | GPLv3 | nie – plik binarny z wydania v1.2.4 (`assets/`) |
| `libdmdt_flush.so` | zbudowany z `dmdt_flush/dmdt_flush.c` z MIB Cluster Map | GPLv3 | nie (`assets/`) |
| nagłówek `metainfo2_signed_header.bin` | [MQB Coding MIB2 Toolbox](https://github.com/jilleb/mib2-toolbox) | MIT (`installer/sd/mib2-toolbox.LICENSE.txt`) | tak |
| schemat instalacji z karty SD (`finalScript.sh`, `update_run.sh`, `make_metainfo.py`) | na wzór MIB Cluster Map | GPLv3 | tak (własna wersja) |
| czcionka w `font.bin` | [Inter](https://rsms.me/inter/) (Rasmus Andersson) | SIL Open Font License 1.1 | nie – `font.bin` generuje `mmi/gen/gen_p4.py` |
| `mmi/stubs/` | własne, puste odpowiedniki klas MMI tylko do kompilacji (nie trafiają do paczki) | GPLv3 | tak |

Nazwy Audi, MMI, Virtual Cockpit i S tronic są znakami towarowymi ich właścicieli. Projekt nie jest powiązany z AUDI AG ani grupą Volkswagen.
