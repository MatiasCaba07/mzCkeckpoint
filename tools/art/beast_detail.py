"""Second pass over every beast skeleton: rounded volumes, tapered and curved horns/claws, fur tufts, brows, manes, dorsal crests; and the
texture painter (3 px per model unit, per-face UV). A cube is (mat, x, y, z, w, h, d) or (..., (rx, ry, rz), (px, py, pz)) when rotated."""
import math, random
from PIL import Image

RES = 3
HARD = {"horn", "tooth", "claw", "spike", "thorn", "antler", "fang", "spine"}
FUR = {"goat", "mane", "lion", "fur", "white", "brown", "chest", "ruff", "velvet", "snow", "grey", "plume", "hide", "soot", "ash", "feather", "breast", "dark", "belly_fur"}
SCALE = {"snake", "snakebelly", "scale", "band", "skull", "basalt", "ridge", "seam", "shell", "rim"}
STONE = {"brick", "brick2", "stone"}
SOFT = {"eye", "glow", "ember", "petal", "petal2", "pollen", "tongue", "nose", "eyespot", "mark", "leaf", "moss", "fungus", "membrane"}

def _box(mat, x0, y0, z0, x1, y1, z1, *extra):
    return (mat, round(x0, 2), round(y0, 2), round(z0, 2), round(x1 - x0, 2), round(y1 - y0, 2), round(z1 - z0, 2)) + extra

def rounded(c):
    """Three overlapping boxes with inset edges read as a rounded volume; their coplanar faces are all hidden inside."""
    mat, x, y, z, w, h, d = c
    if min(w, h, d) < 4 or mat in SOFT or mat in HARD:
        return [c]
    i = min(1.6, min(w, h, d) * 0.17)
    return [_box(mat, x + i, y, z + i, x + w - i, y + h, z + d - i), _box(mat, x, y + i, z + i, x + w, y + h - i, z + d - i),
            _box(mat, x + i, y + i, z, x + w - i, y + h - i, z + d)]

def tapered(c):
    """Horns, claws, teeth, thorns: three segments that thin out and bend."""
    mat, x, y, z, w, h, d = c
    if mat not in HARD or max(h, d) < 2:
        return [c]
    out = []
    vertical = h >= d
    long = h if vertical else d
    down = mat in ("tooth", "fang")
    for k in range(3):
        s = 1.0 - 0.28 * k
        ww, thick = w * s, (d if vertical else h) * s
        a, b = long * k / 3, long * (k + 1) / 3 + 0.25
        cx = x + w / 2
        if vertical:
            cz = z + d / 2 + (0 if down else 0.35 * k * k * (1 if long > 3 else 0.5))
            y0, y1 = (y + h - b, y + h - a) if down else (y + a, y + b)
            out.append(_box(mat, cx - ww / 2, y0, cz - thick / 2, cx + ww / 2, y1, cz + thick / 2))
        else:
            cy = y + h / 2 - 0.22 * k * k          # claws hook downwards, towards the tip (-z is front)
            out.append(_box(mat, cx - ww / 2, cy - thick / 2, z + d - b, cx + ww / 2, cy + thick / 2, z + d - a))
    return out

def tufts(c, rnd, n_top, n_side, mat=None, length=3.0):
    """Jagged locks leaning backwards along the top and the lower flanks of a furry volume."""
    m, x, y, z, w, h, d = c
    mat = mat or m
    out = []
    for i in range(n_top):
        tx = x + w * rnd.uniform(0.12, 0.8); tz = z + d * (i + 0.2) / max(1, n_top); ln = length * rnd.uniform(0.7, 1.3); ty = y + h - 0.4
        out.append(_box(mat, tx, ty, tz, tx + 0.7, ty + ln * 0.78, tz + 0.9, (round(rnd.uniform(32, 55)), 0, round(rnd.uniform(-18, 18))), (tx + 0.5, ty, tz)))
    for side in (-1, 1):
        for i in range(n_side):
            sx = x - 0.5 if side < 0 else x + w - 0.5; sz = z + d * (i + 0.15) / max(1, n_side); sy = y + h * rnd.uniform(0.12, 0.55); ln = length * rnd.uniform(0.7, 1.2)
            out.append(_box(mat, sx, sy - ln, sz, sx + 0.7, sy, sz + 1.0, (round(rnd.uniform(18, 36)), 0, -14 * side), (sx + 0.5, sy, sz)))
    return out

def ring(cx, cy, z, radius, count, mat, length, width=2.0, tilt=22):
    """Radial mane around a head or neck (angles measured from the top)."""
    out = []
    for i in range(count):
        a = -165 + 330 * i / (count - 1)
        rad = math.radians(a)
        px, py = cx + radius * math.sin(rad), cy + radius * math.cos(rad)
        out.append(_box(mat, px - width / 2, py - 1, z + (i % 2) * 0.8, px + width / 2, py + length * (1 if i % 2 else 0.75), z + 1.6 + (i % 2) * 0.8,
                        (tilt, 0, round(a, 1)), (px, py, z)))
    return out

def crest(x, y, z0, z1, n, mat, height, lean=28):
    out = []
    for i in range(n):
        z = z0 + (z1 - z0) * i / max(1, n - 1); h = height * (0.55 + 0.45 * math.sin(math.pi * (i + 0.7) / (n + 0.4)))
        out.append(_box(mat, x - 0.5, y - 0.6, z, x + 0.5, y + h, z + 1.6, (lean, 0, 0), (x, y, z)))
    return out

# species -> [(bone, kind, args)] : the signature silhouette of each one
def _fur(bone, top, side, length=3.0, mat=None):
    return (bone, "tufts", (top, side, mat, length))

SIGNATURE = {
    "guiltylowe": [("head", "ring", (0, 23.5, -11.5, 4.6, 17, "mane", 5.0)), ("neck", "ring", (0, 21, -8, 3.8, 13, "mane", 3.6)), _fur("body", 6, 3)],
    "orthrus": [_fur("body", 9, 5, 4.5, "mane"), ("neck_r", "ring", (-6.5, 30.5, -14, 4.0, 11, "mane", 4.0)), ("neck_l", "ring", (6.5, 30.5, -14, 4.0, 11, "mane", 4.0)), _fur("tail2", 3, 2)],
    "snow_blight": [_fur("chest", 7, 5, 4.0), _fur("arm_r", 2, 3, 3.5), _fur("arm_l", 2, 3, 3.5), ("head", "ring", (0, 35, -10, 6.0, 15, "white", 3.5))],
    "horned_mouse": [_fur("body", 3, 2, 1.4)], "possum": [_fur("body", 5, 3, 2.0), ("head", "ring", (0, 6.5, -5, 2.6, 9, "fur", 1.8))],
    "benescy": [("body", "crest", (-2.5, 13, -3, 3, 4, "spine", 3.0)), ("body", "crest", (2.5, 13, -3, 3, 4, "spine", 3.0))],
    "courtesan_bear": [_fur("body", 7, 5, 3.0), ("head", "ring", (0, 11.5, -8, 4.2, 11, "fur", 2.6))],
    "misfortune_bird": [_fur("body", 3, 3, 2.5)], "abonsconda": [("body", "crest", (0, 5, -2, 2, 3, "band", 2.0))] + [(f"tail{i}", "crest", (0, 5 - i, 3 + 5 * (i - 1), 6 + 5 * (i - 1), 2, "band", 1.6)) for i in range(1, 5)],
    "horned_wolf": [_fur("body", 8, 4, 3.5, "ruff"), ("head", "ring", (0, 15.5, -8.5, 3.6, 13, "ruff", 3.6)), _fur("tail1", 2, 2, 3.0)],
    "thorn_deer": [_fur("head", 0, 2, 2.0)], "frost_fox": [_fur("body", 4, 3, 2.5), ("head", "ring", (0, 11.5, -5.5, 3.0, 11, "snow", 2.2)), _fur("tail1", 3, 3, 3.0)],
    "swamp_toad": [], "borer_mole": [_fur("body", 6, 4, 2.2)],
    "river_biter": [("body", "crest", (0, 9.5, -5, 7, 6, "fin", 3.0))] + [(f"tail{i}", "crest", (0, 7 - i, 8 + 7 * (i - 1), 13 + 7 * (i - 1), 3, "fin", 2.6)) for i in (1, 2, 3)],
    "lake_turtle": [("body", "crest", (0, 17, -2, 5, 4, "spike", 2.6))], "plains_runner": [("head", "crest", (0, 32, -9, -6, 4, "crest", 4.0)), _fur("body", 5, 3, 3.5), _fur("tail2", 3, 0, 3.0)],
    "cliff_stalker": [("body", "crest", (0, 16, -3, 5, 5, "spike", 3.0))], "ruin_lizard": [("body", "crest", (0, 10, -5, 7, 5, "brick2", 2.5))],
    "root_beetle": [("body", "crest", (-5, 15, -2, 10, 4, "seam", 1.8)), ("body", "crest", (5, 15, -2, 10, 4, "seam", 1.8))],
    "cave_spider": [_fur("abdomen", 6, 4, 2.2), _fur("body", 2, 0, 1.5)], "ember_salamander": [("body", "crest", (0, 9, -5, 7, 6, "frill", 3.0))],
    "ash_crow": [_fur("body", 5, 4, 4.0), ("head", "ring", (0, 17, -4, 3.2, 11, "soot", 3.0))],
}
BROWS = {"guiltylowe", "orthrus", "snow_blight", "courtesan_bear", "horned_wolf", "plains_runner", "cliff_stalker", "borer_mole", "river_biter", "ash_crow", "frost_fox"}

def refine(name, bones):
    rnd = random.Random("detail-" + name)
    byname = {b["name"]: b for b in bones}
    added = {}
    for bone, kind, args in SIGNATURE.get(name, []):
        b = byname.get(bone)
        if not b:
            continue
        if kind == "tufts":
            top, side, mat, length = args
            if b["cubes"]:
                main = max(b["cubes"], key=lambda c: c[4] * c[5] * c[6])
                added.setdefault(bone, []).extend(tufts(main[:7], rnd, top, side, mat, length))
        elif kind == "ring":
            added.setdefault(bone, []).extend(ring(*args))
        else:
            added.setdefault(bone, []).extend(crest(*args))
    for b in bones:
        cubes = []
        for c in b["cubes"]:
            if len(c) > 7:
                cubes.append(c); continue
            if c[0] == "membrane" and c[4] >= 8:                       # scalloped trailing edge
                mat, x, y, z, w, h, d = c
                n = 4
                for k in range(n):
                    cubes.append(_box(mat, x + w * k / n, y, z, x + w * (k + 1) / n, y + h, z + d * (0.72 + 0.28 * ((k + 1) % 2))))
                    cubes.append(_box(mat, x + w * (k + 0.3) / n, y, z + d * (0.72 + 0.28 * ((k + 1) % 2)), x + w * (k + 0.55) / n, y + h, z + d * (0.9 + 0.28 * ((k + 1) % 2))))
                continue
            for t in tapered(c):
                cubes.extend(rounded(t))
            mat, x, y, z, w, h, d = c
            if mat == "eye" and name in BROWS:
                s = -1 if x + w / 2 < b["pivot"][0] else 1
                cubes.append(_box("brow", x - 0.4, y + h, z - 0.4, x + w + 0.4, y + h + 0.8, z + d + 0.2, (0, 0, 18 * s), (x + w / 2, y + h, z)))
        b["cubes"] = cubes + added.get(b["name"], [])
    return bones

# ------------------------------------------------------------------ painting
def _noise(rnd, w, h, cell):
    gw, gh = w // cell + 2, h // cell + 2
    g = [[rnd.uniform(-1, 1) for _ in range(gw)] for _ in range(gh)]
    def at(i, j):
        x, y = i / cell, j / cell; x0, y0 = int(x), int(y); fx, fy = x - x0, y - y0
        a = g[y0][x0] * (1 - fx) + g[y0][x0 + 1] * fx; b = g[y0 + 1][x0] * (1 - fx) + g[y0 + 1][x0 + 1] * fx
        return a * (1 - fy) + b * fy
    return at

def paint_face(mat, base, w, h, face, rnd, glows):
    img = Image.new("RGBA", (w, h)); px = img.load()
    big = _noise(rnd, w, h, 7); fine = _noise(rnd, w, h, 2)
    strands = [(rnd.randrange(w), rnd.randrange(h), rnd.randrange(3, 8), rnd.choice((-0.22, -0.16, 0.16, 0.24))) for _ in range(w * h // 9)] if mat in FUR else []
    mul = [[1.0] * w for _ in range(h)]
    for sx, sy, ln, k in strands:
        for t in range(ln):
            if sy + t < h:
                mul[sy + t][min(w - 1, sx + t // 4)] += k * (1 - t / ln)
    for j in range(h):
        for i in range(w):
            if mat in glows:
                cx, cy = abs((i + 0.5) / w - 0.5), abs((j + 0.5) / h - 0.5)
                col = base
                if mat == "eye" and cx < 0.17 and w >= 3:
                    col = (24, 6, 6)                                     # slit pupil
                elif cx < 0.38 and cy < 0.38:
                    col = tuple(min(255, int(v * 1.15 + 18)) for v in base)
                px[i, j] = tuple(col) + (255,)
                continue
            k = mul[j][i] + 0.09 * big(i, j) + 0.05 * fine(i, j)
            if face == "up":
                k *= 1.14
            elif face == "down":
                k *= 0.66
            else:
                k *= 1.1 - 0.28 * (j / max(1, h - 1))                    # light from above
            if mat in SCALE:
                row = j // 3; u = (i + (row % 2) * 2) % 4
                if j % 3 == 2 or u == 0:
                    k *= 0.72
                elif j % 3 == 0:
                    k *= 1.16
            elif mat in STONE:
                if j % 7 == 0 or (i + (j // 7) * 5) % 11 == 0:
                    k *= 0.66
                k += 0.1 * fine(i, j)
            elif mat in HARD:
                k *= 0.78 + 0.42 * (1 - j / max(1, h))
                if j % 4 == 0:
                    k *= 0.84
                if i == w // 3:
                    k *= 1.2
            elif mat in ("chitin", "case"):                                        # glossy plates
                if j % 8 == 0:
                    k *= 0.62
                k += 0.55 * max(0.0, 1 - abs((i - j * 0.4) - w * 0.3) / 2.5)
            elif mat == "membrane":                                      # finger bones and veins
                u = i % 9
                k *= 1.45 if u == 0 else (0.8 if u == 1 else 1.0)
                if (j + i // 3) % 11 == 0:
                    k *= 0.8
            elif mat not in FUR and mat not in SOFT:                     # skin: pores and creases
                if fine(i, j) > 0.55:
                    k *= 0.82
                if (j + int(2 * big(i, j))) % 6 == 0:
                    k *= 0.9
            if min(i, j, w - 1 - i, h - 1 - j) == 0:
                k *= 0.86                                                # soft edge shading
            px[i, j] = tuple(max(0, min(255, int(v * k))) for v in base) + (255,)
    return img

def build(name, bones, pal, glows, assets):
    import json
    import beast_alex
    bones = refine(name, beast_alex.lengthen(name, bones))
    pal = dict(pal, brow=tuple(int(v * 0.55) for v in sum((list(c) and [c] for k, c in pal.items() if k != "eye"), [])[0]))
    cubes = [c for b in bones for c in b["cubes"]]
    faces = []                                                           # (cube index, face, px w, px h)
    for i, c in enumerate(cubes):
        w, h, d = c[4:7]
        for face, fw, fh in (("north", w, h), ("south", w, h), ("east", d, h), ("west", d, h), ("up", w, d), ("down", w, d)):
            faces.append((i, face, max(1, round(fw * RES)), max(1, round(fh * RES))))
    for tw in (256, 512, 1024):
        uv = {}; x = y = row = 0
        for i, face, fw, fh in sorted(faces, key=lambda f: -f[3]):
            if x + fw > tw:
                x = 0; y += row + 1; row = 0
            uv[(i, face)] = (x, y, fw, fh); x += fw + 1; row = max(row, fh)
        th = 64
        while th < y + row:
            th *= 2
        if th <= tw * 1.01:
            break
    img = Image.new("RGBA", (tw, th)); glow = Image.new("RGBA", (tw, th))
    rnd = random.Random(name)
    for i, face, fw, fh in faces:
        mat = cubes[i][0]
        tile = paint_face(mat, pal[mat], fw, fh, face, rnd, glows)
        x, y = uv[(i, face)][:2]
        img.paste(tile, (x, y))
        if mat in glows:
            glow.paste(tile, (x, y))
    img.save(f"{assets}/textures/entity/{name}.png", optimize=True); glow.save(f"{assets}/textures/entity/{name}_glowmask.png", optimize=True)
    out = []; i = 0
    for b in bones:
        o = {"name": b["name"], "pivot": b["pivot"]}
        if b["parent"]:
            o["parent"] = b["parent"]
        if b["rot"]:
            o["rotation"] = list(b["rot"])
        cl = []
        for c in b["cubes"]:
            q = {"origin": list(c[1:4]), "size": list(c[4:7]), "uv": {}}
            for face in ("north", "south", "east", "west", "up", "down"):
                x, y, fw, fh = uv[(i, face)]
                q["uv"][face] = {"uv": [x, y], "uv_size": [fw, fh]}
            if len(c) > 7:
                q["rotation"] = [float(v) for v in c[7]]; q["pivot"] = [round(v, 2) for v in c[8]]
            cl.append(q); i += 1
        if cl:
            o["cubes"] = cl
        out.append(o)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.{name}", "texture_width": tw, "texture_height": th,
           "visible_bounds_width": 6, "visible_bounds_height": 5, "visible_bounds_offset": [0, 1.5, 0]}, "bones": out}]}
    json.dump(geo, open(f"{assets}/geckolib/models/entity/{name}.geo.json", "w"), separators=(",", ":"))
    return f"{tw}x{th}", len(cubes)
