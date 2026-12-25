(bash $1 > /tmp/r.txt 2>&1; echo done >> /tmp/r.txt) &
for i in $(seq 110); do sleep 3; tail -1 /tmp/r.txt | grep -q done && break; done; grep -E '^[0-9]+$|FAIL|rror|\^|Exception|at me' /tmp/r.txt | cut -c1-300 | head -24
