#!/bin/sh
# MIBDash @VERSION@ - install, update, uninstall and options on the MMI.
# Kept on the unit as /mnt/persist/mibdash/mibdash.sh. The SD card installer
# (REM > Update > SD) and the green menu (GEM > MIBDash) run it.
#
#   mibdash.sh install <files dir> [backup dir]   install or update (from the SD card)
#   mibdash.sh check <files dir>                  compatibility check only, nothing changed
#   mibdash.sh uninstall                          remove everything, restore the original state
#   mibdash.sh uninstall-arm / uninstall-now      the same in two steps (GEM: confirm, then do it within 60 s)
#   mibdash.sh status                             what is installed
#   mibdash.sh menu-on | menu-off                 the menu on the cluster
#   mibdash.sh bt-roller-on | bt-roller-off       track change with the roller (cluster Media tab)
#   mibdash.sh car-auto | car-manual | car-diesel | car-petrol | car-30tdi | car-20tdi | car-show
#   mibdash.sh savelogs [dir]                     logs to the SD card (MIBDash_logs) or to dir
#   mibdash.sh esp-update                         send the ESP32 program from the last SD install (car standing)
#   mibdash.sh arm                                start again after the boot guard switched MIBDash off
#
# Safety:
# - nothing changes unless every check passed (firmware, lsd.sh as expected,
#   files complete, free space); lsd.sh gets exactly 3 lines, checked before
#   it is written, and the original is kept (on the unit and on the card);
# - boot guard: two HMI starts in a row that do not reach 2 minutes with
#   MIBDash -> the HMI starts without it until "arm" (or a new install).
PATH=/proc/boot:/bin:/usr/bin:/usr/sbin:/sbin:/mnt/app/armle/bin:/mnt/app/armle/sbin:/mnt/app/armle/usr/bin:/mnt/app/armle/usr/sbin:$PATH
export PATH

VERSION="@VERSION@"
TRAIN_OK="MHI2_ER_AU57x_K3663"
LSD_DIR=${MIBDASH_LSD_DIR:-/mnt/app/eso/hmi/lsd}
LSD=$LSD_DIR/lsd.sh
LSD_BACKUP=$LSD_DIR/lsd.sh.before_MIBDash
# working copy in RAM: /mnt/app is read-only until the real write
NEW=${MIBDASH_TMP:-/tmp}/mibdash_lsd.new
JAR=$LSD_DIR/jars/MIBDash.jar
ENGDEFS=${MIBDASH_ENGDEFS:-/mnt/app/eso/hmi/engdefs}
ESD=$ENGDEFS/mibdash.esd
PERSIST=${MIBDASH_PERSIST:-/mnt/persist}
HOME_DIR=$PERSIST/mibdash
MOUNT=${MIBDASH_MOUNT:-mount}
VERSION_FILES=${MIBDASH_VERSION_FILES:-"/net/rcc/dev/shmem/version.txt /dev/shmem/version.txt"}
TAG='#MIBDASH'
OLD_TAG='#CMPROBE'
JXE_LINE='BOOTCLASSPATH="$BOOTCLASSPATH:$LSD_DIR/lsd.jxe"'
# files copied to $HOME_DIR (the jar goes to $JAR)
FILES="mibdash.sh menu.sh need.txt skin0.yuv.gz skin1.yuv.gz skin2.yuv.gz font.bin dtc.txt gal_dualscreen.conf stream-player.NOTICE.txt stream-player.LICENSE.txt"
GEM_SCRIPTS="esp_update status menu_on menu_off savelogs car_auto car_manual car_diesel car_petrol car_30tdi car_20tdi car_show bt_on bt_off test_menu diag arm uninstall_arm uninstall_now"
# kept across updates, and taken over from the test versions (ClusterMap P2-P6)
KEEP="settings.txt perf.txt trip.txt last.txt tetris_best.txt bt_roller.off menu.off car.txt"
OLD_DIR=$PERSIST/cmmenu
OLD_JAR=$LSD_DIR/jars/ClusterMapProbe.jar

say() { echo "MIBDash: $*"; }
fail() { echo "MIBDash: BLAD / ERROR: $*"; echo "MIBDASH_FAILED"; exit 1; }
lines() { n=$(wc -l < "$1"); echo $((n + 0)); }
count() { n=$(grep -c -F "$1" "$2" 2>/dev/null); echo $((n + 0)); }
size_of() { ls -ln "$1" 2>/dev/null | awk '{ print $5 }'; }
rw() { $MOUNT -uw /mnt/app || fail "/mnt/app nie daje sie zapisac (cannot make /mnt/app writable)"; }
ro() { $MOUNT -ur /mnt/app 2>/dev/null; }

train() {
    for f in $VERSION_FILES; do
        if [ -r "$f" ]; then
            grep "Current train" "$f" | sed 's/.*= *//; s/["'"'"']//g; s/\r//' | sed -n 1p
            return 0
        fi
    done
    echo unknown
}

# Free KB: the number before the "nn%" column of the last line (QNX and other df formats).
free_kb() {
    df -k "$1" 2>/dev/null | awk '{ for (i = 2; i <= NF; i++) if ($i ~ /^[0-9]+%$/ && $(i - 1) ~ /^[0-9]+$/) v = $(i - 1) } END { if (v != "") print v }'
}

# Same text, line by line (this unit has no cmp).
same_file() {
    awk 'NR == FNR { a[FNR] = $0; n = FNR; next } a[FNR] != $0 { bad = 1 } END { exit (bad || FNR != n) }' "$1" "$2"
}

# A file as one line (no tr on this unit).
one_line() {
    awk '{ printf "%s ", $0 }' "$1" 2>/dev/null
}

# The 3 lines in lsd.sh, after the lsd.jxe line.
make_lsd() {
    grep -v -F "$OLD_TAG" "$LSD" | grep -v -F "$TAG" | awk -v tag="$TAG" -v jxe="$JXE_LINE" -v d="$HOME_DIR" '
        { print }
        $0 == jxe {
            print "MIBDASH_JAR=/eso/hmi/lsd/jars/MIBDash.jar " tag
            print "if [ -f " d "/starting ]; then rm -f " d "/starting; if [ -f " d "/fail1 ]; then : > " d "/disabled; else : > " d "/fail1; fi; fi " tag
            print "if [ -f $MIBDASH_JAR ] && [ ! -f " d "/disabled ]; then : > " d "/starting; BOOTCLASSPATH=\"$BOOTCLASSPATH:$MIBDASH_JAR\"; fi " tag
        }' > "$NEW" || fail "awk"
    base=$(grep -v -F "$OLD_TAG" "$LSD" | grep -v -F "$TAG" | wc -l)
    new=$(lines "$NEW")
    [ "$new" -eq $((base + 3)) ] || fail "nowy lsd.sh ma $new linii zamiast $((base + 3)); nic nie zmieniono"
    [ "$(count "$TAG" "$NEW")" -eq 3 ] || fail "kontrola nowego lsd.sh (znaczniki); nic nie zmieniono"
    grep -v -F "$TAG" "$NEW" > "$NEW.chk"
    grep -v -F "$OLD_TAG" "$LSD" | grep -v -F "$TAG" > "$NEW.orig"
    same_file "$NEW.chk" "$NEW.orig" || { rm -f "$NEW.chk" "$NEW.orig"; fail "nowy lsd.sh rozni sie poza 3 liniami; nic nie zmieniono"; }
    rm -f "$NEW.chk" "$NEW.orig"
    sh -n "$NEW" || fail "blad skladni w nowym lsd.sh; nic nie zmieniono"
}

# All checks; nothing is changed. $1 = files dir.
do_check() {
    SRC=$1
    [ -d "$SRC" ] || fail "brak folderu z plikami: $SRC"
    t=$(train)
    say "wersja MIBDash: $VERSION"
    say "oprogramowanie MMI: $t"
    case "$t" in
        *"$TRAIN_OK"*) say "zgodnosc: OK ($TRAIN_OK)" ;;
        *) if [ -n "$MIBDASH_ANY_TRAIN" ]; then say "UWAGA: niesprawdzone oprogramowanie, instalacja na zyczenie (plik NIESPRAWDZONE.txt)"
           else
               echo "NIESPRAWDZONE OPROGRAMOWANIE: MIBDash jest sprawdzony na $TRAIN_OK. Nic nie zainstalowano."
               echo "Diagnostyka zgodnosci (tylko odczyt, nic nie zmienia):"
               do_diag "$SRC" "$2"
               echo "MIBDASH_NOT_SUPPORTED"; exit 2
           fi ;;
    esac
    [ -f "$LSD" ] || fail "nie ma $LSD"
    [ "$(count "$JXE_LINE" "$LSD")" -eq 1 ] || fail "lsd.sh nie wyglada jak oryginalny (linia lsd.jxe); nic nie zmieniono"
    [ "$(grep -c '/ifs/jre/bin/j9' "$LSD")" -ge 1 ] || fail "lsd.sh: brak linii startu j9; nic nie zmieniono"
    [ -d "$LSD_DIR/jars" ] || fail "brak folderu $LSD_DIR/jars"
    [ -d "$ENGDEFS" ] || say "uwaga: brak $ENGDEFS (ekran GEM nie zostanie dodany)"
    # every file there, with the size from the list made when the package was built
    [ -f "$SRC/files.txt" ] || fail "paczka niekompletna (brak files.txt) - rozpakuj zip jeszcze raz"
    bad=0
    while read name want; do
        [ -n "$name" ] || continue
        got=$(size_of "$SRC/$name")
        if [ "$got" != "$want" ]; then echo "  zly lub brak pliku: $name (jest ${got:-brak}, ma byc $want)"; bad=1; fi
    done < "$SRC/files.txt"
    [ $bad = 0 ] || fail "pliki na karcie sa niekompletne lub uszkodzone - skopiuj paczke jeszcze raz"
    say "pliki na karcie: OK"
    need=$(awk '{ s += $2 } END { print int(s / 1024) + 200 }' "$SRC/files.txt")
    f=$(free_kb "$PERSIST")
    if [ -n "$f" ]; then
        [ "$f" -ge "$need" ] || fail "za malo miejsca w $PERSIST: $f KB wolne, potrzeba $need KB"
        say "miejsce w $PERSIST: $f KB wolne (potrzeba $need KB)"
    else
        say "uwaga: nie sprawdzono wolnego miejsca w $PERSIST"
    fi
    f=$(free_kb /mnt/app)
    if [ -n "$f" ]; then
        [ "$f" -ge 300 ] || fail "za malo miejsca w /mnt/app: $f KB"
    fi
    make_lsd
    rm -f "$NEW"
    if [ "$(count "$OLD_TAG" "$LSD")" -gt 0 ]; then say "znaleziono wersje testowa (ClusterMapProbe) - zostanie zastapiona"; fi
    if [ "$(count "$TAG" "$LSD")" -eq 3 ]; then say "MIBDash juz zainstalowany - bedzie aktualizacja (ustawienia zostaja)"; fi
    say "KONTROLA OK"
}

# beta2: read-only compatibility report for an unchecked MMI software.
# $1 = package files, $2 = folder on the card (optional). Changes nothing.
do_diag() {
    DS=$1; DD=$2
    ok=1
    if [ -f "$LSD" ]; then
        if [ "$(count "$JXE_LINE" "$LSD")" -eq 1 ]; then echo "  lsd.sh: linia lsd.jxe OK"; else echo "  lsd.sh: INNY niz znany (linia lsd.jxe)"; ok=0; fi
        if [ "$(grep -c '/ifs/jre/bin/j9' "$LSD")" -ge 1 ]; then echo "  lsd.sh: start j9 OK"; else echo "  lsd.sh: BRAK linii startu j9"; ok=0; fi
    else
        echo "  BRAK $LSD"; ok=0
    fi
    [ -d "$LSD_DIR/jars" ] && echo "  folder jars: OK" || { echo "  BRAK folderu $LSD_DIR/jars"; ok=0; }
    [ -d "$ENGDEFS" ] && echo "  GEM (engdefs): OK" || echo "  GEM (engdefs): brak - bez ekranu w GEM"
    # classes MIBDash.jar uses: names are stored as plain text in jars and lsd.jxe
    HMI=$(ls "$LSD_DIR"/*.jxe "$LSD_DIR"/jars/*.jar 2>/dev/null)
    miss=0
    if [ -f "$DS/need.txt" ]; then
        while read kind name; do
            case "$kind" in
                class)
                    dotted=$(echo "$name" | sed 's#/#.#g')
                    if [ -n "$HMI" ] && grep -q -F "$name" $HMI 2>/dev/null; then :; else echo "  brak klasy HMI: $dotted"; miss=1; fi ;;
                lib)
                    found=
                    for d in /proc/boot /lib /usr/lib /mnt/app/root/lib-target /eso/lib /mnt/app/usr/lib /mnt/app/armle/lib /mnt/app/armle/lib/dll /mnt/app/armle/usr/lib; do
                        [ -e "$d/$name" ] && { found=$d; break; }
                    done
                    [ -n "$found" ] || { echo "  brak biblioteki: $name"; miss=1; } ;;
            esac
        done < "$DS/need.txt"
        [ $miss = 0 ] && echo "  klasy HMI i biblioteki odtwarzacza: wszystkie sa" || ok=0
    fi
    f=$(free_kb "$PERSIST"); echo "  wolne w $PERSIST: ${f:-?} KB"
    if [ $ok = 1 ]; then echo "WYNIK: wymagania spelnione - prawdopodobnie da sie zainstalowac (do potwierdzenia przez autora)"
    else echo "WYNIK: brakuje czegos z listy powyzej - instalacja niemozliwa bez zmian w MIBDash"; fi
    if [ -n "$DD" ] && mkdir -p "$DD/diagnostyka" 2>/dev/null; then
        G=$DD/diagnostyka
        for v in $VERSION_FILES; do
            [ -r "$v" ] && { sed 's/W[A-Z0-9]\{16\}/<VIN>/g; s/[0-9]\{15\}/<IMSI>/g' "$v" > "$G/version.txt"; break; }
        done
        [ -f "$LSD" ] && cp "$LSD" "$G/lsd.sh"
        ls -l "$LSD_DIR" "$LSD_DIR/jars" "$ENGDEFS" > "$G/pliki.txt" 2>&1
        ls -l /mnt/app/eso/hmi /mnt/app/eso/bin/apps /net/mmx/mnt/app/eso/hmi >> "$G/pliki.txt" 2>&1
        df -k "$PERSIST" /mnt/app > "$G/df.txt" 2>&1
        sync
        echo "  szczegoly na karcie: $G (przeslij autorowi caly folder)"
    fi
}

# Copy of what changes, before anything changes. $1 = dir on the card.
do_backup() {
    B=$1
    [ -n "$B" ] || return 0
    mkdir -p "$B" || { say "uwaga: nie da sie zapisac kopii na karcie ($B)"; return 0; }
    cp -p "$LSD" "$B/lsd.sh" && say "kopia lsd.sh: $B/lsd.sh"
    [ -f "$LSD_BACKUP" ] && cp -p "$LSD_BACKUP" "$B/lsd.sh.before_MIBDash"
    ls -l "$LSD_DIR" "$LSD_DIR/jars" "$ENGDEFS" > "$B/files_before.txt" 2>&1
    for d in "$HOME_DIR" "$OLD_DIR"; do
        if [ -d "$d" ]; then
            mkdir -p "$B/persist_$(basename $d)"
            for f in "$d"/*; do [ -f "$f" ] && cp -p "$f" "$B/persist_$(basename $d)/"; done
        fi
    done
    for f in $VERSION_FILES; do [ -r "$f" ] && cp "$f" "$B/version.txt" && break; done
    df -k "$PERSIST" /mnt/app > "$B/df.txt" 2>&1
    sync
    say "kopia zapasowa na karcie: $B"
}

do_install() {
    SRC=$1
    do_check "$SRC" "$2"
    do_backup "$2"
    # 1. files in /mnt/persist/mibdash (settings kept; taken over from the test version)
    mkdir -p "$HOME_DIR/bin" "$HOME_DIR/lib" "$HOME_DIR/gem" || fail "nie da sie utworzyc $HOME_DIR"
    if [ -d "$OLD_DIR" ]; then
        for f in $KEEP; do
            [ -f "$OLD_DIR/$f" ] && [ ! -f "$HOME_DIR/$f" ] && cp -p "$OLD_DIR/$f" "$HOME_DIR/$f" && say "przeniesiono $f z wersji testowej"
        done
    fi
    for f in $FILES; do
        cp "$SRC/$f" "$HOME_DIR/$f.new" && mv -f "$HOME_DIR/$f.new" "$HOME_DIR/$f" || fail "kopiowanie $f"
    done
    if [ -f "$SRC/esp/firmware.bin" ]; then
        mkdir -p "$HOME_DIR/esp"
        for f in firmware.bin firmware.md5 version.txt; do cp "$SRC/esp/$f" "$HOME_DIR/esp/$f" || fail "kopiowanie esp/$f"; done
        rm -f "$HOME_DIR/esp/result.txt"
        say "nowy program ESP $(cat "$SRC/esp/version.txt") gotowy do wgrania (GEM > MIBDash > Opcje > Wgraj program do ESP)"
    fi
    rm -f "$HOME_DIR/bin/stream-player"
    cp "$SRC/stream-player" "$HOME_DIR/bin/stream-player" || fail "kopiowanie odtwarzacza (miejsce?)"
    cp "$SRC/libdmdt_flush.so" "$HOME_DIR/lib/libdmdt_flush.so" || fail "kopiowanie libdmdt_flush.so"
    chmod 755 "$HOME_DIR/mibdash.sh" "$HOME_DIR/menu.sh" "$HOME_DIR/bin/stream-player"
    for g in $GEM_SCRIPTS; do
        cmd=$(echo "$g" | sed 's/_/-/g')
        # no printf on this unit
        echo '#!/bin/sh' > "$HOME_DIR/gem/$g.sh"
        echo "sh $HOME_DIR/mibdash.sh $cmd" >> "$HOME_DIR/gem/$g.sh"
        chmod 755 "$HOME_DIR/gem/$g.sh"
    done
    echo "$VERSION" > "$HOME_DIR/version.txt"
    sync
    say "pliki w $HOME_DIR: OK"
    # 2. the jar and lsd.sh (/mnt/app)
    make_lsd
    rw
    trap 'rm -f "$NEW"; ro' 0
    [ -f "$LSD_BACKUP" ] || cp -p "$LSD" "$LSD_BACKUP" || fail "nie da sie zapisac kopii lsd.sh; nic nie zmieniono"
    # a new file, not an overwrite: a running HMI keeps the old jar open
    rm -f "$JAR"
    cp "$SRC/MIBDash.jar" "$JAR" || fail "kopiowanie MIBDash.jar; lsd.sh bez zmian"
    chmod 755 "$JAR"
    [ "$(size_of "$JAR")" = "$(size_of "$SRC/MIBDash.jar")" ] || { rm -f "$JAR"; fail "skopiowany MIBDash.jar sie rozni; lsd.sh bez zmian"; }
    if same_file "$NEW" "$LSD"; then
        say "lsd.sh: bez zmian (juz zawiera MIBDash)"
    else
        cp "$NEW" "$LSD" || { cp -p "$LSD_BACKUP" "$LSD"; fail "zapis lsd.sh - przywrocono oryginal"; }
        chmod 755 "$LSD"
        say "lsd.sh: dodano 3 linie MIBDash"
    fi
    rm -f "$OLD_JAR"
    # 3. the green menu screen (the SD update copies it too)
    if [ -f "$SRC/mibdash.esd" ] && [ -d "$ENGDEFS" ]; then
        cp "$SRC/mibdash.esd" "$ESD" && say "ekran GEM: $ESD"
    fi
    rm -f "$NEW"
    sync
    ro
    trap '' 0
    # 4. the test version's leftovers
    if [ -d "$OLD_DIR" ]; then rm -rf "$OLD_DIR"; say "usunieto wersje testowa ($OLD_DIR)"; fi
    rm -f "$PERSIST/cmprobe.sh" "$PERSIST/cmprobe_p2.jar" "$PERSIST/cmprobe.starting" "$PERSIST/cmprobe.fail1" "$PERSIST/cmprobe.disabled"
    rm -f "$HOME_DIR/starting" "$HOME_DIR/fail1" "$HOME_DIR/disabled"
    sync
    grep -n -F "$TAG" "$LSD"
    say "zainstalowano MIBDash $VERSION"
    echo "MIBDASH_INSTALL_OK"
}

do_uninstall() {
    [ -f "$LSD" ] || fail "nie ma $LSD"
    rw
    trap 'rm -f "$NEW"; ro' 0
    n=$(grep -c -e "$TAG" -e "$OLD_TAG" "$LSD")
    if [ "$n" -gt 0 ]; then
        grep -v -F "$TAG" "$LSD" | grep -v -F "$OLD_TAG" > "$NEW" || fail "grep"
        [ "$(lines "$NEW")" -eq $(($(lines "$LSD") - n)) ] || fail "zla liczba linii; nic nie zmieniono"
        [ "$(count "$JXE_LINE" "$NEW")" -eq 1 ] || fail "wynik nie wyglada jak oryginal; nic nie zmieniono"
        sh -n "$NEW" || fail "blad skladni; nic nie zmieniono"
        cp "$NEW" "$LSD" || fail "zapis lsd.sh; kopia: $LSD_BACKUP"
        chmod 755 "$LSD"
        say "lsd.sh: usunieto $n linii (oryginalny stan)"
    else
        say "lsd.sh: brak linii MIBDash"
    fi
    rm -f "$JAR" "$OLD_JAR" "$ESD" "$LSD_BACKUP" "$NEW"
    sync
    ro
    trap '' 0
    [ -x "$HOME_DIR/menu.sh" ] && sh "$HOME_DIR/menu.sh" hide
    rm -rf "$HOME_DIR" "$OLD_DIR"
    rm -f "$PERSIST/cmprobe.sh" "$PERSIST/cmprobe_p2.jar" "$PERSIST/cmprobe.starting" "$PERSIST/cmprobe.fail1" "$PERSIST/cmprobe.disabled" "$PERSIST/cmprobe.log" "$PERSIST/cmprobe.log.old"
    rm -f /tmp/mibdash.enable /tmp/mibdash.testmode /tmp/mibdash.uninstall
    sync
    say "odinstalowano. Zrestartuj MMI (MENU + srodkowe pokretlo + prawy gorny przycisk)."
    echo "MIBDASH_UNINSTALL_OK"
}

do_status() {
    echo "MIBDash $(cat "$HOME_DIR/version.txt" 2>/dev/null || echo '(brak)')  |  MMI: $(train)"
    if [ "$(count "$TAG" "$LSD")" -eq 3 ] && [ -f "$JAR" ]; then echo "zainstalowany: TAK"; else echo "zainstalowany: NIE (lub niepelny)"; fi
    [ -f "$HOME_DIR/disabled" ] && echo "WYLACZONY przez bezpiecznik startu ('Wlacz ponownie' w GEM)"
    [ -f "$HOME_DIR/fail1" ] && echo "bezpiecznik: jeden nieudany start"
    if [ -f "$HOME_DIR/menu.off" ]; then echo "menu na liczniku: WYLACZONE"; else echo "menu na liczniku: wlaczone"; fi
    if [ -f "$HOME_DIR/bt_roller.off" ]; then echo "zmiana utworu rolka: WYLACZONA"; else echo "zmiana utworu rolka: wlaczona"; fi
    echo "auto: $(one_line "$HOME_DIR/car.txt")(domyslnie 3.0 TDI, automat, diesel)"
    ev=$(cat /tmp/mibdash_espver.txt 2>/dev/null); nv=$(cat "$HOME_DIR/esp/version.txt" 2>/dev/null)
    echo "program ESP: ${ev:-nieznany (starszy niz 1.0 albo brak polaczenia)}  |  w MMI z karty: ${nv:-brak}"
    if [ -n "$nv" ] && [ "$ev" != "$nv" ]; then echo "  -> dostepna nowsza wersja ESP: GEM > MIBDash > Opcje > Wgraj program do ESP"; fi
    [ -f "$HOME_DIR/esp/result.txt" ] && echo "ostatnia aktualizacja ESP: $(cat "$HOME_DIR/esp/result.txt")"
    [ -x "$HOME_DIR/bin/stream-player" ] || echo "BRAK odtwarzacza: $HOME_DIR/bin/stream-player"
    [ -f /eso/lib/gal_dualscreen/gal_dualscreen.conf ] && echo "ClusterMap: zainstalowany (moze zostac)"
    if [ -f /tmp/mibdash.testmode ]; then echo "TRYB TESTOWY: menu wlaczone bez ESP (do restartu MMI)"
    elif [ -f /tmp/mibdash.enable ]; then echo "ESP: polaczony od startu"; else echo "ESP: brak polaczenia od startu"; fi
    echo "--- ostatnie wpisy ($HOME_DIR/probe.log)"
    tail -n 8 "$HOME_DIR/probe.log" 2>/dev/null
}

card() {
    for v in /fs/sda0 /fs/sdb0 /fs/usb0_0 /fs/usb1_0; do
        if [ -d "$v" ]; then echo "$v"; return 0; fi
    done
    return 1
}

do_savelogs() {
    D=$1
    if [ -z "$D" ]; then
        c=$(card) || { echo "Wloz karte SD (albo pendrive) i sprobuj jeszcze raz."; exit 0; }
        $MOUNT -uw "$c" 2>/dev/null
        N=1
        while [ -e "$c/MIBDash_logs/$N" ]; do N=$((N + 1)); done
        D=$c/MIBDash_logs/$N
    fi
    mkdir -p "$D" || { echo "Nie da sie zapisac na karcie: $D"; exit 0; }
    # beta2: the ESP32's own log, fetched over Wi-Fi by MIBDash.jar (EspLog)
    rm -f /tmp/mibdash_esp.done /tmp/mibdash_esp.log; : > /tmp/mibdash.esplog
    w=0
    while [ ! -f /tmp/mibdash_esp.done ] && [ $w -lt 10 ]; do sleep 1; w=$((w + 1)); done
    [ -f /tmp/mibdash_esp.done ] || echo "MIBDash nie odpowiedzial (czy dziala?) - brak logu ESP" > /tmp/mibdash_esp.log
    rm -f /tmp/mibdash.esplog
    # buffer wrapped: line 2 starts mid-line - drop it
    if [ -f /tmp/mibdash_esp.log ]; then
        sed '2{/^\[/!d;}' /tmp/mibdash_esp.log > /tmp/mibdash_esp.tmp && mv /tmp/mibdash_esp.tmp /tmp/mibdash_esp.log
    fi
    do_status > "$D/status.txt" 2>&1
    for f in /tmp/mibdash.log /tmp/mibdash_obd.log /tmp/mibdash_script.log /tmp/mibdash_player.log /tmp/mibdash_esp.log \
             /tmp/mibdash.log.old /tmp/mibdash_obd.log.old "$HOME_DIR/probe.log" "$HOME_DIR/probe.log.old" \
             "$HOME_DIR/car.txt" "$HOME_DIR/settings.txt" "$HOME_DIR/trip.txt" "$HOME_DIR/perf.txt"; do
        # no VIN / IMSI / long numbers in what testers send
        # beta2: nor the MMI Wi-Fi name; the ESP log's 2nd line is cut when its RAM buffer wrapped
        [ -f "$f" ] && sed -e 's/W[A-Z0-9]\{16\}/<VIN>/g' -e 's/[0-9]\{15\}/<NR>/g' -e 's/Wi-Fi "[^"]*"/Wi-Fi "<siec>"/g' \
            -e 's/siec MMI "[^"]*"/siec MMI "<siec>"/g' "$f" > "$D/$(basename "$f")"
    done
    grep -n -F "$TAG" "$LSD" > "$D/lsd_lines.txt" 2>&1
    sync
    echo "Logi zapisane: $D"
    echo "Wyslij caly ten folder autorowi."
}

set_car() {
    mkdir -p "$HOME_DIR"
    key=$1; val=$2
    { grep -v "^$key=" "$HOME_DIR/car.txt" 2>/dev/null; echo "$key=$val"; } > "$HOME_DIR/car.txt.new"
    mv -f "$HOME_DIR/car.txt.new" "$HOME_DIR/car.txt"
    sync
    say "ustawiono $key=$val (widac po ponownym wejsciu w karte)"
}

case "$1" in
    check) do_check "$2" ;;
    diag) do_diag "${2:-$HOME_DIR}" ;;
    install) do_install "$2" "$3" ;;
    uninstall) do_uninstall ;;
    uninstall-arm)
        : > /tmp/mibdash.uninstall
        ( sleep 60; rm -f /tmp/mibdash.uninstall ) > /dev/null 2>&1 &
        echo "Potwierdzone. W ciagu 60 s wybierz 'Odinstaluj - krok 2'." ;;
    uninstall-now)
        if [ -f /tmp/mibdash.uninstall ]; then rm -f /tmp/mibdash.uninstall; do_uninstall
        else echo "Najpierw 'Odinstaluj - krok 1' (potwierdzenie), potem w ciagu 60 s krok 2."; fi ;;
    status) do_status ;;
    menu-on) rm -f "$HOME_DIR/menu.off"; sync; say "menu na liczniku: WLACZONE" ;;
    menu-off) : > "$HOME_DIR/menu.off"; sync; [ -x "$HOME_DIR/menu.sh" ] && sh "$HOME_DIR/menu.sh" hide; say "menu na liczniku: WYLACZONE (mapa zostaje)" ;;
    test-menu)
        # menu without the ESP32, until the next MMI restart (/tmp is RAM)
        rm -f "$HOME_DIR/menu.off"; : > /tmp/mibdash.testmode; : > /tmp/mibdash.enable
        say "menu WLACZONE bez ESP (test do restartu MMI): przytrzymaj rolke na zakladce NAV; parametry pokaza --" ;;
    bt-roller-on|bt-on) rm -f "$HOME_DIR/bt_roller.off"; sync; say "zmiana utworu rolka: WLACZONA" ;;
    bt-roller-off|bt-off) : > "$HOME_DIR/bt_roller.off"; sync; say "zmiana utworu rolka: WYLACZONA" ;;
    car-auto) set_car gearbox auto ;;
    car-manual) set_car gearbox manual ;;
    car-diesel) set_car fuel diesel ;;
    car-petrol) set_car fuel petrol ;;
    car-30tdi) set_car engine 30tdi ;;
    car-20tdi) set_car engine 20tdi ;;
    car-show) echo "auto: $(one_line "$HOME_DIR/car.txt")(domyslnie 3.0 TDI, automat, diesel)" ;;
    savelogs) do_savelogs "$2" ;;
    esp-update)
        [ -f "$HOME_DIR/esp/firmware.bin" ] || { echo "Brak nowego programu ESP - zainstaluj paczke MIBDash z karty SD."; exit 0; }
        [ -f /tmp/mibdash_espver.txt ] || echo "Uwaga: ESP nie zglasza wersji - pierwsza wersja z aktualizacja przez Wi-Fi musi byc wgrana kablem USB."
        rm -f "$HOME_DIR/esp/result.txt"
        : > /tmp/mibdash.espupdate
        echo "Wysylanie programu do ESP (auto musi stac, zaplon wlaczony)..."
        n=0
        while [ ! -f "$HOME_DIR/esp/result.txt" ] && [ $n -lt 60 ]; do sleep 1; n=$((n + 1)); done
        if [ -f "$HOME_DIR/esp/result.txt" ]; then cat "$HOME_DIR/esp/result.txt"; else echo "Trwa jeszcze - sprawdz wynik w 'Status' za chwile."; fi ;;
    arm) rm -f "$HOME_DIR/starting" "$HOME_DIR/fail1" "$HOME_DIR/disabled"; sync; say "wlaczone ponownie - zadziala po restarcie MMI" ;;
    bt-next) : > /tmp/mibdash.btnext ;;
    bt-prev) : > /tmp/mibdash.btprev ;;
    log) for f in /tmp/mibdash.log /tmp/mibdash_obd.log /tmp/mibdash_script.log /tmp/mibdash_player.log; do echo "== $f"; tail -n 40 "$f" 2>/dev/null; done ;;
    *) sed -n '2,17p' "$0" ;;
esac
exit 0
