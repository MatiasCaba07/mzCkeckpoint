import struct,zlib,gzip,os,json,re,collections,functools,sys
import numpy as np
from scipy import ndimage
from typed import *
from scan import natural
DUN={'cobblestone','mossy_cobblestone','chest','spawner','bone_block','chain','rail','oak_planks','oak_fence','cobweb','torch','wall_torch','oak_log','suspicious_sand'}
from comp import ST
import glob
W='/home/claude/matiascaba07/mimundo/REZERO MAP'
S='/tmp/claude-0/-home-claude/f881eb73-7776-564e-9a74-c1c0e14ee15e/scratchpad'
DEST=S+'/proj/ZeroCheckpoint/src/main/resources/data/mzcheckpoint/structure'
@functools.lru_cache(maxsize=8)
def mca(p):
    try: return open(p,'rb').read()
    except FileNotFoundError: return b''
@functools.lru_cache(maxsize=700)
def chunk(dim,kind,cx,cz):
    d=mca(f'{W}/{dim}{kind}/r.{cx>>5}.{cz>>5}.mca')
    if len(d)<8192: return None
    loc=struct.unpack_from('>I',d,((cx&31)+(cz&31)*32)*4)[0]
    if not loc: return None
    off=(loc>>8)*4096;n,c=struct.unpack_from('>IB',d,off)
    return load(zlib.decompress(d[off+5:off+4+n]))
NAMES=['minecraft:air'];STATES=[('minecraft:air',())];SID={STATES[0]:0}
def sid(p):
    k=(p['Name'][1],tuple(sorted((a,b[1]) for a,b in p.get('Properties',(10,{}))[1].items())))
    if k not in SID: SID[k]=len(STATES);STATES.append(k)
    return SID[k]
@functools.lru_cache(maxsize=700)
def cvol(dim,cx,cz):
    V=np.zeros((384,16,16),np.int32);ch=chunk(dim,'region',cx,cz)
    if ch is None: return V
    for s in ch['sections'][1][1]:
        sy=s['Y'][1]
        if 'block_states' not in s or not -4<=sy<20: continue
        bs=s['block_states'][1];pal=bs['palette'][1][1];g=np.array([sid(p) for p in pal],np.int32)
        if 'data' not in bs: idx=np.zeros(4096,np.int64)
        else:
            b=max(4,(len(pal)-1).bit_length());per=64//b
            a=bs['data'][1].astype(np.int64).view(np.uint64)
            idx=((a[:,None]>>(np.arange(per,dtype=np.uint64)*np.uint64(b)))&np.uint64((1<<b)-1)).ravel()[:4096].astype(np.int64)
        V[(sy+4)*16:(sy+5)*16]=g[idx].reshape(16,16,16)
    return V
def volume(dim,x0,x1,z0,z1):
    V=np.zeros((384,z1-z0+1,x1-x0+1),np.int32)
    for cx in range(x0>>4,(x1>>4)+1):
        for cz in range(z0>>4,(z1>>4)+1):
            c=cvol(dim,cx,cz)
            a,b,e,f=max(x0,cx*16),min(x1,cx*16+15),max(z0,cz*16),min(z1,cz*16+15)
            V[:,e-z0:f-z0+1,a-x0:b-x0+1]=c[:,e-cz*16:f-cz*16+1,a-cx*16:b-cx*16+1]
    return V
def lut(fn): return np.array([fn(n[10:]) for n,_ in STATES])
AIR=('air','cave_air','void_air')
PLANT=lambda n:n in AIR or n.endswith(('_leaves','_log','vine','fern')) or n in('grass','tall_grass','snow','oak_wood')
CREATURE=lambda n:n.endswith(('_wool','_concrete','glazed_terracotta','_stained_glass')) or 'cherry' in n
def inrect(X,Z,r): return (X>=r[0])&(X<=r[1])&(Z>=r[2])&(Z<=r[3])
# desert road mask
def roadmask():
    pts=[]
    van=[b for k,cx,cz,bbs in ST['ow'] for b in bbs]
    for f in glob.glob(S+'/out/ow_r.*.npz'):
        rx,rz=map(int,f.split('ow_r.')[1][:-4].split('.'))
        if not(-2<=rx<=1 and 0<=rz<=3): continue
        d=np.load(f)
        art=np.array([not natural(str(n)) and not str(n).endswith('air') for n in d['names']])
        z,x=np.nonzero(art[d['solid']]);X=x+rx*512;Z=z+rz*512
        pts.append(np.stack([X,Z],1))
    P=np.concatenate(pts)
    M=np.zeros((1700-300,600+950),bool)
    for X,Z in P:
        if -950<=X<600 and 300<=Z<1700: M[Z-300,X+950]=1
    for b in van:
        M[max(0,b[2]-302):max(0,b[5]-297),max(0,b[0]+948):max(0,b[3]+953)]=0
    # buildings not selected by the user
    for r in [(-505,-380,525,630),(-250,-190,1320,1375),(-115,-85,1040,1072),(285,345,355,405),(-75,-30,1510,1550)]:
        M[r[2]-300:r[3]-299,r[0]+950:r[1]+951]=0
    return ndimage.binary_dilation(M,iterations=6)
ROAD=roadmask()
# name, group, dim, rects, floor, ceil(None=top), fixed_bottom
R=[
('mathers','territory_mathers','',[(-412,2,-975,-652),(-496,-90,-651,-198)],44,319,False),
('sanctuary_village_tomb','sanctuary','',[(-508,-100,-1246,-976)],57,319,False),
('sanctuary_snow_forest','sanctuary','DIM-1/',[(-1146,-287,-5447,-4575)],128,178,True),
('petelgeuse_temple','petelgeuse_temple','',[(-640,-497,-580,-455)],56,319,False),
('royal_capital','royal_capital','',[(-385,580,-448,330),(165,760,-820,-449),(581,820,-448,-276)],32,319,False),
('great_tree','great_tree','',[(80,260,-1388,-1150)],66,207,False),
('augria_tower_ice','augria_desert','',[(-10,290,620,830)],35,319,False),
('augria_capital','augria_desert','',[(50,236,1445,1650)],51,319,False),
('augria_room_meadow','augria_desert','',[(-6018,-5812,-40737,-40535)],137,189,True),
('augria_room_tunnel','augria_desert','',[(-5808,-5570,-40704,-40660)],85,118,True),
('port_bloodsand','independent_regions','',[(595,830,335,580)],42,319,False),
('elven_lake_city','independent_regions','',[(-1225,-950,1190,1515)],38,319,False),
('augria_roads','augria_desert','',[(-950,599,300,1699)],56,319,False),
]
KEEPENT={'item_frame','glow_item_frame','painting','armor_stand','boat','chest_boat'}
def owned(i,X,Z):
    name,_,dim,rects=R[i][:4]
    m=np.zeros(X.shape,bool)
    for r in rects: m|=inrect(X,Z,r)
    if name=='augria_roads': m&=ROAD[np.clip(Z-300,0,1399),np.clip(X+950,0,1549)]
    for j in range(len(R)):
        if R[j][2]!=dim or j==i: continue
        if j<i or name=='augria_roads':
            if R[j][0]=='augria_roads': continue
            for r in R[j][3]: m&=~inrect(X,Z,r)
    return m
SIGN_BAD=re.compile(r'@|teleport|\btp\b|click here|command|echidna tea|rozwaal mansion|alam village|capital city',re.I)
def signtext(be):
    return ' '.join(str(m) for s in('front_text','back_text') if s in be for m in be[s][1]['messages'][1][1])
rep=collections.defaultdict(collections.Counter);signs_cleared=[];manifest=[]
def export(i):
    name,group,dim,rects,floor,ceil,fixed=R[i]
    X0=min(r[0] for r in rects);X1=max(r[1] for r in rects);Z0=min(r[2] for r in rects);Z1=max(r[3] for r in rects)
    pieces=[];C=rep[name];ents_c=collections.Counter();dropped=collections.Counter();spec=collections.Counter()
    for px in range(X0,X1+1,48):
      for pz in range(Z0,Z1+1,48):
        ex,ez=min(px+47,X1),min(pz+47,Z1)
        xs,zs=np.meshgrid(np.arange(px,ex+1),np.arange(pz,ez+1))
        own=owned(i,xs,zs)
        if not own.any(): continue
        V=volume(dim,px-3,ex+3,pz-3,ez+3)
        GX,GZ=np.meshgrid(np.arange(px-3,ex+4),np.arange(pz-3,ez+4))
        Y=np.arange(-64,320)[:,None,None]
        nm=lambda:None
        # --- cleanup
        isair=lut(lambda n:n in AIR)
        def drop(mask,label,to=0):
            n=int((mask&~isair[V]&(inrect(GX,GZ,(px,ex,pz,ez)))[None]).sum())
            if n: C[label]+=n
            V[mask]=to
        cmd=lut(lambda n:n.endswith('command_block'))[V]
        if cmd.any():
            near=ndimage.binary_dilation(cmd,iterations=3)
            drop(near&lut(lambda n:n in('redstone_wire','redstone_torch','redstone_wall_torch','repeater','comparator','stone_button'))[V],'redstone de comandos')
            for y,z,x in zip(*np.nonzero(cmd)):
                nb=[V[y+a,z+b,x+c] for a,b,c in((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)) if 0<=y+a<384 and 0<=z+b<V.shape[1] and 0<=x+c<V.shape[2]]
                full=[v for v in nb if not STATES[v][0].endswith(('air','command_block','_slab','_stairs','torch','wire','button','sign','water','lava'))]
                V[y,z,x]=collections.Counter(full).most_common(1)[0][0] if len(full)>=3 else 0
                if px<=x+px-3<=ex and pz<=z+pz-3<=ez: C['bloques de comandos']+=1
        if name=='sanctuary_snow_forest': drop(lut(lambda n:n=='nether_portal')[V],'portal antiguo')
        if name=='great_tree':
            box=inrect(GX,GZ,(103,340,-1355,-1105))[None]
            tree=lut(lambda n:n in AIR or n=='oak_wood' or n.endswith('_leaves'))[V]
            drop(box&(((Y>=206)&~tree)|((Y>=140)&lut(CREATURE)[V])|(Y>=208)),'Ballena Blanca (estatua)')
        if name=='augria_tower_ice':
            worm=inrect(GX,GZ,(40,94,620,690))[None]&(Y>=62)&lut(lambda n:CREATURE(n) or n=='brown_mushroom_block' or n.endswith('terracotta'))[V]
            if worm.any(): drop(worm,'Gran Gusano (estatua)')
            body=lut(lambda n:n.startswith(('crimson_stairs','crimson_hyphae','crimson_slab','crimson_fence','nether_brick_')))[V]
            body&=inrect(GX,GZ,(208,228,733,741))[None]&(Y>=37)&(Y<=55)
            if body.any(): drop(body,'Mediocaballo (estatua)')
        # --- vertical extent
        solid=~lut(PLANT)[V]
        ground=np.where(solid.any(0),383-np.argmax(solid[::-1],0)-64,999)
        art=lut(lambda n:not natural(n) and n not in AIR and n not in DUN)[V]&(Y>=floor)
        low=np.where(art.any(0),np.argmax(art,0)-64,999)
        bot=np.clip(ndimage.minimum_filter(np.minimum(ground-4,low-2),5),floor,None)
        if fixed: bot[:]=floor
        V[ceil+65:]=0
        full=~isair[V]
        top=np.where(full.any(0),383-np.argmax(full[::-1],0)-64,-999)
        inner=(slice(3,3+ez-pz+1),slice(3,3+ex-px+1))
        bot,top=bot[inner],top[inner];V=V[:,inner[0],inner[1]]
        sel=(Y>=bot[None])&(Y<=top[None])&own[None]
        if not sel.any(): continue
        ys,zz,xx=np.nonzero(sel);y0,y1=int(ys.min())-64,int(ys.max())-64
        vals=V[ys,zz,xx];uniq,inv=np.unique(vals,return_inverse=True)
        size=(ex-px+1,y1-y0+1,ez-pz+1)
        bes={};entl=[]
        for cx in range(px>>4,(ex>>4)+1):
          for cz in range(pz>>4,(ez>>4)+1):
            ch=chunk(dim,'region',cx,cz)
            if ch and 'block_entities' in ch:
                for be in ch['block_entities'][1][1]:
                    x,y,z=be['x'][1],be['y'][1],be['z'][1]
                    if not(px<=x<=ex and pz<=z<=ez and -64<=y<320 and sel[y+64,z-pz,x-px]): continue
                    bid=be['id'][1];st=STATES[V[y+64,z-pz,x-px]][0]
                    if 'command_block' in bid or st=='minecraft:air': continue
                    be={k:v for k,v in be.items() if k not in('x','y','z','keepPacked')}
                    if 'sign' in bid:
                        t=signtext(be)
                        if SIGN_BAD.search(t) or (name=='royal_capital' and 490<=x<=515 and 218<=y<=226 and -812<=z<=-785 and 'DMEDVED' not in t.upper()):
                            for s in('front_text','back_text'):
                                if s in be: be[s][1]['messages']=(9,(8,['{"text":""}']*4))
                            signs_cleared.append((name,x,y,z));C['carteles vaciados']+=1
                    bes[(x-px,y-y0,z-pz)]=be;spec[bid[10:]]+=1
            e=chunk(dim,'entities',cx,cz)
            if e:
                for en in e['Entities'][1][1]:
                    x,y,z=en['Pos'][1][1];bx,by,bz=int(np.floor(x)),int(np.floor(y)),int(np.floor(z))
                    if not(px<=bx<=ex and pz<=bz<=ez and -64<=by<320 and own[bz-pz,bx-px]): continue
                    eid=en['id'][1][10:]
                    if eid in KEEPENT and y0-1<=by<=y1+4:
                        entl.append({'pos':(9,(6,[x-px,y-y0,z-pz])),'blockPos':(9,(3,[bx-px,by-y0,bz-pz])),'nbt':(10,en)});ents_c[eid]+=1
                    else: dropped[eid]+=1
        # --- write
        rel=np.stack([xx,ys-64-y0,zz],1)
        has=np.zeros(len(rel),bool)
        if bes:
            keys=(rel[:,1]*48+rel[:,2])*48+rel[:,0]
            bk={(k[1]*48+k[2])*48+k[0]:v for k,v in bes.items()}
            has=np.isin(keys,list(bk))
        dt=np.dtype([('a','V10'),('p','>i4',3),('b','V8'),('s','>i4'),('e','u1')])
        arr=np.zeros((~has).sum(),dt)
        arr['a']=np.void(b'\x09\x00\x03pos\x03\x00\x00\x00\x03'[:3+3]+b'\x03\x00\x00\x00\x03') if False else np.void(b'\x09'+ws('pos')+b'\x03'+struct.pack('>i',3)[:3]) if False else arr['a']
        head=b'\x09'+ws('pos')+b'\x03'+struct.pack('>i',3);mid=b'\x03'+ws('state')
        dt=np.dtype([('a',f'V{len(head)}'),('p','>i4',3),('b',f'V{len(mid)}'),('s','>i4'),('e','u1')])
        arr=np.zeros((~has).sum(),dt);arr['a']=np.void(head);arr['p']=rel[~has];arr['b']=np.void(mid);arr['s']=inv[~has]
        o=[b'\x0a\x00\x00']
        def tag(k,t,v): o.append(bytes([t])+ws(k));wv(t,v,o)
        tag('DataVersion',3, 3465);tag('size',9,(3,list(size)))
        pal=[]
        for u in uniq:
            n,props=STATES[u];d={'Name':(8,n)}
            if props: d['Properties']=(10,{a:(8,b) for a,b in props})
            pal.append(d)
        tag('palette',9,(10,pal))
        o.append(b'\x09'+ws('blocks')+b'\x0a'+struct.pack('>i',len(rel)));o.append(arr.tobytes())
        for j in np.nonzero(has)[0]:
            k=tuple(int(v) for v in rel[j])
            wv(10,{'pos':(9,(3,list(k))),'state':(3,int(inv[j])),'nbt':(10,bes[k])},o)
        tag('entities',9,(10,entl));o.append(b'\0')
        for u,c in zip(uniq,np.bincount(inv)):
            n=STATES[u][0][10:]
            if n.endswith(('command_block','spawner','barrier','light','portal','beacon','dragon_egg')) or n.startswith('light'): spec[n]+=int(c)
        fn=f'p{(px-X0)//48:02d}_{(pz-Z0)//48:02d}'
        os.makedirs(f'{DEST}/{group}/{name}',exist_ok=True)
        with open(f'{DEST}/{group}/{name}/{fn}.nbt','wb') as f: f.write(gzip.compress(b''.join(o),6,mtime=0))
        pieces.append(dict(id=f'mzcheckpoint:{group}/{name}/{fn}',offset=[px-X0,y0,pz-Z0],size=list(size),blocks=len(rel),entities=len(entl)))
    oy=min(p['offset'][1] for p in pieces)
    for p in pieces: p['offset'][1]-=oy
    manifest.append(dict(name=name,region=group,dimension_source='the_nether' if dim else 'overworld',
        origin_source=[X0,oy,Z0],size=[X1-X0+1,max(p['offset'][1]+p['size'][1] for p in pieces),Z1-Z0+1],
        rects_source=rects,special_blocks=dict(spec),entities_kept=dict(ents_c),entities_excluded=dict(dropped),
        removed=dict(C),pieces=pieces))
    print(name,len(pieces),sum(p['blocks'] for p in pieces),dict(C),flush=True)
for i in range(len(R)): export(i)
json.dump(dict(data_version=3465,structures=manifest,signs_cleared=signs_cleared),open(S+'/manifest_raw.json','w'))
