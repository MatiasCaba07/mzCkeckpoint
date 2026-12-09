"""Geometry of the Leviathan (flying giant whale) - SINGLE SOURCE OF TRUTH.

Authoring space ("whale space"): 1 unit = 1/8 block (the renderer scales the model x2, so 1 model texel = 1/8 block).
  x  = lateral (+x = entity's left), up = height above the entity's feet, f = forward (+f = towards the snout).
The entity origin is x=0, f=0 at the centre of the torso. Everything is axis-aligned cubes (no soft geometry).

Cube materials are (top, side, bottom) tuples or a single name. `front` faces use the side material unless overridden by `front=`.
Used by gen_leviathan.py (Java layout + texture) and preview_leviathan.py (renders) so that what is drawn is exactly what is shipped.
"""
from dataclasses import dataclass, field

SCALE = 2.0          # renderer scale applied to model units: world blocks = units / 8

# Pectoral fins are OFF by default: the brief orders the fins under the middle of the body removed, so the only fins are the lateral tail flukes.
PECTORAL_FINS = True

SKIN = ("back", "flank", "belly")
HEAD = ("head_top", "head_side", "belly")
JAW_SIDE = ("jaw_side", "jaw_side", "belly")


@dataclass
class Cube:
    name: str
    x0: int; x1: int; u0: int; u1: int; f0: int; f1: int
    mat: object = SKIN
    front: str = None      # optional material of the +f face (the "front")

    @property
    def w(self): return self.x1 - self.x0
    @property
    def h(self): return self.u1 - self.u0
    @property
    def d(self): return self.f1 - self.f0


@dataclass
class Part:
    name: str
    parent: str
    pivot: tuple                      # (x, up, f) absolute in whale space
    cubes: list = field(default_factory=list)


PARTS = []
_cur = None


def part(name, parent, pivot):
    global _cur
    _cur = Part(name, parent, pivot)
    PARTS.append(_cur)
    return _cur


def cube(name, x0, x1, u0, u1, f0, f1, mat=SKIN, front=None):
    _cur.cubes.append(Cube(name, x0, x1, u0, u1, f0, f1, mat, front))


def sym(name, xin, xout, u0, u1, f0, f1, mat=SKIN, front=None):
    """A pair of cubes, right (-x) and left (+x), from |x|=xin to |x|=xout."""
    cube(name + "_r", -xout, -xin, u0, u1, f0, f1, mat, front)
    cube(name + "_l", xin, xout, u0, u1, f0, f1, mat, front)


def centred(name, half, u0, u1, f0, f1, mat=SKIN, front=None):
    cube(name, -half, half, u0, u1, f0, f1, mat, front)


# ============================================================ WHITE WHALE: silhouette traced from the reference picture
# Reference pixel coords (x right, y down, whale faces LEFT) -> whale space: f = (330 - x) * S, up = 14 + (355 - y) * S.
S = 0.35
def F(x): return int(round((330 - x) * S))
def U(y): return int(round(14 + (355 - y) * S))

def interp(pts, x):
    if x <= pts[0][0]: return pts[0][1]
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        if x <= x1: return y0 + (y1 - y0) * (x - x0) / float(x1 - x0)
    return pts[-1][1]

HW = [(84, 14), (100, 24), (130, 30), (200, 32), (250, 32), (300, 30), (330, 28), (400, 26), (450, 22), (500, 17), (540, 11), (575, 6), (600, 5), (640, 3), (700, 2)]
TOP = [(84, 120), (92, 98), (104, 78), (122, 62), (150, 51), (180, 46), (240, 47), (270, 55), (300, 70), (330, 86), (360, 100), (390, 110),
       (420, 118), (450, 126), (480, 134), (510, 142), (540, 152), (570, 165), (600, 175), (640, 188), (700, 192)]
BELLY = [(150, 258), (200, 268), (250, 278), (300, 288), (330, 292), (400, 292), (450, 288), (480, 280), (510, 268), (540, 250), (570, 236), (600, 226), (640, 208), (700, 206)]
HEADBOT = [(84, 200), (130, 208), (296, 208), (300, 240), (330, 240)]


def hw(x): return max(2, int(round(interp(HW, x))))


def slabs(prefix, xa, xb, step, top, bot, half, mat, trim=0):
    """Thin cubes across the whale's width, one per `step` reference pixels along its length: they trace the side silhouette."""
    x = xa; i = 0
    while x < xb:
        xc = x + step / 2.0
        f1, f0 = F(x), F(min(x + step, xb))
        u1, u0 = U(top(xc)), U(bot(xc))
        if f1 > f0 and u1 > u0:
            centred("%s%d" % (prefix, i), max(2, half(xc) - trim), u0, u1, f0, f1, mat)
        x += step; i += 1


def sheet(name, xa, xb, step, top, bot, xin, xout, mat):
    """A thin fin: a slab stack at |x| = xin..xout on both sides."""
    x = xa; i = 0
    while x < xb:
        xc = x + step / 2.0
        f1, f0 = F(x), F(min(x + step, xb))
        u1, u0 = U(interp(top, xc)), U(interp(bot, xc))
        if f1 > f0 and u1 > u0:
            lo = xin(xc) if callable(xin) else xin
            sym("%s%d" % (name, i), lo, lo + xout, u0, u1, f0, f1, mat)
        x += step; i += 1


def centre_sheet(name, xa, xb, step, top, bot, half, mat):
    x = xa; i = 0
    while x < xb:
        xc = x + step / 2.0
        f1, f0 = F(x), F(min(x + step, xb))
        u1, u0 = U(interp(top, xc)), U(interp(bot, xc))
        if f1 > f0 and u1 > u0: centred("%s%d" % (name, i), half, u0, u1, f0, f1, mat)
        x += step; i += 1


def stripes_split(prefix, xa, xb, step, part_top, mat_main, mat_belly, mat_belly_only):
    pass


TOP_F = lambda x: interp(TOP, x)
BELLY_F = lambda x: interp(BELLY, x)

# ---------------- HEAD (huge blunt white head), hinge at the neck
part("head", "torso", (0, U(150), 0))
slabs("hd", 84, 330, 14, TOP_F, lambda x: interp(HEADBOT, x), hw, ("w_top", "w_side", "w_bottom"))
slabs("thr", 150, 330, 14, lambda x: 250 if x <= 300 else 240, BELLY_F, hw, ("b_top", "stripe", "w_bottom"), trim=3)   # ventral pleats under the jaw
centred("mouth_fill", 26, U(228), U(208), F(300), F(128), "mouth")                                                    # dark red inside of the open mouth
sym("eye_lid", 31, 33, U(172) - 7, U(172) + 7, F(283) - 7, F(283) + 7, "socket")
sym("eye", 33, 35, U(172) - 5, U(172) + 5, F(283) - 5, F(283) + 5, ("socket", "eye", "socket"))
for i, x in enumerate(range(136, 298, 10)):                                                                           # upper teeth hang into the gap
    sym("tooth_up_%d" % i, 26, 29, U(228) + 1, U(208), F(x) - 2, F(x), "tooth")

# ---------------- horn: one continuous tapering tusk on the forehead, rooted inside the skull, pointing forward-up
part("horn", "head", (0, U(50), F(125)))
centred("collar", 9, U(85), U(62) + 4, F(165), F(105), "horn_base")
for i in range(9):
    fa = F(135) + i * 6 - 2
    centred("h%d" % i, max(1, 5 - i // 2), U(62) + int(i * 0.8), U(62) + int(i * 0.8) + max(3, 9 - i), fa, fa + 9, "horn")

# ---------------- LOWER JAW (thin, underslung), hinge at the mouth corner
part("jaw", "head", (0, U(236), F(300)))
centred("jaw_main", 28, U(254), U(228), F(300), F(128), ("mouth_floor", "w_side", "w_bottom"))
centred("jaw_front", 22, U(251), U(230), F(128), F(122), "w_side")
for i, x in enumerate(range(141, 298, 10)):                                                                           # lower teeth rise from the jaw
    sym("tooth_lo_%d" % i, 26, 29, U(228), U(228) + 5, F(x) - 2, F(x), "tooth")

# ---------------- TORSO (behind the head)
part("torso", "", (0, U(150), 0))
x = 330
for i, (xa, xb) in enumerate([(330, 344), (344, 358), (358, 372), (372, 386), (386, 400), (400, 414), (414, 428), (428, 440)]):
    if BELLY_F(xa) - 240 > 20:
        slabs("tw%d_" % i, xa, xb, xb - xa, TOP_F, lambda x: 240, hw, ("b_top", "b_side", "b_side"))
        slabs("tb%d_" % i, xa, xb, xb - xa, lambda x: 240, BELLY_F, hw, ("b_top", "stripe", "w_bottom"), trim=3)
centre_sheet("dorsal", 405, 457, 4, [(405, 126), (418, 100), (430, 78), (440, 62), (446, 64), (452, 100), (457, 128)], [(405, 135), (457, 135)], 2, "blade_m")
def wing(name, f_root, u_root, span, sweep, chord, mat):
    """Horizontal fin reaching out to both sides, swept back."""
    for i, xo in enumerate(range(0, span, 5)):
        lead = f_root - int(xo * sweep); c = max(5, int(chord * (1 - xo / float(span)) + 5))
        u = u_root - int(xo * 0.18)
        sym("%s%d" % (name, i), 24 + xo, 29 + xo, u, u + 3, lead - c, lead, mat)

for _nm, _sg in (("wing_r", -1), ("wing_l", 1)):          # pectoral wings: own parts hinged at the shoulder so they can flap
    part(_nm, "torso", (_sg * 24, U(268), F(300)))
    for _i, _xo in enumerate(range(0, 55, 5)):
        _lead = F(300) - int(_xo * 1.2); _c = max(5, int(34 * (1 - _xo / 55.0) + 5)); _u = U(268) - int(_xo * 0.18)
        cube("%s_%d" % (_nm, _i), min(_sg * (24 + _xo), _sg * (29 + _xo)), max(_sg * (24 + _xo), _sg * (29 + _xo)), _u, _u + 3, _lead - _c, _lead, ("blade_t", "w_side", "w_bottom"))

# ---------------- TAIL (tapers to a point) with swept spikes up/down and small lateral wings
part("tail_1", "torso", (0, U(124), F(440)))
for i, (xa, xb) in enumerate([(440, 454), (454, 468), (468, 482), (482, 496), (496, 510)]):
    slabs("t1w%d_" % i, xa, xb, xb - xa, TOP_F, lambda x: 240 if BELLY_F(x) - 240 > 20 else BELLY_F(x), hw, ("b_top", "b_side", "b_side"))
    if BELLY_F(xa) - 240 > 20: slabs("t1b%d_" % i, xa, xb, xb - xa, lambda x: 240, BELLY_F, hw, ("b_top", "stripe", "w_bottom"), trim=3)
part("tail_2", "tail_1", (0, U(140), F(510)))
for i, (xa, xb) in enumerate([(510, 525), (525, 540), (540, 553), (553, 565)]):
    slabs("t2_%d_" % i, xa, xb, xb - xa, TOP_F, BELLY_F, hw, ("b_top", "b_side", "w_bottom"))
part("tail_3", "tail_2", (0, U(160), F(565)))
for i, (xa, xb) in enumerate([(565, 580), (580, 595), (595, 610), (610, 625), (625, 640), (640, 655), (655, 670), (670, 685), (685, 700)]):
    slabs("t3_%d_" % i, xa, xb, xb - xa, TOP_F, BELLY_F, hw, ("b_top", "b_side", "w_bottom"))
part("fluke", "tail_3", (0, U(199), F(690)))
centre_sheet("spikeU", 505, 640, 5, [(505, 134), (545, 112), (590, 98), (640, 84)], [(505, 165), (545, 152), (590, 130), (640, 88)], 3, "blade_t")
# shark-style caudal fin: crescent with a longer upper lobe and a shorter lower lobe, fork in between
centre_sheet("lobeU", 685, 792, 5, [(685, 184), (720, 140), (755, 95), (792, 58)], [(685, 210), (720, 176), (755, 125), (792, 63)], 3, "blade_t")
centre_sheet("lobeD", 685, 790, 5, [(685, 206), (720, 226), (755, 258), (788, 284)], [(685, 216), (720, 246), (755, 282), (790, 292)], 3, "blade_b")
wing("tw", F(585), U(188), 32, 1.0, 22, ("blade_t", "w_side", "w_bottom"))


_ORDER = ['torso', 'wing_r', 'wing_l', 'head', 'horn', 'jaw', 'tail_1', 'tail_2', 'tail_3', 'fluke']
PARTS.sort(key=lambda q: _ORDER.index(q.name))   # parents must come before their children


def all_cubes():
    for p in PARTS:
        for c in p.cubes:
            yield p, c


def bounds():
    """(xmin,xmax,umin,umax,fmin,fmax) over every cube."""
    cs = [c for _, c in all_cubes()]
    return (min(c.x0 for c in cs), max(c.x1 for c in cs), min(c.u0 for c in cs), max(c.u1 for c in cs),
            min(c.f0 for c in cs), max(c.f1 for c in cs))


def body_bounds():
    """Bounds of the body mass only (no horn, plates, flukes, pectoral fins, teeth): used for the height / width targets."""
    skip = ("horn", "fin_", "fluke")
    cs = [c for p, c in all_cubes() if not p.name.startswith(skip) and not c.name.startswith(("plate", "dorsal", "tooth", "pleat", "eye"))]
    return (min(c.x0 for c in cs), max(c.x1 for c in cs), min(c.u0 for c in cs), max(c.u1 for c in cs),
            min(c.f0 for c in cs), max(c.f1 for c in cs))


if __name__ == "__main__":
    n = sum(len(p.cubes) for p in PARTS)
    b = bounds()
    print("parts", len(PARTS), "cubes", n)
    print("length blocks", (b[5] - b[4]) / 8, "width", (b[1] - b[0]) / 8, "height", (b[3] - b[2]) / 8)
    bb = body_bounds()
    print("body width", (bb[1] - bb[0]) / 8, "body height", (bb[3] - bb[2]) / 8)
