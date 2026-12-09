# Generates the Witch Cult art: 7 cultist textures (3 ranks x male/female + the six-armed champion; original pixel art) + CultLayout.java (cuboid geometry/UV incl. weapons),
# 6 item textures, the sigil block texture and all JSON resources. Idempotent. Run from the project root:  python3 tools/art/gen_cult.py
import random, json, os, math
from PIL import Image
J = "src/main/java/com/mzcheckpoint/cult"; A = "src/main/resources/assets/mzcheckpoint"; D = "src/main/resources/data"
for d in (J, A + "/textures/entity", A + "/textures/item", A + "/textures/block", A + "/models/item", A + "/models/block", A + "/items", A + "/blockstates", D + "/mzcheckpoint/loot_table/blocks", D + "/minecraft/tags/block/mineable"):
    os.makedirs(d, exist_ok=True)

# ---------------------------------------------------------------- geometry (y down, ground at y=24, front = -z; all box SIZES are integers)
# cube: (x, y, z, w, h, d, paint) relative to the part pivot; part: (name, parent, absolute pivot, cubes)
def build(rank, female):
    ch = rank == "champion"; L = rank == "leader"; A_ = rank == "adept"
    th = 14 if ch else 12                                   # torso height
    tw = 12 if ch else 6 if female else (10 if L else 8)    # torso width
    td = 6 if ch else 4                                     # torso depth
    hy = 12 - th                                            # absolute y of the neck
    arm_x = tw // 2 + (3 if ch else 2)
    parts = []
    body = [(-tw // 2, -th, -td // 2, tw, th, td, "torso"), (-tw // 2 - 1, -th - 1, -td // 2 - 1, tw + 2, 3, td + 2, "collar")]
    if A_ and not female: body.append((-6, -13, -3, 12, 4, 7, "mantle"))
    parts.append(("body", "", (0, 12, 0), body))
    if ch: skirt = [(-6, 0, -4, 12, 9, 8, "skirt"), (-7, 9, -5, 14, 3, 10, "hem")]
    elif female: skirt = [(-3, 0, -3, 6, 9, 6, "skirt"), (-5, 9, -4, 10, 3, 8, "hem")]       # slim robe, flared hem
    else: skirt = [(-tw // 2, 0, -3, tw, 9, 6, "skirt"), (-tw // 2 - 1, 9, -4, tw + 2, 3, 8, "hem")]
    parts.append(("skirt", "body", (0, 12, 0), skirt))
    if female or ch:
        parts.append(("boots", "skirt", (0, 12, 0), [(-4, 10, -6, 8, 2, 1, "boot")] if ch else [(-3, 10, -5, 6, 2, 1, "boot")]))
    up = 2 if (L or ch) else 0
    if ch: head = [(-5, -10, -5, 10, 10, 10, "hoodface"), (-4, -13, -4, 8, 3, 8, "hood"), (-3, -16, -3, 6, 3, 6, "hood"), (-2, -19, -2, 4, 3, 4, "hood"), (-1, -22, -1, 2, 3, 2, "hood")]
    else: head = [(-4, -8, -4, 8, 8, 8, "hoodface"), (-3, -11, -3, 6, 3, 6, "hood"), (-2, -14 - up // 2, -2, 4, 3 + up // 2, 4, "hood"), (-1, -17 - up, -1, 2, 3, 2, "hood")]
    parts.append(("head", "body", (0, hy, 0), head))
    ay = hy + 2
    def arm(side):
        sx = -1 if side == "r" else 1
        if ch: cubes = [(-3, 0, -3, 6, 9, 6, "sleeve"), (-4, 9, -4, 8, 3, 8, "cuff"), (-2, 12, -2, 4, 3, 4, "glove")]
        elif female: cubes = [(-1.5, 0, -1.5, 3, 8, 3, "sleeve"), (-3, 8, -3, 6, 3, 6, "cuff"), (-1.5, 11, -1.5, 3, 2, 3, "glove")]
        else: cubes = [(-2, 0, -2, 4, 8, 4, "sleeve"), (-3, 8, -3, 6, 3, 6, "cuff"), (-1.5, 11, -1.5, 3, 2, 3, "glove")]
        parts.append(("arm_" + side, "body", (sx * arm_x, ay, 0), cubes))
    arm("r"); arm("l")
    px_r = (-arm_x, ay, 0)
    if ch:                                                   # greatswords in both main hands; four extra blue arms (two with daggers)
        gs = [(-4, 15, -2, 8, 2, 4, "goldhilt"), (-2, 17, -1, 4, 24, 2, "gsblade")]
        parts.append(("w_gs_r", "arm_r", (-arm_x, ay, 0), gs)); parts.append(("w_gs_l", "arm_l", (arm_x, ay, 0), gs))
        for n, sx, z in (("arm_r2", -1, -3), ("arm_l2", 1, -3), ("arm_r3", -1, 3), ("arm_l3", 1, 3)):
            parts.append((n, "body", (sx * 7, hy + 5, z), [(-2, 0, -2, 4, 10, 4, "blue"), (-2, 10, -2, 4, 2, 4, "bluehand")]))
        dag = [(-1.5, 12, -1.5, 3, 1, 3, "hilt"), (-1, 13, -0.5, 2, 7, 1, "dblade")]
        parts.append(("w_dag_r2", "arm_r2", (-7, hy + 5, -3), dag)); parts.append(("w_dag_l2", "arm_l2", (7, hy + 5, -3), dag))
        parts.append(("medal", "body", (0, 0, 0), [(-2, 2, -4, 4, 4, 1, "medal")]))
    else:                                                    # right-hand weapons; the model shows one of them (CultRules.weaponOf)
        parts.append(("w_dagger", "arm_r", (-arm_x, ay, 0), [(-1.5, 13, -1.5, 3, 1, 3, "hilt"), (-1, 14, -0.5, 2, 7, 1, "dblade")]))
        if female: parts.append(("w_sword", "arm_r", (-arm_x, ay, 0), [(-3, 13, -1, 6, 1, 2, "goldhilt"), (-1, 14, -0.5, 2, 13, 1, "dblade")]))
    if A_: parts.append(("tome", "arm_l", (arm_x, ay, 0), [(2, 9, -3, 2, 6, 5, "tome")]))
    if female or ch:                                         # red lining flaps at the shoulders (cf. female sheet)
        fx = tw // 2
        sz = (7, 8) if ch else (6, 6)
        parts.append(("flap_r", "body", (-fx, hy + 1, 0), [(-sz[0], 0, -1, sz[0], sz[1], 2, "flap")]))
        parts.append(("flap_l", "body", (fx, hy + 1, 0), [(0, 0, -1, sz[0], sz[1], 2, "flap")]))
    if L:
        parts.append(("cape", "body", (0, 0, 2), [(-tw // 2 - 1, 0, 0, tw + 2, 22, 2, "cape")]))
        parts.append(("medal", "body", (0, 0, 0), [(-2, 2, -3, 4, 4, 1, "medal")]))
    return parts

# ---------------------------------------------------------------- palettes
def pal(rank, female):
    base = {"common": (66, 52, 90), "adept": (54, 42, 78), "leader": (44, 34, 66), "champion": (36, 28, 54)}[rank]
    if female: base = (base[0] + 4, base[1], base[2] + 2)
    gold = (226, 180, 66)
    return dict(
        torso=base, skirt=base, hem=tuple(int(c * .85) for c in base), sleeve=base, hood=tuple(int(c * 1.02) for c in base), hoodface=base,
        collar=tuple(int(c * .8) for c in base), mantle=(60, 28, 44) if rank == "adept" else base, cuff=(206, 62, 66), glove=(224, 218, 232),
        tome=(30, 22, 36), cape=(40, 30, 60), blade=(176, 182, 196), dblade=(206, 210, 224), gsblade=(54, 56, 72), hilt=(50, 36, 30), goldhilt=gold, medal=gold,
        flap=(204, 50, 58), boot=(206, 62, 64), blue=(76, 110, 196), bluehand=(98, 134, 216),
        stripe=(212, 202, 222), red=(214, 64, 60), eye=(236, 54, 54), void=(14, 10, 20), gold=gold)

def pack(cubes, W=64):
    x = y = rowh = 0; out = []
    for c in cubes:
        w = math.ceil(2 * (c[5] + c[3])); h = math.ceil(c[5] + c[4])
        if x + w > W: x = 0; y += rowh; rowh = 0
        out.append((x, y)); x += w; rowh = max(rowh, h)
    return out, y + rowh

def paint(img, u, v, c, P, rnd, rank):
    x0, y0, z0, w, h, d, pt = c
    w = math.ceil(w); h = math.ceil(h); d = math.ceil(d)
    base = P[pt]; senior = rank in ("leader", "champion")
    faces = {"top": (u + d, v, w, d), "bot": (u + d + w, v, w, d), "r": (u, v + d, d, h), "front": (u + d, v + d, w, h), "l": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
    for n, (fx, fy, fw, fh) in faces.items():
        k = 1.12 if n == "top" else .66 if n == "bot" else (.9 if n in ("r", "l") else 1.0)
        for i in range(fw):
            for j in range(fh):
                shade = 1.0 - 0.18 * (j / max(1, fh))
                fold = 0.93 if (i % 4 == 3 and pt in ("skirt", "hem", "torso", "cape", "flap")) else 1.0
                if pt in ("blue", "bluehand") and j % 3 == 2: fold = 0.88                       # muscle banding on the extra arms
                t = rnd.uniform(.94, 1.06) * k * shade * fold
                img.putpixel((fx + i, fy + j), tuple(max(0, min(255, int(b * t))) for b in base) + (255,))
    fx, fy, fw, fh = faces["front"]; bx, by, bw, bh = faces["back"]
    def px(x, y, col):
        if 0 <= x < img.width and 0 <= y < img.height: img.putpixel((x, y), col + (255,))
    if pt == "hoodface":
        for i in range(fw):
            for j in range(1, fh):
                if (i == 0 or i == fw - 1) and j < 3: continue
                px(fx + i, fy + j, P["void"])
        s = 1 if fw > 8 else 0
        for ex in (fx + 1, fx + fw - 3):
            px(ex, fy + 4 + s, P["eye"]); px(ex + 1, fy + 4 + s, P["eye"]); px(ex + (0 if ex < fx + fw // 2 else 1), fy + 3 + s, P["eye"])
        cx = fx + fw // 2 - 1
        px(cx, fy + 1, P["red"]); px(cx + 1, fy + 1, P["red"]); px(cx, fy + 2, P["eye"]); px(cx + 1, fy + 2, P["red"])
        for i in range(fw): px(fx + i, fy + fh - 1, P["red"] if rank != "common" else tuple(int(c * .7) for c in P["red"]))
    if pt in ("torso", "skirt", "hem"):
        sx = fx + fw // 2 - 1
        for j in range(fh): px(sx, fy + j, P["stripe"]); px(sx + 1, fy + j, tuple(int(c * .85) for c in P["stripe"]))
        for j in range(fh): px(bx + bw // 2, by + j, tuple(int(c * .7) for c in P["stripe"]))
    if pt == "hem":
        for i in range(fw): px(fx + i, fy + fh - 1, tuple(int(c * .6) for c in P["hem"]))
    if pt == "collar":
        for face in ("front", "r", "l", "back"):
            ffx, ffy, ffw, ffh = faces[face]
            for i in range(ffw): px(ffx + i, ffy + ffh - 1, P["gold"] if senior else P["red"])
    if pt == "cuff":
        for face in ("front", "r", "l", "back"):
            ffx, ffy, ffw, ffh = faces[face]
            for i in range(ffw):
                px(ffx + i, ffy + ffh - 1, (232, 130, 128) if i % 2 == 0 else (200, 96, 98))
                if rank != "common" and ffh > 2: px(ffx + i, ffy, P["gold"] if senior else (150, 36, 44))
    if pt == "sleeve" and rank != "common":
        for face in ("front", "back", "r", "l"):
            ffx, ffy, ffw, ffh = faces[face]
            for i in range(ffw): px(ffx + i, ffy + ffh - 2, P["red"])
    if pt == "mantle":
        for face in ("front", "back", "r", "l"):
            ffx, ffy, ffw, ffh = faces[face]
            for i in range(ffw): px(ffx + i, ffy + ffh - 1, P["red"])
    if pt == "cape":
        for i in range(fw):
            for j in range(fh): px(fx + i, fy + j, tuple(int(c * (0.95 + 0.1 * rnd.random())) for c in (150, 34, 44)))
        for i in range(bw): px(bx + i, by + bh - 1, P["red"])
    if pt == "flap":
        for face in ("front", "back"):
            ffx, ffy, ffw, ffh = faces[face]
            for i in range(ffw): px(ffx + i, ffy + ffh - 1, (236, 110, 110)); px(ffx + i, ffy + ffh - 2 if ffh > 3 else ffy, (160, 30, 44))
    if pt == "boot":
        for i in range(fw): px(fx + i, fy, (40, 20, 28))
    if pt == "tome":
        for face, (ffx, ffy, ffw, ffh) in faces.items():
            if face in ("front", "back"):
                px(ffx + ffw // 2, ffy + ffh // 2, P["gold"]); px(ffx + ffw // 2 - 1, ffy + ffh // 2, P["red"]); px(ffx + ffw // 2 + 1, ffy + ffh // 2, P["red"])
        for j in range(fh): px(fx, fy + j, P["red"])
    if pt == "medal":
        px(fx + 1, fy + 1, P["red"]); px(fx + 2, fy + 2, P["red"]); px(fx + 1, fy + 2, P["gold"]); px(fx + 2, fy + 1, P["gold"])
    if pt in ("blade", "dblade"):
        for j in range(fh): px(fx, fy + j, (240, 244, 252))
    if pt == "gsblade":                                      # dark greatsword: bright edge + jagged teeth along the sides
        for j in range(fh): px(fx, fy + j, (150, 156, 180))
        for face in ("r", "l"):
            ffx, ffy, ffw, ffh = faces[face]
            for j in range(0, ffh, 2): px(ffx, ffy + j, (120, 124, 148)); px(ffx + ffw - 1, ffy + j + 1, (30, 30, 42))
    if pt == "goldhilt":
        for i in range(fw): px(fx + i, fy, (255, 226, 120))

java = ["package com.mzcheckpoint.cult;\n",
        "/** GENERATED by tools/art/gen_cult.py - cuboid layout of each Witch Cult model (y down, ground at y=24, front = -z; weapons included as child parts) and the UV of every cube in its 64xH texture. */",
        "public final class CultLayout {", "    private CultLayout() {}",
        "    public record Cube(float x, float y, float z, float w, float h, float d, int u, int v) {}",
        "    public record Part(String name, String parent, float px, float py, float pz, Cube[] cubes) {}\n"]
KINDS = [("cultist", "common", False, "COMMON"), ("cultist_adept", "adept", False, "ADEPT"), ("cultist_leader", "leader", False, "LEADER"),
         ("cultist_female", "common", True, "COMMON_F"), ("cultist_adept_female", "adept", True, "ADEPT_F"), ("cultist_leader_female", "leader", True, "LEADER_F"),
         ("cultist_champion", "champion", False, "CHAMPION")]
for fname, rank, female, const in KINDS:
    parts = build(rank, female); P = pal(rank, female); rnd = random.Random(fname)
    cubes = [c for p in parts for c in p[3]]; pos, H = pack(cubes); H = max(32, 1 << (H - 1).bit_length())
    img = Image.new("RGBA", (64, H), (0, 0, 0, 0))
    for c, (u, v) in zip(cubes, pos): paint(img, u, v, c, P, rnd, rank)
    img.save(f"{A}/textures/entity/{fname}.png")
    i = 0; L_ = []
    for pn, par, piv, cs in parts:
        cl = []
        for c in cs:
            u, v = pos[i]; i += 1
            cl.append(f"new Cube({c[0]}F, {c[1]}F, {c[2]}F, {c[3]}F, {c[4]}F, {c[5]}F, {u}, {v})")
        L_.append(f'        new Part("{pn}", "{par}", {piv[0]}F, {piv[1]}F, {piv[2]}F, new Cube[] {{{", ".join(cl)}}})')
    java.append(f"    public static final int {const}_TEX_H = {H};\n    public static final Part[] {const} = {{\n" + ",\n".join(L_) + "\n    };\n")
java.append("}\n"); open(J + "/CultLayout.java", "w").write("\n".join(java))

# ---------------------------------------------------------------- items (16x16)
def item_tex(name, fn):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); fn(img.putpixel); img.save(f"{A}/textures/item/{name}.png")
RED = (214, 64, 60, 255); GOLD = (226, 180, 66, 255); DARK = (28, 20, 34, 255); COVER = (46, 34, 66, 255); EDGE = (24, 16, 32, 255); PAGE = (196, 186, 160, 255); LIL = (200, 190, 216, 255)
def gospel(band):
    def f(p):
        for x in range(3, 13):
            for y in range(1, 15): p((x, y), COVER if x > 3 else EDGE)
        for y in range(1, 15): p((12, y), PAGE); p((13, y), PAGE if y % 2 else (170, 160, 136, 255))
        for x in range(3, 14): p((x, 1), EDGE); p((x, 14), EDGE)
        for x in range(4, 12): p((x, 4), band); p((x, 12), band)                                     # ribbon bands: volume colour
        for (x, y) in [(6, 8), (7, 7), (8, 7), (9, 8), (8, 9), (7, 9)]: p((x, y), RED)                  # eye sigil
        p((7, 8), GOLD); p((8, 8), DARK)
        for y in range(5, 12): p((4, y), (70, 52, 96, 255))
    return f
item_tex("witch_gospel_1", gospel(RED)); item_tex("witch_gospel_2", gospel(GOLD)); item_tex("witch_gospel_3", gospel(LIL))
def sheet(kind):
    def f(p):
        for x in range(3, 13):
            for y in range(2, 14): p((x, y), PAGE if (x + y) % 5 else (186, 176, 150, 255))
        for x in range(3, 13): p((x, 2), (150, 140, 116, 255)); p((x, 13), (150, 140, 116, 255))
        for y in range(2, 14): p((3, y), (150, 140, 116, 255)); p((12, y), (150, 140, 116, 255))
        if kind == "orders":
            for y in (4, 6, 8): [p((x, y), (60, 48, 70, 255)) for x in range(5, 11)]
            for dx, dy in [(0, 0), (1, 0), (0, 1), (1, 1)]: p((9 + dx, 10 + dy), RED)
        elif kind == "ledger":
            for y in (4, 6, 8, 10): [p((x, y), (60, 48, 70, 255)) for x in range(5, 8)]; [p((x, y), (110, 90, 100, 255)) for x in range(9, 11)]
            [p((x, 12), RED) for x in range(5, 11)]
        else:
            for (x, y) in [(5, 5), (6, 6), (7, 7), (8, 8), (9, 9), (10, 10)]: p((x, y), (60, 48, 70, 255))
            for (x, y) in [(5, 10), (6, 9), (7, 8)]: p((x, y), (60, 48, 70, 255))
            for (x, y) in [(5, 5), (10, 10), (5, 10)]: p((x, y), RED); p((x + 1 if x < 10 else x - 1, y), RED)
    return f
item_tex("cult_orders", sheet("orders")); item_tex("cult_ledger", sheet("ledger")); item_tex("cult_map", sheet("map"))

# ---------------------------------------------------------------- sigil block (16x16): dark stone with the red eye glyph
rnd = random.Random("sigil"); img = Image.new("RGBA", (16, 16))
for x in range(16):
    for y in range(16):
        t = rnd.uniform(.85, 1.1); img.putpixel((x, y), tuple(int(c * t) for c in (34, 30, 42)) + (255,))
for i in range(16):
    for e in (0, 15): img.putpixel((i, e), (22, 18, 28, 255)); img.putpixel((e, i), (22, 18, 28, 255))
for (x, y) in [(3, 8), (4, 7), (5, 6), (6, 5), (7, 5), (8, 5), (9, 5), (10, 6), (11, 7), (12, 8), (11, 9), (10, 10), (9, 11), (8, 11), (7, 11), (6, 11), (5, 10), (4, 9)]: img.putpixel((x, y), RED)
for (x, y) in [(7, 7), (8, 7), (7, 8), (8, 8), (7, 9), (8, 9)]: img.putpixel((x, y), (236, 54, 54, 255))
img.putpixel((8, 8), (20, 8, 8, 255))
for k in range(3, 13): img.putpixel((k, 3 + (k - 3) % 2 if False else 13), (120, 36, 44, 255)) if False else None
img.save(f"{A}/textures/block/cult_sigil.png")

# ---------------------------------------------------------------- JSON resources
def wj(path, obj): open(path, "w", encoding="utf-8").write(json.dumps(obj, indent=2, ensure_ascii=False))
ids = ["witch_gospel_1", "witch_gospel_2", "witch_gospel_3", "cult_orders", "cult_ledger", "cult_map"]
for i in ids:
    wj(f"{A}/items/{i}.json", {"model": {"type": "minecraft:model", "model": f"mzcheckpoint:item/{i}"}})
    wj(f"{A}/models/item/{i}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"mzcheckpoint:item/{i}"}})
wj(f"{A}/items/cult_sigil.json", {"model": {"type": "minecraft:model", "model": "mzcheckpoint:block/cult_sigil"}})
wj(f"{A}/blockstates/cult_sigil.json", {"variants": {"": {"model": "mzcheckpoint:block/cult_sigil"}}})
wj(f"{A}/models/block/cult_sigil.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "mzcheckpoint:block/cult_sigil"}})
wj(f"{D}/mzcheckpoint/loot_table/blocks/cult_sigil.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "mzcheckpoint:cult_sigil"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}], "random_sequence": "mzcheckpoint:blocks/cult_sigil"})
tp = f"{D}/minecraft/tags/block/mineable/pickaxe.json"; t = json.load(open(tp))
if "mzcheckpoint:cult_sigil" not in t["values"]: t["values"].append("mzcheckpoint:cult_sigil"); wj(tp, t)

LANG = {
 "en_us": {"entity.mzcheckpoint.cultist": "Witch Cultist", "entity.mzcheckpoint.cultist_adept": "Adept of the Witch Cult", "entity.mzcheckpoint.cultist_leader": "Leader of the Witch Cult", "entity.mzcheckpoint.cultist_female": "Witch Cultist", "entity.mzcheckpoint.cultist_adept_female": "Adept of the Witch Cult", "entity.mzcheckpoint.cultist_leader_female": "Leader of the Witch Cult", "entity.mzcheckpoint.cultist_champion": "Six-Armed Champion of the Witch Cult",
           "item.mzcheckpoint.witch_gospel_1": "Gospel of Ash", "item.mzcheckpoint.witch_gospel_2": "Gospel of the Roads", "item.mzcheckpoint.witch_gospel_3": "Gospel of the Watchers",
           "item.mzcheckpoint.cult_orders": "Marching Orders", "item.mzcheckpoint.cult_ledger": "Deposit Ledger", "item.mzcheckpoint.cult_map": "Rough Plan",
           "item.mzcheckpoint.witch_gospel_1.lore": "A dark book that smells of cold ash. It speaks in rumours.", "item.mzcheckpoint.witch_gospel_2.lore": "Written by many hands, in one ink. It names the roads.",
           "item.mzcheckpoint.witch_gospel_3.lore": "Teachings for those who guard the doors. It leaves little unsaid.",
           "item.mzcheckpoint.cult_orders.lore": "Orders for a patrol. Smudged with soot.", "item.mzcheckpoint.cult_ledger.lore": "Entries for a hidden store. Nobody signed the exits.", "item.mzcheckpoint.cult_map.lore": "Three crosses joined by a broken line.",
           "block.mzcheckpoint.cult_sigil": "Cult Sigil"},
 "es_es": {"entity.mzcheckpoint.cultist": "Cultista de la Bruja", "entity.mzcheckpoint.cultist_adept": "Adepto del Culto de la Bruja", "entity.mzcheckpoint.cultist_leader": "Guía del Culto de la Bruja", "entity.mzcheckpoint.cultist_female": "Cultista de la Bruja", "entity.mzcheckpoint.cultist_adept_female": "Adepta del Culto de la Bruja", "entity.mzcheckpoint.cultist_leader_female": "Guía del Culto de la Bruja", "entity.mzcheckpoint.cultist_champion": "Campeón de Seis Brazos del Culto de la Bruja",
           "item.mzcheckpoint.witch_gospel_1": "Evangelio de la Ceniza", "item.mzcheckpoint.witch_gospel_2": "Evangelio de los Caminos", "item.mzcheckpoint.witch_gospel_3": "Evangelio de los Que Velan",
           "item.mzcheckpoint.cult_orders": "Orden de marcha", "item.mzcheckpoint.cult_ledger": "Registro de depósito", "item.mzcheckpoint.cult_map": "Plano tosco",
           "item.mzcheckpoint.witch_gospel_1.lore": "Un libro oscuro que huele a ceniza fría. Habla en rumores.", "item.mzcheckpoint.witch_gospel_2.lore": "Escrito por muchas manos, con una sola tinta. Nombra los caminos.",
           "item.mzcheckpoint.witch_gospel_3.lore": "Enseñanzas para quien guarda las puertas. Calla poco.",
           "item.mzcheckpoint.cult_orders.lore": "Órdenes de una patrulla. Manchadas de hollín.", "item.mzcheckpoint.cult_ledger.lore": "Entradas de un depósito oculto. Nadie firmó las salidas.", "item.mzcheckpoint.cult_map.lore": "Tres cruces unidas por una línea quebrada.",
           "block.mzcheckpoint.cult_sigil": "Sigilo del Culto"}}
for lang, add in LANG.items():
    p = f"{A}/lang/{lang}.json"; d = json.load(open(p, encoding="utf-8")); d.update(add); wj(p, d)
print("gen_cult: ok")
