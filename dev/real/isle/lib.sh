export S=/home/claude/iso LANG=C.UTF-8 LC_ALL=C.UTF-8; C="bash /home/claude/src/RandomEncounters/dev/real/ctl.sh"
say() { echo "$1" > $S/in; }
till() { for i in $(seq ${2:-500}); do grep -q "$1" $S/run.log && return 0; sleep 1; done; echo "TIMEOUT $1"; return 1; }
halt() { $C stop >/dev/null 2>&1; for i in $(seq 200); do pgrep -f nogui >/dev/null || break; sleep 1; done; pkill -f 'sleep infinity'; }
