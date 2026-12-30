#!/usr/bin/env python3
"""Genera modelo, textura y animaciones de los cinco vecinos de Valdoria.
Para reemplazar uno por uno hecho a mano en Blockbench, se sobrescriben sus tres archivos y se quita de aquí."""
from PIL import Image
import os
from comun import Model, anim, breathe, cycle, hold, shade, still, turn, walk

WOOD, IRON, DARK_IRON, GOLD, PAPER = (122, 86, 52), (170, 176, 184), (84, 88, 96), (206, 170, 72), (226, 214, 184)


# ================================================================ Alden, el posadero: robusto, calvo, barba

def alden():
    m = Model('alden', 11)
    skin, hair, shirt = (232, 188, 152), (122, 82, 48), (226, 214, 190)
    vest, pants, apron, boot = (132, 60, 46), (78, 62, 50), (206, 180, 128), (62, 44, 32)
    vest_front = ((0, 0, 2, 6, vest), (6, 0, 2, 6, vest))
    m.body(4, skin, shirt, shirt, shirt, skin, pants, boot, chest=vest_front + ((3, 0, 2, 1, skin),), waist=vest_front,
           back=((0, 0, 8, 6, vest),), apron=apron)
    # calvo: pelo solo a los lados y atrás, y barba pintada en la capa
    m.add('head', m.box([-4, 24, -4], [8, 8, 8], None, 0.3,
                        sides=((0, 2, 8, 3, hair), (0, 2, 3, 5, hair)), back=((0, 2, 8, 5, hair),),
                        front=((0, 2, 1, 6, hair), (7, 2, 1, 6, hair), (1, 7, 6, 1, hair), (2, 6, 1, 1, shade(hair, 16)),
                               (5, 6, 1, 1, shade(hair, 16))), hair=hair))
    m.faces(skin, (96, 66, 44), shade(hair, -20), (156, 90, 74))
    x, hy = m.hand_x, 13
    m.bone('prop_rag', 'hand_r', [-x, hy, 0], m.cube([-x - 2, hy - 2, -3], [4, 1, 4], (196, 180, 148), bands=((0, 1, (150, 60, 52)),)))
    m.bone('prop_mug', 'hand_l', [x, hy, 0], m.cube([x - 1.5, hy - 2, -5], [3, 3, 3], WOOD, bands=((0, 1, IRON), (2, 1, IRON))),
           m.cube([x + 1.5, hy - 1.5, -4], [1, 2, 1], WOOD))
    m.bone('prop_ladle', 'hand_r', [-x, hy, 0], m.cube([-x - 0.5, hy - 5, -3], [1, 6, 1], WOOD),
           m.cube([-x - 1.5, hy - 7, -4], [3, 2, 3], IRON))
    m.bone('apron', 'hips', [0, 12, -2])

    a = {
        'breathe': breathe(3.4, 0.18, 1.6, 2),
        'idle': anim(7.0, True,
                     hips={'r': cycle(7.0, (0, 0, 0), (0, 0, 2), (0, 0, 0), (0, 0, -2)), 'p': cycle(7.0, (0, 0, 0), (0.35, 0, 0), (0, 0, 0), (-0.35, 0, 0))},
                     chest=cycle(7.0, (0, 0, 0), (0, 3, -1.5), (0, 0, 0), (0, -3, 1.5)),
                     arm_r=cycle(7.0, (2, 0, 6), (0, 0, 8), (2, 0, 6), (4, 0, 7)),
                     arm_l=cycle(7.0, (2, 0, -6), (4, 0, -7), (2, 0, -6), (0, 0, -8)),
                     forearm_r=still(7.0, (-14, 0, 0)), forearm_l=still(7.0, (-14, 0, 0))),
        'walk': walk(1.15, 27, 38, 22, 26, 0.55, sway=5, lean=3),
        'turn': turn(0.8, 16, 4),
        'talk': anim(2.4, True,
                     arm_r=cycle(2.4, (-20, 0, 10), (-34, -8, 14), (-22, 0, 10), (-28, 6, 12)),
                     forearm_r=cycle(2.4, (-58, 0, 0), (-42, 0, 0), (-66, 0, 0), (-50, 0, 0)),
                     arm_l=cycle(2.4, (-6, 0, -8), (-10, 0, -10), (-18, 0, -12), (-8, 0, -9)),
                     forearm_l=cycle(2.4, (-24, 0, 0), (-30, 0, 0), (-48, 0, 0), (-26, 0, 0)),
                     head=cycle(2.4, (0, 0, 0), (4, 5, 2), (0, 0, 0), (3, -4, -2))),
        'gesture': anim(2.2, False,
                        arm_r=hold(2.2, (-42, 0, 38), 0.5, 0.6), forearm_r=[(0, (0, 0, 0)), (0.5, (-60, 0, 0)), (1.0, (-38, 0, 0)), (1.4, (-60, 0, 0)), (2.2, (0, 0, 0))],
                        arm_l=hold(2.2, (-42, 0, -38), 0.5, 0.6), forearm_l=[(0, (0, 0, 0)), (0.5, (-60, 0, 0)), (1.0, (-38, 0, 0)), (1.4, (-60, 0, 0)), (2.2, (0, 0, 0))],
                        head=hold(2.2, (-4, 0, 5), 0.5, 0.6)),
        'nod': anim(0.9, False, head=[(0, (0, 0, 0)), (0.22, (17, 0, 0)), (0.42, (1, 0, 0)), (0.62, (12, 0, 0)), (0.9, (0, 0, 0))],
                    chest=hold(0.9, (3, 0, 0), 0.22, 0.3)),
        'point': anim(2.0, False, chest=hold(2.0, (0, -16, 0), 0.4, 0.5), arm_r=hold(2.0, (-82, -18, 6), 0.4, 0.5),
                      forearm_r=hold(2.0, (-6, 0, 0), 0.3, 0.4), head=hold(2.0, (0, -14, 0), 0.3, 0.5),
                      arm_l=hold(2.0, (6, 0, -10), 0.4, 0.5)),
        'wave': anim(1.8, False, arm_r=hold(1.8, (-12, 0, 128), 0.35, 0.4),
                     forearm_r=[(0, (0, 0, 0)), (0.4, (0, 0, 30)), (0.65, (0, 0, -18)), (0.9, (0, 0, 30)), (1.15, (0, 0, -18)), (1.4, (0, 0, 20)), (1.8, (0, 0, 0))],
                     head=hold(1.8, (0, 0, -5), 0.3, 0.4)),
        'laugh': anim(1.8, False,
                      chest=[(0, (0, 0, 0)), (0.2, (-10, 0, 0)), (0.4, (-4, 0, 0)), (0.6, (-11, 0, 0)), (0.8, (-4, 0, 0)), (1.0, (-10, 0, 0)), (1.2, (-3, 0, 0)), (1.8, (0, 0, 0))],
                      head=hold(1.8, (-16, 0, 4), 0.25, 0.5), arm_l=hold(1.8, (-24, 30, -6), 0.25, 0.4),
                      forearm_l=hold(1.8, (-86, 0, 0), 0.25, 0.4), arm_r=hold(1.8, (0, 0, 18), 0.25, 0.4)),
        'react': anim(1.6, False, head=[(0, (0, 0, 0)), (0.25, (-7, 0, 0)), (0.6, (8, 0, 0)), (1.6, (0, 0, 0))],
                      chest=hold(1.6, (-4, 0, 0), 0.25, 0.5), arm_r=hold(1.6, (-35, 0, 55), 0.35, 0.5),
                      forearm_r=hold(1.6, (-80, 0, 0), 0.35, 0.5)),
        'hit': anim(1.1, False, chest=[(0, (0, 0, 0)), (0.12, (-17, 9, 0)), (0.45, (-7, 3, 0)), (1.1, (0, 0, 0))],
                    head=[(0, (0, 0, 0)), (0.12, (-20, -12, 0)), (0.5, (10, 5, 0)), (1.1, (0, 0, 0))],
                    arm_r=hold(1.1, (-46, 0, 30), 0.15, 0.5), forearm_r=hold(1.1, (-90, 0, 0), 0.15, 0.5),
                    arm_l=hold(1.1, (-46, 0, -30), 0.15, 0.5), forearm_l=hold(1.1, (-90, 0, 0), 0.15, 0.5),
                    hips={'p': hold(1.1, (0, 0, 1.2), 0.12, 0.6)}),
        'armed': anim(2.6, False, arm_r=hold(2.6, (-50, 0, 16), 0.4, 0.6), forearm_r=hold(2.6, (-52, 0, 0), 0.4, 0.6),
                      arm_l=hold(2.6, (-50, 0, -16), 0.4, 0.6), forearm_l=hold(2.6, (-52, 0, 0), 0.4, 0.6),
                      head=[(0, (0, 0, 0)), (0.5, (6, 0, 0)), (0.9, (6, -9, 0)), (1.3, (6, 9, 0)), (1.7, (6, -6, 0)), (2.6, (0, 0, 0))],
                      chest=hold(2.6, (-5, 0, 0), 0.4, 0.6)),
        'wipe': anim(1.6, True, body=still(1.6, (20, 0, 0)), chest=cycle(1.6, (10, -9, 0), (13, 0, 0), (10, 9, 0), (8, 0, 0)),
                     head=still(1.6, (8, 0, 0)), arm_r=cycle(1.6, (-66, -22, 4), (-78, 0, 4), (-66, 22, 4), (-58, 0, 4)),
                     forearm_r=cycle(1.6, (-22, 0, 0), (-8, 0, 0), (-22, 0, 0), (-36, 0, 0)),
                     arm_l=still(1.6, (-34, 0, -10)), forearm_l=still(1.6, (-24, 0, 0)), prop_rag={'p': still(1.6, (0, 0, 0))}),
        'serve': anim(3.0, False, body=[(0, (0, 0, 0)), (1.1, (0, 0, 0)), (1.5, (16, 0, 0)), (2.1, (16, 0, 0)), (3.0, (0, 0, 0))],
                      arm_l=[(0, (0, 0, 0)), (0.5, (-42, 0, -6)), (1.2, (-46, 0, -6)), (1.6, (-68, 0, -4)), (2.1, (-68, 0, -4)), (3.0, (0, 0, 0))],
                      forearm_l=[(0, (0, 0, 0)), (0.5, (-72, 0, 0)), (1.2, (-72, 0, 0)), (1.6, (-26, 0, 0)), (2.1, (-26, 0, 0)), (3.0, (0, 0, 0))],
                      arm_r=hold(3.0, (-8, 0, 14), 0.5, 0.6), head=[(0, (0, 0, 0)), (1.0, (-3, 0, 0)), (1.6, (12, 0, 0)), (2.2, (-5, 0, 0)), (3.0, (0, 0, 0))],
                      prop_mug={'p': still(3.0, (0, 0, 0))}),
        'cook': anim(2.0, True, body=still(2.0, (9, 0, 0)), head=cycle(2.0, (16, 0, 0), (16, 3, 0), (10, 0, 0), (16, -3, 0)),
                     arm_r=cycle(2.0, (-58, -10, 6), (-70, 0, 6), (-58, 10, 6), (-48, 0, 6)),
                     forearm_r=cycle(2.0, (-40, 0, 0), (-30, 0, 0), (-40, 0, 0), (-52, 0, 0)),
                     arm_l=still(2.0, (-18, 0, -24)), forearm_l=still(2.0, (-84, 0, 0)), prop_ladle={'p': still(2.0, (0, 0, 0))}),
    }
    m.save(a)


# ================================================================ Liria, la herbolaria: menuda, trenza, falda, chal

def liria():
    m = Model('liria', 23)
    skin, hair, dress = (248, 208, 178), (170, 82, 42), (86, 122, 74)
    blouse, shawl, leather, boot = (240, 234, 214), (206, 172, 100), (130, 90, 54), (86, 60, 42)
    leaf, bloom = (96, 162, 74), (178, 126, 196)
    m.body(3, skin, dress, dress, blouse, skin, dress, boot, chest=((2, 0, 4, 2, blouse), (3, 0, 2, 1, skin), (3, 3, 2, 3, leather)),
           waist=((0, 0, 8, 1, leather), (3, 0, 2, 1, (220, 186, 90)), (5, 1, 2, 3, leather), (5, 1, 2, 1, leaf)),
           jacket_chest=((0, 0, 2, 4, shawl), (6, 0, 2, 4, shawl), (2, 2, 1, 2, shawl), (5, 2, 1, 2, shawl)),
           skirt=(dress, shawl), back=((0, 0, 8, 2, shawl),))
    m.hair(hair, fringe=2, side=8, back=8)
    m.add('head', m.cube([2, 30, -5], [2, 2, 1], bloom, bands=((0, 1, shade(bloom, 30)),)))
    # trenza en dos tramos sobre la espalda
    m.bone('braid', 'head', [0, 24, 3], m.box([-2, 19, 2.6], [4, 6, 1], hair, back=((1, 1, 2, 1, shade(hair, -30)), (1, 4, 2, 1, shade(hair, -30))), hair=hair))
    m.bone('braid_end', 'braid', [0, 19, 3], m.box([-1, 15, 2.6], [2, 4, 1], hair, around=((2, 1, leaf),), hair=hair))
    m.bone('skirt_front', 'hips', [0, 12, -2])
    m.bone('skirt_back', 'hips', [0, 12, 2])
    m.bone('satchel', 'hips', [4, 13, 0])
    m.faces(skin, (74, 140, 78), shade(hair, -30), (204, 100, 104),
            extra=lambda rect: (rect(0, 6, 1, 1, (236, 170, 150)), rect(7, 6, 1, 1, (236, 170, 150))))
    x, hy = m.hand_x, 13
    m.bone('prop_mortar', 'hand_l', [x, hy, 0], m.cube([x - 2, hy - 2, -5], [4, 3, 4], (156, 150, 140), bands=((0, 1, (180, 174, 162)),)))
    m.bone('prop_pestle', 'hand_r', [-x, hy, 0], m.cube([-x - 0.5, hy - 4, -3], [1, 5, 1], WOOD, bands=((4, 1, (180, 174, 162)),)))
    m.bone('prop_sprig', 'hand_r', [-x, hy, 0], m.cube([-x - 0.5, hy - 3, -3], [1, 4, 1], leaf),
           m.cube([-x - 1, hy - 5, -3.5], [2, 2, 2], bloom))
    m.bone('prop_vial', 'hand_r', [-x, hy, 0], m.cube([-x - 1, hy - 3, -4], [2, 3, 2], (130, 200, 206), bands=((0, 1, WOOD),)))

    sk = {'skirt_front': cycle(4.2, (0, 0, 0), (-1.5, 0, 0)), 'skirt_back': cycle(4.2, (0, 0, 0), (1.5, 0, 0))}
    w = walk(0.95, 22, 34, 14, 18, 0.45, sway=3, lean=1)
    swing = anim(0.95, True, skirt_front=cycle(0.95, (-20, 0, 0), (-6, 0, 2), (-20, 0, 0), (-6, 0, -2)),
                 skirt_back=cycle(0.95, (20, 0, 0), (6, 0, -2), (20, 0, 0), (6, 0, 2)),
                 braid=cycle(0.95, (6, 0, -6), (12, 0, 0), (6, 0, 6), (12, 0, 0)), satchel=cycle(0.95, (8, 0, 0), (-8, 0, 0)))
    w['bones'].update(swing['bones'])
    a = {
        'breathe': breathe(2.8, 0.16, 1.4, 1.5),
        'idle': anim(8.4, True,
                     hips=cycle(8.4, (0, -2, 0), (0, 0, -2.5), (0, 2, 0), (0, 0, 1)),
                     chest=cycle(8.4, (0, 2, 2), (0, 0, 3), (0, -2, 0), (0, 0, -1)),
                     head=cycle(8.4, (0, 0, -4), (4, 6, -2), (-2, 0, 3), (0, -6, 0)),
                     arm_r=cycle(8.4, (-14, 14, 2), (-18, 16, 2), (-14, 14, 2), (-10, 12, 3)),
                     forearm_r=cycle(8.4, (-46, -20, 0), (-52, -24, 0), (-46, -20, 0), (-40, -16, 0)),
                     arm_l=cycle(8.4, (-14, -14, -2), (-10, -12, -3), (-14, -14, -2), (-18, -16, -2)),
                     forearm_l=cycle(8.4, (-46, 20, 0), (-40, 16, 0), (-46, 20, 0), (-52, 24, 0)),
                     braid=cycle(8.4, (0, 0, 0), (2, 0, 3), (0, 0, 0), (2, 0, -3)),
                     skirt_front=cycle(8.4, (0, 0, 0), (-2, 0, -1), (0, 0, 0), (-1, 0, 1))),
        'walk': w,
        'turn': anim(0.7, True, **{}) if False else turn(0.7, 12, 6),
        'talk': anim(2.0, True,
                     arm_r=cycle(2.0, (-26, 8, 6), (-36, 14, 10), (-30, -4, 14), (-22, 4, 8)),
                     forearm_r=cycle(2.0, (-70, -20, 0), (-82, -10, 0), (-58, -26, 0), (-74, -16, 0)),
                     arm_l=cycle(2.0, (-22, -8, -6), (-18, -6, -8), (-30, -12, -10), (-20, -6, -6)),
                     forearm_l=cycle(2.0, (-64, 18, 0), (-56, 14, 0), (-78, 10, 0), (-60, 20, 0)),
                     head=cycle(2.0, (0, 0, 5), (3, 6, 2), (0, 0, -5), (2, -5, 0))),
        'gesture': anim(2.4, False, arm_r=hold(2.4, (-30, 0, 34), 0.6, 0.6), forearm_r=hold(2.4, (-76, -30, 0), 0.6, 0.6),
                        head=[(0, (0, 0, 0)), (0.7, (-6, 0, 9)), (1.6, (4, 0, 6)), (2.4, (0, 0, 0))], chest=hold(2.4, (-3, 8, 0), 0.6, 0.6)),
        'nod': anim(1.0, False, head=[(0, (0, 0, 0)), (0.3, (13, 0, 4)), (0.55, (2, 0, 2)), (0.75, (9, 0, 2)), (1.0, (0, 0, 0))]),
        'point': anim(2.0, False, arm_l=hold(2.0, (-76, 20, -8), 0.45, 0.5), forearm_l=hold(2.0, (-10, 0, 0), 0.4, 0.5),
                      chest=hold(2.0, (0, 14, 0), 0.45, 0.5), head=hold(2.0, (0, 12, 0), 0.35, 0.5),
                      arm_r=hold(2.0, (-30, 26, 0), 0.45, 0.5), forearm_r=hold(2.0, (-70, 0, 0), 0.45, 0.5)),
        'wave': anim(1.5, False, arm_l=hold(1.5, (-70, 0, -46), 0.3, 0.4),
                     forearm_l=[(0, (0, 0, 0)), (0.35, (-70, 0, -24)), (0.6, (-70, 0, 16)), (0.85, (-70, 0, -24)), (1.1, (-70, 0, 16)), (1.5, (0, 0, 0))],
                     head=hold(1.5, (0, 0, 8), 0.3, 0.4)),
        'laugh': anim(1.6, False, arm_r=hold(1.6, (-70, 34, 0), 0.25, 0.4), forearm_r=hold(1.6, (-118, -20, 0), 0.25, 0.4),
                      head=[(0, (0, 0, 0)), (0.25, (12, 0, 8)), (0.45, (5, 0, 8)), (0.65, (13, 0, 8)), (0.85, (5, 0, 8)), (1.1, (11, 0, 6)), (1.6, (0, 0, 0))],
                      chest={'p': [(0, (0, 0, 0)), (0.3, (0, -0.4, 0)), (0.45, (0, 0, 0)), (0.6, (0, -0.4, 0)), (0.75, (0, 0, 0)), (0.9, (0, -0.35, 0)), (1.6, (0, 0, 0))]}),
        'react': anim(1.8, False, head=hold(1.8, (-5, 0, 11), 0.35, 0.6), arm_r=hold(1.8, (-46, 26, 0), 0.4, 0.6),
                      forearm_r=hold(1.8, (-100, -18, 0), 0.4, 0.6), chest=[(0, (0, 0, 0)), (0.35, (-4, 0, 0)), (0.9, (6, 0, 0)), (1.8, (0, 0, 0))]),
        'hit': anim(1.3, False, chest=[(0, (0, 0, 0)), (0.15, (-10, -20, 0)), (0.6, (8, -10, 0)), (1.3, (0, 0, 0))],
                    head=hold(1.3, (16, 26, 8), 0.18, 0.6), hips={'p': hold(1.3, (0, -0.8, 2.0), 0.15, 0.6)},
                    arm_r=hold(1.3, (-88, 40, 0), 0.15, 0.55), forearm_r=hold(1.3, (-108, 0, 0), 0.15, 0.55),
                    arm_l=hold(1.3, (-66, -34, 0), 0.15, 0.55), forearm_l=hold(1.3, (-112, 0, 0), 0.15, 0.55)),
        'armed': anim(2.6, False, hips={'p': hold(2.6, (0, 0, 1.6), 0.45, 0.7)}, arm_r=hold(2.6, (-32, 30, 0), 0.4, 0.6),
                      forearm_r=hold(2.6, (-94, -16, 0), 0.4, 0.6), arm_l=hold(2.6, (-32, -30, 0), 0.4, 0.6),
                      forearm_l=hold(2.6, (-94, 16, 0), 0.4, 0.6),
                      head=[(0, (0, 0, 0)), (0.5, (10, 0, -7)), (1.4, (14, 0, -7)), (1.8, (-2, 0, -4)), (2.6, (0, 0, 0))]),
        'grind': anim(1.2, True, head=still(1.2, (18, 0, 0)), chest=cycle(1.2, (7, 3, 0), (9, 0, 0), (7, -3, 0), (5, 0, 0)),
                      arm_l=still(1.2, (-34, 24, -4)), forearm_l=still(1.2, (-66, 0, 0)),
                      arm_r=cycle(1.2, (-46, 22, 2), (-52, 32, 2), (-46, 40, 2), (-40, 32, 2)),
                      forearm_r=cycle(1.2, (-56, 0, 0), (-48, 0, 0), (-56, 0, 0), (-64, 0, 0)),
                      prop_mortar={'p': still(1.2, (0, 0, 0))}, prop_pestle={'p': cycle(1.2, (0, 0, 0), (0, -0.6, 0))}),
        'inspect': anim(4.0, False, hips={'p': [(0, (0, 0, 0)), (0.9, (0, -3.6, 1)), (3.1, (0, -3.6, 1)), (4.0, (0, 0, 0))]},
                        leg_r=hold(4.0, (-68, 0, 0), 0.9, 0.9), shin_r=hold(4.0, (92, 0, 0), 0.9, 0.9),
                        leg_l=hold(4.0, (-24, 0, 0), 0.9, 0.9), shin_l=hold(4.0, (96, 0, 0), 0.9, 0.9),
                        body=hold(4.0, (18, 0, 0), 0.9, 0.9), skirt_front=hold(4.0, (-64, 0, 0), 0.9, 0.9), skirt_back=hold(4.0, (18, 0, 0), 0.9, 0.9),
                        arm_r=[(0, (0, 0, 0)), (1.3, (-58, 8, 4)), (1.8, (-70, 0, 4)), (2.3, (-54, 14, 4)), (2.9, (-66, 4, 4)), (4.0, (0, 0, 0))],
                        forearm_r=hold(4.0, (-20, 0, 0), 1.0, 0.9), arm_l=hold(4.0, (-20, -10, -8), 1.0, 0.9), forearm_l=hold(4.0, (-72, 0, 0), 1.0, 0.9),
                        head=[(0, (0, 0, 0)), (1.0, (16, 0, 0)), (1.8, (14, 8, 6)), (2.6, (16, -8, -6)), (4.0, (0, 0, 0))]),
        'brew': anim(3.6, False, body=hold(3.6, (10, 0, 0), 0.6, 0.7),
                     arm_r=[(0, (0, 0, 0)), (0.6, (-64, 18, 4)), (1.4, (-70, 26, 4)), (2.0, (-98, 26, 4)), (2.6, (-98, 26, 4)), (3.6, (0, 0, 0))],
                     forearm_r=[(0, (0, 0, 0)), (0.6, (-30, 0, 0)), (1.4, (-36, 0, -26)), (2.0, (-44, 0, 0)), (2.6, (-44, 0, 0)), (3.6, (0, 0, 0))],
                     arm_l=hold(3.6, (-48, 6, -10), 0.6, 0.7), forearm_l=hold(3.6, (-34, 0, 0), 0.6, 0.7),
                     head=[(0, (0, 0, 0)), (0.8, (16, 0, 0)), (1.6, (18, 6, 0)), (2.3, (-10, 8, 10)), (3.6, (0, 0, 0))],
                     prop_vial={'p': still(3.6, (0, 0, 0))}),
        'sniff': anim(2.8, False, arm_r=hold(2.8, (-72, 34, 0), 0.7, 0.7), forearm_r=hold(2.8, (-104, -14, 0), 0.7, 0.7),
                      head=[(0, (0, 0, 0)), (0.8, (12, 0, 0)), (1.3, (-8, 0, 7)), (1.9, (-8, 0, 7)), (2.8, (0, 0, 0))],
                      chest=[(0, (0, 0, 0)), (1.0, (2, 0, 0)), (1.5, (-7, 0, 0)), (2.8, (0, 0, 0))], prop_sprig={'p': still(2.8, (0, 0, 0))}),
    }
    m.save(a)


# ================================================================ Daren, el herrero: ancho, barba cerrada, mandil de cuero

def daren():
    m = Model('daren', 37)
    skin, hair, shirt = (196, 138, 102), (46, 36, 34), (86, 86, 94)
    leather, pants, boot, glove, band = (122, 80, 50), (56, 52, 52), (42, 32, 28), (98, 64, 42), (156, 56, 42)
    m.body(4, skin, shirt, shirt, shirt, skin, pants, boot, hand=glove, chest=((3, 0, 2, 2, skin),),
           waist=((0, 0, 8, 1, (60, 44, 32)),), apron=leather, back=((1, 0, 1, 4, leather), (6, 0, 1, 4, leather)))
    for side, ax in (('r', -8), ('l', 4)):
        m.add('forearm_' + side, m.box([ax, 12, -2], [4, 6, 4], None, 0.25, around=((2, 2, glove), (2, 1, IRON))))
    m.hair(hair, fringe=1, side=4, back=6, volume=0.25)
    m.add('head', m.box([-4, 24, -4], [8, 8, 8], None, 0.55, around=((1, 1, band),)),
          m.box([-4, 24, -4], [8, 8, 8], None, 0.3, front=((0, 4, 1, 4, hair), (7, 4, 1, 4, hair), (1, 6, 2, 2, hair),
                                                           (5, 6, 2, 2, hair), (3, 7, 2, 1, hair)), sides=((0, 4, 3, 4, hair),), hair=hair))
    m.bone('apron', 'hips', [0, 12, -2])
    m.faces(skin, (90, 70, 56), hair, (132, 72, 62), extra=lambda rect: rect(6, 6, 1, 2, (228, 176, 150)))
    x, hy = m.hand_x, 13
    m.bone('prop_hammer', 'hand_r', [-x, hy, 0], m.cube([-x - 0.5, hy - 1, -7], [1, 1, 8], WOOD),
           m.cube([-x - 1.5, hy - 2.5, -10], [3, 4, 3], DARK_IRON, bands=((0, 1, IRON),)))
    m.bone('prop_tongs', 'hand_l', [x, hy, 0], m.cube([x - 1.2, hy - 1, -9], [1, 1, 9], DARK_IRON),
           m.cube([x + 0.2, hy - 1, -9], [1, 1, 9], DARK_IRON),
           m.cube([x - 2, hy - 1.5, -12], [4, 2, 3], (240, 118, 46), bands=((0, 1, (255, 204, 96)),)))
    m.bone('prop_blade', 'hand_l', [x, hy, 0], m.cube([x - 0.5, hy - 1.5, -13], [1, 3, 11], IRON, bands=((0, 1, (222, 228, 236)),)),
           m.cube([x - 1.5, hy - 2.5, -2], [3, 5, 1], GOLD), m.cube([x - 0.5, hy - 0.5, -1], [1, 1, 3], leather))

    strike = [(0, (-58, 0, 8)), (0.42, (-132, 0, 14)), (0.56, (-138, 0, 14)), (0.7, (-44, 0, 6)), (0.82, (-60, 0, 8)), (1.1, (-58, 0, 8))]
    a = {
        'breathe': breathe(4.2, 0.3, 2.4, 2.5),
        'idle': anim(9.0, True,
                     leg_r=still(9.0, (0, 0, 4)), leg_l=still(9.0, (0, 0, -4)),
                     chest=cycle(9.0, (0, 0, 0), (0, 5, 0), (0, 0, 0), (0, -4, 0)),
                     head=cycle(9.0, (2, 0, 0), (2, -10, 0), (5, 0, 0), (2, 8, 0)),
                     arm_r=cycle(9.0, (4, 0, 11), (6, 0, 12), (4, 0, 11), (2, 0, 10)),
                     arm_l=cycle(9.0, (4, 0, -11), (2, 0, -10), (4, 0, -11), (6, 0, -12)),
                     forearm_r=still(9.0, (-22, 0, 0)), forearm_l=still(9.0, (-22, 0, 0))),
        'walk': walk(1.3, 25, 30, 16, 20, 0.75, sway=7, lean=6),
        'turn': turn(1.0, 14, 3),
        'talk': anim(2.8, True, arm_r=cycle(2.8, (-12, 0, 16), (-28, 0, 22), (-14, 0, 16)),
                     forearm_r=cycle(2.8, (-40, 0, 0), (-62, 0, 0), (-34, 0, 0)),
                     arm_l=still(2.8, (2, 0, -12)), forearm_l=still(2.8, (-24, 0, 0)),
                     head=cycle(2.8, (2, 0, 0), (8, 0, 0), (0, 4, 0))),
        'gesture': anim(2.0, False, arm_r=hold(2.0, (-20, 30, 46), 0.45, 0.55), forearm_r=hold(2.0, (-84, 0, 0), 0.45, 0.55),
                        arm_l=hold(2.0, (-20, -30, -46), 0.45, 0.55), forearm_l=hold(2.0, (-84, 0, 0), 0.45, 0.55),
                        chest={'p': hold(2.0, (0, 0.6, 0), 0.45, 0.55)}, head=hold(2.0, (6, 0, -6), 0.45, 0.55)),
        'nod': anim(0.8, False, head=[(0, (0, 0, 0)), (0.3, (15, 0, 0)), (0.8, (0, 0, 0))]),
        'point': anim(1.8, False, arm_r=hold(1.8, (-78, -30, 14), 0.4, 0.5), forearm_r=hold(1.8, (-12, 0, 0), 0.4, 0.5),
                      head=hold(1.8, (2, -22, 0), 0.35, 0.5), chest=hold(1.8, (0, -12, 0), 0.4, 0.5)),
        'wave': anim(1.3, False, arm_r=hold(1.3, (-84, 0, 36), 0.4, 0.45), forearm_r=hold(1.3, (-96, 0, 0), 0.4, 0.45),
                     head=hold(1.3, (9, 0, 0), 0.4, 0.45)),
        'laugh': anim(2.0, False,
                      chest=[(0, (0, 0, 0)), (0.3, (-15, 0, 0)), (0.55, (-8, 0, 0)), (0.8, (-16, 0, 0)), (1.05, (-8, 0, 0)), (1.3, (-13, 0, 0)), (2.0, (0, 0, 0))],
                      head=hold(2.0, (-22, 0, 0), 0.3, 0.6), arm_r=hold(2.0, (-6, 0, 30), 0.3, 0.5), forearm_r=hold(2.0, (-50, 0, 0), 0.3, 0.5),
                      arm_l=hold(2.0, (-6, 0, -30), 0.3, 0.5), forearm_l=hold(2.0, (-50, 0, 0), 0.3, 0.5)),
        'react': anim(1.6, False, head=[(0, (0, 0, 0)), (0.35, (-9, 0, 0)), (0.9, (10, 0, 0)), (1.6, (0, 0, 0))],
                      arm_l=hold(1.6, (-14, 0, -10), 0.4, 0.5), forearm_l=hold(1.6, (-40, 0, 0), 0.4, 0.5),
                      chest=hold(1.6, (-4, 6, 0), 0.4, 0.5)),
        'hit': anim(1.0, False, chest=[(0, (0, 0, 0)), (0.1, (-7, 0, 0)), (0.5, (11, 0, 0)), (1.0, (0, 0, 0))],
                    head=[(0, (0, 0, 0)), (0.1, (-9, 8, 0)), (0.5, (8, 0, 0)), (1.0, (0, 0, 0))],
                    arm_r=hold(1.0, (-22, 0, 24), 0.3, 0.4), forearm_r=hold(1.0, (-92, 0, 0), 0.3, 0.4),
                    arm_l=hold(1.0, (-22, 0, -24), 0.3, 0.4), forearm_l=hold(1.0, (-92, 0, 0), 0.3, 0.4)),
        'armed': anim(2.8, False, arm_r=hold(2.8, (-44, 46, 8), 0.6, 0.7), forearm_r=hold(2.8, (-92, -30, 0), 0.6, 0.7),
                      arm_l=hold(2.8, (-40, -48, -8), 0.6, 0.7), forearm_l=hold(2.8, (-98, 30, 0), 0.6, 0.7),
                      head=[(0, (0, 0, 0)), (0.7, (13, 0, 0)), (1.6, (13, 0, 0)), (1.9, (4, -8, 0)), (2.8, (0, 0, 0))],
                      chest=hold(2.8, (-6, 0, 0), 0.6, 0.7)),
        'hammer': anim(1.1, True, body=[(0, (12, 0, 0)), (0.5, (4, 0, 0)), (0.72, (20, 0, 0)), (1.1, (12, 0, 0))],
                       chest=[(0, (6, 0, 0)), (0.5, (-6, 10, 0)), (0.72, (13, -6, 0)), (1.1, (6, 0, 0))],
                       head=still(1.1, (14, 0, 0)), arm_r=strike,
                       forearm_r=[(0, (-34, 0, 0)), (0.45, (-72, 0, 0)), (0.7, (-8, 0, 0)), (1.1, (-34, 0, 0))],
                       arm_l=still(1.1, (-56, 18, -6)), forearm_l=still(1.1, (-24, 0, 0)), leg_l=still(1.1, (-14, 0, -4)), leg_r=still(1.1, (10, 0, 4)),
                       prop_hammer={'p': still(1.1, (0, 0, 0))}, prop_tongs={'p': still(1.1, (0, 0, 0))}),
        'tongs': anim(3.2, False, body=hold(3.2, (16, 0, 0), 0.6, 0.6), head=hold(3.2, (14, 8, 0), 0.6, 0.6),
                      arm_l=[(0, (0, 0, 0)), (0.6, (-62, 10, -6)), (1.3, (-76, 22, -6)), (2.0, (-52, -6, -6)), (2.6, (-64, 8, -6)), (3.2, (0, 0, 0))],
                      forearm_l=[(0, (0, 0, 0)), (0.6, (-26, 0, 0)), (1.3, (-10, 0, 0)), (2.0, (-52, 0, 0)), (2.6, (-30, 0, 0)), (3.2, (0, 0, 0))],
                      arm_r=hold(3.2, (-22, 0, 20), 0.6, 0.6), forearm_r=hold(3.2, (-44, 0, 0), 0.6, 0.6),
                      prop_tongs={'p': still(3.2, (0, 0, 0))}),
        'examine': anim(4.0, False, arm_l=[(0, (0, 0, 0)), (0.8, (-70, 26, 0)), (3.2, (-70, 26, 0)), (4.0, (0, 0, 0))],
                        forearm_l=[(0, (0, 0, 0)), (0.8, (-56, 0, 0)), (1.6, (-56, 0, 30)), (2.4, (-56, 0, -30)), (3.2, (-56, 0, 0)), (4.0, (0, 0, 0))],
                        arm_r=[(0, (0, 0, 0)), (1.0, (-56, 34, 0)), (1.6, (-62, 52, 0)), (2.2, (-54, 24, 0)), (2.8, (-62, 52, 0)), (4.0, (0, 0, 0))],
                        forearm_r=hold(4.0, (-62, 0, 0), 1.0, 0.9),
                        head=[(0, (0, 0, 0)), (0.9, (16, 8, 0)), (1.8, (14, 2, 9)), (2.8, (18, 10, -6)), (4.0, (0, 0, 0))],
                        prop_blade={'p': still(4.0, (0, 0, 0))}),
        'bellows': anim(2.0, True, body=cycle(2.0, (4, 0, 0), (34, 0, 0)), hips={'p': cycle(2.0, (0, 0, 0), (0, -1.4, 0.4))},
                        leg_r=cycle(2.0, (0, 0, 3), (-30, 0, 3)), shin_r=cycle(2.0, (0, 0, 0), (52, 0, 0)),
                        leg_l=cycle(2.0, (0, 0, -3), (-30, 0, -3)), shin_l=cycle(2.0, (0, 0, 0), (52, 0, 0)),
                        arm_r=cycle(2.0, (-88, 8, 4), (-44, 4, 4)), arm_l=cycle(2.0, (-88, -8, -4), (-44, -4, -4)),
                        forearm_r=cycle(2.0, (-46, 0, 0), (-6, 0, 0)), forearm_l=cycle(2.0, (-46, 0, 0), (-6, 0, 0)),
                        head=cycle(2.0, (8, 0, 0), (-8, 0, 0))),
    }
    m.save(a)


# ================================================================ Serah, la guardia: rubia de trenza larga, marfil y naranja

def cabeza_de_skin(m, layer_uv):
    """Cara y pelo de la cabeza tomados de tools/npc/skin_serah_cabeza.png (skin aportada por el usuario)."""
    skin = Image.open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'skin_serah_cabeza.png')).convert('RGBA')
    head = next(b for b in m.bones if b['name'] == 'head')['cubes']
    m.img.paste(skin.crop((0, 0, 32, 16)), tuple(head[0]['uv']))                    # cabeza
    m.img.paste(skin.crop((32, 0, 64, 16)), tuple(layer_uv))                        # capa de pelo
    base = skin.crop((8, 8, 16, 16))
    tono, pestana, labio, abierta = (251, 204, 143, 255), (87, 60, 73, 255), (214, 110, 110, 255), (130, 50, 56, 255)
    for bone in m.bones:
        if not bone['name'].startswith('face_'):
            continue
        name, face = bone['name'][5:], base.copy()
        put = lambda c, *xy: [face.putpixel(p, c) for p in xy]
        if name in ('blink', 'laugh'):
            for y in (4, 5, 6):
                put(tono, (1, y), (2, y), (5, y), (6, y))
            put(pestana, (1, 5), (2, 5), (5, 5), (6, 5))
        if name == 'angry':
            put(pestana, (2, 3), (5, 3))
        if name == 'worried':
            put(pestana, (1, 3), (6, 3))
        if name == 'happy':
            put(labio, (3, 7), (4, 7))
        if name == 'laugh':
            put(abierta, (3, 7), (4, 7))
        if name in ('angry', 'worried'):
            put(labio, (4, 7))
        m.img.paste(face, tuple(bone['cubes'][0]['uv']))


def serah():
    m = Model('serah', 41)
    skin, hair, plate = (250, 194, 140), (251, 200, 140), (234, 230, 220)    # piel y pelo como la skin de la cabeza
    tabard, under, boot, glove = (222, 140, 40), (66, 64, 72), (214, 210, 204), (196, 112, 34)
    collar, trim = (164, 44, 48), (248, 244, 232)
    front = ((0, 0, 8, 2, plate), (3, 0, 2, 2, collar), (1, 2, 6, 3, plate), (3, 2, 2, 4, tabard), (0, 5, 8, 1, tabard))
    m.body(3, skin, plate, under, under, glove, under, boot, hand=glove, chest=front,
           waist=((0, 0, 8, 6, tabard), (0, 0, 1, 3, under), (7, 0, 1, 3, under), (0, 0, 8, 1, (92, 62, 40)), (3, 0, 2, 1, GOLD), (3, 1, 2, 5, trim)),
           back=((0, 0, 8, 2, plate), (0, 5, 8, 1, tabard)))
    for side, ax in (('r', -7), ('l', 4)):
        m.add('arm_' + side, m.box([ax, 20, -2], [3, 4, 4], None, 0.3, around=((0, 3, plate), (3, 1, tabard)), top=plate))
        m.add('forearm_' + side, m.box([ax, 12, -2], [3, 4, 4], None, 0.3, around=((0, 1, plate), (1, 3, glove))))
        lx = -2 if side == 'r' else 2
        m.add('shin_' + side, m.box([lx - 2, 0, -2], [4, 5, 4], None, 0.25, around=((0, 1, tabard), (1, 4, boot))))
    # pelo en 3D: capa de la skin, mechones sobre la frente, caidas largas, hebillas rojas y cola abundante
    m.add('head', m.box([-4, 24, -4], [8, 8, 8], None, 0.35))
    capa = m.bones[-1]['cubes'] if m.bones[-1]['name'] == 'head' else next(c for c in m.bones if c['name'] == 'head')['cubes']
    layer_uv = capa[-1]['uv']
    dark, light = shade(hair, -26), (253, 222, 164)

    def lock(origin, size):
        return m.box(origin, size, hair, around=((0, 1, light), (size[1] - 1, 1, light)), top=light, hair=hair)

    m.add('head', lock([-3, 29, -4.9], [2, 3, 1]), lock([-1, 28, -5.0], [2, 4, 1]), lock([1, 29, -4.9], [2, 3, 1]),
          lock([-4.9, 20, -4.6], [1, 11, 2]), lock([3.9, 20, -4.6], [1, 11, 2]),
          lock([-5.0, 22, -2.6], [1, 9, 3]), lock([4.0, 22, -2.6], [1, 9, 3]),
          lock([-4, 31.6, -3], [8, 1, 7]))
    m.add('head', m.box([-5.2, 29, -4.8], [1, 2, 2], (193, 77, 71)), m.box([4.2, 29, -4.8], [1, 2, 2], (193, 77, 71)))
    m.bone('ponytail', 'head', [0, 28, 4], m.box([-3, 21, 3.8], [6, 8, 3], hair, around=((2, 1, dark), (5, 1, dark)), top=light, hair=hair),
           m.box([-2.5, 15, 4.2], [5, 6, 3], hair, around=((2, 1, dark), (5, 1, light)), hair=hair),
           m.box([-1.5, 11, 4.6], [3, 4, 2], light, around=((1, 1, hair),), hair=hair),
           m.box([-2, 27.5, 6], [4, 2, 1], (193, 77, 71)))
    m.bone('cape', 'chest', [0, 23.5, 2], m.box([-4, 17, 2.4], [8, 7, 1], plate, around=((6, 1, tabard),)))
    m.bone('cape_end', 'cape', [0, 17, 3], m.box([-4, 12, 2.4], [8, 5, 1], plate, around=((3, 1, tabard), (4, 1, GOLD))))
    m.bone('tabard_front', 'hips', [0, 12, -2], m.box([-4.5, 6, -2.8], [9, 6, 1], tabard, around=((4, 1, GOLD), (5, 1, trim))))
    m.bone('tabard_back', 'hips', [0, 12, 2], m.box([-4.5, 6, 1.8], [9, 6, 1], tabard, around=((4, 1, GOLD), (5, 1, trim))))
    for side, x0 in (('r', -4.8), ('l', 3.8)):
        m.add('leg_' + side, m.box([x0, 6, -2.4], [1, 6, 5], tabard, around=((4, 1, GOLD), (5, 1, trim))))
    m.faces(skin, (70, 138, 214), shade(hair, -40), (204, 86, 100))
    cabeza_de_skin(m, layer_uv)
    x, hy = m.hand_x, 13
    m.bone('spear', 'hand_r', [-x, hy, 0], m.cube([-x - 0.5, hy - 12.5, -3], [1, 30, 1], WOOD, bands=((11, 4, (66, 46, 32)),)),
           m.cube([-x - 1, hy + 17.5, -3.5], [2, 4, 2], IRON, bands=((3, 1, GOLD),)), m.cube([-x - 0.5, hy + 21.5, -3], [1, 2, 1], (228, 234, 242)))
    m.bone('sword', 'hips', [4.5, 12, 0], m.cube([4.4, 3, -1], [1, 9, 2], (80, 54, 40), rotation=(20, 0, 0), pivot=(5, 12, 0)),
           m.cube([3.9, 11.5, -2], [2, 1, 4], GOLD), m.cube([4.4, 12.5, -0.5], [1, 3, 1], (66, 46, 32)))

    grip_a, grip_f = (-10, 0, 8), (-52, 0, 0)    # brazo de la lanza: antebrazo al frente, asta casi vertical
    level = (62, 0, -8)                          # contrarresta el codo para que la lanza quede parada

    def spear(frames_arm, frames_fore):
        return {'arm_r': frames_arm, 'forearm_r': frames_fore}

    w = walk(1.05, 30, 44, 24, 30, 0.5, sway=3, lean=2, arms=('l',))
    w['bones'].update(anim(1.05, True, arm_r=cycle(1.05, grip_a, (-6, 0, 8)), forearm_r=still(1.05, grip_f), spear=still(1.05, level),
                           cape=cycle(1.05, (14, 0, 2), (22, 0, -2)), cape_end=cycle(1.05, (8, 0, 0), (16, 0, 0)),
                           tabard_front=cycle(1.05, (-24, 0, 0), (-6, 0, 0), (-24, 0, 0), (-6, 0, 0)),
                           tabard_back=cycle(1.05, (20, 0, 0), (6, 0, 0), (20, 0, 0), (6, 0, 0)),
                           ponytail=cycle(1.05, (10, 0, -8), (14, 0, 8)))['bones'])
    a = {
        'breathe': breathe(3.8, 0.2, 1.8, 1),
        'idle': anim(6.0, True, arm_r=still(6.0, grip_a), forearm_r=still(6.0, grip_f), spear=still(6.0, level),
                     arm_l=cycle(6.0, (4, 0, -7), (5, 0, -8)), forearm_l=still(6.0, (-12, 0, 0)),
                     leg_r=still(6.0, (0, 0, 2)), leg_l=still(6.0, (0, 0, -2)),
                     head=cycle(6.0, (0, 0, 0), (0, 6, 0), (0, 0, 0), (0, -6, 0)), cape=cycle(6.0, (2, 0, 0), (4, 0, 1))),
        'walk': w,
        'turn': turn(0.65, 20, 3),
        'talk': anim(2.6, True, spear(still(2.6, grip_a), still(2.6, grip_f))['arm_r'] and {} or {}) if False else anim(2.6, True,
                     arm_r=still(2.6, grip_a), forearm_r=still(2.6, grip_f), spear=still(2.6, level),
                     arm_l=cycle(2.6, (-22, 0, -8), (-34, 0, -10), (-20, 0, -8)), forearm_l=cycle(2.6, (-56, 0, 0), (-40, 0, 0), (-62, 0, 0)),
                     head=cycle(2.6, (0, 0, 0), (4, 0, 0), (0, -5, 0))),
        'gesture': anim(1.8, False, arm_l=hold(1.8, (-62, 24, -6), 0.35, 0.45), forearm_l=hold(1.8, (-78, 30, 0), 0.35, 0.45),
                        head=hold(1.8, (5, 0, 0), 0.35, 0.45), arm_r=still(1.8, grip_a), forearm_r=still(1.8, grip_f), spear=still(1.8, level)),
        'nod': anim(0.7, False, head=[(0, (0, 0, 0)), (0.25, (12, 0, 0)), (0.7, (0, 0, 0))], chest=hold(0.7, (4, 0, 0), 0.25, 0.3)),
        'point': anim(2.0, False, chest=hold(2.0, (0, 22, 0), 0.3, 0.45), head=hold(2.0, (0, 16, 0), 0.25, 0.45),
                      arm_l=hold(2.0, (-90, 12, -4), 0.3, 0.45), arm_r=still(2.0, grip_a), forearm_r=still(2.0, grip_f), spear=still(2.0, level),
                      leg_l=hold(2.0, (-14, 0, -3), 0.3, 0.45)),
        'wave': anim(1.2, False, arm_l=hold(1.2, (-48, 46, 0), 0.3, 0.35), forearm_l=hold(1.2, (-104, 0, 0), 0.3, 0.35),
                     head=hold(1.2, (8, 0, 0), 0.3, 0.35)),
        'laugh': anim(1.3, False, head=hold(1.3, (-10, 0, 7), 0.25, 0.4),
                      chest=[(0, (0, 0, 0)), (0.25, (-5, 0, 0)), (0.45, (-1, 0, 0)), (0.65, (-5, 0, 0)), (1.3, (0, 0, 0))],
                      arm_l=hold(1.3, (-10, 0, -20), 0.25, 0.4), forearm_l=hold(1.3, (-66, 0, 0), 0.25, 0.4)),
        'react': anim(1.4, False, head=[(0, (0, 0, 0)), (0.2, (-4, 14, 0)), (0.7, (2, 0, 0)), (1.4, (0, 0, 0))],
                      chest=hold(1.4, (-3, 8, 0), 0.25, 0.4), arm_r=still(1.4, grip_a), forearm_r=still(1.4, grip_f), spear=still(1.4, level),
                      leg_r=hold(1.4, (-8, 0, 2), 0.25, 0.4)),
        'hit': anim(0.9, False, hips={'p': hold(0.9, (0, -1.0, 0.8), 0.12, 0.45)}, leg_r=hold(0.9, (-26, 0, 6), 0.12, 0.45),
                    shin_r=hold(0.9, (32, 0, 0), 0.12, 0.45), leg_l=hold(0.9, (20, 0, -6), 0.12, 0.45),
                    chest=[(0, (0, 0, 0)), (0.12, (-8, 18, 0)), (0.4, (8, -6, 0)), (0.9, (0, 0, 0))],
                    arm_l=hold(0.9, (-64, 30, 0), 0.12, 0.45), forearm_l=hold(0.9, (-84, 0, 0), 0.12, 0.45),
                    arm_r=hold(0.9, (-48, 0, 10), 0.12, 0.45), forearm_r=hold(0.9, (-40, 0, 0), 0.12, 0.45)),
        'armed': anim(2.4, False, arm_l=hold(2.4, (18, 0, -26), 0.3, 0.6), forearm_l=hold(2.4, (-58, 30, 0), 0.3, 0.6),
                      arm_r=still(2.4, grip_a), forearm_r=still(2.4, grip_f), spear=still(2.4, level),
                      head=hold(2.4, (7, 0, 0), 0.3, 0.6), chest=hold(2.4, (5, -12, 0), 0.3, 0.6),
                      leg_l=hold(2.4, (-18, 0, -6), 0.3, 0.6), leg_r=hold(2.4, (10, 0, 6), 0.3, 0.6)),
        'guard': anim(8.0, False, arm_r=still(8.0, grip_a), forearm_r=still(8.0, grip_f), spear=still(8.0, level),
                      arm_l=hold(8.0, (24, 0, -6), 0.8, 0.8), forearm_l=hold(8.0, (-40, 46, 0), 0.8, 0.8),
                      leg_r=hold(8.0, (0, 0, 7), 0.8, 0.8), leg_l=hold(8.0, (0, 0, -7), 0.8, 0.8),
                      chest=hold(8.0, (-4, 0, 0), 0.8, 0.8)),
        'look': anim(5.0, False, head=[(0, (0, 0, 0)), (0.8, (-3, -46, 0)), (1.8, (0, -46, 0)), (2.8, (-3, 44, 0)), (3.9, (2, 44, 0)), (5.0, (0, 0, 0))],
                     chest=[(0, (0, 0, 0)), (0.9, (0, -18, 0)), (1.8, (0, -18, 0)), (2.9, (0, 16, 0)), (3.9, (0, 16, 0)), (5.0, (0, 0, 0))],
                     arm_l=[(0, (0, 0, 0)), (2.6, (0, 0, 0)), (3.1, (-108, 46, 0)), (3.9, (-108, 46, 0)), (5.0, (0, 0, 0))],
                     forearm_l=[(0, (0, 0, 0)), (2.6, (0, 0, 0)), (3.1, (-96, 0, 0)), (3.9, (-96, 0, 0)), (5.0, (0, 0, 0))],
                     arm_r=still(5.0, grip_a), forearm_r=still(5.0, grip_f), spear=still(5.0, level)),
        'shift': anim(3.0, False, hips={'p': hold(3.0, (1.0, -0.2, 0), 0.8, 0.8), 'r': hold(3.0, (0, 0, -4), 0.8, 0.8)},
                      chest=hold(3.0, (0, 0, 4), 0.8, 0.8), leg_l=hold(3.0, (-10, 0, -8), 0.8, 0.8), shin_l=hold(3.0, (14, 0, 0), 0.8, 0.8),
                      arm_r=still(3.0, grip_a), forearm_r=still(3.0, grip_f), spear=still(3.0, level)),
        'alert': anim(2.0, True, hips={'p': still(2.0, (0, -1.2, 0))}, leg_l=still(2.0, (-30, 0, -5)), shin_l=still(2.0, (36, 0, 0)),
                      leg_r=still(2.0, (18, 0, 6)), shin_r=still(2.0, (16, 0, 0)), body=still(2.0, (10, 0, 0)),
                      chest=cycle(2.0, (4, -18, 0), (6, -14, 0)), head=cycle(2.0, (-6, 14, 0), (-6, 20, 0)),
                      arm_r=cycle(2.0, (-44, 0, 10), (-48, 0, 10)), forearm_r=still(2.0, (-34, 0, 0)), spear=still(2.0, (120, 0, 0)),
                      arm_l=cycle(2.0, (-62, 30, -4), (-66, 30, -4)), forearm_l=still(2.0, (-30, 0, 0)), cape=still(2.0, (10, 0, 0))),
    }
    m.save(a)


# ================================================================ Maelis, la bibliotecaria: túnica, rodete canoso, lentes

def maelis():
    m = Model('maelis', 53)
    skin, hair, robe = (232, 192, 168), (192, 190, 202), (94, 60, 120)
    trim, inner, boot = (204, 174, 104), (234, 228, 214), (58, 42, 48)
    stole = ((2, 0, 1, 6, trim), (5, 0, 1, 6, trim), (3, 0, 2, 6, inner))
    m.body(3, skin, robe, robe, robe, robe, robe, boot, chest=stole + ((3, 0, 2, 1, skin), (3, 2, 2, 1, trim)),
           waist=stole + ((0, 1, 2, 1, trim), (6, 1, 2, 1, trim)), skirt=(robe, trim), back=((0, 0, 8, 1, inner),))
    for side, ax in (('r', -7), ('l', 4)):
        m.add('forearm_' + side, m.box([ax, 12, -2], [3, 6, 4], None, 0.45, around=((1, 3, robe), (3, 1, trim))))
    m.hair(hair, fringe=1, side=7, back=7, volume=0.4)
    m.add('head', m.box([-2, 29, 3], [4, 4, 3], hair, around=((1, 1, shade(hair, -30)),), top=shade(hair, 12), hair=hair),
          m.cube([-4, 31.5, 4], [8, 1, 1], WOOD, rotation=(0, 0, 16), pivot=(0, 32, 4.5)))
    m.bone('skirt_front', 'hips', [0, 12, -2])
    m.bone('skirt_back', 'hips', [0, 12, 2])
    m.bone('codex', 'hips', [-4, 13, 0], m.cube([-5.4, 9, -1.5], [1, 4, 3], (116, 58, 44), bands=((0, 1, PAPER),)))

    def glasses(rect):
        rect(0, 4, 1, 2, GOLD)
        rect(7, 4, 1, 2, GOLD)
        rect(3, 4, 2, 1, GOLD)
        for x in (1, 5):
            rect(x, 6, 2, 1, shade(GOLD, 20))

    m.faces(skin, (120, 100, 168), shade(hair, -60), (162, 92, 96), extra=glasses)
    x, hy = m.hand_x, 13
    m.bone('prop_book', 'hand_l', [x, hy, 0], m.cube([x - 4.5, hy - 2, -6], [7, 1, 5], (116, 58, 44)),
           m.cube([x - 4, hy - 1.3, -5.5], [3, 1, 4], PAPER), m.cube([x - 0.8, hy - 1.3, -5.5], [3, 1, 4], PAPER))
    m.bone('page', 'prop_book', [x - 0.9, hy - 0.3, -3.5], m.cube([x - 4, hy - 0.3, -5.5], [3, 0, 4], (244, 238, 216)))
    m.bone('prop_quill', 'hand_r', [-x, hy, 0], m.cube([-x - 0.5, hy - 3, -3], [1, 4, 1], (66, 56, 54)),
           m.cube([-x - 0.5, hy + 1, -3], [1, 4, 2], (240, 240, 244), rotation=(-20, 0, 0), pivot=(-x, hy + 1, -2.5)))
    m.bone('prop_scroll', 'hand_r', [-x, hy, 0], m.cube([-x - 2.5, hy - 1.5, -4], [5, 2, 2], PAPER, bands=((0, 1, (150, 60, 52)),)))
    m.bone('prop_volume', 'hand_r', [-x, hy, 0], m.cube([-x - 1.5, hy - 4, -5], [3, 5, 4], (56, 92, 84), bands=((0, 1, PAPER), (1, 1, GOLD))))

    book_arm, book_fore = (-36, 16, -4), (-60, 0, 0)
    w = walk(1.2, 18, 26, 10, 14, 0.3, sway=2, lean=3)
    w['bones'].update(anim(1.2, True, skirt_front=cycle(1.2, (-16, 0, 0), (-5, 0, 0), (-16, 0, 0), (-5, 0, 0)),
                           skirt_back=cycle(1.2, (16, 0, 0), (5, 0, 0), (16, 0, 0), (5, 0, 0)), codex=cycle(1.2, (0, 0, 8), (0, 0, -4)))['bones'])
    a = {
        'breathe': breathe(3.6, 0.14, 1.2, 1),
        'idle': anim(10.0, True,
                     arm_r=cycle(10.0, (-20, 30, 0), (-22, 32, 0), (-20, 30, 0), (-18, 28, 0)),
                     arm_l=cycle(10.0, (-20, -30, 0), (-18, -28, 0), (-20, -30, 0), (-22, -32, 0)),
                     forearm_r=still(10.0, (-54, -12, 0)), forearm_l=still(10.0, (-54, 12, 0)),
                     body=cycle(10.0, (2, 0, 0), (3, 2, 0), (2, 0, 0), (1, -2, 0)),
                     head=cycle(10.0, (4, 0, 0), (-8, 12, 5), (4, 0, 0), (10, -8, -3))),
        'walk': w,
        'turn': turn(0.9, 10, 7),
        'talk': anim(3.0, True,
                     arm_r=cycle(3.0, (-30, 10, 8), (-52, 0, 10), (-34, 18, 6), (-26, 8, 8)),
                     forearm_r=cycle(3.0, (-70, 0, 0), (-92, 0, 0), (-60, -14, 0), (-76, 0, 0)),
                     arm_l=still(3.0, (-18, -26, 0)), forearm_l=cycle(3.0, (-58, 12, 0), (-62, 12, 0)),
                     head=cycle(3.0, (0, 0, -3), (-5, 6, 0), (2, 0, 6), (4, -6, 0))),
        'gesture': anim(2.6, False, arm_r=hold(2.6, (-108, 22, 0), 0.6, 0.7), forearm_r=[(0, (0, 0, 0)), (0.6, (-104, 0, 0)), (1.1, (-86, 0, 0)), (1.5, (-108, 0, 0)), (2.6, (0, 0, 0))],
                        head=hold(2.6, (-8, -10, -7), 0.6, 0.7), chest=hold(2.6, (-3, 0, 0), 0.6, 0.7)),
        'nod': anim(1.2, False, head=[(0, (0, 0, 0)), (0.4, (12, 0, -3)), (0.7, (4, 0, -3)), (0.95, (11, 0, -3)), (1.2, (0, 0, 0))]),
        'point': anim(2.2, False, arm_r=hold(2.2, (-100, -10, 6), 0.55, 0.6), forearm_r=hold(2.2, (-14, 0, 0), 0.5, 0.6),
                      head=[(0, (0, 0, 0)), (0.5, (-8, -8, 0)), (1.2, (6, 12, 0)), (1.6, (-8, -8, 0)), (2.2, (0, 0, 0))],
                      arm_l=hold(2.2, (-24, -24, 0), 0.5, 0.6), forearm_l=hold(2.2, (-70, 0, 0), 0.5, 0.6)),
        'wave': anim(1.6, False, chest=hold(1.6, (12, 0, 0), 0.5, 0.6), head=hold(1.6, (10, 0, 0), 0.5, 0.6),
                     arm_r=hold(1.6, (-36, 52, 0), 0.5, 0.6), forearm_r=hold(1.6, (-98, 0, 0), 0.5, 0.6)),
        'laugh': anim(1.5, False, arm_r=hold(1.5, (-82, 28, 0), 0.3, 0.4), forearm_r=hold(1.5, (-124, 0, 0), 0.3, 0.4),
                      head=[(0, (0, 0, 0)), (0.3, (8, 0, -6)), (0.5, (3, 0, -6)), (0.7, (9, 0, -6)), (0.9, (3, 0, -6)), (1.5, (0, 0, 0))]),
        'react': anim(2.0, False, head=[(0, (0, 0, 0)), (0.4, (12, 0, 0)), (1.0, (-10, 0, 8)), (2.0, (0, 0, 0))],
                      arm_r=hold(2.0, (-96, 34, 0), 0.6, 0.6), forearm_r=hold(2.0, (-112, 0, 0), 0.6, 0.6)),
        'hit': anim(1.4, False, chest=hold(1.4, (-12, 0, 6), 0.18, 0.7), head=hold(1.4, (-14, 18, 10), 0.18, 0.7),
                    hips={'p': hold(1.4, (-0.6, -0.5, 1.6), 0.18, 0.7)}, leg_l=hold(1.4, (14, 0, -5), 0.18, 0.7),
                    arm_r=hold(1.4, (-40, 0, 58), 0.18, 0.6), forearm_r=hold(1.4, (-60, 0, 0), 0.18, 0.6),
                    arm_l=hold(1.4, (-78, -36, 0), 0.18, 0.6), forearm_l=hold(1.4, (-96, 0, 0), 0.18, 0.6)),
        'armed': anim(2.8, False, arm_r=hold(2.8, (-64, -6, 4), 0.6, 0.7), forearm_r=hold(2.8, (-58, 0, -38), 0.6, 0.7),
                      arm_l=hold(2.8, (-18, -30, 0), 0.6, 0.7), forearm_l=hold(2.8, (-60, 0, 0), 0.6, 0.7),
                      head=[(0, (0, 0, 0)), (0.7, (9, 0, 0)), (1.2, (9, -6, 0)), (1.6, (9, 6, 0)), (2.0, (9, 0, 0)), (2.8, (0, 0, 0))]),
        'read': anim(4.0, True, arm_l=still(4.0, book_arm), forearm_l=still(4.0, book_fore),
                     arm_r=[(0, (-30, 20, 0)), (2.4, (-30, 20, 0)), (2.9, (-48, 44, 0)), (3.4, (-46, 14, 0)), (4.0, (-30, 20, 0))],
                     forearm_r=still(4.0, (-66, 0, 0)), head=cycle(4.0, (20, 6, 0), (20, 14, 0), (20, 22, 0), (22, 4, 0)),
                     prop_book={'r': still(4.0, (96, 0, 0))}, page=[(0, (0, 0, 0)), (2.8, (0, 0, 0)), (3.4, (0, 0, -170)), (3.5, (0, 0, 0)), (4.0, (0, 0, 0))]),
        'write': anim(1.6, True, body=still(1.6, (12, 0, 0)), head=cycle(1.6, (20, -4, 0), (20, 4, 0)),
                      arm_l=still(1.6, (-44, -8, -6)), forearm_l=still(1.6, (-40, 26, 0)),
                      arm_r=cycle(1.6, (-52, 14, 4), (-54, 22, 4), (-51, 30, 4), (-55, 18, 4)),
                      forearm_r=cycle(1.6, (-44, 0, 0), (-40, 0, 6), (-46, 0, -6), (-40, 0, 0)), prop_quill={'p': still(1.6, (0, 0, 0))}),
        'shelve': anim(3.6, False, arm_r=[(0, (0, 0, 0)), (0.7, (-62, 10, 4)), (1.6, (-152, 6, 8)), (2.2, (-146, 6, 8)), (2.8, (-70, 0, 4)), (3.6, (0, 0, 0))],
                       forearm_r=[(0, (0, 0, 0)), (0.7, (-70, 0, 0)), (1.6, (-8, 0, 0)), (2.2, (-20, 0, 0)), (3.6, (0, 0, 0))],
                       chest=[(0, (0, 0, 0)), (1.6, (-10, 0, 0)), (2.2, (-10, 0, 0)), (3.6, (0, 0, 0))],
                       head=[(0, (0, 0, 0)), (0.7, (10, 0, 0)), (1.6, (-22, -6, 0)), (2.4, (-20, -6, 0)), (3.6, (0, 0, 0))],
                       hips={'p': [(0, (0, 0, 0)), (1.6, (0, 0.9, 0)), (2.2, (0, 0.9, 0)), (3.6, (0, 0, 0))]},
                       prop_volume={'p': still(3.6, (0, 0, 0))}),
        'sort': anim(4.0, False, body=hold(4.0, (20, 0, 0), 0.6, 0.6), head=cycle(4.0, (14, 0, 0), (18, -14, 0), (18, 14, 0), (14, 0, 0)),
                     arm_r=[(0, (0, 0, 0)), (0.7, (-60, 0, 8)), (1.4, (-52, -22, 8)), (2.1, (-60, 24, 4)), (2.8, (-52, -18, 8)), (3.4, (-60, 14, 4)), (4.0, (0, 0, 0))],
                     forearm_r=hold(4.0, (-32, 0, 0), 0.6, 0.6),
                     arm_l=[(0, (0, 0, 0)), (0.7, (-56, -12, -6)), (1.7, (-60, 14, -6)), (2.5, (-52, -16, -6)), (3.4, (-58, 0, -6)), (4.0, (0, 0, 0))],
                     forearm_l=hold(4.0, (-36, 0, 0), 0.6, 0.6), prop_scroll={'p': still(4.0, (0, 0, 0))}),
        'give': anim(2.8, False, arm_r=[(0, (0, 0, 0)), (0.6, (-24, 28, 0)), (1.3, (-72, 8, 0)), (2.0, (-72, 8, 0)), (2.8, (0, 0, 0))],
                     forearm_r=[(0, (0, 0, 0)), (0.6, (-84, 0, 0)), (1.3, (-18, 0, 0)), (2.0, (-18, 0, 0)), (2.8, (0, 0, 0))],
                     arm_l=[(0, (0, 0, 0)), (0.6, (-20, -20, 0)), (1.3, (-52, -4, 0)), (2.0, (-52, -4, 0)), (2.8, (0, 0, 0))],
                     forearm_l=hold(2.8, (-40, 0, 0), 0.7, 0.7), chest=hold(2.8, (7, 0, 0), 0.9, 0.7), head=hold(2.8, (6, 0, -4), 0.9, 0.7),
                     prop_volume={'p': still(2.8, (0, 0, 0))}),
    }
    m.save(a)


if __name__ == '__main__':
    for build in (alden, liria, daren, serah, maelis):
        build()
    print('listo')
