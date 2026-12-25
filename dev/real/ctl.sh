# ctl.sh start|send "cmd"...|stop|kill ; server dir in $S
S=${S:?先設定 S=伺服器資料夾}; cd "$S"
case $1 in
start) unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; rm -f in; mkfifo in; : > run.log; (sleep infinity > in & echo $! > hold.pid; exec /usr/lib/jvm/java-25-openjdk-amd64/bin/java -Xmx3G ${JARGS} -jar ${JAR:-spigot-26.3.jar} nogui < in >> run.log 2>&1) & 
 for i in $(seq 120); do sleep 1; grep -q 'Done (' run.log && break; done; grep -E 'Done \(|RandomCaravan|ERROR|Exception' run.log | head -20;;
send) shift; n=$(wc -l < run.log); for c in "$@"; do case "$c" in sleep*) $c;; *) echo "$c" > in; sleep 0.4;; esac; done; sleep 0.6; tail -n +$((n+1)) run.log | cut -c1-900;;
stop) echo stop > in; for i in $(seq 60); do sleep 1; pgrep -f "nogui" >/dev/null || break; done; kill $(cat hold.pid); tail -8 run.log;;
kill) pkill -9 -f 'jar nogui'; kill $(cat hold.pid);;
esac
