set -e; cd ~/caravan; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
G=/opt/gradle-8.14.3/lib/guava-33.4.6-jre.jar:/opt/gradle-8.14.3/lib/plugins/snakeyaml-2.0.jar:$(ls /opt/gradle-8.14.3/lib/failureaccess*.jar):/opt/gradle-8.14.3/lib/gson-2.10.jar
python3 /tmp/stubs.py; rm -rf /tmp/sc /tmp/pc /tmp/tc; mkdir -p /tmp/sc /tmp/pc /tmp/tc
javac -nowarn -proc:none --release 21 -cp $G -d /tmp/sc $(find /tmp/stubs -name '*.java') 2>&1 | grep -v ^Note | head -30
javac -encoding UTF-8 -proc:none --release 21 -cp /tmp/sc:$G -d /tmp/pc $(find src/main/java -name '*.java') 2>&1 | grep -v ^Note | head -40
javac -nowarn -proc:none -cp /tmp/pc:/tmp/sc:$G -d /tmp/tc /tmp/T.java /tmp/S.java /tmp/F.java /tmp/G.java /tmp/G2.java /tmp/U.java /tmp/H.java /tmp/K.java /tmp/Q.java /tmp/R.java /tmp/N.java /tmp/C.java /tmp/LF.java /tmp/BR.java /tmp/BY.java /tmp/GT.java /tmp/RV.java /tmp/PT.java /tmp/UP.java /tmp/SV.java /tmp/AC.java /tmp/MC.java /tmp/CM.java /tmp/CS.java /tmp/PV.java /tmp/RD.java /tmp/OE.java /tmp/CR.java /tmp/WT.java /tmp/AN.java /tmp/BG.java /tmp/MR.java /tmp/CP.java /tmp/FQ.java
cp -r src/main/resources/lang /tmp/pc/
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.U
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.MR
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.H
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.K
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.Q
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.R
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.N
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.C
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.LF
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.BR
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.BY
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.GT
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.RV
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.PT
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.UP
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.SV
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.CM
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.MC
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.CS
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.RD
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.OE
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.CR
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.WT
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.AN
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.BG
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.CP
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.FQ
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.T
java -Dstdout.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.S
java -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp /tmp/tc:/tmp/pc:/tmp/sc:$G me.qian2.caravan.F
