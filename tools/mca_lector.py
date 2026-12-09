import struct,zlib,io,sys
def rd(f,t):
    if t==1:return struct.unpack('>b',f.read(1))[0]
    if t==2:return struct.unpack('>h',f.read(2))[0]
    if t==3:return struct.unpack('>i',f.read(4))[0]
    if t==4:return struct.unpack('>q',f.read(8))[0]
    if t==5:f.read(4);return 0
    if t==6:f.read(8);return 0
    if t==7:n=struct.unpack('>i',f.read(4))[0];f.read(n);return None
    if t==8:n=struct.unpack('>H',f.read(2))[0];return f.read(n).decode('utf8','replace')
    if t==9:
        et=f.read(1)[0];n=struct.unpack('>i',f.read(4))[0]
        return [rd(f,et) for _ in range(n)]
    if t==10:
        d={}
        while True:
            tt=f.read(1)[0]
            if tt==0:return d
            n=struct.unpack('>H',f.read(2))[0];k=f.read(n).decode()
            d[k]=rd(f,tt)
    if t==11:n=struct.unpack('>i',f.read(4))[0];return list(struct.unpack('>%di'%n,f.read(4*n)))
    if t==12:n=struct.unpack('>i',f.read(4))[0];return list(struct.unpack('>%dq'%n,f.read(8*n)))
def chunk(path,cx,cz):
    with open(path,'rb') as f:
        f.seek(4*((cx&31)+(cz&31)*32));o=struct.unpack('>I',f.read(4))[0]
        if not o:return None
        f.seek((o>>8)*4096);n=struct.unpack('>I',f.read(4))[0];c=f.read(1)[0]
        b=f.read(n-1);b=zlib.decompress(b) if c==2 else b
    s=io.BytesIO(b);s.read(3);return rd(s,10)
def blocks(c):
    out={}
    x0,z0=c['xPos']*16,c['zPos']*16
    for s in c.get('sections',[]):
        bs=s.get('block_states')
        if not bs:continue
        pal=[p['Name'] for p in bs['palette']]
        if len(pal)==1:
            if pal[0]!='minecraft:air':
                for i in range(4096):out[(x0+(i&15),s['Y']*16+(i>>8),z0+((i>>4)&15))]=pal[0]
            continue
        d=bs['data'];bits=max(4,(len(pal)-1).bit_length());per=64//bits;m=(1<<bits)-1
        for i in range(4096):
            v=(d[i//per]>>((i%per)*bits))&m
            out[(x0+(i&15),s['Y']*16+(i>>8),z0+((i>>4)&15))]=pal[v]
    return out
