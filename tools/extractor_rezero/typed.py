import struct,numpy as np,gzip
F={1:'>b',2:'>h',3:'>i',4:'>q',5:'>f',6:'>d'}
A={7:'>i1',11:'>i4',12:'>i8'}
def rs(b,p):
    n=struct.unpack_from('>H',b,p)[0];return b[p+2:p+2+n].decode('utf-8','surrogateescape'),p+2+n
def rv(t,b,p):
    if t in F: return struct.unpack_from(F[t],b,p)[0],p+struct.calcsize(F[t])
    if t==8: return rs(b,p)
    if t==10:
        d={}
        while True:
            tt=b[p];p+=1
            if not tt: return d,p
            k,p=rs(b,p);v,p=rv(tt,b,p);d[k]=(tt,v)
    if t==9:
        tt=b[p];n=struct.unpack_from('>i',b,p+1)[0];p+=5;l=[]
        for _ in range(n): v,p=rv(tt,b,p);l.append(v)
        return (tt,l),p
    n=struct.unpack_from('>i',b,p)[0];p+=4;a=np.frombuffer(b,A[t],n,p);return a,p+a.nbytes
def load(b): _,p=rs(b,1);return rv(10,b,p)[0]
def ws(s): e=s.encode('utf-8','surrogateescape');return struct.pack('>H',len(e))+e
def wv(t,v,o):
    if t in F: o.append(struct.pack(F[t],v))
    elif t==8: o.append(ws(v))
    elif t==10:
        for k,(tt,x) in v.items(): o.append(bytes([tt])+ws(k));wv(tt,x,o)
        o.append(b'\0')
    elif t==9:
        o.append(bytes([v[0]])+struct.pack('>i',len(v[1])))
        for x in v[1]: wv(v[0],x,o)
    else: o.append(struct.pack('>i',len(v))+np.asarray(v,A[t]).tobytes())
