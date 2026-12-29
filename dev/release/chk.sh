# 商團在真的伺服器分好幾刻到場，模擬測試一次做完
export JDK_JAVA_OPTIONS=-Dcaravan.at-once=true
cd /root/caravan;rm -rf /tmp/x;mkdir -p /tmp/x; (bash /tmp/build.sh > /tmp/out.txt 2>&1); grep -A4 'error:' /tmp/out.txt | cut -c1-300 | head -30; grep -E '^FAIL |Exception in|at me|Skipped|kipped an' /tmp/out.txt | cut -c1-500|awk '!a[$0]++'|head -40; grep -c ^PASS /tmp/out.txt
