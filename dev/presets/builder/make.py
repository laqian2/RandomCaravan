import re
W=dict(oak='橡木',spruce='杉木',birch='白樺木',dark_oak='黑橡木',jungle='叢林木',acacia='相思木',cherry='櫻花木',mangrove='紅樹林木')
K=[] # id,名稱,內容,權重
def k(i,n,c,w=10): K.append((i,n,c,w))
S=' 64'
def m(*a): 
    out=[]
    for x in a:
        name,_,n=x.partition('*'); out+= [name+S]*int(n or 1)
    return out
k('stone','石頭整箱',m('STONE*9'),16)
k('cobble','鵝卵石整箱',m('COBBLESTONE*9'),12)
k('stone_set','石頭套組',m('STONE*3','SMOOTH_STONE*2','STONE_STAIRS*2','STONE_SLAB*2'),16)
k('stone_brick','石磚套組',m('STONE_BRICKS*4','STONE_BRICK_STAIRS*2','STONE_BRICK_SLAB*2','STONE_BRICK_WALL'),18)
k('cobble_set','鵝卵石套組',m('COBBLESTONE*3','MOSSY_COBBLESTONE*2','COBBLESTONE_STAIRS*2','COBBLESTONE_SLAB','COBBLESTONE_WALL'),12)
k('three_stones','三色石套組',m('ANDESITE','POLISHED_ANDESITE*2','DIORITE','POLISHED_DIORITE*2','GRANITE','POLISHED_GRANITE*2'),14)
k('deepslate','深板岩套組',m('COBBLED_DEEPSLATE*2','POLISHED_DEEPSLATE*2','DEEPSLATE_BRICKS*2','DEEPSLATE_BRICK_STAIRS*2','DEEPSLATE_BRICK_SLAB'),16)
k('slate_roof','深板岩瓦屋頂套組',m('DEEPSLATE_TILES*3','DEEPSLATE_TILE_STAIRS*4','DEEPSLATE_TILE_SLAB*2'),14)
k('tuff','凝灰岩套組',m('TUFF*2','POLISHED_TUFF*2','TUFF_BRICKS*2','TUFF_BRICK_STAIRS*2','TUFF_BRICK_SLAB'),8)
k('brick','紅磚套組',m('BRICKS*4','BRICK_STAIRS*2','BRICK_SLAB*2','BRICK_WALL'),12)
k('sandstone','砂岩套組',m('SANDSTONE*2','SMOOTH_SANDSTONE*2','CUT_SANDSTONE*2','SANDSTONE_STAIRS*2','SANDSTONE_SLAB'),10)
k('blackstone','黑石套組',m('BLACKSTONE*2','POLISHED_BLACKSTONE*2','POLISHED_BLACKSTONE_BRICKS*2','POLISHED_BLACKSTONE_BRICK_STAIRS*2','POLISHED_BLACKSTONE_BRICK_SLAB'),8)
k('quartz','石英套組',m('QUARTZ_BLOCK*2','SMOOTH_QUARTZ*2','SMOOTH_QUARTZ_STAIRS','SMOOTH_QUARTZ_SLAB')+['QUARTZ_PILLAR 32'],8)
for w,n in W.items():
    U=w.upper()
    k('wood_'+w,n+'套組',[U+'_LOG 32']+m(U+'_PLANKS*2',U+'_STAIRS*2',U+'_SLAB',U+'_FENCE')+[U+'_DOOR 16',U+'_TRAPDOOR 16'],{'oak':16,'spruce':16,'dark_oak':14,'birch':12}.get(w,8))
k('glass','玻璃套組',m('GLASS*5','GLASS_PANE*3'),16)
k('concrete_plain','黑白灰混凝土套組',m('WHITE_CONCRETE*3','LIGHT_GRAY_CONCRETE*2','GRAY_CONCRETE*2','BLACK_CONCRETE*2'),14)
k('concrete_warm','暖色混凝土套組',m('RED_CONCRETE','ORANGE_CONCRETE','YELLOW_CONCRETE','BROWN_CONCRETE','PINK_CONCRETE'),6)
k('concrete_cool','冷色混凝土套組',m('BLUE_CONCRETE','LIGHT_BLUE_CONCRETE','CYAN_CONCRETE','GREEN_CONCRETE','LIME_CONCRETE'),6)
k('terracotta','素雅陶土套組',m('TERRACOTTA*2','WHITE_TERRACOTTA*2','LIGHT_GRAY_TERRACOTTA','BROWN_TERRACOTTA','ORANGE_TERRACOTTA','YELLOW_TERRACOTTA'),10)
k('ground','填土造景套組',m('DIRT*4','GRASS_BLOCK*2','COARSE_DIRT','GRAVEL','MOSS_BLOCK'),14)
k('sand','沙子和礫石整箱',m('SAND*6','GRAVEL*3'),12)
k('site','工地套組',m('SCAFFOLDING*4','LADDER','TORCH*2')+['LANTERN 32','WATER_BUCKET 1','CRAFTING_TABLE 2','STONECUTTER 1'],16)
t='''# 日常建材：給喜歡蓋東西的伺服器｜Everyday building materials
# 每一段是一個裝滿建材的木桶，放下就能打開。crate 填「物品 數量」，最多 27 格
# weight 越大越常出現。price 不寫就照內容物自動算，discount 是折扣（0.4＝四折）
# 不想賣哪一種，加一行 enabled: false。改完打 /caravan reload

'''
for i,n,c,w in K: t+=f'{i}:   # {n}\n  item: barrel\n  name: "{n}"\n  crate: [{", ".join(c)}]\n  discount: 0.4\n  stock: 3\n  weight: {w}\n\n'
open('/home/claude/friend/pack/items/material.yml','w').write(t)
s=open('/home/claude/friend/base/advanced.yml',encoding='utf8').read()
def r(a,b):
    global s
    assert s.count(a)==1,(s.count(a),a); s=s.replace(a,b)
B='STONE|SMOOTH_STONE.*|COBBLESTONE|MOSSY_COBBLESTONE|(POLISHED_)?(ANDESITE|DIORITE|GRANITE|DEEPSLATE|TUFF|BLACKSTONE|BASALT)|COBBLED_DEEPSLATE|DEEPSLATE_(BRICKS|TILES)|.*_BRICKS|BRICKS|CALCITE|PACKED_MUD|(SMOOTH_|CUT_)?(RED_)?SANDSTONE|(RED_)?SAND|GRAVEL|CLAY|DIRT|GRASS_BLOCK|MOSS_BLOCK|(OAK|SPRUCE|BIRCH|JUNGLE|ACACIA|DARK_OAK|PALE_OAK|MANGROVE|CHERRY)_(LOG|PLANKS|STAIRS|SLAB|FENCE|DOOR|TRAPDOOR)|(STONE|COBBLESTONE|STONE_BRICK|DEEPSLATE_BRICK|DEEPSLATE_TILE|BRICK|SANDSTONE)_(STAIRS|SLAB|WALL)|BAMBOO_(BLOCK|PLANKS|MOSAIC)|GLASS|GLASS_PANE|.*STAINED_GLASS|.*_CONCRETE|.*_WOOL|TERRACOTTA|(WHITE|LIGHT_GRAY|GRAY|BROWN|ORANGE|YELLOW|RED)_TERRACOTTA|QUARTZ_BLOCK|SMOOTH_QUARTZ|SNOW_BLOCK|SCAFFOLDING|LADDER|LANTERN|IRON_BARS|IRON_CHAIN'
r('''    builder:   # 建築師｜Builder
      name: "建築師"
''','''    mason:   # 建材行：石頭、木材、玻璃這些日常建材｜Everyday building materials
      name: "建材行"
      comes: 75              # 每趟有多少機率會來 (%)
      goods: '%s'
      specialty: [material 6]   # 固定多賣幾箱 items/material.yml 裡的建材
      oddities: [added]
      gear: false
    builder:   # 建築師｜Builder
      name: "建築師"
      comes: 95              # 每趟有多少機率會來 (%%)
'''.replace('%%','%').replace("'%s'","'"+B+"'"))
r('specialty: [kit 3, headset 2, head 4]','specialty: [material 3, kit 3, headset 2, head 3]')
r('comes: 65 ','comes: 30 ')
i=s.index('    kit: 0 ');s=s[:i]+'    material: 0              # 日常建材：建築師和建材行專賣｜Everyday materials, sold by the builder and mason\n'+s[i:]
open('/home/claude/friend/pack/advanced.yml','w',encoding='utf8').write(s)
print(len(K))
