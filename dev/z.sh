unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS;G=/opt/gradle-8.14.3/lib/guava-33.4.6-jre.jar:/opt/gradle-8.14.3/lib/plugins/snakeyaml-2.0.jar:$(ls /opt/gradle-8.14.3/lib/failureaccess*.jar):/opt/gradle-8.14.3/lib/gson-2.10.jar
javac -encoding UTF-8 -nowarn -proc:none --release 21 -cp /tmp/sc:$G -d /tmp/pc $(find /root/caravan/src/main/java -name '*.java') 2>&1 | grep -v Note
javac -nowarn -proc:none -cp /tmp/tc:/tmp/pc:/tmp/sc:$G -d /tmp/tc /tmp/Z.java 2>&1 | grep -v Note; java -Dstdout.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.danny.caravan.Z 2>/dev/null | grep ROLL
