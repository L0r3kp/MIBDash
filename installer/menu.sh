#!/bin/sh
# MIBDash - switches the cluster NAV window between the map and our menu.
# Run by the HMI (MIBDash.jar, class Menu), which serves the pictures:
#   menu.sh start   start one stream-player reading tcp://127.0.0.1:19830
#   menu.sh hide    make sure it is gone and the map is back
#   menu.sh gs FILE dmdt state (read only) into FILE
# Exit: 0 ok, 2 another stream-player runs (phone connected),
#       4 the player did not start, 5 bad command.
# Same player and the same cluster values as display tests D1 and D2.
PATH=/proc/boot:/bin:/usr/bin:/usr/sbin:/sbin:/mnt/app/armle/bin:/mnt/app/armle/sbin:/mnt/app/armle/usr/bin:/mnt/app/armle/usr/sbin:$PATH
export PATH

HOME_DIR=/mnt/persist/mibdash
# /tmp on this unit takes no folders (mkdir: Function not implemented), so flat names
LOG=/tmp/mibdash_script.log
PLAYER_LOG=/tmp/mibdash_player.log
PIDFILE=/tmp/mibdash_player.pid
# P6c: own copy of the ClusterMap player (GPLv3, see stream-player.NOTICE.txt),
# so the menu works without ClusterMap installed; ClusterMap's copy otherwise.
PLAYER_OWN=$HOME_DIR/bin/stream-player
PLAYER_CM=/mnt/app/navigation/stream-player
if [ -x "$PLAYER_OWN" ]; then PLAYER=$PLAYER_OWN; else PLAYER=$PLAYER_CM; fi
# ClusterMap's settings, when it is installed (the player reads them itself)
CM_CONF=/eso/lib/gal_dualscreen/gal_dualscreen.conf
PORT=19830
# beta4: while it exists, ClusterMap (yield support) keeps its player off the
# cockpit window; Menu touches it every 60 s, it expires after 10 min untouched
YIELD=/tmp/clustermap.yield

for f in "$LOG" "$PLAYER_LOG"; do
    if [ -f "$f" ] && [ "$(ls -ln "$f" | awk '{ print $5 }')" -gt 65536 ]; then
        mv -f "$f" "$f.old"
    fi
done
exec >> "$LOG" 2>&1 < /dev/null
echo "--- $*"

our_pid() {
    p=$(cat "$PIDFILE" 2>/dev/null)
    case "$p" in ''|*[!0-9]*) return 1 ;; esac
    kill -0 "$p" 2>/dev/null || return 1
    echo "$p"
}
other_player() {
    mine=$(our_pid)
    pidin ar 2>/dev/null | awk -v mine="$mine" '$2 ~ /(^|\/)stream-player$/ && $1 != mine { print $1; exit }'
}
dmdt_run() (
    cd /eso || exit 1
    if [ -r "$HOME_DIR/lib/libdmdt_flush.so" ]; then
        LD_PRELOAD="$HOME_DIR/lib/libdmdt_flush.so"
        export LD_PRELOAD
    fi
    LD_LIBRARY_PATH=/eso/lib:/lib:/usr/lib IPL_CONFIG_DIR=/etc/eso/production ./bin/apps/dmdt "$@"
)
current_view() {
    dmdt_run gs | awk '
        $1 == "context" && $2 == "id:" { cockpit = ($3 == 73); next }
        cockpit && $1 ~ /^[0-9]+$/ { print $1; exit }'
}
# The player gives the map back itself when it stops (D1, D2). Second safety
# net with the commands from the earlier roller tests.
restore_map() {
    v=$(current_view)
    case "$v" in
        ''|33) echo "view: ${v:-unknown}" ; return 0 ;;
    esac
    echo "view was $v, routing back to 33"
    dmdt_run dc 73 33
    dmdt_run sc 4 73
    echo "view now $(current_view)"
}
stop_ours() {
    p=$(our_pid) || { rm -f "$PIDFILE"; return 0; }
    echo "stop player $p"
    kill -TERM "$p" 2>/dev/null
    n=0
    while kill -0 "$p" 2>/dev/null && [ "$n" -lt 5 ]; do
        sleep 1
        n=$((n + 1))
    done
    if kill -0 "$p" 2>/dev/null; then
        echo "player $p still running after 5 s, kill -9"
        kill -9 "$p" 2>/dev/null
        sleep 1
    fi
    rm -f "$PIDFILE"
}

case "$1" in
start)
    [ -x "$PLAYER" ] || { echo "missing $PLAYER"; exit 4; }
    # beta4: ask ClusterMap (with yield support, PR #270) to keep off the
    # window while the menu shows, also if the phone connects later; an older
    # ClusterMap ignores the file and we refuse as before
    : > "$YIELD"
    other=$(other_player)
    if [ -n "$other" ]; then
        echo "another stream-player runs (pid $other): asking ClusterMap to yield"
        n=0
        while [ -n "$(other_player)" ] && [ "$n" -lt 4 ]; do
            sleep 1
            n=$((n + 1))
        done
        other=$(other_player)
        if [ -n "$other" ]; then
            rm -f "$YIELD"
            echo "another stream-player runs (pid $other): phone connected? refused"
            exit 2
        fi
        echo "ClusterMap yielded after ${n} s"
    fi
    stop_ours
    echo "==== start (stream from the HMI, $PLAYER)" >> "$PLAYER_LOG"
    (
        trap '' 1
        # without ClusterMap the player finds no settings of its own: it reads
        # ./gal_dualscreen.conf last, so start it in our folder, which has one
        if [ ! -f "$CM_CONF" ]; then cd "$HOME_DIR" || true; fi
        GAL_VC_CONTEXT=73
        GAL_VC_DISPLAY=4
        GAL_VC_DISPLAYABLE_ID=3
        GAL_VC_RESTORE_DISPLAYABLE_ID=33
        LD_LIBRARY_PATH=/eso/lib:/mnt/app/usr/lib:/mnt/app/armle/lib:/mnt/app/armle/graphics:/mnt/app/armle/lib/dll:/mnt/app/armle/usr/lib:/mnt/app/root/lib-target
        export GAL_VC_CONTEXT GAL_VC_DISPLAY GAL_VC_DISPLAYABLE_ID GAL_VC_RESTORE_DISPLAYABLE_ID LD_LIBRARY_PATH
        exec "$PLAYER" --no-ack "tcp://127.0.0.1:$PORT"
    ) >> "$PLAYER_LOG" 2>&1 < /dev/null &
    echo $! > "$PIDFILE"
    sleep 1
    if our_pid > /dev/null; then
        echo "player running, pid $(cat "$PIDFILE")"
        # beta3: once per MMI start, the display manager's state with the menu
        # shown (read only; for the street name label investigation)
        if [ ! -f /tmp/mibdash_dmdt_menu.txt ]; then
            ( sleep 4; dmdt_run gs > /tmp/mibdash_dmdt_menu.txt 2>&1 ) > /dev/null 2>&1 &
        fi
        exit 0
    fi
    echo "player exited at once, see $PLAYER_LOG"
    rm -f "$PIDFILE" "$YIELD"
    restore_map
    exit 4
    ;;
hide)
    # the player ends by itself once the HMI closes the stream; give it 2 s
    n=0
    while our_pid > /dev/null && [ "$n" -lt 2 ]; do
        sleep 1
        n=$((n + 1))
    done
    stop_ours
    sleep 1
    restore_map
    # beta4: give the window back to ClusterMap (it starts its player again)
    if [ -f "$YIELD" ]; then rm -f "$YIELD"; echo "yield file removed"; fi
    # beta3: once per MMI start, the same with the map back (read only)
    [ -f /tmp/mibdash_dmdt_map.txt ] || dmdt_run gs > /tmp/mibdash_dmdt_map.txt 2>&1
    exit 0
    ;;
gs)
    # beta3: display manager state into a file (read only), for "Save logs"
    [ -n "$2" ] && dmdt_run gs > "$2" 2>&1
    exit 0
    ;;
*)
    sed -n '2,8p' "$0"
    exit 5
    ;;
esac
