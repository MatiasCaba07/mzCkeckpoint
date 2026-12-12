#!/usr/bin/env python3
"""Vista previa estilizada (NO es captura del juego) de las cinematicas del Jardin.
Lee los numeros reales de GardenEntryTimeline/GardenExitTimeline (GardenPreviewData) y los dibuja con formas simples.
uso: garden_preview.py entry.csv exit.csv salida.mp4"""
import sys, math, csv, subprocess
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
W, H, FPS = 960, 540, 30

def rows(p): return [r for r in csv.reader(open(p))]
def grad(h, top, bot):
    t = np.linspace(0, 1, h)[:, None, None]
    return (np.array(top)[None, None, :] * (1 - t) + np.array(bot)[None, None, :] * t) * np.ones((h, W, 3))

def garden_plate():  # 2*H alto: cielo arriba, colina abajo; mirada horizontal en el centro
    img = Image.fromarray(grad(2 * H, (150, 170, 215), (225, 232, 245)).astype('uint8'))
    d = ImageDraw.Draw(img)
    for x in range(0, W, 3):  # colina
        y = H + 60 + int(25 * math.sin(x / 150.0))
        d.rectangle([x, y, x + 3, 2 * H], fill=(95, 150, 95))
    for i in range(70):  # hortensias
        x = (i * 137) % W; y = H + 90 + (i * 53) % 220
        d.ellipse([x, y, x + 22, y + 16], fill=((140, 160, 235), (190, 150, 220), (235, 235, 245))[i % 3])
    d.polygon([(250, 150), (710, 150), (480, 40)], fill=(245, 245, 250))  # sombrilla
    d.rectangle([476, 40, 484, H + 40], fill=(210, 210, 220))
    d.rectangle([260, H + 70, 700, H + 92], fill=(250, 250, 252))      # mesa
    d.rectangle([330, H + 92, 340, H + 200], fill=(235, 235, 240)); d.rectangle([620, H + 92, 630, H + 200], fill=(235, 235, 240))
    d.ellipse([400, H + 50, 430, H + 72], fill=(255, 255, 255), outline=(200, 200, 210))  # taza
    d.ellipse([530, H + 50, 560, H + 72], fill=(255, 255, 255), outline=(200, 200, 210))
    return img

def echidna(d, cx, cy, s, reach=0.0, curtsy=0.0):
    dip = int(60 * curtsy * s)
    d.polygon([(cx - 70 * s, cy + 330 * s), (cx + 70 * s, cy + 330 * s), (cx + 32 * s, cy + 90 * s + dip), (cx - 32 * s, cy + 90 * s + dip)], fill=(20, 18, 26))  # vestido
    d.ellipse([cx - 28 * s, cy + dip * 0.6 - 10 * s + 20 * s, cx + 28 * s, cy + 80 * s + dip * 0.6], fill=(235, 225, 220))             # cara
    d.pieslice([cx - 40 * s, cy + dip * 0.6 - 10 * s, cx + 40 * s, cy + 90 * s + dip * 0.6], 180, 360, fill=(245, 245, 250))            # pelo
    d.rectangle([cx - 44 * s, cy + 30 * s + dip * 0.6, cx - 32 * s, cy + 200 * s], fill=(245, 245, 250))
    d.rectangle([cx + 32 * s, cy + 30 * s + dip * 0.6, cx + 44 * s, cy + 200 * s], fill=(245, 245, 250))
    ax = cx + 30 * s; ay = cy + 150 * s
    d.line([ax, ay, ax + 90 * s * reach, ay + 40 * s - 70 * s * reach], fill=(235, 225, 220), width=int(12 * s) + 2)  # mano que se extiende

def vignette(a, v):
    if v <= 0: return a
    yy, xx = np.mgrid[0:H, 0:W]
    r = np.hypot((xx - W / 2) / (W / 2), (yy - H / 2) / (H / 2))
    return a * (1 - np.clip(v * (r - 0.35) / 0.9, 0, 1))[..., None]

def white(a, k): return a * (1 - k) + 255 * k
def iris(a, d, col=255.0):
    if d >= 1: return white(a, 1)
    if d <= 0: return a
    yy, xx = np.mgrid[0:H, 0:W]
    r = np.hypot(xx - W / 2, yy - H / 2) / (math.hypot(W, H) / 2)
    m = np.clip((d - r) * 8 + .5, 0, 1)[..., None]
    return a * (1 - m) + col * m

def crop(plate, off):
    off = int(max(0, min(H, H / 2 + off)))
    return np.asarray(plate.crop((0, off, W, off + H))).astype(float)

def frame_entry(r, plate, stone):
    ph, t = r[0], float(r[1]); v = [float(x) for x in r[2:]]
    tint, vig, pulse, glow, disc, hole, haze, ovig = v[0:8]
    cam, tgt = np.array(v[8:11]), np.array(v[11:14]); chest_up = v[19]
    if ph == 'open':
        pitch, dy, push = v[15], v[16], v[17]
        a = crop(plate, pitch * 7 - dy * 120 + push * 30)
        a = white(a, haze * 0.5)
        a = vignette(a, ovig)
        if t < 1.8:  # el iris se abre desde el blanco
            a = iris(white(a, 0), 0) * 0 + a * 0 + (a * np.clip(t / 1.8, 0, 1) + 255 * (1 - np.clip(t / 1.8, 0, 1)))
        return a
    if ph == 'white': return np.full((H, W, 3), 255.0)
    img = Image.new('RGB', (W, H), (8, 9, 14)); d = ImageDraw.Draw(img)
    f = (cam - tgt); fwd = tgt - cam; fwd /= np.linalg.norm(fwd) + 1e-9
    rt = np.cross(fwd, [0, 1, 0]); rt /= np.linalg.norm(rt) + 1e-9; up = np.cross(rt, fwd)
    def P(p):
        q = np.array(p) - cam; z = q @ fwd
        if z < .1: return None
        return (W / 2 + 600 * (q @ rt) / z, H / 2 - 600 * (q @ up) / z, z)
    fig = np.array(v[11:14])  # el blanco final de la camara es el pecho del cuerpo
    base = np.array([v[11], 0.0, v[13]]) if False else None
    # suelo de piedra: rejilla alrededor del punto del cuerpo
    ctr = np.array([0.0, 0.0, 0.0])
    for i in range(-8, 9):
        for pts in (((i, 0, -8), (i, 0, 8)), ((-8, 0, i), (8, 0, i))):
            a1, b1 = P(pts[0]), P(pts[1])
            if a1 and b1: d.line([a1[0], a1[1], b1[0], b1[1]], fill=(34, 36, 46), width=1)
    pts = [(0, .2, 0), (0, .55, 0), (0, .9, 0)]  # cuerpo encorvado: cadera, torso, cabeza
    ps = [P(p) for p in pts]
    if all(ps):
        d.line([ps[0][0], ps[0][1], ps[1][0], ps[1][1]], fill=(70, 75, 95), width=max(3, int(40 / ps[1][2])))
        d.ellipse([ps[2][0] - 150 / ps[2][2], ps[2][1] - 150 / ps[2][2], ps[2][0] + 150 / ps[2][2], ps[2][1] + 150 / ps[2][2]], fill=(95, 100, 120))
        gp = P((0, .62, 0))
        if gp and glow > 0:
            rad = (60 + 140 * glow + 25 * pulse) / gp[2]
            glowimg = Image.new('RGB', (W, H), (0, 0, 0)); gd = ImageDraw.Draw(glowimg)
            gd.ellipse([gp[0] - rad, gp[1] - rad, gp[0] + rad, gp[1] + rad], fill=(int(120 * glow), int(150 * glow), int(255 * glow)))
            glowimg = glowimg.filter(ImageFilter.GaussianBlur(float(rad / 2 + 1)))
            img = Image.fromarray(np.clip(np.asarray(img).astype(int) + np.asarray(glowimg).astype(int), 0, 255).astype('uint8'))
    a = np.asarray(img).astype(float)
    a = vignette(a, 0.6 + vig)
    a = white(a, min(1.0, tint * 0.35))
    a = iris(a, disc * 0.8)
    return a

def frame_exit(r, plate):
    ph, t = r[0], float(r[1]); v = [float(x) for x in r[2:]]
    dolly, bowp, bowdy, disc, wh, vig, swp, swy, haze, chill, vigw, eye, wpitch, wyaw, wback = v
    if ph == 'wake':
        img = Image.new('RGB', (W, H), (40, 42, 50)); d = ImageDraw.Draw(img)
        hh = max(0.0, min(1.0, (eye - 0.3) / 1.3))  # 0 = a ras del suelo, 1 = de pie
        hor = int(H * (0.18 + 0.32 * hh) + wpitch * 4)
        d.rectangle([0, 0, W, hor], fill=(30, 32, 40))            # pared de la tumba
        for k in range(0, W, 120): d.rectangle([k, 0, k + 4, hor], fill=(46, 48, 58))
        for y in range(hor, H, 18): d.line([0, y, W, y + int((y - hor) * .0)], fill=(55 + (y - hor) // 8, 57 + (y - hor) // 8, 66 + (y - hor) // 8), width=2)
        a = np.asarray(img).astype(float)
        a = white(a, haze * 0.8)
        a = vignette(a, vigw + 0.2 * (1 - hh))
        return a
    if ph == 'white': return np.full((H, W, 3), 255.0)
    a = crop(plate, -(bowp * 6) - bowdy * 150 + swp * 8)
    img = Image.fromarray(a.astype('uint8')); d = ImageDraw.Draw(img)
    s = 1.0 + dolly * 0.6
    reach = 0 if t < 2.0 else min(1, (t - 2.0) / 1.1) * (1 if t < 5.4 else max(0, 1 - (t - 5.4) / .8))
    curt = 0 if t < 5.4 else math.sin(min(1, (t - 5.4) / 2.0) * math.pi)
    echidna(d, W / 2, 70, s * 0.95, reach, curt)
    a = np.asarray(img).astype(float)
    a = vignette(a, vig + 0.3)
    a = iris(a, disc * 0.9)
    return a

def label(a, text):
    img = Image.fromarray(np.clip(a, 0, 255).astype('uint8')); d = ImageDraw.Draw(img)
    try: f = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 16)
    except Exception: f = ImageFont.load_default()
    d.rectangle([0, H - 26, W, H], fill=(0, 0, 0)); d.text((10, H - 23), text, fill=(235, 235, 235), font=f)
    return img

def title(text, sub):
    img = Image.new('RGB', (W, H), (0, 0, 0)); d = ImageDraw.Draw(img)
    f1 = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 34); f2 = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 18)
    d.text((W / 2, H / 2 - 20), text, fill=(255, 255, 255), font=f1, anchor='mm'); d.text((W / 2, H / 2 + 30), sub, fill=(170, 170, 170), font=f2, anchor='mm')
    return img

def main():
    en, ex, out = rows(sys.argv[1]), rows(sys.argv[2]), sys.argv[3]
    plate = garden_plate(); stone = None
    p = subprocess.Popen(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', f'{W}x{H}', '-r', str(FPS), '-i', '-',
                          '-c:v', 'libx264', '-pix_fmt', 'yuv420p', '-crf', '20', out], stdin=subprocess.PIPE)
    def put(img): p.stdin.write(img.tobytes())
    for _ in range(FPS * 3): put(title('Jardín de Echidna: entrada y salida', 'SIMULACIÓN esquemática con los tiempos reales del mod - no es captura del juego'))
    for _ in range(FPS * 2): put(title('Entrada: "El pecho se hunde"', ''))
    for r in en:
        ph = {'scene': 'Subaru se desvanece: la cámara rodea el cuerpo, el pecho se hunde', 'white': 'Blanco', 'open': 'El iris se abre: despierta sentado frente a Echidna'}[r[0]]
        put(label(frame_entry(r, plate, stone), f'ENTRADA  t={r[1]}s  {ph}'))
    for _ in range(FPS * 2): put(title('Salida: "El precio saldado"', ''))
    for r in ex:
        ph = {'seated': 'Echidna cobra su precio, lo da por saldado y hace la reverencia', 'white': 'Luz blanca', 'wake': 'Despierta en el suelo frío de la tumba'}[r[0]]
        put(label(frame_exit(r, plate), f'SALIDA  t={r[1]}s  {ph}'))
    p.stdin.close(); p.wait()
main()
