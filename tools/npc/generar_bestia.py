#!/usr/bin/env python3
"""La Mabeastia de corteza y hueso: especie desconocida, cuadrúpeda. Genera modelo, textura y animaciones."""
from comun import Model, anim, breathe, cycle, hold, still

BARK, BARK2, MOSS = (86, 62, 44), (64, 46, 34), (78, 96, 52)
BONE, BONE2, EYE = (214, 205, 178), (168, 158, 132), (255, 170, 40)

m = Model('bestia_corteza', 7)


def bark(origin, size, color=BARK):
    w, h, d = size
    veins = [(x, 1, 1, h - 2, BARK2) for x in range(1, max(2, w - 1), 3)]
    return m.box(origin, size, color, front=veins, back=veins,
                 sides=[(x, 0, 1, h, BARK2) for x in range(2, d, 4)], top=MOSS)


m.bone('hips', 'root', [0, 14, 0])
m.bone('body', 'hips', [0, 14, 0], bark([-7, 11, -5], [14, 10, 17]))
m.add('body', m.cube([-1, 21, -2], [2, 4, 2], BONE), m.cube([-1, 21, 3], [2, 3, 2], BONE), m.cube([-1, 21, 8], [2, 2, 2], BONE2))
m.bone('chest', 'body', [0, 15, -5], bark([-8, 10, -12], [16, 13, 8]))
m.add('chest', m.cube([-6, 23, -10], [2, 6, 2], BONE), m.cube([4, 23, -10], [2, 6, 2], BONE), m.cube([-1, 23, -9], [2, 4, 2], BONE2))
m.bone('head', 'chest', [0, 16, -12], bark([-5, 12, -20], [10, 8, 8], BARK2))
# máscara de hueso, ojos hundidos y astas como ramas secas
m.add('head', m.cube([-4, 15, -21], [8, 5, 1], BONE), m.cube([-2, 13, -24], [4, 3, 4], BONE2),
      m.cube([-3, 17, -21.3], [2, 1, 1], EYE), m.cube([1, 17, -21.3], [2, 1, 1], EYE),
      m.cube([-7, 19, -17], [2, 8, 2], BONE), m.cube([5, 19, -17], [2, 8, 2], BONE),
      m.cube([-11, 24, -17], [4, 2, 2], BONE2), m.cube([7, 24, -17], [4, 2, 2], BONE2))
m.bone('jaw', 'head', [0, 13, -18], m.cube([-3, 10, -23], [6, 2, 7], BONE2), m.cube([-3, 12, -23], [1, 1, 1], BONE),
       m.cube([2, 12, -23], [1, 1, 1], BONE))
for name, x, z, parent in (('fr', -7, -9, 'chest'), ('fl', 7, -9, 'chest'), ('br', -6, 9, 'hips'), ('bl', 6, 9, 'hips')):
    m.bone('leg_' + name, parent, [x, 13, z], bark([x - 3, 7, z - 3], [6, 8, 6]))
    m.bone('shin_' + name, 'leg_' + name, [x, 7, z], bark([x - 2, 0, z - 2], [4, 7, 4], BARK2))
    m.add('shin_' + name, m.cube([x - 2.5, 0, z - 3.5], [5, 2, 2], BONE2))
m.bone('tail', 'body', [0, 17, 12], bark([-2, 15, 12], [4, 4, 9], BARK2))

L = 1.6
step = {}
for name, phase in (('fr', 0), ('bl', 0), ('fl', 2), ('br', 2)):
    swing = [(-22, 0, 0), (0, 0, 0), (22, 0, 0), (0, 0, 0)]
    knee = [(0, 0, 0), (0, 0, 0), (4, 0, 0), (30, 0, 0)]
    step['leg_' + name] = cycle(L, *(swing[phase:] + swing[:phase]))
    step['shin_' + name] = cycle(L, *(knee[phase:] + knee[:phase]))

anims = {
    'breathe': breathe(4.0, 0.3, 1.2, 0) if False else anim(4.0, True, chest={'p': cycle(4.0, (0, 0, 0), (0, 0.5, 0))},
                                                              jaw=cycle(4.0, (0, 0, 0), (6, 0, 0))),
    'idle': anim(6.0, True, head=cycle(6.0, (0, 0, 0), (6, 10, 0), (0, 0, 0), (4, -10, 0)), tail=cycle(6.0, (0, -8, 0), (0, 8, 0))),
    'walk': anim(L, True, body=cycle(L, (0, 0, 2), (0, 0, 0), (0, 0, -2), (0, 0, 0)), **step),
    'turn': anim(1.0, True, leg_fr=cycle(1.0, (0, 0, 0), (-12, 0, 0)), leg_bl=cycle(1.0, (-12, 0, 0), (0, 0, 0))),
    'attack': anim(1.0, False, chest=hold(1.0, (-14, 0, 0), 0.3, 0.3), head=hold(1.0, (22, 0, 0), 0.4, 0.3),
                   jaw=hold(1.0, (34, 0, 0), 0.2, 0.2), leg_fr=hold(1.0, (-46, 0, 0), 0.3, 0.3)),
    'roar': anim(3.0, False, chest=hold(3.0, (-16, 0, 0), 0.8, 0.8), head=hold(3.0, (-24, 0, 0), 0.8, 0.8),
                 jaw=hold(3.0, (44, 0, 0), 0.9, 0.6)),
    'cracked': anim(1.2, True, head=cycle(1.2, (14, -16, 0), (14, 16, 0)), jaw=still(1.2, (28, 0, 0)),
                    chest=cycle(1.2, (6, 0, -4), (6, 0, 4))),
}
m.save(anims)
