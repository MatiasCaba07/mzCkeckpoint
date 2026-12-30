"""Herramientas para generar los vecinos en formato Bedrock (se abren en Blockbench).
Medidas en unidades del modelo (16 = un bloque). La textura tiene SCALE veces más resolución que las UV.
Convención de ángulos (la del cargador del juego): X negativo lleva brazos y piernas hacia adelante y X positivo dobla la
rodilla; Z positivo abre el brazo derecho (r) y Z negativo el izquierdo (l)."""
import json
import os
import random

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'mzcheckpoint')
W = H = 128
SCALE = 1
GRAIN = (0, -8, 5, 0, -5, 9, 0, -12, 4, 0, 7)
STRAND = (0, -22, 12, -9, 20, -15, 5)


def shade(c, d):
    return tuple(max(0, min(255, v + d)) for v in c)


class Model:
    def __init__(self, ident, seed):
        self.id = ident
        self.img = Image.new('RGBA', (W * SCALE, H * SCALE), (0, 0, 0, 0))
        self.draw = ImageDraw.Draw(self.img)
        self.rng = random.Random(seed)
        self.x = self.y = self.row = 0
        self.bones = [{'name': 'root', 'pivot': [0, 0, 0]}]

    # ------------------------------------------------------------ textura

    def fill(self, x, y, w, h, color, grain=True):
        """Rectángulo de píxeles en varios tonos del color. El grano depende solo de la posición dentro del rectángulo, así
        las fichas de cara no titilan al cambiar de expresión."""
        for j in range(h):
            for i in range(w):
                d = GRAIN[(i * 7 + j * 13 + i * j * 3) % len(GRAIN)] if grain else 0
                self.img.putpixel((x + i, y + j), shade(color, d) + (255,))

    def relief(self, x, y, w, h, cloth):
        """Luz arriba, sombra en bordes y abajo, y pliegues, solo sobre lo ya pintado."""
        for i in range(w):
            for j in range(h):
                p = self.img.getpixel((x + i, y + j))
                if not p[3]:
                    continue
                d = 0
                if w > 2 and i in (0, w - 1):
                    d -= 16
                if h > 2 and j == 0:
                    d += 12
                if h > 2 and j == h - 1:
                    d -= 20
                if cloth and w >= 4 and (i, j % 5) in ((2, 2), (2, 3), (w - 3, 4), (w - 3, 0)):
                    d -= 18
                if cloth and w >= 4 and (i, j % 5) in ((3, 2), (w - 2, 4)):
                    d += 12
                self.img.putpixel((x + i, y + j), shade(p[:3], d) + (p[3],))

    def strands(self, x, y, w, h, color):
        """Mechones: convierte en vetas verticales los píxeles del tono del pelo."""
        for i in range(w):
            for j in range(h):
                p = self.img.getpixel((x + i, y + j))
                if p[3] and sum(abs(p[k] - color[k]) for k in range(3)) < 90:
                    d = STRAND[(i * 5 + (j // 3) * (i % 3)) % len(STRAND)]
                    self.img.putpixel((x + i, y + j), shade(p[:3], d) + (255,))

    def _place(self, bw, bh):
        if self.x + bw > W:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        u, v = self.x, self.y
        self.x += bw
        self.row = max(self.row, bh)
        assert v + bh <= H, self.id + ': textura llena'
        return u, v

    def box(self, origin, size, base=None, inflate=0.0, front=(), back=(), sides=(), around=(), top=None, pivot=None,
            rotation=None, hair=None):
        """base: color de toda la caja (None = capa transparente). front/back/sides: (x, y, w, h, color) en píxeles de esa
        cara. around: (fila, alto, color) en las cuatro caras. top: color de arriba."""
        w, h, d = size
        u, v = self._place(2 * (w + d), d + h)
        faces = (('side', u, d), ('front', u + d, w), ('side', u + d + w, d), ('back', u + 2 * d + w, w))
        if base:
            self.fill(u + d, v, w, d, base)
            self.fill(u + d + w, v, w, d, shade(base, -20))
            self.fill(u, v + d, 2 * (w + d), h, base)
        if top:
            self.fill(u + d, v, w, d, top)
        for row, tall, c in around:
            self.fill(u, v + d + row, 2 * (w + d), tall, c)
        for name, fx, fw in faces:
            for x, y, ww, hh, c in {'front': front, 'back': back, 'side': sides}[name]:
                self.fill(fx + x, v + d + y, min(ww, fw - x), hh, c)
        for _, fx, fw in faces:
            self.relief(fx, v + d, fw, h, cloth=hair is None)
            if hair:
                self.strands(fx, v + d, fw, h, hair)
        if hair and top:
            self.strands(u + d, v, w, d, hair)
        out = {'origin': list(origin), 'size': list(size), 'uv': [u, v]}
        if inflate:
            out['inflate'] = inflate
        if rotation:
            out['pivot'] = list(pivot)
            out['rotation'] = list(rotation)
        return out

    def cube(self, origin, size, color, inflate=0.0, bands=(), pivot=None, rotation=None):
        """Utensilios y adornos: color liso con franjas."""
        return self.box(origin, size, color, inflate, around=bands, pivot=pivot, rotation=rotation)

    def bone(self, name, parent, pivot, *cubes):
        self.bones.append({'name': name, 'parent': parent, 'pivot': list(pivot), 'cubes': list(cubes)})

    def add(self, name, *cubes):
        """Agrega cubos a un hueso ya creado."""
        next(b for b in self.bones if b['name'] == name)['cubes'].extend(cubes)

    # ------------------------------------------------------------ cara

    def faces(self, skin, iris, brow, lips, extra=None):
        """Una ficha de 8x8 por expresión delante de la cabeza, como las de Echidna."""
        white = (246, 244, 240)
        for name in ('neutral', 'happy', 'worried', 'angry', 'laugh', 'blink'):
            u, v = self._place(16, 8)

            def rect(x, y, w, h, c):
                self.fill(u + x, v + y, w, h, c, grain=False)

            self.fill(u, v, 8, 8, skin)
            # sombra bajo el flequillo, a los lados, bajo la nariz y en el mentón; rubor
            rect(0, 1, 8, 1, shade(skin, -12))
            rect(0, 3, 1, 5, shade(skin, -16))
            rect(7, 3, 1, 5, shade(skin, -16))
            rect(3, 5, 2, 1, shade(skin, -22))
            rect(1, 7, 6, 1, shade(skin, -10))
            for x in (1, 6):
                rect(x, 6, 1, 1, (min(255, skin[0] + 6), skin[1] - 26, skin[2] - 22))
            brows = {'worried': (3, 2), 'angry': (2, 3)}.get(name, (2, 2) if name in ('happy', 'laugh') else (3, 3))
            for x, outer, inner in ((1, 0, 1), (5, 1, 0)):
                rect(x + outer, brows[0], 1, 1, brow)
                rect(x + inner, brows[1], 1, 1, brow)
            if name in ('blink', 'laugh'):
                for x in (1, 5):
                    rect(x, 5, 2, 1, shade(skin, -80))
            else:
                for x, out, inn in ((1, 0, 1), (5, 1, 0)):
                    rect(x + out, 4, 1, 2, white)
                    rect(x + inn, 4, 1, 2, iris)
                    rect(x + inn, 4, 1, 1, shade(iris, -45))
            if name == 'happy':
                rect(2, 6, 1, 1, lips)
                rect(5, 6, 1, 1, lips)
                rect(3, 7, 2, 1, lips)
            elif name == 'laugh':
                rect(2, 6, 4, 1, (110, 40, 44))
                rect(3, 7, 2, 1, (190, 90, 90))
            elif name == 'worried':
                rect(3, 6, 2, 1, lips)
                rect(2, 7, 1, 1, lips)
                rect(5, 7, 1, 1, lips)
            elif name == 'angry':
                rect(2, 6, 4, 1, lips)
            else:
                rect(3, 6, 2, 1, lips)
            if extra:
                extra(rect)
            self.bone('face_' + name, 'head', [0, 24, 0], {'origin': [-4, 24, -4.04], 'size': [8, 8, 0], 'uv': [u, v]})

    # ------------------------------------------------------------ cuerpo

    def body(self, arm_w, skin, shirt, belly, sleeve, forearm, pants, boot, hand=None,
             chest=(), waist=(), jacket_chest=(), jacket_waist=(), back=(), apron=None, skirt=None):
        """Proporciones de skin (las de Echidna): torso 8x12x4, brazos de arm_w x12x4, piernas 4x12x4, con codos y rodillas.
        chest/waist: detalles del frente de cada mitad del torso (6 filas cada una). jacket_*: lo mismo en la capa exterior.
        apron: (color) delantal pintado en la capa. skirt: (color, borde) falda que cubre las piernas."""
        hand = hand or skin
        self.hand_x = 4 + arm_w / 2.0
        self.bone('hips', 'root', [0, 12, 0])
        self.bone('body', 'hips', [0, 12, 0], self.box([-4, 12, -2], [8, 6, 4], belly, front=waist, back=back))
        self.bone('chest', 'body', [0, 18, 0], self.box([-4, 18, -2], [8, 6, 4], shirt, front=chest, back=back))
        if apron:
            self.add('chest', self.box([-4, 18, -2], [8, 6, 4], None, 0.25, front=((2, 2, 4, 4, apron), (2, 0, 1, 2, apron), (5, 0, 1, 2, apron))))
            self.add('body', self.box([-4, 12, -2], [8, 6, 4], None, 0.25, front=((1, 0, 6, 6, apron),), around=((0, 1, shade(apron, -40)),)))
        if jacket_chest:
            self.add('chest', self.box([-4, 18, -2], [8, 6, 4], None, 0.3, front=jacket_chest))
        if jacket_waist:
            self.add('body', self.box([-4, 12, -2], [8, 6, 4], None, 0.3, front=jacket_waist))
        self.bone('head', 'chest', [0, 24, 0], self.box([-4, 24, -4], [8, 8, 8], skin))
        for side, sign in (('r', -1), ('l', 1)):
            ax = -4 - arm_w if sign < 0 else 4
            px = sign * self.hand_x
            self.bone('arm_' + side, 'chest', [sign * (4 + arm_w / 2.0 - 0.5), 22, 0], self.box([ax, 18, -2], [arm_w, 6, 4], sleeve))
            self.bone('forearm_' + side, 'arm_' + side, [px, 18, 0],
                      self.box([ax, 12, -2], [arm_w, 6, 4], forearm, around=((4, 2, hand),)))
            self.bone('hand_' + side, 'forearm_' + side, [px, 13, 0])
            lx = -2 if sign < 0 else 2
            legs = skirt[0] if skirt else pants
            self.bone('leg_' + side, 'hips', [lx, 12, 0], self.box([lx - 2, 6, -2], [4, 6, 4], legs))
            self.bone('shin_' + side, 'leg_' + side, [lx, 6, 0],
                      self.box([lx - 2, 0, -2], [4, 6, 4], legs,
                               around=(((3, 1, skirt[1]), (4, 2, boot)) if skirt else ((3, 3, boot), (3, 1, shade(boot, 26))))))
            if apron:
                self.add('leg_' + side, self.box([lx - 2, 6, -2], [4, 6, 4], None, 0.3,
                                                 front=((1 if side == 'r' else 0, 0, 3, 4, apron), (1 if side == 'r' else 0, 3, 3, 1, shade(apron, -24)))))
            if skirt:
                self.add('leg_' + side, self.box([lx - 2, 6, -2], [4, 6, 4], None, 0.3, around=((0, 6, skirt[0]),)))
                self.add('shin_' + side, self.box([lx - 2, 0, -2], [4, 6, 4], None, 0.3, around=((0, 3, skirt[0]), (3, 1, skirt[1]))))

    def hair(self, color, fringe=2, side=6, back=8, volume=0.5, light=14):
        """Pelo en la capa de la cabeza, con la cara despejada. fringe/side/back: filas que baja cada parte."""
        hi = shade(color, light)
        front = [(0, 0, 8, fringe, color), (0, 0, 1, side, color), (7, 0, 1, side, color), (2, 0, 2, 1, hi)]
        sides = [(0, 0, 8, max(1, side - 2), color), (0, 0, 3, side, color), (1, 1, 5, 1, hi)]
        rear = [(0, 0, 8, back, color), (1, 1, 6, 1, hi), (3, 3, 1, max(0, back - 3), shade(color, -22))]
        self.add('head', self.box([-4, 24, -4], [8, 8, 8], None, volume, front=front, back=rear, sides=sides, top=color, hair=color))

    def save(self, animations):
        os.makedirs(os.path.join(ROOT, 'npc'), exist_ok=True)
        os.makedirs(os.path.join(ROOT, 'textures', 'entity', 'npc'), exist_ok=True)
        self.img.save(os.path.join(ROOT, 'textures', 'entity', 'npc', self.id + '.png'))
        geo = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
            'identifier': 'geometry.' + self.id, 'texture_width': W, 'texture_height': H,
            'visible_bounds_width': 3, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]}, 'bones': self.bones}]}
        with open(os.path.join(ROOT, 'npc', self.id + '.geo.json'), 'w') as f:
            json.dump(geo, f, indent=1)
        names = {b['name'] for b in self.bones}
        for anim_name, a in animations.items():
            unknown = set(a['bones']) - names
            assert not unknown, (self.id, anim_name, unknown)
        with open(os.path.join(ROOT, 'npc', self.id + '.animation.json'), 'w') as f:
            json.dump({'format_version': '1.8.0', 'animations': {
                'animation.%s.%s' % (self.id, k): v for k, v in animations.items()}}, f, separators=(',', ':'))


# ---------------------------------------------------------------- animaciones

def anim(length, loop, **bones):
    """Cada hueso: lista de (tiempo, (x, y, z)) de rotación, o {'r': [...], 'p': [...]}."""
    out = {}
    for name, value in bones.items():
        channels = value if isinstance(value, dict) else {'r': value}
        out[name] = {}
        for key, frames in channels.items():
            assert frames[-1][0] <= length + 1e-6, (name, frames)
            if loop:
                assert frames[0][1] == frames[-1][1], ('el bucle no cierra', name, frames)
            out[name]['rotation' if key == 'r' else 'position'] = {
                '%.2f' % t: {'post': list(v), 'lerp_mode': 'catmullrom'} for t, v in frames}
    return {'loop': loop, 'animation_length': length, 'bones': out}


def hold(length, pose, rise=0.35, fall=0.35):
    """Sube a una pose, la mantiene y vuelve. Devuelve los cuadros de un hueso."""
    zero = (0, 0, 0)
    return [(0, zero), (rise, pose), (length - fall, pose), (length, zero)]


def cycle(length, *values):
    """Cuadros repartidos parejo en un bucle; cierra con el primero."""
    step = length / len(values)
    return [(round(i * step, 3), v) for i, v in enumerate(values)] + [(length, values[0])]


def still(length, pose):
    return [(0, pose), (length, pose)]


def walk(length, stride, knee, arm, elbow, bob, sway=0, lean=2, arms=('r', 'l')):
    """Ciclo de marcha: rodillas que se doblan al avanzar, cadera que sube y baja, brazos en oposición."""
    q = length / 4
    t = [0, q, 2 * q, 3 * q, length]

    def seq(values):
        return [(round(a, 3), v) for a, v in zip(t, values)]

    s = stride
    out = {
        'leg_r': seq([(-s, 0, 0), (0, 0, 0), (s, 0, 0), (0, 0, 0), (-s, 0, 0)]),
        'leg_l': seq([(s, 0, 0), (0, 0, 0), (-s, 0, 0), (0, 0, 0), (s, 0, 0)]),
        'shin_r': seq([(6, 0, 0), (8, 0, 0), (18, 0, 0), (knee, 0, 0), (6, 0, 0)]),
        'shin_l': seq([(18, 0, 0), (knee, 0, 0), (6, 0, 0), (8, 0, 0), (18, 0, 0)]),
        'hips': {'p': seq([(0, 0, 0), (0, bob, 0), (0, 0, 0), (0, bob, 0), (0, 0, 0)]),
                 'r': seq([(0, sway, 0), (0, 0, sway / 2), (0, -sway, 0), (0, 0, -sway / 2), (0, sway, 0)])},
        'body': seq([(lean, -sway, 0), (lean + 1, 0, 0), (lean, sway, 0), (lean + 1, 0, 0), (lean, -sway, 0)]),
    }
    for side, sign, out_z in (('r', 1, 4), ('l', -1, -4)):
        if side in arms:
            out['arm_' + side] = seq([(sign * arm, 0, out_z), (0, 0, out_z), (-sign * arm, 0, out_z), (0, 0, out_z),
                                      (sign * arm, 0, out_z)])
            out['forearm_' + side] = seq([(-elbow / 3, 0, 0), (-elbow / 2, 0, 0), (-elbow, 0, 0), (-elbow / 2, 0, 0),
                                          (-elbow / 3, 0, 0)])
    return anim(length, True, **out)


def turn(length, lift, twist):
    """Pasos cortos mientras gira en el lugar."""
    h = length / 2
    return anim(length, True,
                leg_r=[(0, (0, 0, 0)), (h / 2, (-lift, 0, 0)), (h, (0, 0, 0)), (length, (0, 0, 0))],
                shin_r=[(0, (0, 0, 0)), (h / 2, (lift * 1.6, 0, 0)), (h, (0, 0, 0)), (length, (0, 0, 0))],
                leg_l=[(0, (0, 0, 0)), (h, (0, 0, 0)), (h * 1.5, (-lift, 0, 0)), (length, (0, 0, 0))],
                shin_l=[(0, (0, 0, 0)), (h, (0, 0, 0)), (h * 1.5, (lift * 1.6, 0, 0)), (length, (0, 0, 0))],
                chest=[(0, (0, -twist, 0)), (h, (0, twist, 0)), (length, (0, -twist, 0))])


def breathe(length, rise, chest, arm):
    return anim(length, True,
                chest={'p': cycle(length, (0, 0, 0), (0, rise, 0)), 'r': cycle(length, (0, 0, 0), (-chest, 0, 0))},
                head=cycle(length, (0, 0, 0), (chest * 0.7, 0, 0)),
                arm_r=cycle(length, (0, 0, 0), (0, 0, arm)),
                arm_l=cycle(length, (0, 0, 0), (0, 0, -arm)))
