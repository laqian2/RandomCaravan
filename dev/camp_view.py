# 用法：先跑 PV，再 python3 camp_view.py。把 /tmp/view/*.txt 畫成 /tmp/view/camps.png，看造型和有沒有互相穿插
import glob,math,os,numpy as np
from PIL import Image,ImageDraw
COL=dict(stripped_spruce_log=(116,90,54),spruce_planks=(115,85,49),dark_oak_planks=(67,43,20),white_terracotta=(210,178,161),green_terracotta=(76,83,42),brown_terracotta=(77,51,36),light_gray_terracotta=(135,107,98),white_wool=(234,236,237),gray_wool=(63,68,72),lantern=(240,190,90),campfire=(240,140,40),spruce_log=(59,38,17),barrel=(134,100,59),hay_block=(170,140,30))
COL.update({k+'_terracotta':v for k,v in dict(red=(143,61,47),orange=(162,84,38),yellow=(186,133,35),lime=(104,118,53),cyan=(87,91,91),blue=(74,60,91),purple=(118,70,86),magenta=(150,88,109),pink=(162,78,79),light_blue=(113,109,138),gray=(58,42,36),black=(37,23,16)).items()})
COL.update(packed_mud=(142,107,80),brown_wool=(114,72,41),light_gray_wool=(142,142,135),cauldron=(60,60,62),brown_mushroom_block=(150,112,82),oak_log=(110,86,52),iron_block=(210,210,210),candle=(233,205,150),light_blue_stained_glass=(110,150,190))
MOB=dict(WanderingTrader=(60,90,160),TraderLlama=(200,180,140),Vindicator=(90,95,95),Pillager=(110,70,60))
W,H=760,520
def R(rx,rz):
    a=np.array([[1,0,0],[0,math.cos(rx),-math.sin(rx)],[0,math.sin(rx),math.cos(rx)]]);b=np.array([[math.cos(rz),-math.sin(rz),0],[math.sin(rz),math.cos(rz),0],[0,0,1]]);return a@b
def boxes(f):
    for l in open(f):
        p=l.split()
        if p[0]=='G': continue
        if p[0]=='B':
            v=list(map(float,p[2:]));n=p[1].split(':')[1].split('[')[0]
            c=np.array([[x,y,z] for x in(0,1) for y in(0,1) for z in(0,1)],float)*v[6:9]
            c=(R(v[9],v[10])@c.T).T+v[3:6];t=math.radians(v[11]);y=np.array([[math.cos(t),0,-math.sin(t)],[0,1,0],[math.sin(t),0,math.cos(t)]])
            yield (y@c.T).T+np.array([v[0],v[1]-64,v[2]]),COL.get(n,(150,110,85))
        else:
            n=p[1].split('$')[0].split('@')[0];x,y,z=map(float,p[2:5]);w=.45 if 'Llama' in n else .3;h=1.9
            if n in MOB: yield np.array([[x+i*w,y-64+j*h,z+k*w] for i in(-1,1) for j in(0,1) for k in(-1,1)],float),MOB[n]
F=[(0,1,3,2),(4,6,7,5),(0,4,5,1),(2,3,7,6),(0,2,6,4),(1,5,7,3)]
def draw(f,az,el=28,scale=None,span=9):
    img=np.full((H,W,3),(150,175,205),np.uint8).astype(float);zb=np.full((H,W),1e9)
    a,e=math.radians(az),math.radians(el);s=scale or W/(span*2.6)
    V=np.array([[math.cos(a),0,-math.sin(a)],[-math.sin(a)*math.sin(e),math.cos(e),-math.cos(a)*math.sin(e)],[-math.sin(a)*math.cos(e),-math.sin(e),-math.cos(a)*math.cos(e)]])
    def quad(q,c,n):
        p=(V@q.T).T;sx=W/2+p[:,0]*s;sy=H*.56-p[:,1]*s;x0,x1=max(0,int(sx.min())),min(W-1,int(sx.max())+1);y0,y1=max(0,int(sy.min())),min(H-1,int(sy.max())+1)
        if x0>=x1 or y0>=y1:return
        X,Y=np.meshgrid(np.arange(x0,x1),np.arange(y0,y1))
        for t in((0,1,2),(0,2,3)):
            ax,ay,bx,by,cx,cy=sx[t[0]],sy[t[0]],sx[t[1]],sy[t[1]],sx[t[2]],sy[t[2]];d=(by-cy)*(ax-cx)+(cx-bx)*(ay-cy)
            if abs(d)<1e-6: continue
            u=((by-cy)*(X-cx)+(cx-bx)*(Y-cy))/d;v=((cy-ay)*(X-cx)+(ax-cx)*(Y-cy))/d;w=1-u-v
            zz=u*p[t[0],2]+v*p[t[1],2]+w*p[t[2],2];m=(u>=-1e-6)&(v>=-1e-6)&(w>=-1e-6)&(zz<zb[y0:y1,x0:x1])
            zb[y0:y1,x0:x1][m]=zz[m];img[y0:y1,x0:x1][m]=c
    g=span;land={(int(a[1]),int(a[2])):int(a[3])-64 for a in map(str.split,open(f)) if a[0]=='G'}
    for i in range(-g,g+1):
        for k in range(-g+2,g-1):
            y=land.get((i,k),0)
            for q in F if land else ():
                b=np.array([[i+x,y-2+2*h,k+z] for x in(0,1) for h in(0,1) for z in(0,1)],float)[list(q)]
                quad(b,np.array((104,140,72) if (b[:,1]==y).all() else (120,90,60))*(1 if (i+k)%2 else .95),None)
            if not land: quad(np.array([[i-.5,0,k-.5],[i+.5,0,k-.5],[i+.5,0,k+.5],[i-.5,0,k+.5]],float),np.array((62,98,190) if 'boat' in f else (104,140,72))*(1 if (i+k)%2 else .95),None)
    L=np.array([.4,.8,.45]);L/=np.linalg.norm(L)
    for c,col in boxes(f):
        m=c.mean(0)
        for q in F:
            p=c[list(q)];n=np.cross(p[1]-p[0],p[2]-p[0]);n=n/(np.linalg.norm(n)+1e-9);n=n if n@(p.mean(0)-m)>0 else -n
            quad(p,np.array(col)*(.55+.45*max(0,n@L)),n)
    return Image.fromarray(img.clip(0,255).astype(np.uint8))
if __name__=='__main__':
    fs=[f'/tmp/view/mix_{s}_{k}.txt' for s in ('large','medium','small') for k in range(6)]
    out=Image.new('RGB',(W*3,H*6))
    for i,f in enumerate(fs):
        im=draw(f,20,38,span={'l':12,'m':10,'s':7}[os.path.basename(f)[4]]);ImageDraw.Draw(im).text((10,8),os.path.basename(f)[:-4],fill=(20,20,20));out.paste(im,(i%3*W,i//3*H))
    out.save('/tmp/view/camps.png')
    # 趕路的隊伍：陸地和搭船，各一張遠的、一張近的
    out=Image.new('RGB',(W*2,H*2))
    for i,k in enumerate(('land','boat')):
        for j,(az,el,sp) in enumerate(((25,30,9),(60,18,5))): out.paste(draw(f'/tmp/view/road_{k}.txt',az,el,span=sp),(j*W,i*H))
    out.save('/tmp/view/road.png')
