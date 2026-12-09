#!/usr/bin/env python3
"""Software renderer for the Leviathan previews (front, side, top, bottom, 3D perspective, scale comparison with a player, open jaw).
It renders the SHIPPED texture with the same box-UV convention and the same part hierarchy / rotation order as the Java model
(ModelPart: translate, then rotateZYX), so geometry bugs show up here. It is NOT the Minecraft renderer: lighting is an approximation.
Run:  python3 -I tools/art/preview_leviathan.py [outdir]
"""
import os, sys, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import leviathan_model as M
import gen_leviathan as G

ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
TEX = np.asarray(Image.open(os.path.join(ROOT, "src/main/resources/assets/mzcheckpoint/textures/entity/leviathan.png")).convert("RGBA"))
POS, TH = G.pack()
BYNAME = {p.name: p for p in M.PARTS}


# ---------------------------------------------------------------- transforms (model space: x, y down, z back)
def rot_zyx(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


def part_matrices(pose):
    """pose: {part name: (rx, ry, rz)} -> {part: (R 3x3, T 3)} mapping part-local model coords to model space (origin = whale space x=0, up=24, f=0)."""
    out = {}
    for p in M.PARTS:
        px, pup, pf = p.pivot
        if p.parent:
            q = BYNAME[p.parent].pivot
            off = np.array([px - q[0], -(pup - q[1]), -(pf - q[2])], float)
            PR, PT = out[p.parent]
            R0 = rot_zyx(*pose.get(p.name, (0, 0, 0)))
            out[p.name] = (PR @ R0, PT + PR @ off)
        else:
            off = np.array([px, 24 - pup, -pf], float)
            out[p.name] = (rot_zyx(*pose.get(p.name, (0, 0, 0))), off)
    return out


# ---------------------------------------------------------------- quads
FACE_SHADE = {"top": 1.0, "bottom": 0.55, "front": 0.82, "back": 0.82, "west": 0.68, "east": 0.68}


def cube_quads(c, part, R, T, tex_pos, mats=None):
    """Yield (corners[4,3] in WHALE space, uv corners[4,2] in texels, shade, material tag) for each face; corners ordered so (s,t) maps (0,0),(1,0),(1,1),(0,1)."""
    px, pup, pf = part.pivot
    # cube extent relative to the pivot, in model space
    x0, x1 = c.x0 - px, c.x1 - px
    y0, y1 = -(c.u1 - pup), -(c.u0 - pup)       # y0 = world-up side (min y)
    z0, z1 = -(c.f1 - pf), -(c.f0 - pf)         # z0 = front side (min z)
    u, v = tex_pos
    reg = G.regions(u, v, c.w, c.h, c.d)

    def P(x, y, z):
        pm = R @ np.array([x, y, z], float) + T
        return np.array([pm[0], 24 - pm[1], -pm[2]])

    # (s,t) grid: s along texture columns, t along texture rows (0 at the top of the region)
    faces = {
        # top: cols = x0->x1, rows = back -> front (z1 -> z0)
        "top": [P(x0, y0, z1), P(x1, y0, z1), P(x1, y0, z0), P(x0, y0, z0)],
        # bottom: cols = x0->x1, rows = front -> back
        "bottom": [P(x0, y1, z0), P(x1, y1, z0), P(x1, y1, z1), P(x0, y1, z1)],
        # front (-z): cols = x0 -> x1, rows = up -> down
        "front": [P(x0, y0, z0), P(x1, y0, z0), P(x1, y1, z0), P(x0, y1, z0)],
        # back (+z): cols = x1 -> x0
        "back": [P(x1, y0, z1), P(x0, y0, z1), P(x0, y1, z1), P(x1, y1, z1)],
        # west (-x): cols = back -> front (z1 -> z0)... net: col 0 is the BACK edge for the -x side
        "west": [P(x0, y0, z1), P(x0, y0, z0), P(x0, y1, z0), P(x0, y1, z1)],
        # east (+x): col 0 is the FRONT edge
        "east": [P(x1, y0, z0), P(x1, y0, z1), P(x1, y1, z1), P(x1, y1, z0)],
    }
    centre = P((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2)
    for face, corners in faces.items():
        rx, ry, rw, rh = reg[face]
        if rw <= 0 or rh <= 0: continue
        uv = np.array([[rx, ry], [rx + rw, ry], [rx + rw, ry + rh], [rx, ry + rh]], float)
        corners = np.array(corners)
        yield corners, uv, FACE_SHADE[face], face, corners.mean(0) - centre


# ---------------------------------------------------------------- rasteriser
class Camera:
    def __init__(self, eye, target, up_hint, size, ortho_scale=None, fov=None):
        self.eye = np.array(eye, float); t = np.array(target, float)
        fwd = t - self.eye; fwd /= np.linalg.norm(fwd)
        right = np.cross(fwd, np.array(up_hint, float)); right /= np.linalg.norm(right)
        up = np.cross(right, fwd)
        self.fwd, self.right, self.up = fwd, right, up
        self.w, self.h = size
        self.ortho, self.fov = ortho_scale, fov

    def project(self, p):
        """p [...,3] -> (sx, sy, depth)"""
        d = p - self.eye
        x, y, z = d @ self.right, d @ self.up, d @ self.fwd
        if self.ortho:
            s = self.h / self.ortho
            return self.w / 2 + x * s, self.h / 2 - y * s, z
        f = (self.h / 2) / math.tan(math.radians(self.fov) / 2)
        z = np.maximum(z, 1e-3)
        return self.w / 2 + x / z * f, self.h / 2 - y / z * f, z


def raster(cam, quads, bg=(196, 214, 232)):
    W, H = cam.w, cam.h
    img = np.zeros((H, W, 3), np.float32); img[:] = bg
    zbuf = np.full((H, W), 1e18, np.float32)
    for corners, uv, shade, tex, outward in quads:
        vdir = (corners.mean(0) - cam.eye) if not cam.ortho else cam.fwd
        if np.dot(outward, vdir) >= 0: continue
        sx, sy, z = cam.project(corners)
        for tri in ((0, 1, 2), (0, 2, 3)):
            a, b, c = tri
            xs, ys = sx[list(tri)], sy[list(tri)]
            x0, x1 = int(max(0, math.floor(xs.min()))), int(min(W - 1, math.ceil(xs.max())))
            y0, y1 = int(max(0, math.floor(ys.min()))), int(min(H - 1, math.ceil(ys.max())))
            if x1 < x0 or y1 < y0: continue
            gx, gy = np.meshgrid(np.arange(x0, x1 + 1) + 0.5, np.arange(y0, y1 + 1) + 0.5)
            den = (sy[b] - sy[c]) * (sx[a] - sx[c]) + (sx[c] - sx[b]) * (sy[a] - sy[c])
            if abs(den) < 1e-9: continue
            l1 = ((sy[b] - sy[c]) * (gx - sx[c]) + (sx[c] - sx[b]) * (gy - sy[c])) / den
            l2 = ((sy[c] - sy[a]) * (gx - sx[c]) + (sx[a] - sx[c]) * (gy - sy[c])) / den
            l3 = 1 - l1 - l2
            inside = (l1 >= -1e-4) & (l2 >= -1e-4) & (l3 >= -1e-4)
            if not inside.any(): continue
            # perspective-correct interpolation of uv
            iz = np.array([1 / z[a], 1 / z[b], 1 / z[c]])
            w1, w2, w3 = l1 * iz[0], l2 * iz[1], l3 * iz[2]
            ws = w1 + w2 + w3
            u = (w1 * uv[a, 0] + w2 * uv[b, 0] + w3 * uv[c, 0]) / ws
            v = (w1 * uv[a, 1] + w2 * uv[b, 1] + w3 * uv[c, 1]) / ws
            depth = 1 / ws
            sub = zbuf[y0:y1 + 1, x0:x1 + 1]
            m = inside & (depth < sub - 1e-4)
            if not m.any(): continue
            ui = np.clip(np.floor(u).astype(int), 0, TEX.shape[1] - 1)
            vi = np.clip(np.floor(v).astype(int), 0, TEX.shape[0] - 1)
            if isinstance(tex, np.ndarray):                         # flat colour (player, grid)
                col = np.broadcast_to(tex, ui.shape + (3,)).astype(np.float32)
            else:
                col = TEX[vi, ui, :3].astype(np.float32)
            col = col * shade
            region = img[y0:y1 + 1, x0:x1 + 1]
            region[m] = col[m]
            sub[m] = depth[m]
    return np.clip(img, 0, 255).astype(np.uint8)


def whale_quads(pose=None):
    pm = part_matrices(pose or {})
    quads = []
    for p, c in M.all_cubes():
        R, T = pm[p.name]
        for q in cube_quads(c, p, R, T, POS[c.name]):
            quads.append(q)
    return quads


# ---------------------------------------------------------------- player (Steve-proportioned, 1 px = 1/16 block = 0.5 unit), standing at (x, 0, f) looking along +dir
def box_quads(x0, x1, u0, u1, f0, f1, col):
    col = np.array(col, np.float32)
    c = np.array([(x0 + x1) / 2, (u0 + u1) / 2, (f0 + f1) / 2])
    q = []
    def add(pts, shade):
        pts = np.array(pts, float)
        q.append((pts, np.zeros((4, 2)), shade, col, pts.mean(0) - c))
    add([(x0, u1, f1), (x1, u1, f1), (x1, u1, f0), (x0, u1, f0)], 1.0)
    add([(x0, u0, f0), (x1, u0, f0), (x1, u0, f1), (x0, u0, f1)], 0.55)
    add([(x0, u1, f1), (x1, u1, f1), (x1, u0, f1), (x0, u0, f1)], 0.82)
    add([(x1, u1, f0), (x0, u1, f0), (x0, u0, f0), (x1, u0, f0)], 0.82)
    add([(x0, u1, f0), (x0, u1, f1), (x0, u0, f1), (x0, u0, f0)], 0.68)
    add([(x1, u1, f1), (x1, u1, f0), (x1, u0, f0), (x1, u0, f1)], 0.68)
    return q


def player_quads(x, f):
    u = 0.5   # units per skin pixel
    skin, shirt, pants, shoe, hair = (222, 170, 130), (60, 170, 180), (60, 60, 150), (80, 80, 80), (80, 54, 36)
    q = []
    q += box_quads(x - 4 * u, x, 0, 12 * u, f - 2 * u, f + 2 * u, pants)
    q += box_quads(x, x + 4 * u, 0, 12 * u, f - 2 * u, f + 2 * u, pants)
    q += box_quads(x - 4 * u, x + 4 * u, 12 * u, 24 * u, f - 2 * u, f + 2 * u, shirt)
    q += box_quads(x - 8 * u, x - 4 * u, 12 * u, 24 * u, f - 2 * u, f + 2 * u, skin)
    q += box_quads(x + 4 * u, x + 8 * u, 12 * u, 24 * u, f - 2 * u, f + 2 * u, skin)
    q += box_quads(x - 4 * u, x + 4 * u, 24 * u, 32 * u, f - 4 * u, f + 4 * u, skin)
    q += box_quads(x - 4 * u, x + 4 * u, 31 * u, 32 * u + 0.01, f - 4 * u, f + 4 * u, hair)
    return q


def grid_quads(cam_kind, extent, ground_up=0.0):
    return []


# ---------------------------------------------------------------- views
def font(sz):
    for p in ("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", "/usr/share/fonts/dejavu/DejaVuSans.ttf"):
        if os.path.exists(p): return ImageFont.truetype(p, sz)
    return ImageFont.load_default()


def label(img, text, sub=None):
    im = Image.fromarray(img); d = ImageDraw.Draw(im)
    d.rectangle([0, 0, im.width, 34], fill=(24, 28, 36))
    d.text((12, 6), text, fill=(240, 240, 240), font=font(20))
    if sub: d.text((im.width - 12 - d.textlength(sub, font=font(15)), 10), sub, fill=(170, 180, 190), font=font(15))
    return im


def ruler(im, cam, y_up, f_or_x_axis, lo, hi, vertical_axis="f"):
    """Draw block ticks along the ground line for ortho side/front views."""
    d = ImageDraw.Draw(im)
    for blk in range(int(lo / 8), int(hi / 8) + 1):
        a = blk * 8
        p = np.array([0, y_up, 0], float)
        p[0 if vertical_axis == "x" else 2] = a
        sx, sy, _ = cam.project(p)
        d.line([sx, sy, sx, sy + (9 if blk % 5 == 0 else 5)], fill=(30, 30, 30), width=1)
        if blk % 5 == 0:
            d.text((sx - 6, sy + 10), str(blk), fill=(30, 30, 30), font=font(11))


def view(name, kind, quads, size=(1400, 700), scale=None, pose=None, extra=None):
    W, H = size
    # centre of the whale in whale space
    b = M.bounds(); cx = 0.0; cu = (b[2] + b[3]) / 2; cf = (b[4] + b[5]) / 2
    if kind == "side":
        cam = Camera((300, cu, cf), (0, cu, cf), (0, 1, 0), size, ortho_scale=scale or 20 * 8)
    elif kind == "front":
        cam = Camera((0, cu, 400), (0, cu, cf), (0, 1, 0), size, ortho_scale=scale or 18 * 8)
    elif kind == "top":
        cam = Camera((0, 500, cf), (0, 0, cf), (1, 0, 0), size, ortho_scale=scale or 44 * 8)
    elif kind == "bottom":
        cam = Camera((0, -500, cf), (0, 0, cf), (1, 0, 0), size, ortho_scale=scale or 44 * 8)
    elif kind == "persp":
        cam = Camera((-330, 150, 310), (0, 34, -20), (0, 1, 0), size, fov=34)
    elif kind == "persp_front":
        cam = Camera((190, 74, 420), (0, 52, 40), (0, 1, 0), size, fov=38)
    elif kind == "persp_rear":
        cam = Camera((150, 120, -420), (0, 36, -60), (0, 1, 0), size, fov=40)
    elif kind == "head_open":
        cam = Camera((-250, 70, 250), (0, 40, 80), (0, 1, 0), size, fov=36)
    else:
        raise ValueError(kind)
    img = raster(cam, quads)
    return cam, img


def main(out):
    os.makedirs(out, exist_ok=True)
    closed = whale_quads()
    openpose = {"jaw": (math.radians(52), 0, 0)}
    opened = whale_quads(openpose)
    b = M.bounds()
    L = (b[5] - b[4]) / 8; Wd = (b[1] - b[0]) / 8; Hh = (b[3] - b[2]) / 8
    info = "%.1f x %.1f x %.1f blocks (L x W x H)" % (L, Wd, Hh)
    outs = []

    def save(name, kind, quads, title, size=(1400, 700), **kw):
        cam, img = view(name, kind, quads, size, **kw)
        im = label(img, title, info)
        path = os.path.join(out, name + ".png"); im.save(path); outs.append(path)
        return cam, im

    save("01_frontal", "front", closed, "1. Frontal", (1000, 760))
    save("02_lateral", "side", closed, "2. Lateral", (1500, 640))
    save("03_superior", "top", closed, "3. Superior", (1500, 760))
    save("04_inferior", "bottom", closed, "4. Inferior", (1500, 760))
    save("05_perspectiva_3d", "persp", closed, "5. Perspectiva 3D", (1400, 800))
    save("05b_perspectiva_frontal", "persp_front", closed, "5b. Perspectiva frontal (cabeza, cuerno, aletas)", (1200, 800))
    save("05c_perspectiva_trasera", "persp_rear", closed, "5c. Perspectiva trasera (cola y aletas laterales)", (1200, 800))
    save("07_mandibula_abierta", "head_open", opened, "7. Mandibula abierta (52 grados)", (1200, 800))

    # 6. scale comparison: side view with a player in front of the snout and under the belly, plus a front view
    pq = player_quads(0, 152)
    cam, im = save("06a_escala_lateral", "side", closed + pq, "6a. Comparacion de escala: jugador (1.8 bloques) - lateral", (1600, 620), scale=22 * 8)
    ruler(im, cam, 0, "f", -150, 150); im.save(os.path.join(out, "06a_escala_lateral.png"))
    pqf = player_quads(70, 120)
    cam, im = save("06b_escala_frontal", "front", closed + player_quads(-96, 150), "6b. Comparacion de escala: jugador (izquierda) - frontal", (1000, 760), scale=19 * 8)
    ruler(im, cam, 0, "x", -80, 80, "x"); im.save(os.path.join(out, "06b_escala_frontal.png"))

    # contact sheet
    ims = [Image.open(p).convert("RGB") for p in outs]
    tw = 900
    thumbs = [i.resize((tw, int(i.height * tw / i.width))) for i in ims]
    cols = 2; rows = (len(thumbs) + 1) // 2
    rh = [max(t.height for t in thumbs[r * 2:r * 2 + 2]) for r in range(rows)]
    sheet = Image.new("RGB", (cols * tw, sum(rh)), (24, 28, 36)); y = 0
    for r in range(rows):
        for c in range(cols):
            k = r * 2 + c
            if k < len(thumbs): sheet.paste(thumbs[k], (c * tw, y))
        y += rh[r]
    sp = os.path.join(out, "00_hoja_de_contacto.png"); sheet.save(sp)
    print("wrote", len(outs) + 1, "previews to", out, "|", info)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "previews", "leviathan_stage01"))
