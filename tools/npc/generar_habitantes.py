#!/usr/bin/env python3
"""Genera modelo, textura y animaciones de los habitantes de Valdoria (provisionales y reemplazables).
Reutiliza las animaciones de los cinco vecinos, así que se corre después de generar_npcs.py."""
import copy
import json
import os

from comun import ROOT, Model, shade

BASE = ('breathe', 'idle', 'walk', 'turn', 'talk', 'gesture', 'nod', 'point', 'wave', 'laugh', 'react', 'hit', 'armed')
WOOD, IRON = (122, 86, 52), (170, 176, 184)


def donor(npc):
    with open(os.path.join(ROOT, 'npc', npc + '.animation.json')) as f:
        return {k.rsplit('.', 1)[1]: v for k, v in json.load(f)['animations'].items()}


def resident(ident, seed, skin, hair, shirt, pants, boot, iris, arm=4, style='short', beard=None, apron=None, skirt=None,
             vest=None, scarf=None, hat=None, acts=(), spear=False):
    m = Model(ident, seed)
    chest = ((3, 0, 2, 1, skin),)
    waist = ((0, 0, 8, 1, shade(pants, -18)),)
    if vest:
        chest += ((0, 0, 2, 6, vest), (6, 0, 2, 6, vest))
        waist += ((0, 0, 2, 6, vest), (6, 0, 2, 6, vest))
    if scarf:
        chest += ((1, 0, 6, 2, scarf), (5, 2, 1, 3, scarf))
    m.body(arm, skin, shirt, shirt, shirt, skin, pants, boot, chest=chest, waist=waist, apron=apron,
           skirt=(skirt, shade(skirt, -30)) if skirt else None)
    if style == 'short':
        m.hair(hair, fringe=2, side=4, back=5, volume=0.4)
    elif style == 'long':
        m.hair(hair, fringe=2, side=8, back=8)
        m.bone('braid', 'head', [0, 24, 3], m.box([-3, 18, 2.6], [6, 6, 1], hair, hair=hair))
    elif style == 'bun':
        m.hair(hair, fringe=1, side=5, back=6, volume=0.4)
        m.add('head', m.box([-2, 28, 3], [4, 4, 3], hair, hair=hair))
    elif style == 'bald':
        m.add('head', m.box([-4, 24, -4], [8, 8, 8], None, 0.3, sides=((0, 2, 8, 3, hair),), back=((0, 2, 8, 4, hair),), hair=hair))
    if beard:
        m.add('head', m.box([-4, 24, -4], [8, 8, 8], None, 0.35,
                            front=((0, 4, 1, 4, beard), (7, 4, 1, 4, beard), (1, 6, 6, 2, beard)), hair=beard))
    if hat:
        m.add('head', m.cube([-4, 31, -4], [8, 3, 8], hat, inflate=0.6, bands=((2, 1, shade(hat, -40)),)),
              m.cube([-6, 31, -6], [12, 1, 12], shade(hat, -12)))
    m.faces(skin, iris, shade(hair, -25), (min(255, skin[0]), max(0, skin[1] - 66), max(0, skin[2] - 56)))
    if spear:
        x, hy = m.hand_x, 13
        m.bone('spear', 'hand_r', [-x, hy, 0], m.cube([-x - 0.5, hy - 12.5, -3], [1, 30, 1], WOOD, bands=((11, 4, (66, 46, 32)),)),
               m.cube([-x - 1, hy + 17.5, -3.5], [2, 4, 2], IRON))

    source = donor('serah' if spear else 'liria' if arm == 3 else 'alden')
    animations = {name: copy.deepcopy(source[name]) for name in BASE}
    for owner, name in (('serah', 'guard'), ('serah', 'look'), ('serah', 'shift'), ('serah', 'alert')) if spear else acts:
        animations[name] = copy.deepcopy(donor(owner)[name])
    bones = {b['name'] for b in m.bones}
    for a in animations.values():
        a['bones'] = {k: v for k, v in a['bones'].items() if k in bones}
    m.save(animations)


def main():
    serve, wipe, cook = ('alden', 'serve'), ('alden', 'wipe'), ('alden', 'cook')
    inspect, sniff, grind = ('liria', 'inspect'), ('liria', 'sniff'), ('liria', 'grind')
    examine, hammer, tongs = ('daren', 'examine'), ('daren', 'hammer'), ('daren', 'tongs')
    read, sort, shelve = ('maelis', 'read'), ('maelis', 'sort'), ('maelis', 'shelve')

    # comerciantes
    resident('benita', 101, (214, 162, 122), (72, 46, 34), (178, 74, 62), (110, 84, 60), (74, 52, 38), (92, 62, 40), arm=3,
             style='bun', apron=(228, 214, 178), skirt=(132, 92, 60), acts=(serve, wipe, examine))
    resident('rufo', 102, (238, 196, 160), (168, 96, 46), (84, 108, 132), (84, 72, 56), (60, 44, 32), (80, 110, 130),
             beard=(150, 84, 40), vest=(116, 96, 62), acts=(sort, examine, serve))
    # agricultores y ganadera
    resident('tadeo', 103, (190, 132, 92), (58, 40, 28), (188, 168, 118), (92, 76, 54), (72, 52, 34), (84, 56, 36),
             beard=(58, 40, 28), hat=(206, 178, 96), acts=(inspect, examine))
    resident('marga', 104, (220, 172, 132), (110, 62, 34), (150, 156, 100), (100, 80, 58), (80, 56, 38), (96, 120, 70), arm=3,
             style='long', apron=(206, 190, 150), skirt=(148, 104, 64), acts=(inspect, sniff, cook))
    resident('petra', 105, (184, 126, 90), (38, 30, 28), (120, 96, 72), (68, 60, 50), (50, 38, 28), (70, 48, 34),
             style='long', scarf=(170, 70, 56), hat=(130, 100, 64), acts=(inspect, serve, examine))
    # artesanos
    resident('elvira', 106, (244, 208, 180), (188, 184, 178), (112, 92, 140), (90, 78, 90), (66, 50, 46), (90, 100, 140), arm=3,
             style='bun', apron=(196, 172, 200), skirt=(96, 76, 120), acts=(sort, grind, examine))
    resident('bruno', 107, (226, 180, 142), (40, 34, 32), (156, 116, 76), (70, 62, 58), (48, 36, 28), (66, 44, 30),
             style='bald', beard=(46, 40, 38), apron=(112, 76, 46), acts=(examine, hammer, tongs))
    # jóvenes, mayores y niños
    resident('iker', 108, (232, 186, 150), (196, 146, 70), (96, 140, 104), (86, 70, 52), (66, 48, 34), (70, 120, 90),
             scarf=(206, 160, 70), acts=(sort, shelve, examine))
    resident('anselmo', 109, (222, 180, 150), (222, 220, 214), (130, 110, 90), (80, 72, 66), (56, 44, 36), (100, 110, 130),
             style='bald', beard=(222, 220, 214), vest=(92, 72, 60), acts=(read,))
    resident('nilo', 110, (206, 152, 112), (56, 38, 28), (200, 110, 56), (80, 96, 120), (70, 50, 36), (84, 56, 36),
             acts=(inspect,))
    resident('ada', 111, (226, 180, 140), (120, 70, 36), (196, 92, 110), (120, 80, 96), (90, 56, 46), (96, 120, 70), arm=3,
             style='long', skirt=(176, 88, 110), acts=(inspect, sniff))
    # guardias
    resident('hugo', 112, (176, 118, 82), (34, 28, 26), (92, 104, 122), (62, 60, 66), (44, 34, 28), (60, 42, 30),
             vest=(112, 116, 128), spear=True)
    resident('nadia', 113, (240, 200, 172), (214, 170, 90), (92, 104, 122), (62, 60, 66), (44, 34, 28), (70, 110, 140), arm=3,
             style='bun', vest=(112, 116, 128), spear=True)
    # viajeros
    resident('ciro', 114, (168, 112, 78), (28, 24, 26), (150, 60, 90), (90, 74, 50), (58, 42, 30), (50, 40, 30),
             beard=(28, 24, 26), scarf=(214, 168, 60), hat=(96, 62, 92), acts=(examine, serve))
    resident('lena', 115, (236, 192, 160), (90, 90, 104), (108, 114, 92), (86, 82, 70), (62, 48, 36), (96, 110, 120), arm=3,
             style='long', scarf=(150, 130, 100), skirt=(96, 102, 82), acts=(read, sniff))
    # pueblo del territorio Mathers (Arco 2)
    resident('mathers_posadero', 201, (222, 172, 134), (90, 66, 46), (176, 160, 132), (76, 64, 54), (60, 44, 32), (84, 96, 110),
             beard=(100, 74, 52), apron=(190, 176, 150), acts=(wipe, serve))
    resident('mathers_comerciante', 202, (198, 140, 102), (36, 30, 30), (70, 112, 118), (96, 78, 52), (64, 46, 32), (56, 44, 34),
             vest=(150, 104, 56), hat=(84, 92, 72), acts=(serve, examine))
    resident('mathers_vecino', 203, (240, 198, 164), (180, 134, 66), (134, 92, 78), (80, 74, 70), (58, 42, 30), (90, 110, 130),
             acts=(examine,))
    resident('mathers_vecina', 204, (232, 188, 154), (146, 82, 44), (188, 140, 90), (96, 76, 60), (76, 54, 38), (80, 110, 80), arm=3,
             style='bun', apron=(226, 218, 196), skirt=(110, 120, 96), acts=(serve,))
    resident('mathers_pastora', 205, (210, 158, 118), (70, 46, 30), (112, 128, 86), (88, 68, 48), (66, 46, 30), (78, 58, 36), arm=3,
             style='long', hat=(184, 156, 104), skirt=(128, 100, 68), acts=(inspect, examine))
    resident('mathers_aldeano', 206, (186, 128, 90), (210, 206, 198), (98, 100, 130), (74, 66, 58), (52, 40, 30), (70, 60, 50),
             style='bald', beard=(210, 206, 198))
    resident('mathers_aldeana', 207, (244, 206, 176), (60, 48, 56), (150, 84, 100), (90, 70, 80), (62, 46, 44), (96, 100, 130), arm=3,
             style='long', scarf=(216, 190, 120), skirt=(112, 72, 92))
    print('listo')


if __name__ == '__main__':
    main()
