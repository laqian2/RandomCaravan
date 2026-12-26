# 商團在真的伺服器分好幾刻到場，模擬測試一次做完
export JDK_JAVA_OPTIONS=-Dcaravan.at-once=true
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
G=/opt/gradle-8.14.3/lib/guava-33.4.6-jre.jar:/opt/gradle-8.14.3/lib/plugins/snakeyaml-2.0.jar:$(ls /opt/gradle-8.14.3/lib/failureaccess*.jar):/opt/gradle-8.14.3/lib/gson-2.10.jar
python3 /tmp/spig.py && rm -rf /tmp/sc_sp && mkdir -p /tmp/sc_sp && javac -nowarn -proc:none --release 21 -cp $G -d /tmp/sc_sp $(find /tmp/stubs_sp -name '*.java') 2>&1 | grep -v ^Note | head -20
javac -nowarn -proc:none -cp /tmp/tc:/tmp/pc:/tmp/sc_sp:$G -d /tmp/tc /tmp/SP.java /tmp/LF.java 2>&1 | grep -v Note
for t in SP LF BR BY GT RV PT UP SV CM CS MC U H K Q R N C S F; do echo "== $t"; java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc_sp:$G me.danny.caravan.$t 2>&1 | grep -E 'PASS|FAIL|Exception|Error|at me|Skipped' | cut -c1-230 | sort | uniq -c | grep -vE '^ +1 PASS' ; done
