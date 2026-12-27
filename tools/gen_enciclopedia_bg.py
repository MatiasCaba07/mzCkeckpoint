"""Genera el fondo de la Enciclopedia: manos de sombra (diseño propio, procedural) con reflejos violetas, humo y centro despejado.
Uso: python3 tools/gen_enciclopedia_bg.py  -> src/main/resources/assets/mzcheckpoint/textures/gui/encyclopedia_bg.png (1200x720)"""
import math, random, os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy.ndimage import gaussian_filter, shift as nshift
W,H,SS=1200,720,2
random.seed(7); rng=np.random.default_rng(7)

def hand_mask(base, ang, arm=300, sc=1.3, pal=78, fl=1.0, curl=1.0, spread=1.0, wsc=1.0, seedv=0):
    """Mask (float 0..1, H x W) of an elongated, elegant hand: forearm tapering to the wrist, long palm, 4 long fingers + thumb. Local x = pointing direction."""
    im=Image.new("L",(W*SS,H*SS),0); d=ImageDraw.Draw(im)
    ca,sa=math.cos(math.radians(ang)),math.sin(math.radians(ang))
    def P(x,y): x*=sc; y*=sc; return ((base[0]+x*ca-y*sa)*SS,(base[1]+x*sa+y*ca)*SS)
    off=[0.0]
    def stamp(x,y,r,v=255):
        y+=off[0]
        px,py=P(x,y); r*=SS*wsc*sc; d.ellipse((px-r,py-r,px+r,py+r),fill=v)
    # forearm: fade from faint (offscreen end) to solid at the wrist
    n=int(arm/2.0)
    for i in range(n+1):
        u=i/n; x=u*arm; w=36-16*u; stamp(x,44*math.sin(u*3.2+seedv)*(1-0.7*u)+18*u*math.cos(seedv),w,int(150+105*u))
    off[0]=44*math.sin(3.2+seedv)*0.3+18*math.cos(seedv)
    # palm
    ax=arm; ayw=44*math.sin(3.2+seedv)*0.3+18*math.cos(seedv)
    for i in range(int(pal/2)+1):
        u=i/(pal/2); x=ax+u*pal; w=24+9*math.sin(u*math.pi*0.9)
        stamp(x,0,w)
    # fingers (index..pinky) : long, slim, slight curl toward the palm side (positive y)
    base_x=ax+pal-4; ys=[-27,-10,8,25]; lens=[120,134,126,100]
    for k,(y0,L) in enumerate(zip(ys,lens)):
        a=(k-1.5)*6*spread  # fan
        x,y=base_x,y0; seg=[0.46,0.32,0.22]; r0=10.0-0.8*k
        for s,fr in enumerate(seg):
            segL=L*fr*fl; a+= (4+5*s)*curl
            steps=max(2,int(segL/1.6))
            for j in range(steps):
                t=j/steps; r=r0*(1-0.5*((s+t)/3))+0.8
                x+=math.cos(math.radians(a))*segL/steps; y+=math.sin(math.radians(a))*segL/steps
                stamp(x,y,r)
    # thumb: from palm side, shorter, angled outward
    x,y=ax+pal*0.38,-24; a=-62
    for s,(segL,r0) in enumerate([(48,11.0),(44,8.4)]):
        a+=(8+6*s)*curl
        for j in range(int(segL/1.6)):
            x+=math.cos(math.radians(a))*1.6; y+=math.sin(math.radians(a))*1.6; stamp(x,y,r0*(1-0.3*j/(segL/1.6))+0.6)
    im=im.filter(ImageFilter.GaussianBlur(1.4*SS)).resize((W,H),Image.LANCZOS)
    return np.asarray(im,dtype=np.float32)/255.0

def fbm(scale,oct=4,seed=0):
    r=np.random.default_rng(seed); out=np.zeros((H,W),np.float32); amp=1.0; tot=0
    for o in range(oct):
        g=gaussian_filter(r.standard_normal((H,W)).astype(np.float32),scale/(2**o)); g/=g.std()+1e-6; out+=amp*g; tot+=amp; amp*=0.55
    return out/tot

yy,xx=np.mgrid[0:H,0:W].astype(np.float32)
cx,cy=W/2,H/2
dist=np.sqrt(((xx-cx)/(W/2))**2+((yy-cy)/(H/2))**2)       # 0 centre .. ~1.4 corners
edge=np.clip((dist-0.35)/0.8,0,1)                              # density: 0 in the middle, 1 at the edges
img=np.zeros((H,W,3),np.float32)+np.array([0.012,0.006,0.026],np.float32)
# smoke: violet fog, denser towards the edges
f1=fbm(60,5,1); f2=fbm(26,4,2)
fog=np.clip(0.5+0.35*f1+0.2*f2,0,1)**2.2
smoke=fog*(0.12+0.8*edge)
img+=smoke[...,None]*np.array([0.20,0.07,0.34],np.float32)*0.55
# deep dark veils (black smoke) near the lower corners
dark=np.clip(0.5+0.4*fbm(45,4,3),0,1)*edge
img*=(1-0.35*dark[...,None])

fbm_h=0.5+0.5*fbm(30,3,9)
# hands: (base, angle, arm, kwargs)
hands=[((-60,-70),30,205,dict(curl=1.0)),((W+60,-70),150,205,dict(curl=1.1,seedv=2)),
       ((-70,420),2,215,dict(curl=0.9,seedv=1)),((W+70,300),182,215,dict(curl=1.0,seedv=3)),
       ((20,H+90),-60,205,dict(curl=1.1,seedv=4)),((W-20,H+90),-120,205,dict(curl=0.9,seedv=5))]
ghosts=[((-50,150),14,190,dict(curl=1.2,wsc=1.1)),((W+50,560),-196+360,190,dict(curl=1.2,wsc=1.1)),
        ((330,-70),70,180,dict(curl=1.2)),((W-380,H+70),-110,180,dict(curl=1.2))]
def light_dir(b):
    v=np.array([cx-b[0],cy-b[1]],np.float32); return v/np.linalg.norm(v)
# ghost hands first: blurred, faint, violet-tinted (partially hidden by darkness)
for b,a,arm,kw in ghosts:
    m=gaussian_filter(hand_mask(b,a,arm,**kw),5)*0.55
    img=img*(1-m[...,None]*0.8)+m[...,None]*np.array([0.05,0.02,0.10],np.float32)
    glow=gaussian_filter(m,18); img+=glow[...,None]*np.array([0.14,0.05,0.26],np.float32)*0.5
for b,a,arm,kw in hands:
    m=hand_mask(b,a,arm,**kw)
    glow=gaussian_filter(m,26); img+=glow[...,None]*np.array([0.22,0.08,0.38],np.float32)*0.55      # violet light behind the hand
    img=img*(1-m[...,None])+m[...,None]*(np.array([0.075,0.022,0.15],np.float32)+0.05*np.clip(fbm_h,0,1)[...,None]*np.array([1,0.4,1.4],np.float32))     # solid violet-black shadow
    d=light_dir(b); sh=nshift(gaussian_filter(m,1.2),(d[1]*-5,d[0]*-5),order=1)                   # edge facing the centre = rim light
    rim=np.clip(gaussian_filter(m,1.0)-sh,0,1)**0.8
    rim2=np.clip(gaussian_filter(m,1.0)-nshift(gaussian_filter(m,1.2),(d[1]*-2,d[0]*-2),order=1),0,1)
    from scipy.ndimage import grey_erosion
    outl=np.clip(gaussian_filter(m-grey_erosion(m,size=(5,5)),0.9)*2.2,0,1)
    img+=outl[...,None]*np.array([0.42,0.14,0.72],np.float32)*0.5
    img+=gaussian_filter(outl,5)[...,None]*np.array([0.26,0.08,0.48],np.float32)*0.22
    img+=rim[...,None]*np.array([0.42,0.20,0.66],np.float32)*0.95
    img+=rim2[...,None]*np.array([0.62,0.50,0.88],np.float32)*0.5                              # discreet lavender glints
    # wrist dissolves into smoke: fog over the first part of the arm (near the border)
    img+= (gaussian_filter(m,9)*fog*edge)[...,None]*np.array([0.18,0.07,0.30],np.float32)*0.5
# floating dark particles and violet motes
for i in range(160):
    x,y=rng.integers(0,W),rng.integers(0,H); w=edge[y,x]
    if rng.random()<w:
        r=rng.uniform(0.8,2.6); col=np.array([0.5,0.3,0.8],np.float32) if rng.random()<0.45 else np.array([0.0,0.0,0.0],np.float32)
        mm=np.exp(-(((xx-x)**2+(yy-y)**2)/(2*r*r))); img=img*(1-mm[...,None]*(0.6 if col.sum()==0 else 0))+mm[...,None]*col*(0.35 if col.sum()>0 else 0)
# keep the reading area calm: soften everything in the middle
c=np.clip(1-edge*1.0,0,1)[...,None]; img=img*(1-0.55*c*c)+np.array([0.012,0.006,0.026],np.float32)*0.55*c*c
out=Image.fromarray((np.clip(img,0,1)**0.95*255).astype(np.uint8),"RGB")
p="src/main/resources/assets/mzcheckpoint/textures/gui/encyclopedia_bg.png"; os.makedirs(os.path.dirname(p),exist_ok=True); out.save(p,optimize=True); print(p,out.size)
