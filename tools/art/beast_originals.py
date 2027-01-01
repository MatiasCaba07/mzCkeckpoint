"""Own species of ZeroCheckpoint (not canon): geometry, palettes and animation sets. Imported by gen_beast_models.py."""
import random

def build_all(g):
    B, C, quad_model, S, CO, bump, ramp = g.B, g.C, g.quad_model, g.S, g.CO, g.bump, g.ramp

    def eyes(y, z, x=2, mat="eye"):
        return [C(mat, -x - 1, y, z, 1, 1, 1), C(mat, x, y, z, 1, 1, 1)]

    def chain(mat, names, parent, y, z, w, ln, rot=0, taper=True):
        out = []
        for n in names:
            out.append(B(n, parent, (0, y, z), [C(mat, -(w // 2), y - w // 2, z, w, w, ln)], (rot, 0, 0)))
            parent = n; z += ln
            if taper and w > 1:
                w -= 1
        return out

    def horned_wolf():       # heavy mountain canine, ram-like curled horns, thick ruff
        horns = []
        for x in (-5, 3):
            horns += [C("horn", x, 19, -10, 2, 2, 4), C("horn", x, 16, -8, 2, 3, 2), C("horn", x, 15, -11, 2, 2, 3)]
        b = quad_model([C("fur", -5, 9, -7, 10, 9, 8), C("fur", -4, 9, 1, 8, 7, 7), C("ruff", -6, 12, -8, 12, 8, 4), C("belly", -3, 8, -5, 6, 1, 11)],
            [C("fur", -3, 12, -13, 6, 7, 6), C("muzzle", -2, 12, -17, 4, 4, 4), C("nose", -1, 15, -18, 2, 1, 1), C("tooth", -2, 11, -17, 1, 1, 1), C("tooth", 1, 11, -17, 1, 1, 1)] + eyes(16, -14) + horns,
            None, pivot_y=13, neck_z=-7, leg_x=4, leg_z=(-4, 6), leg_h=10, leg_w=3, mat="fur", extra=chain("ruff", ["tail1", "tail2"], "body", 14, 8, 4, 6, 25))
        return b, {"fur": (108, 112, 120), "ruff": (158, 160, 166), "belly": (190, 190, 192), "muzzle": (130, 126, 124), "nose": (20, 20, 24), "eye": (255, 180, 40),
                   "horn": (92, 78, 62), "tooth": (232, 226, 208), "paw": (54, 54, 60)}, {"eye"}

    def thorn_deer():        # deer anatomy, asymmetric branching antlers, dorsal thorn plates, leaf tufts
        ant = [C("antler", -4, 24, -10, 1, 7, 1), C("antler", -7, 28, -10, 3, 1, 1), C("antler", -7, 29, -10, 1, 4, 1), C("antler", -4, 31, -9, 1, 1, 4),
               C("antler", 3, 24, -10, 1, 5, 1), C("antler", 4, 28, -10, 4, 1, 1), C("antler", 7, 29, -10, 1, 3, 1), C("antler", 3, 29, -10, 1, 4, 1), C("antler", 1, 32, -10, 2, 1, 1)]
        plates = [C("thorn", -1, 21, z, 2, h, 2) for z, h in ((-5, 4), (-2, 5), (1, 4), (4, 3), (7, 2))] + [C("leaf", -4, 20, 2, 3, 2, 3), C("leaf", 2, 20, -4, 3, 2, 3)]
        b = quad_model([C("hide", -4, 13, -6, 8, 8, 14), C("belly", -3, 12, -5, 6, 1, 12)] + plates,
            [C("hide", -2, 14, -10, 4, 7, 4), C("hide", -3, 19, -13, 6, 5, 6), C("muzzle", -2, 19, -16, 4, 3, 3), C("nose", -1, 21, -17, 2, 1, 1), C("leaf", -5, 22, -9, 2, 1, 3), C("leaf", 3, 22, -9, 2, 1, 3)] + eyes(22, -14) + ant,
            None, pivot_y=16, neck_z=-7, leg_x=3, leg_z=(-4, 6), leg_h=13, leg_w=2, mat="hide", paw="hoof", extra=chain("leaf", ["tail1"], "body", 19, 8, 3, 3, 20))
        return b, {"hide": (120, 92, 62), "belly": (182, 158, 118), "muzzle": (150, 122, 92), "nose": (30, 22, 18), "eye": (120, 255, 120), "antler": (206, 188, 150),
                   "thorn": (74, 58, 42), "leaf": (82, 130, 58), "hoof": (40, 30, 24)}, {"eye"}

    def frost_fox():         # slim fox, huge brush tail, small horn, tall ears
        b = quad_model([C("snow", -3, 6, -5, 6, 5, 11), C("grey", -2, 11, -4, 4, 1, 9)],
            [C("snow", -3, 9, -9, 6, 5, 5), C("snow", -1, 9, -12, 2, 2, 3), C("nose", 0, 10, -13, 1, 1, 1), C("grey", -4, 13, -7, 2, 4, 1), C("grey", 2, 13, -7, 2, 4, 1), C("horn", 0, 14, -8, 1, 3, 1)] + eyes(12, -10),
            None, pivot_y=8, neck_z=-5, leg_x=2, leg_z=(-3, 4), leg_h=6, leg_w=2, mat="grey", extra=[
                B("tail1", "body", (0, 9, 6), [C("snow", -3, 7, 6, 6, 5, 6)], (25, 0, 0)), B("tail2", "tail1", (0, 9, 12), [C("grey", -3, 7, 12, 6, 5, 5), C("snow", -2, 8, 17, 4, 3, 3)], (8, 0, 0))])
        return b, {"snow": (232, 238, 244), "grey": (146, 158, 172), "nose": (24, 24, 30), "eye": (120, 220, 255), "horn": (170, 214, 232), "paw": (90, 100, 114)}, {"eye", "horn"}

    def swamp_toad():        # squat, warty, bulging eyes on top, folded jumping hind legs
        warts = [C("wart", x, 9, z, 2, 1, 2) for x, z in ((-4, -1), (2, 1), (-1, 4), (3, 5), (-5, 3))]
        b = quad_model([C("skin", -7, 2, -5, 14, 7, 12), C("belly", -6, 1, -5, 12, 1, 11)] + warts,
            [C("skin", -6, 4, -11, 12, 5, 6), C("lip", -6, 3, -11, 12, 1, 6), C("skin", -6, 9, -9, 3, 3, 3), C("skin", 3, 9, -9, 3, 3, 3), C("eye", -5, 10, -10, 2, 1, 1), C("eye", 3, 10, -10, 2, 1, 1), C("horn", -1, 9, -10, 2, 3, 2)],
            None, pivot_y=5, neck_z=-5, leg_x=7, leg_z=(-4, 4), leg_h=4, leg_w=3, mat="skin", paw="toe")
        for bn in b:
            if bn["name"] in ("leg_b_r", "leg_b_l"):
                x = -12 if bn["name"].endswith("_r") else 6
                bn["cubes"].append(C("skin", x, 2, 1, 6, 5, 8))
        return b, {"skin": (86, 108, 58), "belly": (176, 170, 112), "wart": (122, 128, 62), "lip": (140, 120, 76), "eye": (255, 200, 40), "horn": (196, 180, 130), "toe": (112, 130, 72)}, {"eye"}

    def borer_mole():        # muscular digger: shovel claws, armoured snout, tiny eyes
        b = quad_model([C("velvet", -6, 4, -6, 12, 10, 14), C("velvet", -4, 13, -4, 8, 2, 9)],
            [C("velvet", -4, 5, -12, 8, 7, 6), C("plate", -3, 8, -16, 6, 4, 4), C("nose", -2, 5, -16, 4, 3, 3), C("plate", -1, 12, -15, 2, 2, 3)] + eyes(10, -13, 3),
            None, pivot_y=8, neck_z=-6, leg_x=6, leg_z=(-4, 6), leg_h=5, leg_w=3, mat="velvet", paw="claw", extra=chain("velvet", ["tail1"], "body", 8, 8, 3, 4, 0))
        for bn in b:
            if bn["name"] in ("leg_f_r_low", "leg_f_l_low"):
                x = -11 if "_r" in bn["name"] else 4
                bn["cubes"] += [C("paw", x, 0, -7, 7, 2, 5)] + [C("claw", x + 2 * i, 0, -11, 1, 2, 4) for i in range(4)]
        return b, {"velvet": (62, 50, 48), "plate": (150, 132, 112), "nose": (204, 130, 120), "eye": (200, 60, 50), "claw": (214, 204, 180), "paw": (176, 128, 112)}, {"eye"}

    def river_biter():       # long flat amphibian hunter, toothed snout, fin crest, paddle tail
        teeth = [C("tooth", x, 4, z, 1, 1, 1) for x in (-3, 2) for z in (-17, -14, -11)]
        b = quad_model([C("scale", -5, 2, -6, 10, 5, 14), C("belly", -4, 1, -6, 8, 1, 14), C("fin", 0, 7, -5, 1, 3, 11)],
            [C("scale", -4, 4, -11, 8, 5, 5), C("scale", -3, 5, -19, 6, 2, 8), C("belly", -3, 3, -18, 6, 1, 8), C("horn", -1, 9, -10, 2, 2, 2)] + teeth + eyes(9, -9, 2),
            None, pivot_y=4, neck_z=-6, leg_x=6, leg_z=(-4, 6), leg_h=3, leg_w=3, mat="scale", paw="scale", extra=chain("scale", ["tail1", "tail2", "tail3"], "body", 4, 8, 5, 7, 0) + [B("tailfin", "tail3", (0, 4, 29), [C("fin", 0, 1, 27, 1, 7, 6)])])
        return b, {"scale": (54, 84, 88), "belly": (168, 172, 140), "fin": (150, 84, 70), "tooth": (232, 228, 206), "eye": (255, 90, 40), "horn": (180, 170, 130)}, {"eye"}

    def lake_turtle():       # domed armoured shell with mossy ridges, beaked head
        shell = [C("shell", -9, 6, -7, 18, 6, 16), C("shell", -7, 12, -5, 14, 3, 12), C("shell", -4, 15, -3, 8, 2, 8), C("rim", -10, 5, -8, 20, 1, 18)]
        shell += [C("moss", x, 17, z, 3, 1, 3) for x, z in ((-3, -2), (1, 2))] + [C("spike", x, 12, z, 2, 3, 2) for x in (-9, 7) for z in (-5, 1, 6)]
        b = quad_model(shell, [C("skin", -3, 5, -14, 6, 5, 7), C("beak", -2, 5, -17, 4, 3, 3), C("horn", -1, 10, -12, 2, 3, 2)] + eyes(8, -13, 3),
            None, pivot_y=7, neck_z=-8, leg_x=8, leg_z=(-5, 7), leg_h=6, leg_w=4, mat="skin", paw="skin", extra=chain("skin", ["tail1"], "body", 6, 9, 3, 4, 10))
        return b, {"shell": (84, 100, 72), "rim": (138, 122, 82), "moss": (96, 146, 62), "spike": (170, 158, 118), "skin": (112, 128, 98), "beak": (162, 142, 86), "horn": (196, 184, 140), "eye": (240, 220, 80)}, set()

    def plains_runner():     # two-legged predator of the grasslands: long shins, sickle claws, counterweight tail, crest
        b = [B("root", None, (0, 0, 0)), B("body", "root", (0, 18, 0), [C("plume", -4, 14, -7, 8, 9, 13), C("belly", -3, 13, -6, 6, 1, 11)]),
             B("head", "body", (0, 22, -6), [C("plume", -2, 19, -10, 4, 9, 4), C("skull", -3, 27, -14, 6, 5, 7), C("jaw", -2, 26, -19, 4, 4, 5), C("horn", -1, 32, -13, 2, 4, 2),
                                             C("crest", -1, 28, -9, 2, 6, 4)] + eyes(30, -13, 3) + [C("tooth", -2, 25, -18, 1, 1, 1), C("tooth", 1, 25, -18, 1, 1, 1)])]
        b += chain("plume", ["tail1", "tail2", "tail3"], "body", 19, 6, 5, 7, 6)
        for side, sf in ((-1, "_r"), (1, "_l")):
            def c(mat, x, y, z, w, h, d):
                return g.sc(side, C(mat, x, y, z, w, h, d))
            b += [B("leg" + sf, "body", (3 * side, 16, 2), [c("plume", -6, 9, -1, 3, 9, 5)], (-20, 0, 0)), B("leg" + sf + "_low", "leg" + sf, (4.5 * side, 9, 1), [c("shank", -5, 1, 1, 2, 9, 2)], (32, 0, 0)),
                  B("foot" + sf, "leg" + sf + "_low", (4.5 * side, 2, 3), [c("shank", -6, 0, -3, 4, 1, 7), c("claw", -4, 1, -3, 1, 3, 2)], (-12, 0, 0)),
                  B("arm" + sf, "body", (4 * side, 17, -5), [c("plume", -6, 12, -6, 2, 6, 2), c("claw", -6, 9, -7, 1, 3, 2)], (-30, 0, 0))]
        return b, {"plume": (172, 132, 70), "belly": (222, 204, 156), "skull": (118, 84, 50), "jaw": (148, 110, 66), "crest": (170, 50, 40), "shank": (112, 96, 76),
                   "claw": (40, 34, 30), "horn": (214, 196, 140), "tooth": (232, 226, 208), "eye": (255, 210, 40)}, {"eye"}

    def cliff_stalker():     # winged cliff beast: leathery wings, hooked feet, horned snout
        b = [B("root", None, (0, 0, 0)), B("body", "root", (0, 12, 0), [C("stone", -4, 8, -4, 8, 8, 10), C("chest", -3, 7, -4, 6, 2, 6), C("spike", -1, 16, -2, 2, 3, 2), C("spike", -1, 16, 2, 2, 2, 2)]),
             B("head", "body", (0, 16, -4), [C("stone", -3, 14, -10, 6, 6, 6), C("snout", -2, 14, -14, 4, 3, 4), C("horn", -1, 17, -14, 2, 4, 2), C("horn", -5, 19, -7, 2, 4, 2), C("horn", 3, 19, -7, 2, 4, 2)] + eyes(17, -11)
               + [C("tooth", -2, 12, -13, 1, 2, 1), C("tooth", 1, 12, -13, 1, 2, 1)])]
        b += chain("stone", ["tail1", "tail2", "tail3"], "body", 10, 6, 3, 6, -6)
        for side, sf in ((-1, "_r"), (1, "_l")):
            def c(mat, x, y, z, w, h, d):
                return g.sc(side, C(mat, x, y, z, w, h, d))
            b += [B("wing" + sf, "body", (4 * side, 15, -2), [c("bone", -15, 14, -3, 11, 2, 2), c("membrane", -15, 14, -1, 11, 1, 10)], (0, 0, -62 * -side)),
                  B("wing2" + sf, "wing" + sf, (15 * side, 15, -2), [c("bone", -28, 14, -3, 13, 1, 1), c("membrane", -26, 14, -2, 11, 1, 8), c("horn", -15, 16, -3, 1, 2, 1)], (0, 0, 8 * -side)),
                  B("leg" + sf, "body", (3 * side, 9, 2), [c("stone", -5, 3, 1, 3, 6, 3)]), B("foot" + sf, "leg" + sf, (3 * side, 3, 2), [c("bone", -5, 0, -2, 3, 3, 5), c("horn", -5, 0, -4, 1, 2, 2), c("horn", -3, 0, -4, 1, 2, 2)])]
        return b, {"stone": (112, 104, 100), "chest": (158, 146, 132), "snout": (94, 84, 84), "membrane": (132, 70, 62), "bone": (72, 62, 60), "spike": (60, 54, 54), "horn": (210, 196, 160), "tooth": (232, 226, 208), "eye": (255, 130, 30)}, {"eye"}

    def ruin_lizard():       # stone-plated lizard that passes for rubble
        rnd = random.Random(11)
        rubble = [C(rnd.choice(("brick", "brick2", "moss")), x, 8 + rnd.randrange(2), z, 4, rnd.randrange(2, 4), 4) for x in (-6, -1, 3) for z in (-5, 0, 5)]
        b = quad_model([C("skin", -5, 2, -6, 10, 6, 15), C("brick", -6, 6, -6, 12, 3, 15)] + rubble,
            [C("skin", -4, 3, -13, 8, 5, 7), C("brick", -4, 8, -12, 8, 2, 5), C("horn", -1, 10, -11, 2, 3, 2), C("tooth", -3, 2, -13, 1, 1, 1), C("tooth", 2, 2, -13, 1, 1, 1)] + eyes(6, -14, 2),
            None, pivot_y=5, neck_z=-6, leg_x=6, leg_z=(-4, 6), leg_h=4, leg_w=3, mat="skin", paw="skin", extra=chain("brick2", ["tail1", "tail2", "tail3"], "body", 4, 9, 5, 6, 0))
        return b, {"skin": (92, 96, 82), "brick": (128, 122, 110), "brick2": (104, 100, 92), "moss": (90, 120, 62), "horn": (186, 176, 146), "tooth": (228, 222, 200), "eye": (140, 255, 90)}, {"eye"}

    def root_beetle():       # huge beetle of ancient forests: wing cases, forked horn, six legs
        b = [B("root", None, (0, 0, 0)), B("body", "root", (0, 8, 0), [C("case", -9, 7, -4, 8, 8, 16), C("case", 1, 7, -4, 8, 8, 16), C("seam", -1, 7, -4, 2, 7, 16), C("under", -7, 5, -4, 14, 2, 15), C("fungus", -5, 15, 2, 4, 2, 4), C("fungus", 3, 15, 7, 3, 1, 3)]),
             B("head", "body", (0, 10, -4), [C("seam", -6, 6, -10, 12, 8, 6), C("horn", -1, 14, -9, 2, 6, 2), C("horn", -4, 19, -10, 8, 2, 2), C("horn", -4, 21, -10, 2, 3, 2), C("horn", 2, 21, -10, 2, 3, 2),
                                             C("horn", -6, 6, -14, 2, 2, 4), C("horn", 4, 6, -14, 2, 2, 4)] + eyes(10, -11, 4))]
        for i, z in enumerate((-2, 4, 10)):
            for side, sf in ((-1, "_r"), (1, "_l")):
                def c(mat, x, y, zz, w, h, d):
                    return g.sc(side, C(mat, x, y, zz, w, h, d))
                n = f"leg{i + 1}{sf}"
                b += [B(n, "body", (6 * side, 7, z), [c("under", -14, 6, z - 1, 8, 2, 2)], (0, 0, 0)), B(n + "_low", n, (13 * side, 7, z), [c("seam", -15, 0, z - 1, 2, 7, 2)])]
        return b, {"case": (62, 82, 54), "seam": (44, 36, 30), "under": (82, 64, 48), "horn": (168, 140, 90), "fungus": (214, 164, 90), "eye": (255, 170, 40)}, {"eye"}

    def cave_spider():       # long-legged arachnid with a central horn, many eyes, fangs
        b = [B("root", None, (0, 0, 0)), B("body", "root", (0, 9, 0), [C("chitin", -4, 7, -5, 8, 5, 8)]),
             B("abdomen", "body", (0, 10, 3), [C("chitin", -6, 7, 3, 12, 10, 12), C("mark", -2, 17, 6, 4, 1, 6), C("mark", -1, 12, 15, 2, 3, 1)], (8, 0, 0)),
             B("head", "body", (0, 10, -5), [C("chitin", -3, 7, -10, 6, 5, 5), C("horn", -1, 12, -9, 2, 6, 2), C("fang", -3, 4, -10, 2, 3, 2), C("fang", 1, 4, -10, 2, 3, 2)]
               + [C("eye", x, y, -11, 1, 1, 1) for x, y in ((-2, 10), (1, 10), (-3, 9), (2, 9), (-1, 9), (0, 9))])]
        for i, (z, yaw) in enumerate(((-4, -38), (-2, -13), (0, 13), (2, 38))):
            for side, sf in ((-1, "_r"), (1, "_l")):
                def c(mat, x, y, zz, w, h, d):
                    return g.sc(side, C(mat, x, y, zz, w, h, d))
                n = f"leg{i + 1}{sf}"
                b += [B(n, "body", (4 * side, 9, z), [c("leg", -15, 8, z - 1, 11, 2, 2)], (0, yaw * side, 28 * -side * -1)),
                      B(n + "_low", n, (15 * side, 9, z), [c("joint", -17, 8, z - 1, 2, 2, 2), c("leg", -28, 8, z - 1, 12, 1, 1)], (0, 0, 72 * side))]
        return b, {"chitin": (44, 36, 42), "mark": (176, 40, 44), "horn": (200, 182, 130), "fang": (228, 220, 196), "eye": (255, 50, 40), "leg": (58, 48, 54), "joint": (120, 92, 80)}, {"eye"}

    def ember_salamander():  # volcanic: low, frilled, glowing cracks
        cracks = [C("ember", x, 9, z, 2, 1, 3) for x, z in ((-3, -4), (1, 0), (-2, 4), (2, 6))] + [C("ember", -6, 5, z, 1, 1, 3) for z in (-3, 3)] + [C("ember", 5, 6, z, 1, 1, 3) for z in (-1, 5)]
        b = quad_model([C("basalt", -5, 3, -6, 10, 6, 15), C("belly", -4, 2, -6, 8, 1, 14)] + cracks,
            [C("basalt", -5, 4, -13, 10, 5, 7), C("frill", -9, 6, -8, 4, 7, 1), C("frill", 5, 6, -8, 4, 7, 1), C("frill", -3, 9, -8, 6, 4, 1), C("ember", -4, 3, -13, 8, 1, 6), C("horn", -1, 9, -12, 2, 2, 2)] + eyes(8, -14, 3),
            None, pivot_y=5, neck_z=-6, leg_x=6, leg_z=(-4, 6), leg_h=4, leg_w=3, mat="basalt", paw="basalt", extra=chain("basalt", ["tail1", "tail2", "tail3"], "body", 5, 9, 5, 6, 4) + [B("flame", "tail3", (0, 5, 27), [C("ember", -2, 4, 27, 3, 4, 4)])])
        return b, {"basalt": (52, 46, 50), "belly": (170, 74, 38), "ember": (255, 132, 24), "frill": (178, 48, 32), "horn": (90, 76, 72), "eye": (255, 236, 90)}, {"eye", "ember"}

    def ash_crow():          # big dark bird with a frontal horn, ragged ash plumage
        b = [B("root", None, (0, 0, 0)), B("body", "root", (0, 11, 0), [C("soot", -5, 7, -5, 10, 9, 12), C("ash", -4, 6, -5, 8, 2, 8), C("ash", -5, 16, -2, 10, 1, 6)]),
             B("head", "body", (0, 15, -5), [C("soot", -3, 14, -9, 6, 7, 6), C("bill", -2, 15, -15, 4, 3, 6), C("bill", -1, 14, -15, 2, 1, 5), C("horn", -1, 21, -9, 2, 5, 2), C("ash", -4, 13, -6, 8, 2, 4)] + eyes(18, -8, 3)),
             B("tail1", "body", (0, 12, 7), [C("soot", -4, 11, 7, 8, 1, 8), C("ash", -3, 10, 7, 6, 1, 11)], (14, 0, 0))]
        for side, sf in ((-1, "_r"), (1, "_l")):
            def c(mat, x, y, z, w, h, d):
                return g.sc(side, C(mat, x, y, z, w, h, d))
            b += [B("wing" + sf, "body", (5 * side, 14, -2), [c("soot", -15, 13, -4, 10, 2, 9), c("ash", -15, 13, 5, 10, 1, 3)], (0, 0, -62 * -side)),
                  B("wing2" + sf, "wing" + sf, (15 * side, 14, -2), [c("soot", -25, 13, -3, 10, 1, 7), c("ash", -25, 13, 4, 2, 1, 4), c("ash", -21, 13, 4, 2, 1, 3)], (0, 0, 8 * -side)),
                  B("leg" + sf, "body", (3 * side, 7, 1), [c("bill", -4, 1, 0, 2, 6, 2)]), B("foot" + sf, "leg" + sf, (3 * side, 1, 1), [c("bill", -5, 0, -3, 4, 1, 5)])]
        return b, {"soot": (38, 36, 42), "ash": (128, 122, 124), "bill": (70, 62, 58), "horn": (204, 176, 104), "eye": (255, 120, 30)}, {"eye"}

    quadA = g.a_quad
    def a_crawl(pairs):
        """Six or eight legs named leg{i}_r/_l (+_low): alternating gait."""
        def table():
            legs = [(f"leg{i + 1}{sf}", (i + (sf == "_l")) % 2 * 0.5, -1 if sf == "_r" else 1) for i in range(pairs) for sf in ("_r", "_l")]
            def gait(t, sweep, lift):
                out = {}
                for n, ph, side in legs:
                    out[n] = (0, sweep * S(t + ph) * side, lift * max(0.0, CO(t + ph)) * -side, 0)
                return out
            def fold(k):
                return {n: (0, 0, 22 * k * -side, 0) for n, _, side in legs}
            def idle(t):
                return {"body": (0, 0, 0, 0.25 * S(t)), "head": (3 * S(2 * t), 9 * S(t), 0, 0)}
            def walk(t):
                return {**gait(t, 16, 12), "body": (0, 0, 0, 0.4 * abs(CO(2 * t)))}
            def run(t):
                return {**gait(t, 24, 18), "body": (0, 0, 2 * S(2 * t), 0.6 * abs(CO(2 * t)))}
            def stalk(t):
                return {"body": (0, 0, 0, -3 + 0.1 * S(t)), "head": (14, 0, 0, 0)}
            def rest(t):
                return {**fold(1), "body": (0, 0, 0, -4 + 0.2 * S(t))}
            def eat(t):
                return {"head": (24 + 8 * S(4 * t), 0, 0, 0)}
            def alert(t):
                k = ramp(t, .25)
                return {"body": (-20 * k, 0, 0, 2 * k), "head": (-16 * k + 3 * S(8 * t), 0, 0, 0)}
            def attack(t):
                k = bump(t)
                return {"body": (-18 * bump(t, 0, .5) + 12 * bump(t, .4, 1), 0, 0, k), "head": (-22 * bump(t, 0, .5) + 24 * bump(t, .45, 1), 0, 0, 0)}
            def hurt(t):
                k = bump(t); return {"body": (-6 * k, 0, 8 * k, 0)}
            def death(t):
                k = ramp(t, .6); return {**fold(-2.4 * k), "body": (0, 0, 0, -3 * k), "head": (20 * k, 0, 0, 0)}
            return {"idle": (3.0, True, idle), "walk": (0.9, True, walk), "run": (0.5, True, run), "stalk": (3.0, True, stalk), "rest": (5.0, True, rest), "eat": (1.6, True, eat),
                    "alert": (1.4, True, alert), "attack": (0.6, False, attack), "hurt": (0.3, False, hurt), "death": (0.9, "hold_on_last_frame", death)}
        return table

    def a_runner():
        def table():
            def legs(t, sw, kn):
                return {"leg_r": (sw * S(t), 0, 0, 0), "leg_l": (-sw * S(t), 0, 0, 0), "leg_r_low": (kn * max(0.0, CO(t)), 0, 0, 0), "leg_l_low": (kn * max(0.0, -CO(t)), 0, 0, 0)}
            def tl(t, a):
                return {f"tail{i}": (0, a * S(t - i * .12), 0, 0) for i in (1, 2, 3)}
            def idle(t):
                return {"body": (0, 0, 0, 0.3 * S(t)), "head": (4 * S(2 * t), 22 * S(t), 0, 0), **tl(t, 8)}
            def walk(t):
                return {**legs(t, 30, 30), "body": (0, 0, 2 * S(t), 0.5 * abs(CO(t))), "head": (6 * S(2 * t), 0, 0, 0), **tl(t, 9)}
            def run(t):
                return {**legs(t, 52, 45), "body": (14 + 4 * S(2 * t), 0, 0, 1.5 * abs(S(t))), "head": (-12, 0, 0, 0), **tl(t, 6)}
            def rest(t):
                return {"body": (0, 0, 0, -9 + 0.2 * S(t)), "leg_r": (-55, 0, 0, 0), "leg_l": (-55, 0, 0, 0), "leg_r_low": (90, 0, 0, 0), "leg_l_low": (90, 0, 0, 0), "head": (20, 30, 0, 0)}
            def eat(t):
                return {"body": (28, 0, 0, 0), "head": (34 + 10 * S(4 * t), 0, 0, 0), **tl(t, 6)}
            def alert(t):
                return {"head": (-22 * ramp(t), 12 * S(3 * t), 0, 0), "body": (-8, 0, 0, 0), "arm_r": (-40, 0, 0, 0), "arm_l": (-40, 0, 0, 0), **tl(t, 18)}
            def attack(t):
                k = bump(t)
                return {"body": (20 * k, 0, 0, 2 * k), "head": (-20 * bump(t, 0, .5) + 30 * bump(t, .45, 1), 0, 0, 0), "leg_r": (-80 * k, 0, 0, 0), "leg_r_low": (40 * k, 0, 0, 0), "arm_r": (-60 * k, 0, 0, 0), "arm_l": (-60 * k, 0, 0, 0)}
            def hurt(t):
                k = bump(t); return {"body": (-8 * k, 0, 8 * k, 0), "head": (-20 * k, 14 * k, 0, 0)}
            def death(t):
                k = ramp(t, .7); return {"body": (0, 0, 78 * k, -12 * k), "head": (30 * k, 0, 0, 0), "leg_r": (-40 * k, 0, 0, 0), "leg_l": (30 * k, 0, 0, 0)}
            return {"idle": (4.0, True, idle), "walk": (1.0, True, walk), "run": (0.5, True, run), "rest": (5.0, True, rest), "eat": (2.0, True, eat),
                    "alert": (1.6, True, alert), "attack": (0.65, False, attack), "hurt": (0.3, False, hurt), "death": (1.0, "hold_on_last_frame", death)}
        return table

    T1, T2, T3 = ("tail1",), ("tail1", "tail2"), ("tail1", "tail2", "tail3")
    return [("horned_wolf", horned_wolf, quadA(T2)), ("thorn_deer", thorn_deer, quadA(T1, heavy=True)), ("frost_fox", frost_fox, quadA(T2)),
            ("swamp_toad", swamp_toad, quadA(puff=True)), ("borer_mole", borer_mole, quadA(T1, heavy=True)), ("river_biter", river_biter, quadA(T3)),
            ("lake_turtle", lake_turtle, quadA(T1, heavy=True)), ("plains_runner", plains_runner, a_runner()), ("cliff_stalker", cliff_stalker, g.a_bird()),
            ("ruin_lizard", ruin_lizard, quadA(T3)), ("root_beetle", root_beetle, a_crawl(3)), ("cave_spider", cave_spider, a_crawl(4)),
            ("ember_salamander", ember_salamander, quadA(T3)), ("ash_crow", ash_crow, g.a_bird())]
