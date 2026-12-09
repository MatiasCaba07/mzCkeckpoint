import json,gzip,struct,glob,collections,numpy as np
exec(open('export.py').read().split("KEEPENT=")[0])
from typed import *
D=json.load(open(S+'/manifest_raw.json'))
def read(path):
    b=gzip.decompress(open(path,'rb').read());p=3;out={}
    while b[p]:
        t=b[p];k,p=rs(b,p+1)
        if k!='blocks': out[k],p=rv(t,b,p);continue
        n=struct.unpack_from('>i',b,p+1)[0];p+=5
        head=b'\x09'+ws('pos')+b'\x03'+struct.pack('>i',3);mid=b'\x03'+ws('state')
        dt=np.dtype([('a',f'V{len(head)}'),('p','>i4',3),('b',f'V{len(mid)}'),('s','>i4'),('e','u1')])
        a=np.frombuffer(b,dt,min(n,(len(b)-p)//dt.itemsize),p)
        good=(a['a']==np.void(head))&(a['b']==np.void(mid))&(a['e']==0)
        m=len(a) if good.all() else int(np.argmin(good))
        P=a['p'][:m].astype(int);St=a['s'][:m].astype(int);p+=m*dt.itemsize;ex=[]
        for _ in range(n-m): v,p=rv(10,b,p);ex.append(v)
        if ex:
            P=np.concatenate([P,[e['pos'][1][1] for e in ex]]);St=np.concatenate([St,[e['state'][1] for e in ex]])
        out['blocks']=(P,St,ex)
    assert p==len(b)-1
    return out
DEST=S+'/proj/ZeroCheckpoint/src/main/resources/data/mzcheckpoint/structure'
diff=collections.Counter();palnames=collections.Counter();errs=[];total=0;bec=0;enc=0;n=0
for s in D['structures']:
    dim='DIM-1/' if s['dimension_source']=='the_nether' else ''
    X0,Y0,Z0=s['origin_source']
    for pc in s['pieces']:
        g,name,fn=pc['id'].split(':')[1].split('/')
        o=read(f'{DEST}/{g}/{name}/{fn}.nbt');n+=1
        P,St,ex=o['blocks'];size=o['size'][1]
        if size!=pc['size'] or len(P)!=pc['blocks'] or (P<0).any() or (P>=size).any() or len(np.unique(P@[1,1000,1000000]))!=len(P): errs.append(pc['id'])
        pal=[sid({'Name':q['Name'],**({'Properties':q['Properties']} if 'Properties' in q else {})}) for q in o['palette'][1]]
        dst=np.array(pal)[St]
        wx,wy,wz=P[:,0]+X0+pc['offset'][0],P[:,1]+Y0+pc['offset'][1],P[:,2]+Z0+pc['offset'][2]
        V=volume(dim,wx.min(),wx.max(),wz.min(),wz.max())
        src=V[wy+64,wz-wz.min(),wx-wx.min()]
        d=src!=dst
        for (a,c),v in collections.Counter(zip(src[d].tolist(),dst[d].tolist())).items():
            diff[(name,STATES[a][0][10:],STATES[c][0][10:])]+=v
        for i,c in zip(*np.unique(dst,return_counts=True)): palnames[STATES[i][0][10:]]+=int(c)
        total+=len(P);bec+=len(ex);enc+=len(o['entities'][1])
print('piezas',n,'bloques',total,'bloques-entidad',bec,'entidades',enc,'errores',len(errs))
print('command en paletas',sum(v for k,v in palnames.items() if 'command_block' in k))
by=collections.defaultdict(collections.Counter)
for (name,a,c),v in diff.items(): by[name][f'{a}>{c}']+=v
for k,v in by.items(): print(k,sum(v.values()),v.most_common(4))
json.dump(dict(pieces=n,blocks=total,be=bec,ent=enc,diff={k:sum(v.values()) for k,v in by.items()}),open(S+'/check.json','w'))
