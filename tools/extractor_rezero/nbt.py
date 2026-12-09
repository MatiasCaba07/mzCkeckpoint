import struct,numpy as np,gzip
_F={1:struct.Struct('>b'),2:struct.Struct('>h'),3:struct.Struct('>i'),4:struct.Struct('>q'),5:struct.Struct('>f'),6:struct.Struct('>d')}
U=struct.Struct('>H');I=struct.Struct('>i')
def _s(b,p):
    n=U.unpack_from(b,p)[0];p+=2
    return b[p:p+n].decode('utf-8','replace'),p+n
def _v(t,b,p):
    if t in _F: s=_F[t]; return s.unpack_from(b,p)[0],p+s.size
    if t==8: return _s(b,p)
    if t==10:
        d={}
        while True:
            tt=b[p];p+=1
            if not tt: return d,p
            k,p=_s(b,p); d[k],p=_v(tt,b,p)
    if t==9:
        tt=b[p];n=I.unpack_from(b,p+1)[0];p+=5;l=[]
        for _ in range(n): v,p=_v(tt,b,p);l.append(v)
        return l,p
    n=I.unpack_from(b,p)[0];p+=4
    dt,sz={7:('>i1',1),11:('>i4',4),12:('>i8',8)}[t]
    return np.frombuffer(b,dt,n,p),p+n*sz
def load(raw):
    t=raw[0];_,p=_s(raw,1);return _v(t,raw,p)[0]
def load_file(path): return load(gzip.open(path).read())
