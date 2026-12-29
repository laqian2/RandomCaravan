export S=${S:-/home/claude/sv} LANG=C.UTF-8 LC_ALL=C.UTF-8; C="bash /home/claude/src/RandomEncounters/dev/real/ctl.sh"; cd /home/claude/src
$C stop >/dev/null 2>&1; P=$S/plugins; rm -rf $P/update $P/Random* $P/Isle.jar $P/Soak.jar
for r in RandomCaravan RandomEncounters RandomEvents RandomFishing; do git -C $r show origin/main:release/$r.jar > $P/$r.jar; done; cp /tmp/n/RandomScenery.jar $P/
$C start >/dev/null 2>&1; $C stop >/dev/null 2>&1
python3 - "$P" <<'P'
import sys,re
P=sys.argv[1]+'/'
def ed(f,*rs):
    s=open(P+f,encoding='utf8').read()
    for a,b in rs:
        assert re.search(a,s,re.M|re.S),(f,a); s=re.sub(a,lambda m:b,s,count=1,flags=re.M|re.S)
    open(P+f,'w',encoding='utf8').write(s)
ed('RandomFishing/advanced.yml',(r'"河流 \| Rivers"','"大河 | Big rivers"'),(r'^places:\n','places:\n  my_place:\n    name: "我的湖 | Mine"\n    biomes: [plains]\n'),(r'^    size: 2\.2','    size: 3.3'),(r'^  odd:\n    item: rotten_flesh.*?absurd: 12\n',''),(r'^baits:\n','baits:\n  my_bait:\n    item: honeycomb\n    name: "蜂蜜餌 | Honey"\n    fish: 1.5\n'),(r'high-above: 30','high-above: 31'))
open(P+'RandomFishing/fish/mine.yml','w').write('qian_fish:\n  name: "自己的魚 | Mine"\n  item: cod\n  rarity: rare\n  length: [20, 90]\n  place: [my_place]\n')
ed('RandomEncounters/parts.yml',(r'^tent_a:\n  foot: \S+ \S+','tent_a:\n  foot: 2.7 2.7'),(r'^guitar:.*?\n\n',''),(r'\Z','\nmy_chair:\n  foot: 0.5 0.5\n  kinds: seat\n  pieces:\n    - "$plank 0 0.45 0 | 0.6 0.08 0.6"\n'))
ed('RandomEncounters/loot.yml',(r'  camp:\n    rolls: 2-3','  camp:\n    rolls: 4-5'),(r'^loot:\n','loot:\n  my_loot:\n    rolls: 1\n    items: [1 bread *1]\n'),(r'^soups:\n','soups:\n  mine:\n    items: [apple]\n    effects: ["speed 10"]\n    color: red_wool\n    say: "好 | ok"\n'))
ed('RandomEncounters/advanced.yml',(r'^styles:\n','styles:\n  my_style:\n    biomes: [cherry_grove]\n    cloth: [red_wool]\n'),(r'^  base:\n    biomes: \[\]\n    cloth: \[green_terracotta','  base:\n    biomes: []\n    cloth: [lime_wool'))
ed('RandomEvents/models.yml',(r'^duck:(.*?)\n  beat: \d+','duck:\n  beat: 7'),(r'\Z','\nmy_bird:\n  beat: 6\n  parts:\n    - "white_wool; at 0 0 0; size 0.3 0.3 0.3"\n'))
P
cp /tmp/n/*.jar $P/; h() { (cd $P; find Random* -name '*.yml' -not -path '*/.defaults/*' | sort | xargs md5sum) > $1; }
$C start > /dev/null 2>&1; cp $S/run.log /tmp/run_a.log; $C stop > /dev/null 2>&1; h /tmp/m1; $C start >/dev/null 2>&1; h /tmp/m2; diff /tmp/m1 /tmp/m2 && echo second-same
cd $P; ls -d RandomE*/parts.yml RandomEvents/models.yml 2>&1 | grep -v cannot; grep -rn "大河\|我的湖\|size: 3.3\|蜂蜜餌\|foot: 2.7 2.7\|^my_\|rolls: 4-5\|lime_wool\|beat: 7$\|high-above\|^  mine:" --include=*.yml Random* | grep -v "defaults\|backup\|example" | cut -c1-120; echo gone: $(grep -rlE "^guitar:|^odd:.*|item: rotten_flesh" RandomEncounters/parts RandomFishing/baits); grep -c "^styles\|^places\|^baits\|^loot:" RandomEncounters/advanced.yml RandomFishing/advanced.yml RandomEncounters/loot.yml
grep -E "\[Random.*(搬|種|items|略過|WARN|錯)" /tmp/run_a.log | cut -c1-230
$C send "gamerule spawn_mobs false" "time set 3000" "weather clear 100000s" "t join A 0 0" "sleep 8" "t op A" "t gm A CREATIVE" "t do A encounter come" "sleep 3" "t do A encounter come" "t do A event come whale" "t do A event come meteorite" "t do A fishing give qian_fish" "t do A fishing give bait my_bait" "t do A caravan come" "sleep 20" "t count" "fishing reload" "encounter reload" "event reload" "caravan reload" "sleep 2" "event clear" "encounter clear" "fishing clear" "caravan clear" "sleep 4" "t count" | grep -E "CHAT|INV|COUNT|WARN|ERR|BAR|撿|NAP" | grep -v Discovery | cut -c12-190
echo "== kill"; $C send "t do A encounter come" "t do A event come whale" "t do A caravan come" "sleep 12" "t count" "save-all flush" | grep COUNT; $C kill >/dev/null 2>&1; $C start >/dev/null; $C send "t join A 0 0" "sleep 12" "t count" | grep COUNT
grep -hE "Exception|SEVERE" /tmp/run_a.log $S/run.log | grep -vE "authlib|nknownHost|PKIX|MinecraftClient|discovery"; $C stop >/dev/null; echo FIN
