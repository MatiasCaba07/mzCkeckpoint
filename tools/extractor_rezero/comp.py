import pickle,glob,collections,sys
import numpy as np
from scipy import ndimage
from render import load,clusters
O='/tmp/claude-0/-home-claude/f881eb73-7776-564e-9a74-c1c0e14ee15e/scratchpad/out'
VAN=[]
SEC={'ow':[], 'DIM-1':[]}; ST={'ow':[],'DIM-1':[]}
for f in glob.glob(O+'/*.pkl'):
    d=pickle.load(open(f,'rb'));dim='DIM-1' if d['dim'] else 'ow'
    SEC[dim]+=d['sections']; ST[dim]+=d['structs']
def invan(dim):
    idx=collections.defaultdict(list)
    for k,cx,cz,bbs in ST[dim]:
        for b in bbs:
            for x in range((b[0]-2)>>4,((b[3]+2)>>4)+1):
                for z in range((b[2]-2)>>4,((b[5]+2)>>4)+1):
                    idx[(x,z)].append((b,k))
    return idx
def build(dim,minblocks,gap):
    idx=invan(dim);ch=collections.defaultdict(list)
    for s in SEC[dim]:
        cx,sy,cz,n=s[:4]
        y0=sy*16+s[6];y1=sy*16+s[7]
        if any(not(y1<b[1]-3 or y0>b[4]+3) for b,k in idx.get((cx,cz),[])): continue
        ch[(cx,cz)].append(s)
    keys=[k for k,v in ch.items() if sum(s[3] for s in v)>=minblocks]
    if not keys: return [],ch
    K=set(keys);out=[]
    while K:
        st=[K.pop()];c=[]
        while st:
            x,z=st.pop();c.append((x,z))
            for dx in range(-gap,gap+1):
                for dz in range(-gap,gap+1):
                    q=(x+dx,z+dz)
                    if q in K:K.remove(q);st.append(q)
        out.append(c)
    return out,ch
def summarize(c,ch):
    ss=[s for k in c for s in ch[k]]
    x0=min(s[0]*16+s[4] for s in ss);x1=max(s[0]*16+s[5] for s in ss)
    z0=min(s[2]*16+s[8] for s in ss);z1=max(s[2]*16+s[9] for s in ss)
    y0=min(s[1]*16+s[6] for s in ss);y1=max(s[1]*16+s[7] for s in ss)
    n=sum(s[3] for s in ss);C=collections.Counter()
    for s in ss:C.update(s[10])
    return n,(x0,x1,y0,y1,z0,z1),C
if __name__=='__main__':
    for dim in('ow','DIM-1'):
        comps,ch=build(dim,12,2)
        res=sorted((summarize(c,ch) for c in comps),key=lambda r:-r[0])
        print('==',dim,len(res))
        for i,(n,b,C) in enumerate(res[:75]):
            if n<250: break
            print(i,n,'x %d..%d y %d..%d z %d..%d'%b,' '.join(f'{k[10:]}:{v}' for k,v in C.most_common(6)))
