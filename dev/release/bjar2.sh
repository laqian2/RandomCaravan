# build classes of RandomCaravan against stubs into /tmp/pc, then jar
set -e; cd /home/claude/src/RandomCaravan; unset JAVA_TOOL_OPTIONS JDK_JAVA_OPTIONS
G=/opt/gradle-8.14.3/lib/guava-33.4.6-jre.jar:/opt/gradle-8.14.3/lib/plugins/snakeyaml-2.0.jar:$(ls /opt/gradle-8.14.3/lib/failureaccess*.jar):/opt/gradle-8.14.3/lib/gson-2.10.jar
rm -rf /tmp/pcj /tmp/real; mkdir -p /tmp/pcj /tmp/real; javac -encoding UTF-8 -proc:none --release 21 -cp /tmp/sc:$G -d /tmp/pcj $(find src/main/java -name '*.java') 2>&1 | grep -v ^Note || true
B=/home/claude/sv/bundler; /usr/lib/jvm/java-25-openjdk-amd64/bin/javac -encoding UTF-8 -proc:none -nowarn --release 21 -cp "/tmp/pcj:$(ls $B/versions/*.jar):$(ls $B/libraries/*.jar | tr '\n' ':')" -d /tmp/real $(find src/main/java ! -name PaperServer.java -name '*.java') 2>&1 | grep error | head -3 || true
rm -rf /root/caravan/src; cp -r src /root/caravan/; mkdir -p /tmp/fr/release; bash /root/caravan/release.sh /tmp/fr /tmp/pcj; true
