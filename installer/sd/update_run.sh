#!/bin/sh
# MIBDash - run by final/finalScript.sh on the multimedia processor:
#   update_run.sh <card path> <HW> <medium>
# Installs (or updates) MIBDash. A file in the MIBDash folder whose name starts
# with UNINSTALL removes it instead; one starting with LOGS only saves logs.
# Everything is written to MIBDash/install_result.txt on the card.
PATH=/proc/boot:/bin:/usr/bin:/usr/sbin:/sbin:/mnt/app/armle/bin:/mnt/app/armle/sbin:/mnt/app/armle/usr/bin:/mnt/app/armle/usr/sbin:$PATH
export PATH

CARD=$1
PKG=$CARD/MIBDash
RESULT=$PKG/install_result.txt
if [ -f "$RESULT" ]; then
    N=1
    while [ -e "$PKG/install_result.$N.txt" ]; do N=`expr $N + 1`; done
    mv "$RESULT" "$PKG/install_result.$N.txt"
fi
MODE=install
for f in "$PKG"/*; do
    [ -f "$f" ] || continue
    case "${f##*/}" in
        *.sh) ;;
        [Uu][Nn][Ii][Nn][Ss][Tt][Aa][Ll][Ll]*) MODE=uninstall ;;
        [Ll][Oo][Gg][Ss]*) [ $MODE = install ] && MODE=logs ;;
        # rc12: language of GEM, messages and the cluster menu
        [Pp][Ll].[Tt][Xx][Tt]) MIBDASH_LANG=pl; export MIBDASH_LANG ;;
        [Ee][Nn].[Tt][Xx][Tt]) MIBDASH_LANG=en; export MIBDASH_LANG ;;
        # beta2: install on an unchecked MMI software, only when this file is there
        [Nn][Ii][Ee][Ss][Pp][Rr][Aa][Ww][Dd][Zz][Oo][Nn][Ee]*) MIBDASH_ANY_TRAIN=1; export MIBDASH_ANY_TRAIN ;;
    esac
done
# No "date" on this unit: numbered folders, never overwritten (the first
# backup holds the original lsd.sh).
N=1
# Outside the MIBDash folder, so copying a new package over it keeps them.
BK=$CARD/MIBDash_backup
while [ -e "$BK/$N" ]; do N=`expr $N + 1`; done
STAMP=$N
TOOL=$PKG/files/mibdash.sh
L=${MIBDASH_LANG:-$(cat ${MIBDASH_PERSIST:-/mnt/persist}/mibdash/lang.txt 2>/dev/null)}
{
    echo "MIBDash - instalacja z karty SD ($MODE)  HW=$2 medium=$3 karta=$CARD"
    if [ $MODE = uninstall ]; then
        if [ -f /mnt/persist/mibdash/mibdash.sh ]; then
            sh /mnt/persist/mibdash/mibdash.sh savelogs "$BK/$STAMP/logs_przed_usunieciem"
            sh /mnt/persist/mibdash/mibdash.sh uninstall
        else
            sh "$TOOL" uninstall
        fi
    elif [ $MODE = logs ]; then
        sh "$TOOL" savelogs
    else
        sh "$TOOL" install "$PKG/files" "$BK/$STAMP"
    fi
} > "$RESULT" 2>&1

if [ $MODE = install ] && grep -q "MIBDASH_INSTALL_OK" "$RESULT"; then
    # The green engineering menu (A6/A7 C7: lower left key + BACK), where the MIBDash
    # screen is: the same switch MIB Cluster Map and the MIB2 Toolbox set.
    if [ -x /mnt/app/eso/bin/apps/pc ] &&
       LD_LIBRARY_PATH=/mnt/app/root/lib-target:/eso/lib:/mnt/app/usr/lib:/mnt/app/armle/lib:/mnt/app/armle/lib/dll:/mnt/app/armle/usr/lib \
       IPL_CONFIG_DIR=/etc/eso/production \
           /mnt/app/eso/bin/apps/pc b:0:0xC002000D 1 >> "$RESULT" 2>&1; then
        if [ "$L" = en ]; then
            echo "Green menu (GEM) enabled: hold the lower-left button next to the knob and BACK together > mibdash" >> "$RESULT"
        else
            echo "Zielone menu (GEM) wlaczone: przytrzymaj razem lewy dolny przycisk przy pokretle i BACK > mibdash" >> "$RESULT"
        fi
    else
        if [ "$L" = en ]; then
            echo "Green menu (GEM): not enabled automatically - enable it with VCDS/OBDeleven (5F, adaptation, developer mode)." >> "$RESULT"
        else
            echo "Zielone menu (GEM): nie wlaczono automatycznie - wlacz je VCDS/OBDeleven (5F, adaptacja, developer mode)." >> "$RESULT"
        fi
    fi
    if [ "$L" = en ]; then
        echo "DONE. When the MMI has fully started, restart it: MENU + centre knob + upper-right button." >> "$RESULT"
    else
        echo "GOTOWE. Po pelnym uruchomieniu MMI zrob reset: MENU + srodkowe pokretlo + prawy gorny przycisk." >> "$RESULT"
    fi
fi
sync
