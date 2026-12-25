# 先跑 PV，再 python3 floating.py：每一塊擺設都要碰到地面，或碰到另一塊有支撐的，不然就是懸空
import glob,math,sys,os,itertools
sys.path.insert(0,os.path.dirname(__file__))
import numpy as np
from camp_view import boxes,MOB
bad=0;fs=sorted(glob.glob('/tmp/view/hill_*.txt'))
def pts(c):
    # 八個角加上邊和面的點，夠密就能判斷有沒有碰到
    n=7;t=np.linspace(0,1,n);o=c[0];a,b,d=c[4]-o,c[2]-o,c[1]-o
    return np.array([o+a*i+b*j+d*k for i in t for j in t for k in t])
for f in fs:
    land={(int(a[1]),int(a[2])):int(a[3])-64 for a in map(str.split,open(f)) if a[0]=='G'}
    P=[pts(c) for c,m in boxes(f) if m not in MOB.values()];names=[l.split()[1] for l in open(f) if l[0]=='B']
    assert len(P)==len(names)
    ok=[bool((p[:,1]<=np.array([land.get((math.floor(x),math.floor(z)),-9) for x,z in p[:,[0,2]]])+.07).any()) for p in P]
    lo=[p.min(0)-.05 for p in P];hi=[p.max(0)+.05 for p in P]
    go=True
    while go:
        go=False
        for i in range(len(P)):
            if ok[i]: continue
            for j in range(len(P)):
                if ok[j] and (lo[i]<=hi[j]).all() and (lo[j]<=hi[i]).all() and min(((P[i][k:k+49,None]-P[j][None])**2).sum(2).min() for k in range(0,343,49))<.035: ok[i]=go=True;break
    n=[names[i].split(':')[1]+str(P[i].mean(0).round(1).tolist()) for i in range(len(P)) if not ok[i]]
    if n: bad+=1;print('FLOAT',os.path.basename(f),n[:5])
print('floating:',bad,'of',len(fs))
