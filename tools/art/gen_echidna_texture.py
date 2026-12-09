#!/usr/bin/env python3
"""Paints textures/entity/echidna.png (512x512) from the layout JSON dumped by EchidnaSim (single source of truth: EchidnaLayout.java).
Usage: python3 gen_echidna_texture.py layout.json faces.png out.png   (palette sampled from the user's atlas.png)."""
import json, sys
from PIL import Image, ImageDraw

SKIN = (252, 233, 224); SKIN_SH = (240, 214, 205); GOWN = (55, 54, 60); GOWN_HI = (74, 73, 80); GOWN_LO = (42, 41, 46)
HAIR = (249, 248, 253); HAIR_SH = (222, 223, 236); HAIR_LO = (200, 202, 220); WHITE = (250, 250, 252); LACE = (236, 234, 244)
TASSEL = (144, 116, 124); TASSEL_HI = (176, 142, 150); SILVER = (190, 192, 200); SHEER = (148, 118, 112); GREEN = (46, 150, 110); GREEN_HI = (110, 214, 150)
FACE_PX = 28

def paint(draw, mat, rect, face_index, name):
    x, y, w, h = rect
    def fill(c, box=None):
        bx = box or (x, y, x + w - 1, y + h - 1); draw.rectangle(bx, fill=c + (255,))
    if mat == 'skin':
        fill(SKIN); draw.rectangle((x, y + h - 1, x + w - 1, y + h - 1), fill=SKIN_SH + (255,))
    elif mat.startswith('face'):
        pass  # pasted separately
    elif mat == 'hair':
        fill(HAIR)
        for i in range(x + 2, x + w, 4): draw.line((i, y, i, y + h - 1), fill=HAIR_SH + (255,))
        for i in range(x + 4, x + w, 12): draw.line((i, y, i, y + h - 1), fill=HAIR_LO + (255,))
    elif mat == 'hairshell':
        fill(HAIR)
        for i in range(x + 2, x + w, 4): draw.line((i, y, i, y + h - 1), fill=HAIR_SH + (255,))
    elif mat in ('bodice', 'cape', 'sleeve', 'cuff'):
        fill(GOWN)
        draw.line((x, y, x + w - 1, y), fill=GOWN_HI + (255,))
        draw.line((x, y + h - 1, x + w - 1, y + h - 1), fill=GOWN_LO + (255,))
        if mat == 'sleeve':       # thin white piping on the sleeve seam
            draw.line((x + w // 2, y, x + w // 2, y + h - 1), fill=WHITE + (255,))
        if mat == 'cuff':
            for i in range(x, x + w, 6): draw.rectangle((i, y + h - 3, min(i + 2, x + w - 1), y + h - 1), fill=GOWN_LO + (255,))
            draw.line((x, y + h - 1, x + w - 1, y + h - 1), fill=WHITE + (255,))
    elif mat == 'sheer':
        fill(SHEER)
    elif mat == 'gown':
        fill(GOWN)
        for i in range(x + 3, x + w, 8): draw.line((i, y, i, y + h - 1), fill=WHITE + (255,))
        draw.line((x, y, x + w - 1, y), fill=GOWN_HI + (255,))
    elif mat == 'hem':
        fill(WHITE)
        for i in range(x, x + w, 4): draw.arc((i, y + h - 4, i + 3, y + h), 0, 180, fill=LACE + (255,))
        draw.line((x, y, x + w - 1, y), fill=LACE + (255,))
    elif mat == 'brooch':
        fill(GOWN)
        cx = x + w // 2
        for r in range(h - 3):    # pointed tassel (pink-brown triangle) under a silver clasp
            half = max(0, (w // 2 - 1) * (r + 1) // (h - 3))
            draw.line((cx - half, y + 3 + r, cx + half, y + 3 + r), fill=(TASSEL_HI if r < 3 else TASSEL) + (255,))
        draw.rectangle((cx - 1, y, cx, y + 2), fill=SILVER + (255,))
    elif mat == 'porcelain':
        fill(WHITE); draw.line((x, y + h // 2, x + w - 1, y + h // 2), fill=(214, 168, 180, 255))
    elif mat == 'clip':
        fill(GREEN)
        draw.rectangle((x + w // 3, y + h // 3, x + 2 * w // 3, y + 2 * h // 3), fill=GREEN_HI + (255,))
    else:
        fill((255, 0, 255))

def main(layout, faces, out):
    L = json.load(open(layout)); g, px = L['grid'], L['px']
    img = Image.new('RGBA', (g * px, g * px), (0, 0, 0, 0)); d = ImageDraw.Draw(img)
    fimg = Image.open(faces).convert('RGB')
    for c in L['cubes']:
        top, bottom, west, front, east, back = c['rects']
        for i, r in enumerate(c['rects']):
            paint(d, c['mat'], r, None, c['name'])
        if c['mat'] == 'hairshell':
            fx, fy, fw, fh = front                       # transparent face window; bangs + framing strands stay
            d.rectangle((fx, fy + 6, fx + fw - 1, fy + fh - 1), fill=(0, 0, 0, 0))
            for i in range(fw):                           # parted fringe: strands fall to different lengths
                ln = 6 + (3 if i % 5 in (0, 1) else 1 if i % 3 == 0 else 0) + (3 if i < 5 or i > fw - 6 else 0)
                d.line((fx + i, fy, fx + i, fy + min(ln, fh - 1)), fill=(HAIR if i % 4 else HAIR_SH) + (255,))
            for i in range(0, 4): d.line((fx + i, fy, fx + i, fy + fh - 1), fill=HAIR + (255,)); d.line((fx + fw - 1 - i, fy, fx + fw - 1 - i, fy + fh - 1), fill=HAIR + (255,))
        if c['mat'].startswith('face'):
            k = int(c['mat'][4:]); fx, fy, fw, fh = front
            tile = fimg.crop((k * 200, 0, k * 200 + 200, 200)).resize((fw, fh), Image.LANCZOS)
            img.paste(tile.convert('RGBA'), (fx, fy))
    img.save(out); print('escrito', out, img.size)

if __name__ == '__main__':
    main(*sys.argv[1:4])
