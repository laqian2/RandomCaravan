# 重新編譯、裝到 $S、重開伺服器、放一個打不死的 Bob 和一座大營
pgrep -f nogui >/dev/null && UP=1; C="bash /home/claude/driver/ctl.sh"; cd $S; [ -n "$UP" ] && $C stop >/dev/null 2>&1; bash /home/claude/driver/stub.sh; bash /home/claude/driver/pack.sh $S/plugins/RandomCaravan.jar 2>/dev/null; bash /home/claude/devtools/dev/real/build.sh $S; $C start | grep -i "error\|exception.*caravan"
$C send "t join Bob 0 0" "sleep 2" "t gm Bob SURVIVAL" "t op Bob" "time set 14000" "effect give Bob resistance infinite 9 true" "t do Bob caravan come ${1:-large}" "sleep 5" "t camps" | grep "CAMPS"
