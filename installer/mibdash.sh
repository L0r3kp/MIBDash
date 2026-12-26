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
#   mibdash.sh car-auto | car-manual | car-diesel | car-petrol | car-30tdi | car-30bitdi | car-20tdi | car-dpf-on | car-dpf-off | car-show
#   mibdash.sh savelogs [dir]                     logs to the SD card (MIBDash_logs) or to dir
#   mibdash.sh esp-update                         send the ESP32 program from the last SD install (car standing)
#   mibdash.sh arm                                start again after the boot guard switched MIBDash off
#
# Safety:
# - nothing changes unless every check passed (firmware, lsd.sh as expected,
#   files complete, free space); lsd.sh gets exactly 4 lines, checked before
#   it is written, and the original is kept (on the unit and on the card);
# - boot guard: two HMI starts in a row that do not reach 30 s (beta3a; was 2 minutes) with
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
# beta15: the tile in the MMI's main menu from the first menu on (our
# ButtonWidget3D first on the boot class path; its own switch start_off)
START_JAR=$LSD_DIR/jars/MIBDashStart.jar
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
GEM_SCRIPTS="esp_update status menu_on menu_off savelogs car_auto car_manual car_diesel car_petrol car_30tdi car_30bitdi car_20tdi car_dpf_on car_dpf_off car_show bt_on bt_off autostart_on autostart_off vu_on vu_off streetname_on streetname_off open_click open_hold frame_auto frame_a frame_f music_keys_on music_keys_off hotspot dpftone_on dpftone_off mainicon_on mainicon_off wlanprobe wlanon wlanoff arm uninstall_arm uninstall_now"
# kept across updates, and taken over from the test versions (ClusterMap P2-P6)
KEEP="settings.txt perf.txt trip.txt last.txt tetris_best.txt bt_roller.off menu.off car.txt autostart.off vu.off navilabel.off lang.txt"
OLD_DIR=$PERSIST/cmmenu
OLD_JAR=$LSD_DIR/jars/ClusterMapProbe.jar

say() { echo "MIBDash: $*"; }
# rc12: language of the GEM screen and of these messages - PL.txt / EN.txt in the
# MIBDash folder on the card at install time, then lang.txt (pl / en); Polish by default
LNG=${MIBDASH_LANG:-$(cat "$HOME_DIR/lang.txt" 2>/dev/null)}
case "$LNG" in en) ;; *) LNG=pl ;; esac
m() { if [ "$LNG" = en ]; then echo "$2"; else echo "$1"; fi; }
sayl() { say "$(m "$1" "$2")"; }
# rc12: the GEM console cuts lines after about 60 characters (proportional
# font) - wrap at 56 on spaces, next lines indented; one long word is cut hard
gemwrap() {
    awk -v w=56 '{
        s = $0; ind = ""
        while (length(ind s) > w) {
            lim = w - length(ind); c = lim
            while (c > 15 && substr(s, c + 1, 1) != " ") c--
            if (c <= 15) c = lim
            print ind substr(s, 1, c)
            s = substr(s, c + 1); sub(/^ +/, "", s); ind = "   "
        }
        print ind s
    }'
}
fail() { echo "MIBDash: BLAD / ERROR: $*"; echo "MIBDASH_FAILED"; exit 1; }
lines() { n=$(wc -l < "$1"); echo $((n + 0)); }
count() { n=$(grep -c -F "$1" "$2" 2>/dev/null); echo $((n + 0)); }
size_of() { ls -ln "$1" 2>/dev/null | awk '{ print $5 }'; }
# beta3b: no VIN / IMSI / Wi-Fi name in anything meant to be sent. lsd.sh holds
# -DmyAudi.VIN=... and -DmyAudi.IMSI=... (any VIN, not only W..., and a short IMSI).
scrub() {
    sed -e 's/myAudi\.VIN=[^ "]*/myAudi.VIN=<VIN>/g' -e 's/myAudi\.IMSI=[^ "]*/myAudi.IMSI=<IMSI>/g' \
        -e 's/[A-HJ-NPR-Z0-9]\{17\}/<VIN>/g' -e 's/[0-9]\{15\}/<NR>/g' \
        -e 's/Wi-Fi "[^"]*"/Wi-Fi "<siec>"/g' -e 's/siec MMI "[^"]*"/siec MMI "<siec>"/g' "$1"
}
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

# The 4 lines in lsd.sh, after the lsd.jxe line. beta15: the 4th puts
# MIBDashStart.jar first on the boot class path; after two failed starts in a
# row (fail2) lsd.sh writes start_off and starts without it (Probe.startJar).
make_lsd() {
    grep -v -F "$OLD_TAG" "$LSD" | grep -v -F "$TAG" | awk -v tag="$TAG" -v jxe="$JXE_LINE" -v d="$HOME_DIR" '
        { print }
        $0 == jxe {
            print "MIBDASH_JAR=/eso/hmi/lsd/jars/MIBDash.jar " tag
            print "if [ -f " d "/starting ]; then rm -f " d "/starting; if [ -f " d "/fail2 ]; then : > " d "/disabled; elif [ -f " d "/fail1 ]; then : > " d "/fail2; else : > " d "/fail1; fi; fi " tag
            print "if [ -f $MIBDASH_JAR ] && [ ! -f " d "/disabled ]; then : > " d "/starting; BOOTCLASSPATH=\"$BOOTCLASSPATH:$MIBDASH_JAR\"; fi " tag
            print "MIBDASH_START=/eso/hmi/lsd/jars/MIBDashStart.jar; if [ -f " d "/fail2 ]; then : > " d "/start_off; fi; if [ -f $MIBDASH_START ] && [ -f $MIBDASH_JAR ] && [ ! -f " d "/disabled ] && [ ! -f " d "/start_off ]; then case \"$BOOTCLASSPATH\" in :*) BOOTCLASSPATH=\"$MIBDASH_START$BOOTCLASSPATH\" ;; *) BOOTCLASSPATH=\"$MIBDASH_START:$BOOTCLASSPATH\" ;; esac; fi " tag
        }' > "$NEW" || fail "awk"
    base=$(grep -v -F "$OLD_TAG" "$LSD" | grep -v -F "$TAG" | wc -l)
    new=$(lines "$NEW")
    [ "$new" -eq $((base + 4)) ] || fail "nowy lsd.sh ma $new linii zamiast $((base + 4)); nic nie zmieniono"
    [ "$(count "$TAG" "$NEW")" -eq 4 ] || fail "kontrola nowego lsd.sh (znaczniki); nic nie zmieniono"
    grep -v -F "$TAG" "$NEW" > "$NEW.chk"
    grep -v -F "$OLD_TAG" "$LSD" | grep -v -F "$TAG" > "$NEW.orig"
    same_file "$NEW.chk" "$NEW.orig" || { rm -f "$NEW.chk" "$NEW.orig"; fail "nowy lsd.sh rozni sie poza 4 liniami; nic nie zmieniono"; }
    rm -f "$NEW.chk" "$NEW.orig"
    sh -n "$NEW" || fail "blad skladni w nowym lsd.sh; nic nie zmieniono"
}

# All checks; nothing is changed. $1 = files dir.
do_check() {
    SRC=$1
    [ -d "$SRC" ] || fail "brak folderu z plikami: $SRC"
    t=$(train)
    sayl "wersja MIBDash: $VERSION" "MIBDash version: $VERSION"
    sayl "oprogramowanie MMI: $t" "MMI software: $t"
    case "$t" in
        *"$TRAIN_OK"*) sayl "zgodnosc: OK ($TRAIN_OK)" "compatibility: OK ($TRAIN_OK)" ;;
        *) if [ -n "$MIBDASH_ANY_TRAIN" ]; then sayl "UWAGA: niesprawdzone oprogramowanie, instalacja na zyczenie (plik NIESPRAWDZONE.txt)" "WARNING: unchecked MMI software, installing on request (NIESPRAWDZONE.txt file)"
           else
               m "NIESPRAWDZONE OPROGRAMOWANIE: MIBDash jest sprawdzony na $TRAIN_OK. Nic nie zainstalowano." "UNSUPPORTED SOFTWARE: MIBDash is tested on $TRAIN_OK. Nothing was installed."
               m "Diagnostyka zgodnosci (tylko odczyt, nic nie zmienia):" "Compatibility check (read only, changes nothing):"
               do_diag "$SRC" "$2"
               echo "MIBDASH_NOT_SUPPORTED"; exit 2
           fi ;;
    esac
    [ -f "$LSD" ] || fail "nie ma $LSD"
    [ "$(count "$JXE_LINE" "$LSD")" -eq 1 ] || fail "lsd.sh nie wyglada jak oryginalny (linia lsd.jxe); nic nie zmieniono"
    [ "$(grep -c '/ifs/jre/bin/j9' "$LSD")" -ge 1 ] || fail "lsd.sh: brak linii startu j9; nic nie zmieniono"
    [ -d "$LSD_DIR/jars" ] || fail "brak folderu $LSD_DIR/jars"
    [ -d "$ENGDEFS" ] || sayl "uwaga: brak $ENGDEFS (ekran GEM nie zostanie dodany)" "note: no $ENGDEFS (the GEM screen will not be added)"
    # every file there, with the size from the list made when the package was built
    [ -f "$SRC/files.txt" ] || fail "paczka niekompletna (brak files.txt) - rozpakuj zip jeszcze raz"
    bad=0
    while read name want; do
        [ -n "$name" ] || continue
        got=$(size_of "$SRC/$name")
        if [ "$got" != "$want" ]; then echo "  zly lub brak pliku: $name (jest ${got:-brak}, ma byc $want)"; bad=1; fi
    done < "$SRC/files.txt"
    [ $bad = 0 ] || fail "pliki na karcie sa niekompletne lub uszkodzone - skopiuj paczke jeszcze raz"
    sayl "pliki na karcie: OK" "files on the card: OK"
    # beta4e: only what grows in /mnt/persist counts - an update replaces the
    # same files (beta4d on the author's MMI: "2481 KB free, 3291 needed"
    # although the update needed far less). MIBDash.jar and the GEM screens
    # go to /mnt/app (checked below). +300 KB: one file is copied as .new
    # before it replaces the old one; +200 KB spare.
    # beta15: mmi/ is removed as a whole and copied anew, so it counts as a
    # whole: its new size against what the old mmi/ holds now (beta12 had
    # 2.2 MB there, beta15 0.9 MB - counted file by file, the author's MMI
    # "needed" 1089 KB with 710 KB free).
    grow=0
    newmmi=0
    while read name size rest; do
        case "$name" in
            MIBDash.jar|MIBDashStart.jar|mibdash.esd|mibdash_en.esd|"") continue ;;
            mmi/*) newmmi=$(( newmmi + ${size:-0} )); continue ;;
            stream-player) t="$HOME_DIR/bin/stream-player" ;;
            libdmdt_flush.so) t="$HOME_DIR/lib/libdmdt_flush.so" ;;
            *) t="$HOME_DIR/$name" ;;
        esac
        old=0
        [ -f "$t" ] && old=$(ls -ln "$t" 2>/dev/null | awk '{ print $5 }')
        d=$(( ${size:-0} - ${old:-0} ))
        [ $d -gt 0 ] && grow=$(( grow + d ))
    done < "$SRC/files.txt"
    oldmmi=0
    [ -d "$HOME_DIR/mmi" ] && oldmmi=$(ls -ln "$HOME_DIR/mmi" 2>/dev/null | awk '{ s += $5 } END { print s + 0 }')
    [ "$newmmi" -gt "${oldmmi:-0}" ] && grow=$(( grow + newmmi - ${oldmmi:-0} ))
    need=$(( grow / 1024 + 500 ))
    f=$(free_kb "$PERSIST")
    if [ -n "$f" ]; then
        [ "$f" -ge "$need" ] || fail "za malo miejsca w $PERSIST: $f KB wolne, potrzeba $need KB"
        sayl "miejsce w $PERSIST: $f KB wolne (potrzeba $need KB)" "space in $PERSIST: $f KB free ($need KB needed)"
    else
        sayl "uwaga: nie sprawdzono wolnego miejsca w $PERSIST" "note: free space in $PERSIST not checked"
    fi
    f=$(free_kb /mnt/app)
    if [ -n "$f" ]; then
        [ "$f" -ge 300 ] || fail "za malo miejsca w /mnt/app: $f KB"
    fi
    make_lsd
    rm -f "$NEW"
    if [ "$(count "$OLD_TAG" "$LSD")" -gt 0 ]; then sayl "znaleziono wersje testowa (ClusterMapProbe) - zostanie zastapiona" "test version found (ClusterMapProbe) - it will be replaced"; fi
    if [ "$(count "$TAG" "$LSD")" -ge 3 ]; then sayl "MIBDash juz zainstalowany - bedzie aktualizacja (ustawienia zostaja)" "MIBDash already installed - updating (settings are kept)"; fi
    sayl "KONTROLA OK" "CHECK OK"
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
    # beta3: the unit's grep may not read the large binary lsd.jxe at all (on
    # K3663 every class came out "missing"). Self-test first with a name every
    # Java image holds; if even that is not found, the classes are not checked.
    canscan=0
    [ -n "$HMI" ] && grep -q -F "java/lang/String" $HMI 2>/dev/null && canscan=1
    [ $canscan = 1 ] || echo "  klasy HMI: nie da sie sprawdzic na tym MMI (zabezpiecza bezpiecznik startu)"
    for j in "$LSD_DIR"/*.jxe; do [ -f "$j" ] && echo "  $(basename "$j"): $(size_of "$j") B"; done
    found=0; missing=
    if [ -f "$DS/need.txt" ]; then
        while read kind name; do
            case "$kind" in
                class)
                    [ $canscan = 1 ] || continue
                    dotted=$(echo "$name" | sed 's#/#.#g')
                    if grep -q -F "$name" $HMI 2>/dev/null; then found=$((found + 1)); else missing="$missing $dotted"; fi ;;
                lib)
                    where=
                    for d in /proc/boot /lib /usr/lib /mnt/app/root/lib-target /eso/lib /mnt/app/usr/lib /mnt/app/armle/lib /mnt/app/armle/lib/dll /mnt/app/armle/usr/lib; do
                        [ -e "$d/$name" ] && { where=$d; break; }
                    done
                    [ -n "$where" ] || { echo "  brak biblioteki: $name"; miss=1; } ;;
            esac
        done < "$DS/need.txt"
        if [ $canscan = 1 ] && [ $found = 0 ]; then
            echo "  klasy HMI: nie znaleziono zadnej - ta metoda nie widzi klas na tym MMI (nie liczy sie jako blad)"
        elif [ -n "$missing" ]; then
            for c in $missing; do echo "  brak klasy HMI: $c"; done
            miss=1
        fi
        [ $miss = 0 ] && echo "  klasy HMI (jesli sprawdzone) i biblioteki odtwarzacza: OK" || ok=0
    fi
    f=$(free_kb "$PERSIST"); echo "  wolne w $PERSIST: ${f:-?} KB"
    if [ $ok = 1 ]; then m "WYNIK: wymagania spelnione - prawdopodobnie da sie zainstalowac (do potwierdzenia przez autora)" "RESULT: requirements met - installation probably possible (to be confirmed by the author)"
    else m "WYNIK: brakuje czegos z listy powyzej - instalacja niemozliwa bez zmian w MIBDash" "RESULT: something from the list above is missing - cannot install without changes to MIBDash"; fi
    if [ -n "$DD" ] && mkdir -p "$DD/diagnostyka" 2>/dev/null; then
        G=$DD/diagnostyka
        for v in $VERSION_FILES; do
            [ -r "$v" ] && { scrub "$v" > "$G/version.txt"; break; }
        done
        [ -f "$LSD" ] && scrub "$LSD" > "$G/lsd.sh"
        ls -l "$LSD_DIR" "$LSD_DIR/jars" "$ENGDEFS" > "$G/pliki.txt" 2>&1
        ls -l /mnt/app/eso/hmi /mnt/app/eso/bin/apps /net/mmx/mnt/app/eso/hmi >> "$G/pliki.txt" 2>&1
        df -k "$PERSIST" /mnt/app > "$G/df.txt" 2>&1
        sync
        m "  szczegoly na karcie: $G (przeslij autorowi caly folder)" "  details on the card: $G (send the whole folder to the author)"
    fi
}

# Copy of what changes, before anything changes. $1 = dir on the card.
do_backup() {
    B=$1
    [ -n "$B" ] || return 0
    mkdir -p "$B" || { sayl "uwaga: nie da sie zapisac kopii na karcie ($B)" "note: cannot save a backup on the card ($B)"; return 0; }
    cp -p "$LSD" "$B/lsd.sh" && sayl "kopia lsd.sh: $B/lsd.sh" "lsd.sh backup: $B/lsd.sh"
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
    sayl "kopia zapasowa na karcie: $B" "backup on the card: $B"
}

do_install() {
    SRC=$1
    do_check "$SRC" "$2"
    do_backup "$2"
    # 1. files in /mnt/persist/mibdash (settings kept; taken over from the test version)
    mkdir -p "$HOME_DIR/bin" "$HOME_DIR/lib" "$HOME_DIR/gem" || fail "nie da sie utworzyc $HOME_DIR"
    if [ -d "$OLD_DIR" ]; then
        for f in $KEEP; do
            [ -f "$OLD_DIR/$f" ] && [ ! -f "$HOME_DIR/$f" ] && cp -p "$OLD_DIR/$f" "$HOME_DIR/$f" && sayl "przeniesiono $f z wersji testowej" "moved $f from the test version"
        done
    fi
    for f in $FILES; do
        cp "$SRC/$f" "$HOME_DIR/$f.new" && mv -f "$HOME_DIR/$f.new" "$HOME_DIR/$f" || fail "kopiowanie $f"
    done
    if [ -f "$SRC/esp/firmware.bin" ]; then
        mkdir -p "$HOME_DIR/esp"
        for f in firmware.bin firmware.md5 version.txt; do cp "$SRC/esp/$f" "$HOME_DIR/esp/$f" || fail "kopiowanie esp/$f"; done
        rm -f "$HOME_DIR/esp/result.txt"
        sayl "nowy program MIBDash OBD $(cat "$SRC/esp/version.txt") gotowy do wgrania (GEM > MIBDash > mibdash_opcje > Aktualizuj MIBDash OBD)" "new MIBDash OBD program $(cat "$SRC/esp/version.txt") ready to install (GEM > MIBDash > mibdash_options > Update MIBDash OBD)"
    fi
    # beta7/8 TEST: the MIBDash screen on the MMI (backgrounds, characters, layout.txt)
    if [ -d "$SRC/mmi" ]; then
        rm -rf "$HOME_DIR/mmi"; mkdir -p "$HOME_DIR/mmi"
        for f in "$SRC"/mmi/*; do cp "$f" "$HOME_DIR/mmi/" || fail "kopiowanie mmi/$(basename "$f")"; done
    fi
    # Keeps the name stream-player on purpose: when the phone's map starts,
    # ClusterMap ends any stream-player, ours too, and takes the cluster
    # cleanly. Under another name ours would hold the player lock and
    # ClusterMap would give its map up after 5 failed starts (until replug).
    rm -f "$HOME_DIR/bin/stream-player" "$HOME_DIR/bin/mibdash-player"
    cp "$SRC/stream-player" "$HOME_DIR/bin/stream-player" || fail "kopiowanie odtwarzacza (miejsce?)"
    cp "$SRC/libdmdt_flush.so" "$HOME_DIR/lib/libdmdt_flush.so" || fail "kopiowanie libdmdt_flush.so"
    chmod 755 "$HOME_DIR/mibdash.sh" "$HOME_DIR/menu.sh" "$HOME_DIR/bin/stream-player"
    # beta4c: test diagnostics removed (VU, car data, GEM compatibility check - that one
    # stays in install_result.txt); old switches and GEM scripts go
    rm -f "$HOME_DIR/vu_diag.on" "$HOME_DIR/car_diag.on" "$HOME_DIR/vu.on" \
          "$HOME_DIR/gem/vu_diag_on.sh" "$HOME_DIR/gem/vu_diag_off.sh" "$HOME_DIR/gem/car_diag_on.sh" \
          "$HOME_DIR/gem/car_diag_off.sh" "$HOME_DIR/gem/vu_text.sh" "$HOME_DIR/gem/vu_cover.sh" \
          "$HOME_DIR/gem/diag.sh" "$HOME_DIR/gem/test_menu.sh" "$HOME_DIR/autostart.on" \
          "$HOME_DIR"/gem/streetname_m?.sh "$HOME_DIR"/gem/frame_b.sh "$HOME_DIR"/gem/frame_c.sh \
          "$HOME_DIR"/gem/frame_d.sh "$HOME_DIR"/gem/frame_e.sh \
          "$HOME_DIR"/gem/navcap_??.sh "$HOME_DIR"/gem/tone_??.sh "$HOME_DIR"/gem/toneconn_*.sh \
          "$HOME_DIR"/gem/regentest.sh
    case "$(cat "$HOME_DIR/navilabel.mode" 2>/dev/null)" in 8|9|10|11) rm -f "$HOME_DIR/navilabel.mode" ;; esac
    for g in $GEM_SCRIPTS; do
        cmd=$(echo "$g" | sed 's/_/-/g')
        # no printf on this unit
        echo '#!/bin/sh' > "$HOME_DIR/gem/$g.sh"
        echo "sh $HOME_DIR/mibdash.sh gem $cmd" >> "$HOME_DIR/gem/$g.sh"
        chmod 755 "$HOME_DIR/gem/$g.sh"
    done
    echo "$VERSION" > "$HOME_DIR/version.txt"
    # rc12: PL.txt / EN.txt on the card - GEM, these messages and the cluster menu in one language
    if [ -n "$MIBDASH_LANG" ]; then
        echo "$LNG" > "$HOME_DIR/lang.txt"
        if [ "$LNG" = en ]; then n=1; else n=0; fi
        { grep -v "^lang=" "$HOME_DIR/settings.txt" 2>/dev/null; echo "lang=$n"; } > "$HOME_DIR/settings.txt.new" &&
            mv -f "$HOME_DIR/settings.txt.new" "$HOME_DIR/settings.txt"
        sayl "jezyk: polski (GEM, komunikaty i menu na liczniku)" "language: English (GEM, messages and the cluster menu)"
    fi
    sync
    sayl "pliki w $HOME_DIR: OK" "files in $HOME_DIR: OK"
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
    # beta15: without it MIBDash runs all the same, the tile only comes later
    rm -f "$START_JAR"
    if [ -f "$SRC/MIBDashStart.jar" ]; then
        if cp "$SRC/MIBDashStart.jar" "$START_JAR" && [ "$(size_of "$START_JAR")" = "$(size_of "$SRC/MIBDashStart.jar")" ]; then
            chmod 755 "$START_JAR"
            sayl "kafelek MIBDash od pierwszego menu: MIBDashStart.jar" "MIBDash tile from the first menu: MIBDashStart.jar"
        else
            rm -f "$START_JAR"
            sayl "UWAGA: MIBDashStart.jar nie skopiowany - kafelek pojawi sie pozniej" "NOTE: MIBDashStart.jar not copied - the tile comes later"
        fi
    fi
    rm -f "$HOME_DIR/start_off" "$HOME_DIR/start_off1"
    if same_file "$NEW" "$LSD"; then
        sayl "lsd.sh: bez zmian (juz zawiera MIBDash)" "lsd.sh: unchanged (already contains MIBDash)"
    else
        cp "$NEW" "$LSD" || { cp -p "$LSD_BACKUP" "$LSD"; fail "zapis lsd.sh - przywrocono oryginal"; }
        chmod 755 "$LSD"
        sayl "lsd.sh: dodano 4 linie MIBDash" "lsd.sh: 4 MIBDash lines added"
    fi
    rm -f "$OLD_JAR"
    # 3. the green menu screen (the SD update copies it too)
    E=$SRC/mibdash.esd
    [ "$LNG" = en ] && [ -f "$SRC/mibdash_en.esd" ] && E=$SRC/mibdash_en.esd
    if [ -f "$E" ] && [ -d "$ENGDEFS" ]; then
        cp "$E" "$ESD" && sayl "ekran GEM: $ESD" "GEM screen: $ESD"
    fi
    rm -f "$NEW"
    sync
    ro
    trap '' 0
    # 4. the test version's leftovers
    if [ -d "$OLD_DIR" ]; then rm -rf "$OLD_DIR"; sayl "usunieto wersje testowa ($OLD_DIR)" "test version removed ($OLD_DIR)"; fi
    rm -f "$PERSIST/cmprobe.sh" "$PERSIST/cmprobe_p2.jar" "$PERSIST/cmprobe.starting" "$PERSIST/cmprobe.fail1" "$PERSIST/cmprobe.disabled"
    rm -f "$HOME_DIR/starting" "$HOME_DIR/fail1" "$HOME_DIR/fail2" "$HOME_DIR/disabled"
    sync
    grep -n -F "$TAG" "$LSD"
    sayl "zainstalowano MIBDash $VERSION" "MIBDash $VERSION installed"
    echo "MIBDASH_INSTALL_OK"
}

do_uninstall() {
    [ -f "$LSD" ] || fail "nie ma $LSD"
    # beta18: our picture in the MMI menu goes back first (from the MMI settings,
    # Informacje -> Przywroc fabryczny obrazek ikony Info), the stock copy lives in $HOME_DIR
    if [ -f "$HOME_DIR/icon_on" ]; then
        fail "najpierw przywroc fabryczna ikone Info: MIBDash -> Ustawienia -> Informacje -> 'Przywroc fabryczny obrazek ikony Info', potem odinstaluj"
    fi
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
        sayl "lsd.sh: usunieto $n linii (oryginalny stan)" "lsd.sh: $n lines removed (original state)"
    else
        sayl "lsd.sh: brak linii MIBDash" "lsd.sh: no MIBDash lines"
    fi
    rm -f "$JAR" "$START_JAR" "$OLD_JAR" "$ESD" "$LSD_BACKUP" "$NEW"
    sync
    ro
    trap '' 0
    [ -x "$HOME_DIR/menu.sh" ] && sh "$HOME_DIR/menu.sh" hide
    rm -rf "$HOME_DIR" "$OLD_DIR"
    rm -f "$PERSIST/cmprobe.sh" "$PERSIST/cmprobe_p2.jar" "$PERSIST/cmprobe.starting" "$PERSIST/cmprobe.fail1" "$PERSIST/cmprobe.disabled" "$PERSIST/cmprobe.log" "$PERSIST/cmprobe.log.old"
    rm -f /tmp/mibdash.enable /tmp/mibdash.testmode /tmp/mibdash.uninstall
    sync
    sayl "odinstalowano. Zrestartuj MMI (MENU + srodkowe pokretlo + prawy gorny przycisk)." "uninstalled. Restart the MMI (MENU + centre knob + upper-right button)."
    echo "MIBDASH_UNINSTALL_OK"
}

do_status() {
    m "MIBDash $(cat "$HOME_DIR/version.txt" 2>/dev/null || echo '(brak)')  |  MMI: $(train)" "MIBDash $(cat "$HOME_DIR/version.txt" 2>/dev/null || echo '(none)')  |  MMI: $(train)"
    if [ "$(count "$TAG" "$LSD")" -eq 4 ] && [ -f "$JAR" ]; then m "zainstalowany: TAK" "installed: YES"; else m "zainstalowany: NIE (lub niepelny)" "installed: NO (or incomplete)"; fi
    if [ -f "$HOME_DIR/start_off" ]; then m "kafelek od pierwszego menu: WYLACZONY po nieudanych startach ('Wlacz ponownie' w GEM)" "tile from the first menu: OFF after failed starts ('Re-enable' in GEM)"
    elif [ -f "$START_JAR" ]; then m "kafelek od pierwszego menu: wlaczony (MIBDashStart.jar)" "tile from the first menu: on (MIBDashStart.jar)"; fi
    if [ -f "$HOME_DIR/icon_on" ]; then m "obrazek ikony MIBDash w menu MMI: wgrany (kopia fabrycznej: icon_orig.bin)" "MIBDash icon picture in the MMI menu: written (stock copy: icon_orig.bin)"; else m "obrazek ikony w menu MMI: fabryczny Info" "icon picture in the MMI menu: stock Info"; fi
    [ -f "$HOME_DIR/disabled" ] && m "WYLACZONY przez bezpiecznik startu ('Wlacz ponownie' w GEM)" "DISABLED by the start-up fuse ('Re-enable' in GEM)"
    if [ -f "$HOME_DIR/fail2" ]; then m "bezpiecznik: dwa nieudane starty z rzedu (po trzecim wylaczy)" "start-up fuse: two failed starts in a row (switches off after the third)"
    elif [ -f "$HOME_DIR/fail1" ]; then m "bezpiecznik: jeden nieudany start" "start-up fuse: one failed start"; fi
    if [ -f "$HOME_DIR/menu.off" ]; then m "menu na liczniku: WYLACZONE" "cluster menu: OFF"; else m "menu na liczniku: wlaczone" "cluster menu: on"; fi
    if [ -f "$HOME_DIR/autostart.off" ]; then m "autostart menu po przejsciu na NAV: wylaczony" "menu autostart on the NAV tab: off"; else m "autostart menu po przejsciu na NAV: WLACZONY" "menu autostart on the NAV tab: ON"; fi
    if [ -f "$HOME_DIR/vu.off" ]; then m "VU-meter na ekranie Media: wylaczony" "VU meter on the Media screen: off"; else m "VU-meter na ekranie Media: WLACZONY" "VU meter on the Media screen: ON"; fi
    if [ -f "$HOME_DIR/navilabel.off" ]; then m "nazwa ulicy na liczniku przy menu: pokazywana" "street name in the cluster with the menu: shown"; else m "nazwa ulicy na liczniku przy menu: UKRYWANA" "street name in the cluster with the menu: HIDDEN"; fi
    ko=$(cat "$HOME_DIR/kombi.txt" 2>/dev/null); [ -n "$ko" ] || ko="nieznany"
    case "$(cat "$HOME_DIR/navilabel.mode" 2>/dev/null)" in 2) fr="F (recznie)";; 7) fr="A (recznie)";; *) fr="automatycznie";; esac
    m "ramka nazwy ulicy: $fr; licznik: $ko" "street name box: $fr; cluster: $ko"
    if [ -f "$HOME_DIR/music_keys.off" ]; then m "muzyka przyciskami NAV / mowy przy MIBDash: WYLACZONA" "music with the NAV / voice buttons with MIBDash: OFF"; else m "muzyka przyciskami NAV (poprzedni) / mowy (nastepny) przy MIBDash: wlaczona" "music with the NAV (previous) / voice (next) buttons with MIBDash: on"; fi
    if [ -f "$HOME_DIR/open_hold" ]; then m "otwieranie menu na mapie: PRZYTRZYMANIE rolki ponad 1 s" "opening the menu on the map: HOLD the roller for over 1 s"; else m "otwieranie menu na mapie: klikniecie rolka" "opening the menu on the map: roller click"; fi
    if [ -f "$HOME_DIR/bt_roller.off" ]; then m "zmiana utworu rolka: WYLACZONA" "track change with the roller: OFF"; else m "zmiana utworu rolka: wlaczona" "track change with the roller: on"; fi
    dt=$(cat "$HOME_DIR/dpf_tone.txt" 2>/dev/null); [ -n "$dt" ] || dt=21
    tc=$(cat "$HOME_DIR/tone_conn" 2>/dev/null); [ -n "$tc" ] || tc=120
    if [ "$tc" = 0 ]; then dc="bez kanalu audio"; dce="no audio channel"; else dc="z kanalem audio $tc"; dce="with audio channel $tc"; fi
    if [ -f "$HOME_DIR/wlan_off" ]; then m "hotspot Wi-Fi MMI: NIE pilnowany przez MIBDash (wylaczony W3, W2 wlacza)" "MMI Wi-Fi hotspot: NOT kept on by MIBDash (switched off with W3, W2 turns it on)"; else m "hotspot Wi-Fi MMI: pilnowany przez MIBDash - wlaczany sam, gdy jest wylaczony (W3 wylacza)" "MMI Wi-Fi hotspot: kept on by MIBDash - switched on when it is off (W3 turns it off)"; fi
    if [ -f "$HOME_DIR/mainicon_test" ]; then m "TEST ikona MIBDash w menu glownym MMI: WLACZONA (T2 wylacza)" "TEST MIBDash icon in the MMI main menu: ON (T2 turns it off)"; fi
    if [ -f "$HOME_DIR/dpf_tone.off" ]; then m "dzwiek startu wypalania DPF: wylaczony" "DPF regeneration start sound: off"; else m "dzwiek startu wypalania DPF: WLACZONY (dzwiek $dt, $dc)" "DPF regeneration start sound: ON (tone $dt, $dce)"; fi
    m "auto: $(one_line "$HOME_DIR/car.txt")(domyslnie: automat, diesel, DPF jest, silnik rozpoznawany sam)" "car: $(one_line "$HOME_DIR/car.txt")(default: automatic, diesel, DPF fitted, engine recognised automatically)"
    ev=$(cat /tmp/mibdash_espver.txt 2>/dev/null); nv=$(cat "$HOME_DIR/esp/version.txt" 2>/dev/null)
    m "MIBDash OBD: ${ev:-wersja nieznana (starsza niz 1.0 albo brak polaczenia)}  |  w MMI z karty: ${nv:-brak}" "MIBDash OBD: ${ev:-version unknown (older than 1.0 or not connected)}  |  in the MMI from the card: ${nv:-none}"
    if [ -n "$nv" ] && [ "$ev" != "$nv" ]; then m "  -> dostepna nowsza wersja MIBDash OBD: GEM > MIBDash > mibdash_opcje > Aktualizuj MIBDash OBD" "  -> a newer MIBDash OBD version is available: GEM > MIBDash > mibdash_options > Update MIBDash OBD"; fi
    [ -f "$HOME_DIR/esp/result.txt" ] && m "ostatnia aktualizacja MIBDash OBD: $(cat "$HOME_DIR/esp/result.txt")" "last MIBDash OBD update: $(cat "$HOME_DIR/esp/result.txt")"
    [ -x "$HOME_DIR/bin/stream-player" ] || m "BRAK odtwarzacza: $HOME_DIR/bin/stream-player" "player MISSING: $HOME_DIR/bin/stream-player"
    # beta3: the cluster window taken by ClusterMap's map, or the data port busy
    mine=$(cat /tmp/mibdash_player.pid 2>/dev/null)
    if pidin ar 2>/dev/null | awk -v mine="$mine" '$2 ~ /(^|\/)stream-player$/ && $1 != mine { f = 1 } END { exit !f }'; then
        m "na liczniku mapa z telefonu (ClusterMap): z ClusterMap 1.2.18+ menu MIBDash ja na chwile zastapi; ze starszym otworzy sie po jej zamknieciu" "phone map in the cluster (ClusterMap): with ClusterMap 1.2.18+ the MIBDash menu replaces it for a while; with an older one it opens after the map closes"
    fi
    [ -f /tmp/mibdash_port_busy ] && m "UWAGA: port danych UDP zajety - MIBDash czeka na dane z MIBDash OBD" "NOTE: the UDP data port is busy - MIBDash waits for data from MIBDash OBD"
    [ -f /eso/lib/gal_dualscreen/gal_dualscreen.conf ] && m "ClusterMap: zainstalowany (moze zostac; do menu przy mapie z telefonu potrzebna wersja 1.2.18+)" "ClusterMap: installed (can stay; the menu over the phone map needs version 1.2.18+)"
    # beta4c: the menu is switched on by autostart without the module too, so
    # "connected" comes from the packets in the receiver's log, not mibdash.enable
    if grep -q " from /" /tmp/mibdash_obd.log 2>/dev/null; then m "MIBDash OBD: polaczony od startu" "MIBDash OBD: connected since start"; else m "MIBDash OBD: brak polaczenia od startu" "MIBDash OBD: not connected since start"; fi
    m "--- ostatnie wpisy ($HOME_DIR/probe.log)" "--- last entries ($HOME_DIR/probe.log)"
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
        c=$(card) || { m "Wloz karte SD (albo pendrive) i sprobuj jeszcze raz." "Insert the SD card (or a USB stick) and try again."; exit 0; }
        $MOUNT -uw "$c" 2>/dev/null
        N=1
        while [ -e "$c/MIBDash_logs/$N" ]; do N=$((N + 1)); done
        D=$c/MIBDash_logs/$N
    fi
    mkdir -p "$D" || { m "Nie da sie zapisac na karcie: $D" "Cannot write to the card: $D"; exit 0; }
    # beta2: the ESP32's own log, fetched over Wi-Fi by MIBDash.jar (EspLog)
    rm -f /tmp/mibdash_esp.done /tmp/mibdash_esp.log; : > /tmp/mibdash.esplog
    w=0
    while [ ! -f /tmp/mibdash_esp.done ] && [ $w -lt 10 ]; do sleep 1; w=$((w + 1)); done
    [ -f /tmp/mibdash_esp.done ] || echo "MIBDash nie odpowiedzial (czy dziala?) - brak logu MIBDash OBD" > /tmp/mibdash_esp.log
    rm -f /tmp/mibdash.esplog
    # buffer wrapped: line 2 starts mid-line - drop it
    if [ -f /tmp/mibdash_esp.log ]; then
        sed '2{/^\[/!d;}' /tmp/mibdash_esp.log > /tmp/mibdash_esp.tmp && mv /tmp/mibdash_esp.tmp /tmp/mibdash_esp.log
    fi
    do_status > "$D/status.txt" 2>&1
    # beta3: display manager state now (read only) + the ones noted with the menu and the map
    [ -x "$HOME_DIR/menu.sh" ] && sh "$HOME_DIR/menu.sh" gs "$D/dmdt_teraz.txt"
    for f in /tmp/mibdash_dmdt_menu.txt /tmp/mibdash_dmdt_map.txt; do [ -f "$f" ] && cp "$f" "$D/"; done
    for f in /tmp/mibdash.log /tmp/mibdash_obd.log /tmp/mibdash_script.log /tmp/mibdash_player.log /tmp/mibdash_esp.log \
             /tmp/mibdash_vu_bars.log \
             /tmp/mibdash.log.old /tmp/mibdash_obd.log.old "$HOME_DIR/probe.log" "$HOME_DIR/probe.log.old" \
             "$HOME_DIR/car.txt" "$HOME_DIR/settings.txt" "$HOME_DIR/trip.txt" "$HOME_DIR/perf.txt" \
             "$HOME_DIR/battery.txt" "$HOME_DIR/rec.log" "$HOME_DIR/rec.log.old" "$HOME_DIR/kombi.txt" /tmp/mibdash_wlan.txt; do
        # no VIN / IMSI / long numbers in what testers send
        # beta2: nor the MMI Wi-Fi name; the ESP log's 2nd line is cut when its RAM buffer wrapped
        [ -f "$f" ] && scrub "$f" > "$D/$(basename "$f")"
    done
    grep -n -F "$TAG" "$LSD" > "$D/lsd_lines.txt" 2>&1
    sync
    m "Logi zapisane: $D" "Logs saved: $D"
    m "Wyslij caly ten folder autorowi." "Send this whole folder to the author."
}

# 1.0.1-beta1a: street name box variant (test for other cluster versions)
set_frame() {
    echo "$1" > "$HOME_DIR/navilabel.mode"
    sync
    sayl "ramka nazwy ulicy przy menu: wariant $2. Zmiana w ciagu 3 s przy otwartym menu - sprawdz dlugosc ramki na liczniku." "street name box with the menu: variant $3. Changes within 3 s with the menu open - check the box length in the cluster."
}

set_car() {
    mkdir -p "$HOME_DIR"
    key=$1; val=$2
    { grep -v "^$key=" "$HOME_DIR/car.txt" 2>/dev/null; echo "$key=$val"; } > "$HOME_DIR/car.txt.new"
    mv -f "$HOME_DIR/car.txt.new" "$HOME_DIR/car.txt"
    sync
    sayl "ustawiono $key=$val (widac po ponownym wejsciu w karte)" "set $key=$val (shown after opening the page again)"
}

# beta4a: the MMI's Wi-Fi hotspot name and password, from the MMI's own
# settings (persistence.sqlite, the "WLANAP" record) - for units without Audi
# connect, whose menu has no WLAN item although the hotspot runs (Adam H. 19.12,
# variant FM2-H-N). Only to the GEM screen: never into a log or onto the card.
do_hotspot() {
    DB=$PERSIST/var/fw/persistence.sqlite
    if [ ! -r "$DB" ]; then
        m "Brak pliku ustawien MMI ($DB)." "The MMI settings file is missing ($DB)."
        return 0
    fi
    # The newest whole "WLANAP" record (older copies in the database are cut):
    # "SSID": network name, "Key0": password, "SSIDBroadcast": visible (Adam H. 19.12).
    R=$(awk '
        function val(k,   s) { if (!match($0, "\"" k "\": *\"[^\"]*\"")) return ""
                               s = substr($0, RSTART, RLENGTH); sub("^\"" k "\": *\"", "", s); sub("\"$", "", s); return s }
        /"WLANAP"/ { on = 1; c = 0; ts = ""; tk = ""; tb = ""; next }
        on && /"WLANClient"/ { on = 0 }
        on { if ((v = val("SSID")) != "") ts = v
             if ((v = val("Key0")) != "") tk = v
             if ($0 ~ /"SSIDBroadcast": *true/) tb = "1"
             if ($0 ~ /"SSIDBroadcast": *false/) tb = "0"
             if (ts != "") { S = ts; K = tk; B = tb }
             if (++c >= 30) on = 0 }
        END { if (S != "") print S "\t" K "\t" B }' "$DB" 2>/dev/null)
    if [ -z "$R" ]; then
        m "Nie znaleziono nazwy sieci w ustawieniach MMI. Fragment ustawien hotspotu (szukaj SSID / Key0):" \
          "No network name found in the MMI settings. The hotspot part of the settings (look for SSID / Key0):"
        awk '/"WLANAP"/ { on = 1; n++; c = 0; print "--- " n; }
             on && /"WLANClient"/ { on = 0 }
             on { s = $0; gsub(/[^ -~]/, "", s); sub(/^[ ,]+/, "", s);
                  if (s ~ /[A-Za-z0-9]/) print substr(s, 1, 110);
                  if (++c >= 30) on = 0 }
             n >= 3 && !on { exit }' "$DB"
        return 0
    fi
    TAB=$(echo x | awk '{ printf "\t" }')
    S=${R%%"$TAB"*}; R=${R#*"$TAB"}; K=${R%%"$TAB"*}; B=${R#*"$TAB"}
    m "Siec Wi-Fi MMI (hotspot) - do ustawienia MIBDash OBD:" "MMI Wi-Fi network (hotspot) - for setting up MIBDash OBD:"
    m "  nazwa sieci: $S" "  network name: $S"
    m "  haslo: ${K:-(brak w ustawieniach MMI)}" "  password: ${K:-(not in the MMI settings)}"
    case "$B" in
        1) m "  widocznosc: widoczna" "  visibility: visible" ;;
        0) m "  widocznosc: UKRYTA - nazwe wpisz recznie w ustawieniach modulu" "  visibility: HIDDEN - type the name in the module setup" ;;
    esac
    m "(tylko na ekranie - nie trafia do logow)" "(on screen only - not in any log)"
}

case "$1" in
    hotspot) do_hotspot ;;
    wlanon|wlanoff)
        # 1.0.2-beta2: MMI hotspot radio on / off through the MMI's Wi-Fi service (MIBDash.jar)
        rm -f /tmp/mibdash_wlan.txt /tmp/mibdash_wlan_key.txt; : > /tmp/mibdash.$1
        if [ "$1" = wlanon ]; then sayl "wlaczam hotspot Wi-Fi MMI (ok. 15 s)..." "switching the MMI Wi-Fi hotspot on (about 15 s)..."
        else sayl "wylaczam hotspot Wi-Fi MMI (ok. 10 s)..." "switching the MMI Wi-Fi hotspot off (about 10 s)..."; fi
        i=0; while [ ! -s /tmp/mibdash_wlan.txt ] && [ $i -lt 25 ]; do sleep 1; i=$((i + 1)); done
        if [ -s /tmp/mibdash_wlan.txt ]; then cat /tmp/mibdash_wlan.txt
        else sayl "brak wyniku - czy MIBDash dziala (Status)? Sprobuj ponownie za minute." "no result - is MIBDash running (Status)? Try again in a minute."; rm -f /tmp/mibdash.$1; fi
        # name and password: on screen only, never kept
        if [ -s /tmp/mibdash_wlan_key.txt ]; then echo "---"; cat /tmp/mibdash_wlan_key.txt; fi
        rm -f /tmp/mibdash_wlan_key.txt ;;
    wlanprobe)
        # 1.0.2-beta1: Wi-Fi service check, read only (MIBDash.jar, about 10 s)
        rm -f /tmp/mibdash_wlan.txt; : > /tmp/mibdash.wlanprobe
        sayl "sprawdzam usluge Wi-Fi MMI (tylko odczyt, ok. 10 s)..." "checking the MMI Wi-Fi service (read only, about 10 s)..."
        i=0; while [ ! -s /tmp/mibdash_wlan.txt ] && [ $i -lt 20 ]; do sleep 1; i=$((i + 1)); done
        if [ -s /tmp/mibdash_wlan.txt ]; then cat /tmp/mibdash_wlan.txt
        else sayl "brak wyniku - czy MIBDash dziala (Status)? Sprobuj ponownie za minute." "no result - is MIBDash running (Status)? Try again in a minute."; rm -f /tmp/mibdash.wlanprobe; fi ;;
    dpftone-on) rm -f "$HOME_DIR/dpf_tone.off"; sync; sayl "dzwiek przy starcie wypalania DPF: WLACZONY (dzwiek $(cat "$HOME_DIR/dpf_tone.txt" 2>/dev/null || echo 21))" "sound when a DPF regeneration starts: ON (tone $(cat "$HOME_DIR/dpf_tone.txt" 2>/dev/null || echo 21))" ;;
    mainicon-on) : > "$HOME_DIR/mainicon_test"; sync; sayl "TEST: ikona MIBDash w menu glownym MMI - WLACZONA (wejdz do menu glownego, przycisk MENU, wyjdz i wejdz ponownie - od drugiego wejscia jest ikona MIBDash)" "TEST: MIBDash icon in the MMI main menu - ON (open the main menu with MENU, leave it and open it again - the MIBDash icon is there from the second time)" ;;
    mainicon-off) rm -f "$HOME_DIR/mainicon_test"; sync; sayl "TEST: ikona MIBDash w menu glownym - WYLACZONA (zniknie przy nastepnym wejsciu do menu glownego albo po restarcie MMI)" "TEST: MIBDash icon in the main menu - OFF (gone the next time the main menu is shown or after an MMI restart)" ;;
    dpftone-off) : > "$HOME_DIR/dpf_tone.off"; sync; sayl "dzwiek przy starcie wypalania DPF: WYLACZONY (komunikat na liczniku zostaje)" "sound when a DPF regeneration starts: OFF (the cluster message stays)" ;;
    tone-14|tone-15|tone-16|tone-17|tone-19|tone-21)
        # beta4f: plays the MMI tone now (MIBDash.jar, within 1 s) and keeps it as the DPF sound
        v=${1#tone-}
        echo "$v" > "$HOME_DIR/dpf_tone.txt"; sync
        echo "$v" > /tmp/mibdash.tone
        sayl "dzwiek $v zagra z glosnikow w ciagu 1 s i zostaje dzwiekiem wypalania DPF. Nic nie slychac? Sprobuj D8 (z kanalem audio) i jeszcze raz." \
             "tone $v plays from the speakers within 1 s and stays the DPF sound. Nothing heard? Try D8 (with the audio channel) and again." ;;
    regentest) : > /tmp/mibdash.regentest; sayl "test: komunikat 'wypalanie DPF' na liczniku (6 s) i dzwiek - w ciagu 1 s (licznik na NAV)" "test: the 'DPF regeneration' message on the cluster (6 s) and the sound - within 1 s (cluster on NAV)" ;;
    toneconn-on|toneconn-120|toneconn-121)
        c=${1#toneconn-}; [ "$c" = on ] && c=123
        if [ "$c" = 120 ]; then rm -f "$HOME_DIR/tone_conn"; else echo "$c" > "$HOME_DIR/tone_conn"; fi; sync
        sayl "dzwiek: z kanalem audio $c (MMI sciszy / zatrzyma muzyke na czas sygnalu). Sprawdz D1-D7." "sound: with audio channel $c (the MMI lowers / pauses the music for the tone). Check D1-D7." ;;
    toneconn-off) echo 0 > "$HOME_DIR/tone_conn"; sync; sayl "dzwiek: bez kanalu audio (muzyka gra normalnie)" "sound: without an audio channel (music plays on)" ;;
    gem) shift; sh "$0" "$@" 2>&1 | gemwrap ;;
    check) do_check "$2" ;;
    install) do_install "$2" "$3" ;;
    uninstall) do_uninstall ;;
    uninstall-arm)
        : > /tmp/mibdash.uninstall
        ( sleep 60; rm -f /tmp/mibdash.uninstall ) > /dev/null 2>&1 &
        m "Potwierdzone. W ciagu 60 s wybierz 'Odinstaluj - krok 2'." "Confirmed. Within 60 s choose 'Uninstall - step 2'." ;;
    uninstall-now)
        if [ -f /tmp/mibdash.uninstall ]; then rm -f /tmp/mibdash.uninstall; do_uninstall
        else m "Najpierw 'Odinstaluj - krok 1' (potwierdzenie), potem w ciagu 60 s krok 2." "First 'Uninstall - step 1' (confirm), then step 2 within 60 s."; fi ;;
    status) do_status ;;
    menu-on) rm -f "$HOME_DIR/menu.off"; sync; sayl "menu na liczniku: WLACZONE" "cluster menu: ON" ;;
    menu-off) : > "$HOME_DIR/menu.off"; sync; [ -x "$HOME_DIR/menu.sh" ] && sh "$HOME_DIR/menu.sh" hide; sayl "menu na liczniku: WYLACZONE (mapa zostaje)" "cluster menu: OFF (the map stays)" ;;
    autostart-on) rm -f "$HOME_DIR/menu.off" "$HOME_DIR/autostart.off"; sync; sayl "autostart: WLACZONY. Menu otworzy sie samo po przejsciu licznika na zakladke NAV (takze bez wpietego MIBDash OBD; dane pojawia sie po jego podlaczeniu)." "autostart: ON. The menu opens by itself when the cluster switches to the NAV tab (also without MIBDash OBD plugged in; data appear once it is connected)." ;;
    autostart-off) : > "$HOME_DIR/autostart.off"; sync; sayl "autostart: WYLACZONY (menu: klik rolka na zakladce NAV, gdy MIBDash OBD jest polaczony)" "autostart: OFF (menu: click the roller on the NAV tab when MIBDash OBD is connected)" ;;
    vu-on) rm -f "$HOME_DIR/vu.off"; sync; sayl "VU-meter na ekranie Media: WLACZONY (muzyka z Bluetooth). Zmiana widoczna w ciagu 5 s." "VU meter on the Media screen: ON (Bluetooth music). The change shows within 5 s." ;;
    vu-off) : > "$HOME_DIR/vu.off"; sync; sayl "VU-meter na ekranie Media: WYLACZONY. Zmiana widoczna w ciagu 5 s." "VU meter on the Media screen: OFF. The change shows within 5 s." ;;
    streetname-on|streetname_on) : > "$HOME_DIR/navilabel.off"; sync; sayl "nazwa ulicy / numer drogi na liczniku przy otwartym menu: POKAZYWANA (jak w mapie telefonu)" "street name / road number in the cluster with the menu open: SHOWN" ;;
    streetname-off|streetname_off) rm -f "$HOME_DIR/navilabel.off"; sync; sayl "nazwa ulicy / numer drogi na liczniku przy otwartym menu: UKRYWANA" "street name / road number in the cluster with the menu open: HIDDEN" ;;
    frame-auto|frame_auto) rm -f "$HOME_DIR/navilabel.mode"; sync; sayl "ramka nazwy ulicy przy menu: AUTOMATYCZNIE wedlug licznika (zmiana w ciagu 3 s przy otwartym menu)" "street name box with the menu: AUTOMATIC by the cluster (changes within 3 s with the menu open)" ;;
    frame-a|frame_a) set_frame 7 "A - szerokie spacje (licznik 4G8 920 933)" "A - em spaces (cluster 4G8 920 933)" ;;
    frame-f|frame_f) set_frame 2 "F - jedna spacja (licznik 4G8 920 935)" "F - one space (cluster 4G8 920 935)" ;;
    music-keys-on|music_keys_on) rm -f "$HOME_DIR/music_keys.off"; sync; sayl "muzyka przyciskami NAV (poprzedni) i mowy (nastepny) przy otwartym MIBDash: WLACZONA" "music with the NAV (previous) and voice (next) buttons while MIBDash is open: ON" ;;
    music-keys-off|music_keys_off) : > "$HOME_DIR/music_keys.off"; sync; sayl "muzyka przyciskami NAV i mowy: WYLACZONA (przyciski dzialaja fabrycznie)" "music with the NAV and voice buttons: OFF (stock button functions)" ;;
    open-click|open_click) rm -f "$HOME_DIR/open_hold"; sync; sayl "otwieranie menu na mapie NAV: KLIKNIECIE rolka (zmiana od razu)" "opening the menu on the NAV map: roller CLICK (works at once)" ;;
    open-hold|open_hold) : > "$HOME_DIR/open_hold"; sync; sayl "otwieranie menu na mapie NAV: PRZYTRZYMANIE rolki ponad 1 s; klikniecie zostaje dla mapy (zmiana od razu)" "opening the menu on the NAV map: HOLD the roller for over 1 s; a click stays with the map (works at once)" ;;
    bt-roller-on|bt-on) rm -f "$HOME_DIR/bt_roller.off"; sync; sayl "zmiana utworu rolka: WLACZONA" "track change with the roller: ON" ;;
    bt-roller-off|bt-off) : > "$HOME_DIR/bt_roller.off"; sync; sayl "zmiana utworu rolka: WYLACZONA" "track change with the roller: OFF" ;;
    car-auto) set_car gearbox auto ;;
    car-manual) set_car gearbox manual ;;
    car-diesel) set_car fuel diesel ;;
    car-petrol) set_car fuel petrol ;;
    car-30tdi) set_car engine 30tdi ;;
    car-30bitdi) set_car engine 30bitdi ;;
    car-20tdi) set_car engine 20tdi ;;
    # 1.0.2: DPF removed - only the DPF page in the cluster menu is hidden
    car-dpf-on) set_car dpf yes ;;
    car-dpf-off) set_car dpf removed ;;
    car-engine-auto)
        # beta9 (Ustawienia on the MMI screen): engine recognised automatically again
        if [ -f "$HOME_DIR/car.txt" ]; then grep -v "^engine=" "$HOME_DIR/car.txt" > "$HOME_DIR/car.txt.new"; mv -f "$HOME_DIR/car.txt.new" "$HOME_DIR/car.txt"; sync; fi
        sayl "silnik: rozpoznawany sam" "engine: recognised automatically" ;;
    car-show) m "auto: $(one_line "$HOME_DIR/car.txt")(domyslnie: automat, diesel, DPF jest, silnik rozpoznawany sam)" "car: $(one_line "$HOME_DIR/car.txt")(default: automatic, diesel, DPF fitted, engine recognised automatically)" ;;
    savelogs) do_savelogs "$2" ;;
    esp-update)
        [ -f "$HOME_DIR/esp/firmware.bin" ] || { m "Brak nowego programu MIBDash OBD - zainstaluj paczke MIBDash z karty SD." "No new MIBDash OBD program - install the MIBDash package from the SD card."; exit 0; }
        [ -f /tmp/mibdash_espver.txt ] || m "Uwaga: MIBDash OBD nie zglasza wersji - pierwsza wersja z aktualizacja przez Wi-Fi musi byc wgrana kablem USB." "Note: MIBDash OBD does not report its version - the first version with Wi-Fi updates must be flashed over USB."
        rm -f "$HOME_DIR/esp/result.txt"
        : > /tmp/mibdash.espupdate
        m "Wysylanie programu do MIBDash OBD ..." "Sending the program to MIBDash OBD ..."
        n=0
        while [ ! -f "$HOME_DIR/esp/result.txt" ] && [ $n -lt 60 ]; do sleep 1; n=$((n + 1)); done
        if [ -f "$HOME_DIR/esp/result.txt" ]; then cat "$HOME_DIR/esp/result.txt"; else m "Trwa jeszcze - sprawdz wynik w 'Status' za chwile." "Still running - check the result in 'Status' in a moment."; fi ;;
    arm) rm -f "$HOME_DIR/starting" "$HOME_DIR/fail1" "$HOME_DIR/fail2" "$HOME_DIR/disabled" "$HOME_DIR/start_off" "$HOME_DIR/start_off1"; sync; sayl "wlaczone ponownie - zadziala po restarcie MMI" "re-enabled - works after an MMI restart" ;;
    bt-next) : > /tmp/mibdash.btnext ;;
    bt-prev) : > /tmp/mibdash.btprev ;;
    log) for f in /tmp/mibdash.log /tmp/mibdash_obd.log /tmp/mibdash_script.log /tmp/mibdash_player.log; do echo "== $f"; tail -n 40 "$f" 2>/dev/null; done ;;
    *) sed -n '2,17p' "$0" ;;
esac
exit 0
