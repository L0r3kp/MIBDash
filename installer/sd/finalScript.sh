#!/bin/ksh
# MIBDash - final script of the SD card update (REM > Update > SD).
# Runs on the RCC processor (only ksh builtins, touch and "on"); everything
# else runs on the multimedia processor through final/update_run.sh, which
# writes MIBDash/install_result.txt on the card.
# Based on MIB Cluster Map's and the MQB Coding MIB2 Toolbox's final scripts.

echo FinalScript for HW ${1} on medium ${2}...

VOLUME="${2}"
if [ -z "$VOLUME" ] || [ ! -d "$VOLUME/MIBDash" ]; then
    if [ -d /net/mmx/fs/sda0/MIBDash ]; then
        VOLUME=/net/mmx/fs/sda0
    elif [ -d /net/mmx/fs/sdb0/MIBDash ]; then
        VOLUME=/net/mmx/fs/sdb0
    else
        echo MIBDash folder not found on an SD card.
        touch /tmp/SWDLScript.Result
        exit 0
    fi
fi
case "$VOLUME" in
    /net/*/*) LOCAL=/${VOLUME#/net/*/} ;;
    *) LOCAL=$VOLUME ;;
esac

on -f mmx /bin/mount -uw $VOLUME
TRACE=$VOLUME/MIBDash/final_trace.txt
{
    echo "==== run"
    echo "FinalScript: HW=${1} medium=${2} card=$VOLUME mmx-path=$LOCAL"
} >> $TRACE 2>&1
on -f mmx /bin/sh $LOCAL/MIBDash/final/update_run.sh $LOCAL "${1}" "${2}" >> $TRACE 2>&1
echo "update_run.sh returned $?" >> $TRACE 2>&1
on -f mmx /bin/mount -ur $VOLUME

echo Done.
touch /tmp/SWDLScript.Result
