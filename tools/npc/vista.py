#!/usr/bin/env python3
"""Dibuja un vecino desde sus archivos, con las mismas transformaciones que el juego, para revisarlo sin abrir Minecraft.
Uso: vista.py SALIDA.png id[:animacion[@segundos]][:angulo] ...   (sin animación: pose base; ángulo 0 = de frente)"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

from comun import ROOT

CELL_W, CELL_H, ZOOM = 300, 420, 9


def rot(x, y, z):
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return (np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
            @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]))


def sample(frames, t):
    keys = sorted((float(k), v['post']) for k, v in frames.items())
    if t <= keys[0][0]:
        return np.array(keys[0][1], float)
    for i in range(len(keys) - 1):
        (ta, a), (tb, b) = keys[i], keys[i + 1]
        if t > tb:
            continue
        u = (t - ta) / max(1e-4, tb - ta)
        p0 = np.array(keys[max(0, i - 1)][1], float)
        p3 = np.array(keys[min(len(keys) - 1, i + 2)][1], float)
        p1, p2 = np.array(a, float), np.array(b, float)
        return 0.5 * (2 * p1 + (p2 - p0) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u ** 2 + (3 * p1 - p0 - 3 * p2 + p3) * u ** 3)
    return np.array(keys[-1][1], float)


def render(ident, anim_name, time, yaw):
    geo = json.load(open(os.path.join(ROOT, 'npc', ident + '.geo.json')))['minecraft:geometry'][0]
    anims = json.load(open(os.path.join(ROOT, 'npc', ident + '.animation.json')))['animations']
    tex = np.array(Image.open(os.path.join(ROOT, 'textures', 'entity', 'npc', ident + '.png')).convert('RGBA'))
    scale = tex.shape[1] / geo['description']['texture_width']
    offs = {}
    used = set()
    if anim_name:
        a = anims['animation.%s.%s' % (ident, anim_name)]
        for bone, ch in a['bones'].items():
            used.add(bone)
            offs[bone] = (sample(ch['rotation'], time) if 'rotation' in ch else np.zeros(3),
                          sample(ch['position'], time) if 'position' in ch else np.zeros(3))
    bones = {b['name']: b for b in geo['bones']}
    world = {}

    def transform(name):
        if name in world:
            return world[name]
        b = bones[name]
        parent = b.get('parent')
        if parent:
            pm, pt = transform(parent)
            from_p = bones[parent]['pivot']
        else:
            pm, pt = np.eye(3), np.zeros(3)
            from_p = [0, 24, 0]
        p = b['pivot']
        r, dp = offs.get(name, (np.zeros(3), np.zeros(3)))
        local = np.array([p[0] - from_p[0] + dp[0], from_p[1] - p[1] - dp[1], p[2] - from_p[2] + dp[2]], float)
        base = np.radians(np.array(b.get('rotation', [0, 0, 0]), float) + r)
        world[name] = (pm @ rot(*base), pm @ local + pt)
        return world[name]

    color = np.zeros((CELL_H, CELL_W, 3), np.uint8)
    color[:] = (58, 64, 74)
    depth = np.full((CELL_H, CELL_W), np.inf)
    view = rot(math.radians(-8), 0, 0) @ rot(0, math.radians(yaw), 0)
    face = next((n for n in bones if n == 'face_neutral'), None)
    for name, b in bones.items():
        if name.startswith('face_') and name != face:
            continue
        hidden = False
        walk_up = name
        while walk_up:
            if walk_up.startswith('prop_') and walk_up not in used:
                hidden = True
            walk_up = bones[walk_up].get('parent')
        if hidden:
            continue
        m, t = transform(name)
        for c in b.get('cubes', []):
            piv = c.get('pivot', b['pivot'])
            cm, ct = m, t
            if 'rotation' in c:
                off = np.array([piv[0] - b['pivot'][0], b['pivot'][1] - piv[1], piv[2] - b['pivot'][2]], float)
                ct = m @ off + t
                cm = m @ rot(*np.radians(c['rotation']))
            o, s = c['origin'], c['size']
            inf = c.get('inflate', 0)
            x0, y0, z0 = o[0] - piv[0] - inf, piv[1] - o[1] - s[1] - inf, o[2] - piv[2] - inf
            x1, y1, z1 = x0 + s[0] + 2 * inf, y0 + s[1] + 2 * inf, z0 + s[2] + 2 * inf
            w, h, d = s
            u, v = c['uv']
            # (esquina, eje u, eje v, rectángulo UV)
            faces = [((x0, y0, z0), (x1 - x0, 0, 0), (0, y1 - y0, 0), (u + d, v + d, w, h), -1.0),
                     ((x1, y0, z1), (x0 - x1, 0, 0), (0, y1 - y0, 0), (u + 2 * d + w, v + d, w, h), -0.75),
                     ((x0, y0, z1), (0, 0, z0 - z1), (0, y1 - y0, 0), (u, v + d, d, h), -0.82),
                     ((x1, y0, z0), (0, 0, z1 - z0), (0, y1 - y0, 0), (u + d + w, v + d, d, h), -0.82),
                     ((x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1), (u + d, v, w, d), -1.05),
                     ((x0, y1, z0), (x1 - x0, 0, 0), (0, 0, z1 - z0), (u + d + w, v, w, d), -0.6)]
            for corner, au, av, (ru, rv, rw, rh), light in faces:
                if rw <= 0 or rh <= 0:
                    continue
                nu, nv = int(max(2, np.linalg.norm(au) * ZOOM * 1.7)), int(max(2, np.linalg.norm(av) * ZOOM * 1.7))
                gu, gv = np.meshgrid((np.arange(nu) + 0.5) / nu, (np.arange(nv) + 0.5) / nv)
                pts = np.array(corner, float) + gu[..., None] * np.array(au, float) + gv[..., None] * np.array(av, float)
                pts = (pts.reshape(-1, 3) @ cm.T + ct) @ view.T
                px = np.round(CELL_W / 2 + pts[:, 0] * ZOOM).astype(int)
                py = np.round(CELL_H - 40 + (pts[:, 1] - 24) * ZOOM).astype(int)
                tx = np.clip(((ru + gu.ravel() * rw) * scale).astype(int), 0, tex.shape[1] - 1)
                ty = np.clip(((rv + gv.ravel() * rh) * scale).astype(int), 0, tex.shape[0] - 1)
                texel = tex[ty, tx]
                ok = (px >= 0) & (px < CELL_W) & (py >= 0) & (py < CELL_H) & (texel[:, 3] > 0)
                z = pts[:, 2][ok]
                px, py, rgb = px[ok], py[ok], (texel[ok, :3] * -light).clip(0, 255).astype(np.uint8)
                order = np.argsort(-z)
                px, py, z, rgb = px[order], py[order], z[order], rgb[order]
                win = z < depth[py, px]
                depth[py[win], px[win]] = z[win]
                color[py[win], px[win]] = rgb[win]
    img = Image.fromarray(color)
    ImageDraw.Draw(img).text((6, 6), '%s %s %.1fs %d' % (ident, anim_name or 'base', time, yaw), fill=(255, 255, 255))
    return img


if __name__ == '__main__':
    out, specs = sys.argv[1], sys.argv[2:]
    cols = min(len(specs), 5)
    sheet = Image.new('RGB', (CELL_W * cols, CELL_H * math.ceil(len(specs) / cols)))
    for i, spec in enumerate(specs):
        parts = spec.split(':')
        ident = parts[0]
        anim_name, t = (parts[1].split('@') + ['0'])[:2] if len(parts) > 1 else ('', '0')
        yaw = int(parts[2]) if len(parts) > 2 else 0
        sheet.paste(render(ident, anim_name, float(t), yaw), ((i % cols) * CELL_W, (i // cols) * CELL_H))
    sheet.save(out)
