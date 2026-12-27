import yaml,json,re
R='/root/caravan/src/main/resources/';T=json.load(open(R+'lang/zh_tw.json'));A=yaml.safe_load(open(R+'advanced.yml'))
EN=json.load(open(R+'lang/en_us.json'));ge=lambda k:EN.get('caravan.'+k,k)
g=lambda k:T.get('caravan.'+k,k)
mob=dict(cat='貓',wolf='狼',fox='狐狸',panda='熊貓',rabbit='兔子',axolotl='六角恐龍',happy_ghast='快樂幽靈',turtle='海龜',goat='山羊',camel='駱駝',sniffer='嗅探獸',polar_bear='北極熊',armadillo='犰狳',chicken='雞',pig='豬',sheep='羊',cow='牛',horse='馬',llama='羊駝',mooshroom='哞菇')
VN=dict(cake='蛋糕',anvil='鐵砧',pufferfish='河豚',cactus='仙人掌',melon='西瓜',tnt='TNT',honey_block='蜂蜜磚',slime_block='史萊姆磚',jack_o_lantern='南瓜燈',chest='箱子',decorated_pot='飾紋陶罐',spore_blossom='孢子花',amethyst_cluster='紫水晶簇',red_mushroom_block='紅蘑菇',dragon_egg='龍蛋',diamond_block='鑽石磚',hay_block='乾草捆',diamond_sword='鑽石劍',netherite_sword='獄髓劍',elytra='鞘翅',netherite_ingot='獄髓錠',totem_of_undying='不死圖騰',nether_star='地獄之星',enchanted_golden_apple='附魔金蘋果',trident='三叉戟',mace='重錘',diamond='鑽石',painting='絕版畫',parrot='鸚鵡',frog='青蛙',bee='蜜蜂',allay='悅靈')
ENC={'compass': 'Compasses', 'hat': 'Hats', 'food': 'Novelty food', 'snack': 'Admin snacks', 'brew': 'Special brews', 'toss': 'Throwables', 'cocktail': 'Furious cocktail', 'dive': 'Diving potion', 'weapon': 'Silly weapons', 'charm': 'Charms', 'horn': 'Caravan horn', 'sound': 'Instruments', 'sack': 'Monster sacks', 'challenge': 'Challenge sacks', 'pet': 'Tiny and giant pets', 'baby': 'Forever babies', 'horse': 'Mounts', 'outfit': 'Dressed armor stands', 'decor': 'Builder trinkets', 'banner': 'Foreign banners', 'head': 'Decorative heads', 'headset': 'Head sets', 'kit': 'Building crates', 'box': 'Blind boxes', 'fake': 'Fakes'}
cats=[('horn','召團號角'),('compass','羅盤'),('hat','造型帽子'),('food','造型食物'),('snack','管理員點心'),('brew','特製藥水'),('toss','丟丟樂'),('cocktail','極致雞尾酒'),('dive','潛水藥水'),('weapon','搞怪武器'),('charm','護身符'),('sound','怪聲樂器'),('sack','怪物包'),('challenge','挑戰怪物包'),('pet','迷你與巨大寵物'),('baby','長不大的動物'),('horse','坐騎'),('outfit','造型盔甲座'),('decor','建築師小物'),('banner','異國旗幟'),('head','裝飾頭顱'),('headset','頭顱組合包'),('kit','建材箱'),('box','盲盒'),('fake','假貨')]
sell={}
import glob
who={}
for f in sorted(glob.glob(R+'merchants/*.yml')): who.update({k:v for k,v in yaml.safe_load(open(f)).items() if v.get('enabled',True)})
for t,v in who.items():
    n=g(v['name'][5:])
    for o in v['oddities'] or []: sell.setdefault(o,[]).append(n)
    sp=v.get('specialty') or [];
    for s in sp: sell.setdefault(s.split()[0],[]).append(n)
out=['# 特殊商品總表 Special items','','價格是底價（綠寶石），實際會乘上 0.8～1.3 的隨機波動和行情。雜貨郎和商隊長什麼都可能賣，下面不重複列。\nPrices are base prices in emeralds, before random swings and demand.','']
tot=0;chat=[]
for f,cn in cats:
    y=yaml.safe_load(open(R+'items/%s.yml'%f)) or {};rows=[];ns=[]
    for k,v in y.items():
        if not isinstance(v,dict): continue
        nn=v.get('name');en=ge(nn[5:]) if isinstance(nn,str) and nn.startswith('lang:') else k.replace('_',' ').title()
        n=v.get('name');args=v.get('name-args') or []
        if f in('baby','pet'): n=mob.get(k,k)
        elif isinstance(n,str) and n.startswith('lang:'):
            n=g(n[5:])
            if '%s' in n: n=n.replace('%s',' '.join(a.split('.')[-1] for a in args))
        elif isinstance(n,str) and n.startswith('vanilla:'): n=n.split('.')[-1]
        p=v.get('price',10);e=v.get('price-each');pr=f'{p}+每個{e}' if e else str(p)
        if v.get('needs'): pr+=' ＋ '+v['needs']
        n=re.sub(r'^([a-z_]+)',lambda m:VN.get(m[1],m[1]),str(n or k));e=e or 0
        if v.get('crate') and 'price' not in v: p=0;pr='照內容物'
        rows.append((n,pr,k,en));ns.append((n,p+(e or 0)))
    tot+=len(rows);out+=[f'## {cn} {ENC[f]}（{len(rows)}）','','販售 Sold by：'+('、'.join(sell.get(f,[])) or '商隊長'),'','| 名稱 | Name | 底價 Price | 代號 ID |','| --- | --- | --- | --- |']+[f'| {a} | {d} | {b} | `{f}.yml` {c} |' for a,b,c,d in rows]+['']
    chat.append((cn,len(rows),sell.get(f,[]),ns))
out[2]=f'共 {tot} 樣，不含每次隨機產生的東西。'+out[2]
open('/tmp/ITEMS.md','w').write('\n'.join(out))
for c in chat: print(c[0],c[1],'/'.join(c[2]),'|',', '.join(f'{a}{p}' for a,p in c[3]))
print(tot)
