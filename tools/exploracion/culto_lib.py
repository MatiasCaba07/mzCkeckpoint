#!/usr/bin/env python3
"""Biblioteca para generar complejos del Culto de la Bruja como sitios de exploración (JSON de explore/sites).
Cada complejo se define con habitaciones, pasillos y escaleras; el 'tipo' de habitación (dormitorio, arsenal, cárcel, laboratorio, biblioteca, sala de reunión,
cámara ritual, santuario, sala del jefe, almacén, cocina, comedor, patio, torre) coloca el mobiliario sin tapar las puertas. Las comprobaciones de 'verificar()'
reflejan las de SiteDef.validate() y detectan pasillos que atraviesan otras salas, claves fuera de sala, etc. Nada de esto se ejecuta en el juego."""
import json, math, os

FACE = {'n': 'south', 's': 'north', 'w': 'east', 'e': 'west'}   # a block against the wall of that side looks into the room


class Site:
    def __init__(s, id, name, wall, floor, ceil, story, placement=None):
        s.id, s.name, s.wall, s.floor, s.ceil, s.story, s.placement = id, name, wall, floor, ceil, story, placement
        s.rooms = {}; s.order = []; s.links = []; s.doors = []; s.props = []; s.clues = []; s.switches = []; s.secrets = []
        s.events = []; s.features = []; s.creatures = []; s.chests = []; s.rewards = []; s.sequences = []; s.plates = []
        s.used = set(); s.n = 0; s.kinds = []; s.allowed = {}      # allowed[link index] = set of room ids the link may overlap

    # ------------------------------------------------------------------ geometry
    def room(s, id, name, box, kind=None, **opt):
        s.rooms[id] = dict(id=id, name=name, box=list(box), kind=kind, opt=opt, extra=[]); s.order.append(id)
        if kind: s.kinds.append(id)

    def box(s, id): return s.rooms[id]['box']

    def link(s, a, b, box, allow=()):
        s.links.append(dict(a=a, b=b, box=list(box))); s.allowed[len(s.links) - 1] = set([a, b]) | set(allow)

    def gap(s, a, b, x1, y, z1, x2, z2, h=3, allow=()):
        """An opening carved through the wall between two touching rooms."""
        s.link(a, b, [x1, y, z1, x2, y + h - 1, z2], allow)

    def corr(s, a, b, pts, y, w=3, h=3, allow=()):
        """Corridor along a polyline of (x, z) points at floor level y; its ends must lie inside the rooms a and b."""
        hw = w // 2
        for (x0, z0), (x1, z1) in zip(pts, pts[1:]):
            if x0 != x1 and z0 != z1: raise ValueError('segmento diagonal')
            if z0 == z1: box = [min(x0, x1) - hw, y, z0 - hw, max(x0, x1) + hw, y + h - 1, z0 + hw]
            else: box = [x0 - hw, y, min(z0, z1) - hw, x0 + hw, y + h - 1, max(z0, z1) + hw]
            s.link(a, b, box, allow)

    def stair(s, a, b, x, z, axis, sign, n, y0, w=3, allow=()):
        """n steps going down from level y0 (the first step is level y0). axis 'z' or 'x'; sign +1 or -1 = direction of travel. Returns the (x, z) of the cell after the last step."""
        hw = w // 2
        for k in range(n):
            lvl = y0 - k
            if axis == 'z':
                zz = z + sign * k; s.link(a, b, [x - hw, lvl, zz, x + hw, lvl + 2, zz], allow); s.links[-1]['step'] = True
            else:
                xx = x + sign * k; s.link(a, b, [xx, lvl, z - hw, xx, lvl + 2, z + hw], allow); s.links[-1]['step'] = True
        return (x, z + sign * n) if axis == 'z' else (x + sign * n, z)

    def door(s, id, box, block, requires=(), hint='', secret=False, a=None, b=None):
        s.doors.append(dict(id=id, box=list(box), block=block, requires=list(requires), hint=hint, secret=secret, _a=a, _b=b))

    # ------------------------------------------------------------------ cells along the walls
    def _blocked(s, r, x, z):
        b = r['box']
        for L in s.links:
            lb = L['box']
            if lb[4] < b[1] or lb[1] > b[4]: continue
            if lb[0] - 1 <= x <= lb[3] + 1 and lb[2] - 1 <= z <= lb[5] + 1: return True
        for d in s.doors:
            db = d['box']
            if db[0] - 1 <= x <= db[3] + 1 and db[2] - 1 <= z <= db[5] + 1 and db[1] <= b[4] and db[4] >= b[1]: return True
        return False

    def cells(s, id, side):
        b = s.box(id)
        if side == 'n': return [(x, b[2]) for x in range(b[0] + 1, b[3])]
        if side == 's': return [(x, b[5]) for x in range(b[0] + 1, b[3])]
        if side == 'w': return [(b[0], z) for z in range(b[2] + 1, b[5])]
        return [(b[3], z) for z in range(b[2] + 1, b[5])]

    def take(s, id, side, f=0.5, y=None):
        """A free cell of that wall, nearest to the fraction f along it. Returns (x, y, z, facing) or None."""
        r = s.rooms[id]; b = r['box']; y = b[1] if y is None else y
        cs = s.cells(id, side)
        if not cs: return None
        i0 = max(0, min(len(cs) - 1, int(round(f * (len(cs) - 1)))))
        for d in range(len(cs)):
            for i in ((i0 + d, i0 - d) if d else (i0,)):
                if 0 <= i < len(cs):
                    x, z = cs[i]
                    if (x, y, z) in s.used or s._blocked(r, x, z): continue
                    s.used.add((x, y, z)); return (x, y, z, FACE[side])
        return None

    def take_any(s, id, side, f=0.5, y=None):
        """Like take, but tries the other walls when that one is full."""
        for sd in [side] + [x for x in 'nsew' if x != side]:
            t = s.take(id, sd, f, y)
            if t: return t
        return None

    def put(s, id, side, f, block, face=False, y=None):
        t = s.take(id, side, f, y)
        if not t: return None
        x, yy, z, fc = t
        s.props.append(dict(pos=[x, yy, z], block=block + ('@' + fc if face else '')))
        return t

    def prop(s, x, y, z, block, mark=True):
        s.props.append(dict(pos=[x, y, z], block=block))
        if mark: s.used.add((x, y, z))

    def chest(s, id, side, f, tier, y=None):
        t = s.take(id, side, f, y)
        if not t: return None
        x, yy, z, fc = t
        s.chests.append(dict(pos=[x, yy, z], facing=fc, tier=tier)); return t

    def feat(s, op, box, block=''):
        s.features.append(dict(op=op, box=list(box), block=block))

    # ------------------------------------------------------------------ content
    def clue(s, id, room, side, f, block, title, text, kind='document', enc='', y=None):
        t = s.take_any(room, side, f, y)
        if not t: raise ValueError('sin sitio para la pista ' + id)
        x, yy, z, fc = t
        s.clues.append(dict(id=id, pos=[x, yy, z], block=block + ('@' + fc if block.endswith(('lectern',)) else ''), kind=kind, room=room, title=title, text=list(text), encyclopedia=enc))
        return t

    def switch(s, id, room, side, f, requires=(), opens='', hidden=False, hint='', block='minecraft:chiseled_deepslate'):
        t = s.take_any(room, side, f)
        if not t: raise ValueError('sin sitio para el interruptor ' + id)
        s.switches.append(dict(id=id, pos=[t[0], t[1], t[2]], block=block, requires=list(requires), opens=opens, hidden=hidden, hint=hint))
        return t

    def secret(s, id, requires, text, at_least=None, opens='', enc=''):
        s.secrets.append(dict(id=id, requires=list(requires), at_least=at_least or len(requires), text=list(text), encyclopedia=enc, opens=opens))

    def event(s, id, room, when='enter', cooldown=240, requires=(), effects=()):
        s.events.append(dict(id=id, room=room, when=when, requires=list(requires), cooldown_s=cooldown, effects=list(effects)))

    def sound(s, id, vol=0.8, pitch=0.7): return dict(type='sound', id=id, volume=vol, pitch=pitch)
    def say(s, text): return dict(type='actionbar', text=text)
    def whisper(s, text): return dict(type='whisper', text=text)

    def cult(s, room, entity, side, f, act, reason, look=None, y=None, cell=None):
        t = s.take_any(room, side, f, y) if cell is None else (cell[0], cell[1], cell[2], 'south')
        if not t: raise ValueError('sin sitio para un seguidor en ' + room)
        s.n += 1
        c = dict(id='f%d_%s' % (s.n, room), entity=entity, pos=[t[0], t[1], t[2]], room=room, reason=reason, activity=act)
        if look: c['look'] = list(look)
        s.creatures.append(c); return t

    def reward(s, on, text=(), item=None, enc=''):
        r = dict(on=on, text=list(text), encyclopedia=enc)
        if item:
            item = {k: v for k, v in item.items() if k != 'name'}      # canonical Cult documents keep their own title (the text they open is fixed)
            r['item'] = item
        s.rewards.append(r)

    # ------------------------------------------------------------------ furnishing by kind
    def outdoors(s, room_id, *ids):
        """Marks rooms that open to the outside (for the connectivity check only)."""
        s.out = getattr(s, 'out', set()) | {room_id, *ids}

    def furnish(s):
        if s.placement and s.placement.get('entrance'):
            ex, ez = s.placement['entrance']
            for r in s.rooms.values():
                b = r['box']
                if b[0] <= ex <= b[3] and b[2] == ez:
                    for y in range(b[1], b[4] + 1): s.used.update({(ex, y, ez), (ex, y, ez + 1)})
        for id in s.kinds:
            k = s.rooms[id]['kind']
            getattr(s, 'k_' + k)(id, s.rooms[id]['box'], s.rooms[id]['opt'])

    def _center(s, b): return ((b[0] + b[3]) // 2, (b[2] + b[5]) // 2)

    def k_dormitorio(s, id, b, o):
        for side in ('n', 's'):
            cs = s.cells(id, side)
            for i in range(0, len(cs) - 2, 3):
                (x, z), (x2, z2) = cs[i], cs[i + 1]
                if all((cx, b[1], cz) not in s.used and not s._blocked(s.rooms[id], cx, cz) for cx, cz in ((x, z), (x2, z2))):
                    s.prop(x, b[1], z, 'minecraft:gray_carpet'); s.prop(x2, b[1], z2, 'minecraft:red_carpet')
        s.put(id, 'e', 0.3, 'minecraft:barrel'); s.put(id, 'w', 0.7, 'minecraft:barrel')
        s.chest(id, 'e', 0.7, o.get('tier', 1))
        cx, cz = s._center(b); s.prop(cx, b[4], cz, 'minecraft:lantern@hanging')

    def k_arsenal(s, id, b, o):
        cs = s.cells(id, 'n')
        for i, (x, z) in enumerate(cs):
            if i % 2 == 0: s.put(id, 'n', i / max(1, len(cs) - 1), 'minecraft:barrel')
        s.put(id, 'n', 0.15, 'minecraft:grindstone', True); s.put(id, 'n', 0.85, 'minecraft:smithing_table')
        for side in ('s',):
            cs2 = s.cells(id, side)
            for i in range(0, len(cs2), 2):
                t = s.take(id, side, i / max(1, len(cs2) - 1))
                if t: s.prop(t[0], b[1], t[2], 'minecraft:iron_bars', False); s.prop(t[0], b[1] + 1, t[2], 'minecraft:iron_bars', False)
        s.chest(id, 'e', 0.3, 2); s.chest(id, 'w', 0.6, 2)
        cx, cz = s._center(b); s.prop(cx, b[1], cz, 'minecraft:anvil'); s.prop(cx, b[4], cz, 'minecraft:lantern@hanging')

    def k_carcel(s, id, b, o):
        # cells of 3x3 on the north row (and the south row if there is room); iron bars, open in the middle of the front
        W = b[3] - b[0] + 1; D = b[5] - b[2] + 1
        rows = [(b[2], b[2] + 2, b[2] + 3)]
        if D >= 11: rows.append((b[5] - 2, b[5], b[5] - 3))
        n = 0
        for zr0, zr1, zfront in rows:
            x = b[0]
            while x + 2 <= b[3]:
                if not any(s._blocked(s.rooms[id], xx, zfront) for xx in range(x, x + 3)) and not any(s._blocked(s.rooms[id], xx, zz) for xx in range(x, x + 3) for zz in (zr0, zr1)):
                    if x + 4 + 2 <= b[3]: s.feat('fill', [x + 3, b[1], zr0, x + 3, b[1] + 2, zr1], 'minecraft:iron_bars')      # partition with the next cell
                    s.feat('fill', [x, b[1], zfront, x + 2, b[1] + 2, zfront], 'minecraft:iron_bars')
                    s.feat('carve', [x + 1, b[1], zfront, x + 1, b[1] + 1, zfront])                                              # gate left open
                    mx, mz = x + 1, (zr0 + zr1) // 2
                    n += 1
                    if n % 3 == 1: s.prop(mx, b[1], mz, 'minecraft:skeleton_skull'); s.prop(mx - 1, b[1], mz, 'minecraft:cobweb', False)
                    elif n % 3 == 2: s.prop(mx, b[1], mz, 'minecraft:bone_block'); s.prop(mx + 1, b[1], mz, 'minecraft:gray_carpet', False)
                    else: s.prop(mx, b[1], mz, 'minecraft:hay_block')
                    for xx in range(x, x + 4):
                        for zz in range(zr0, zr1 + 2): s.used.add((xx, b[1], zz))
                x += 4
        cx, cz = s._center(b); s.prop(cx, b[4], cz, 'minecraft:soul_lantern@hanging')

    def k_laboratorio(s, id, b, o):
        s.put(id, 'n', 0.1, 'minecraft:brewing_stand'); s.put(id, 'n', 0.3, 'minecraft:cauldron'); s.put(id, 'n', 0.5, 'minecraft:crafting_table')
        s.put(id, 'n', 0.7, 'minecraft:composter'); s.put(id, 'n', 0.9, 'minecraft:brewing_stand')
        cs = s.cells(id, 's')
        for i in range(len(cs)):
            if i % 3 != 2:
                t = s.take(id, 's', i / max(1, len(cs) - 1))
                if t: s.prop(t[0], b[1], t[2], 'minecraft:bookshelf', False); s.prop(t[0], b[1] + 1, t[2], 'minecraft:bookshelf', False)
        s.chest(id, 'e', 0.5, 2)
        cx, cz = s._center(b); s.prop(cx, b[1], cz, 'minecraft:crafting_table'); s.prop(cx + 1, b[1], cz, 'minecraft:red_candle'); s.prop(cx, b[4], cz, 'minecraft:soul_lantern@hanging')

    def k_biblioteca(s, id, b, o):
        for side in ('n', 's'):
            cs = s.cells(id, side)
            for i in range(len(cs)):
                if i % 4 == 3: continue
                t = s.take(id, side, i / max(1, len(cs) - 1))
                if t:
                    s.prop(t[0], b[1], t[2], 'minecraft:bookshelf', False); s.prop(t[0], b[1] + 1, t[2], 'minecraft:bookshelf', False)
                    if b[4] - b[1] >= 3: s.prop(t[0], b[1] + 2, t[2], 'minecraft:bookshelf', False)
        cx, cz = s._center(b)
        for zz in range(b[2] + 3, b[5] - 2, 3):                                                  # free-standing rows with aisles at both ends
            s.feat('fill', [b[0] + 4, b[1], zz, b[3] - 4, b[1] + 1, zz], 'minecraft:bookshelf')
        s.prop(cx, b[4], cz, 'minecraft:lantern@hanging')

    def k_reunion(s, id, b, o):
        cx, cz = s._center(b); half = max(2, (b[3] - b[0]) // 2 - 3)
        s.feat('fill', [cx - half, b[1], cz, cx + half, b[1], cz], 'minecraft:dark_oak_planks')
        for x in range(cx - half, cx + half + 1, 2): s.prop(x, b[1] + 1, cz, 'minecraft:red_candle', False)
        for x in range(cx - half, cx + half + 1):
            s.prop(x, b[1], cz - 1, 'minecraft:spruce_stairs@south', False); s.prop(x, b[1], cz + 1, 'minecraft:spruce_stairs@north', False)
        s.prop(cx - half - 1, b[1], cz, 'minecraft:spruce_stairs@east', False)
        for x in range(cx - half, cx + half + 1): s.used.update({(x, b[1], cz - 1), (x, b[1], cz), (x, b[1], cz + 1)})
        s.put(id, 'n', 0.1, 'minecraft:soul_lantern'); s.put(id, 'n', 0.9, 'minecraft:soul_lantern')

    def k_ritual(s, id, b, o):
        cx, cz = s._center(b); R = max(3, min((b[3] - b[0]), (b[5] - b[2])) // 2 - 2)
        for x in range(cx - R, cx + R + 1):
            for z in range(cz - R, cz + R + 1):
                d = math.hypot(x - cx, z - cz)
                if R - 1.2 <= d <= R: s.feat('fill', [x, b[1] - 1, z, x, b[1] - 1, z], 'minecraft:polished_blackstone')
        s.feat('fill', [cx - 1, b[1] - 1, cz - 1, cx + 1, b[1] - 1, cz + 1], 'minecraft:chiseled_polished_blackstone')
        s.feat('fill', [cx, b[1] - 1, cz - R, cx, b[1] - 1, cz + R], 'minecraft:chiseled_polished_blackstone')
        s.feat('fill', [cx - R, b[1] - 1, cz, cx + R, b[1] - 1, cz], 'minecraft:chiseled_polished_blackstone')
        for i in range(8):
            a = math.pi / 4 * i; s.prop(cx + round((R - 2) * math.cos(a)), b[1], cz + round((R - 2) * math.sin(a)), 'minecraft:red_candle')
        s.prop(cx, b[1], cz, 'minecraft:soul_lantern')
        for sx, sz in ((b[0] + 1, b[2] + 1), (b[3] - 1, b[2] + 1), (b[0] + 1, b[5] - 1), (b[3] - 1, b[5] - 1)):
            if (sx, b[1], sz) not in s.used and not s._blocked(s.rooms[id], sx, sz):
                s.feat('fill', [sx, b[1], sz, sx, b[1] + 2, sz], 'minecraft:deepslate_bricks'); s.prop(sx, b[1] + 3, sz, 'minecraft:soul_lantern'); s.used.add((sx, b[1], sz))

    def k_santuario(s, id, b, o):
        cx, cz = s._center(b)
        s.feat('fill', [cx, b[1], b[2] + 3, cx, b[1], b[5] - 1], 'minecraft:red_carpet')
        for z in range(b[2] + 4, b[5] - 1, 2):
            s.prop(cx - 2, b[1], z, 'minecraft:spruce_stairs@north', False); s.prop(cx + 2, b[1], z, 'minecraft:spruce_stairs@north', False)
            s.prop(cx - 3, b[1], z, 'minecraft:spruce_stairs@north', False); s.prop(cx + 3, b[1], z, 'minecraft:spruce_stairs@north', False)
        s.feat('fill', [cx - 1, b[1], b[2] + 1, cx + 1, b[1], b[2] + 1], 'minecraft:polished_blackstone_slab')
        s.prop(cx, b[1] + 1, b[2] + 1, 'minecraft:red_candle'); s.prop(cx - 1, b[1] + 1, b[2] + 1, 'minecraft:soul_lantern'); s.prop(cx + 1, b[1] + 1, b[2] + 1, 'minecraft:soul_lantern')
        for z in range(b[2] + 2, b[5], 4):
            s.put(id, 'w', (z - b[2]) / max(1, b[5] - b[2]), 'minecraft:red_candle'); s.put(id, 'e', (z - b[2]) / max(1, b[5] - b[2]), 'minecraft:red_candle')

    def k_jefe(s, id, b, o):
        cx, cz = s._center(b)
        s.feat('fill', [cx - 3, b[1], b[2] + 1, cx + 3, b[1], b[2] + 3], 'minecraft:deepslate_brick_slab')       # dais
        s.prop(cx, b[1] + 1, b[2] + 2, 'minecraft:dark_oak_stairs@south')
        s.feat('fill', [cx, b[1], b[2] + 4, cx, b[1], b[5] - 1], 'minecraft:red_carpet')
        for z in range(b[2] + 6, b[5] - 2, 5):
            for x in (b[0] + 3, b[3] - 3):
                s.feat('fill', [x, b[1], z, x, b[4], z], 'minecraft:deepslate_bricks'); s.prop(x + (1 if x < cx else -1), b[4], z, 'minecraft:soul_lantern@hanging')
        for x in (cx - 3, cx + 3): s.prop(x, b[1], b[2] + 1, 'minecraft:red_banner')
        s.chest(id, 'n', 0.12, 3); s.chest(id, 'n', 0.88, 3)

    def k_almacen(s, id, b, o):
        for side, tf in (('n', 0.05), ('s', 0.05)):
            cs = s.cells(id, side)
            for i in range(0, len(cs), 2): s.put(id, side, i / max(1, len(cs) - 1), 'minecraft:barrel')
        s.chest(id, 'e', 0.5, o.get('tier', 1)); s.chest(id, 'w', 0.5, 1)
        cx, cz = s._center(b); s.prop(cx, b[4], cz, 'minecraft:lantern@hanging')

    def k_cocina(s, id, b, o):
        s.put(id, 'n', 0.1, 'minecraft:smoker', True); s.put(id, 'n', 0.3, 'minecraft:furnace', True); s.put(id, 'n', 0.5, 'minecraft:cauldron'); s.put(id, 'n', 0.8, 'minecraft:barrel')
        s.put(id, 's', 0.2, 'minecraft:hay_block'); s.put(id, 's', 0.5, 'minecraft:barrel'); s.put(id, 's', 0.8, 'minecraft:hay_block')
        s.chest(id, 'e', 0.5, 1)
        cx, cz = s._center(b); s.prop(cx, b[1], cz, 'minecraft:spruce_planks'); s.prop(cx, b[1] + 1, cz, 'minecraft:red_candle'); s.prop(cx, b[4], cz, 'minecraft:lantern@hanging')

    def k_comedor(s, id, b, o):
        cx, cz = s._center(b); half = max(2, (b[3] - b[0]) // 2 - 2)
        for dz in (-3, 3):
            if b[2] + 1 < cz + dz < b[5] - 1:
                s.feat('fill', [cx - half, b[1], cz + dz, cx + half, b[1], cz + dz], 'minecraft:spruce_planks')
                for x in range(cx - half, cx + half + 1, 3): s.prop(x, b[1] + 1, cz + dz, 'minecraft:red_candle', False)
                for x in range(cx - half, cx + half + 1):
                    s.prop(x, b[1], cz + dz - 1, 'minecraft:spruce_stairs@south', False); s.prop(x, b[1], cz + dz + 1, 'minecraft:spruce_stairs@north', False)
        s.put(id, 'n', 0.5, 'minecraft:barrel')
        s.prop(cx, b[4], cz, 'minecraft:lantern@hanging')

    def covered(s, x, y, z):
        for L in s.links:
            lb = L['box']
            if lb[0] <= x <= lb[3] and lb[1] <= y <= lb[4] and lb[2] <= z <= lb[5]: return True
        for D in s.doors:
            db = D['box']
            if db[0] <= x <= db[3] and db[1] <= y <= db[4] and db[2] <= z <= db[5]: return True
        return False

    def k_patio(s, id, b, o):
        for z in range(b[2], b[5] + 1):                                                    # ground inlay, leaving stairwells and passages open
            x = b[0]
            while x <= b[3]:
                if s.covered(x, b[1] - 1, z): x += 1; continue
                x2 = x
                while x2 + 1 <= b[3] and not s.covered(x2 + 1, b[1] - 1, z): x2 += 1
                s.feat('fill', [x, b[1] - 1, z, x2, b[1] - 1, z], o.get('ground', 'minecraft:gravel')); x = x2 + 1
        s.feat('carve', [b[0], b[4] + 1, b[2], b[3], b[4] + 1, b[5]])                     # open to the sky: the ceiling layer is removed
        for sx, sz in ((b[0] + 1, b[2] + 1), (b[3] - 1, b[2] + 1), (b[0] + 1, b[5] - 1), (b[3] - 1, b[5] - 1)):
            if not s._blocked(s.rooms[id], sx, sz):
                s.prop(sx, b[1], sz, 'minecraft:spruce_fence'); s.prop(sx, b[1] + 1, sz, 'minecraft:spruce_fence'); s.prop(sx, b[1] + 2, sz, 'minecraft:lantern')
        if o.get('dummies', True):
            for f in (0.3, 0.7):
                t = s.take(id, 's', f)
                if t: s.prop(t[0], b[1], t[2], 'minecraft:hay_block', False); s.prop(t[0], b[1] + 1, t[2], 'minecraft:carved_pumpkin', False)
        s.put(id, 'e', 0.5, 'minecraft:barrel'); s.put(id, 'w', 0.5, 'minecraft:barrel'); s.put(id, 'n', 0.5, 'minecraft:hay_block')

    def k_torre(s, id, b, o):
        cx = (b[0] + b[3]) // 2; top = o.get('platform', b[4] - 3)
        for y in range(b[1], b[1] + top + 1): s.prop(cx, y, b[2], 'minecraft:ladder@south', False)
        s.used.add((cx, b[1], b[2]))
        s.feat('fill', [b[0], b[1] + top, b[2], b[3], b[1] + top, b[5]], 'minecraft:spruce_planks')
        s.feat('carve', [cx, b[1] + top, b[2], cx, b[1] + top, b[2] + 1])                 # trapdoor hole for the ladder
        for side in (b[0] - 1, b[3] + 1):                                                  # arrow slits in the walls at platform height
            s.feat('carve', [side, b[1] + top + 2, (b[2] + b[5]) // 2, side, b[1] + top + 2, (b[2] + b[5]) // 2])
        s.feat('carve', [cx + 2, b[1] + top + 2, b[5] + 1, cx + 2, b[1] + top + 2, b[5] + 1])
        s.prop(b[3] - 1, b[1] + top + 1, b[5] - 1, 'minecraft:lantern')

    def k_nada(s, id, b, o): pass

    # ------------------------------------------------------------------ output + checks
    def extent(s):
        boxes = [r['box'] for r in s.rooms.values()] + [L['box'] for L in s.links] + [d['box'] for d in s.doors]
        return [min(b[0] for b in boxes) - 1, min(b[1] for b in boxes) - 1, min(b[2] for b in boxes) - 1, max(b[3] for b in boxes) + 1, max(b[4] for b in boxes) + 1, max(b[5] for b in boxes) + 1]

    def room_at(s, x, y, z):
        for r in s.rooms.values():
            b = r['box']
            if b[0] <= x <= b[3] and b[1] <= y <= b[4] and b[2] <= z <= b[5]: return r['id']
        return None

    def verificar(s):
        e = []
        ids = set(s.rooms)
        for i, L in enumerate(s.links):
            lb = L['box']; ex = [lb[0] - 1, lb[1] - 1, lb[2] - 1, lb[3] + 1, lb[4] + 1, lb[5] + 1]
            for r in s.rooms.values():
                if r['id'] in s.allowed.get(i, ()): continue
                b = r['box']
                if not (ex[3] < b[0] or ex[0] > b[3] or ex[4] < b[1] or ex[1] > b[4] or ex[5] < b[2] or ex[2] > b[5]):
                    e.append('enlace %d (%s->%s) %s toca la sala %s' % (i, L['a'], L['b'], lb, r['id']))
        for i, L in enumerate(s.links):
            if not L.get('step'): continue
            lb = L['box']; fy = lb[1] - 1
            for r in s.rooms.values():
                b = r['box']
                if b[1] <= fy <= b[4] and not (lb[3] < b[0] or lb[0] > b[3] or lb[5] < b[2] or lb[2] > b[5]):
                    e.append('el peldaño %s del enlace %d tiene el suelo dentro de la sala %s (la escalera se rompería)' % (lb, i, r['id']))
        rs = list(s.rooms.values())
        for i in range(len(rs)):                                                          # rooms must keep a wall between them (touching interiors merge)
            for j in range(i + 1, len(rs)):
                a, b = rs[i]['box'], rs[j]['box']
                if not (a[3] + 1 < b[0] or b[3] + 1 < a[0] or a[4] + 1 < b[1] or b[4] + 1 < a[1] or a[5] + 1 < b[2] or b[5] + 1 < a[2]):
                    e.append('salas pegadas sin pared: %s y %s' % (rs[i]['id'], rs[j]['id']))
        for c in s.clues:
            if s.room_at(*c['pos']) != c['room']: e.append('pista fuera de su sala: ' + c['id'])
        for c in s.creatures:
            if s.room_at(*c['pos']) != c['room']: e.append('criatura fuera de su sala: ' + c['id'])
        for c in s.chests:
            if not s.room_at(*c['pos']): e.append('cofre fuera de sala %s' % c['pos'])
        for p in s.props:
            if s.room_at(*p['pos']) is None and not any(b['box'][0] <= p['pos'][0] <= b['box'][3] and b['box'][1] <= p['pos'][1] <= b['box'][4] + 1 for b in [dict(box=r['box']) for r in rs]):
                pass
        cl = {c['id'] for c in s.clues}
        for x in s.secrets:
            if len(x['requires']) < 2: e.append('secreto con menos de 2 pistas ' + x['id'])
            for q in x['requires']:
                if q.startswith('clue:') and q[5:] not in cl: e.append('pista inexistente %s en %s' % (q, x['id']))
        dids = {d['id'] for d in s.doors}
        for w in s.switches:
            if w['opens'] and w['opens'] not in dids: e.append('interruptor abre puerta inexistente ' + w['id'])
        for x in s.secrets:
            if x['opens'] and x['opens'] not in dids: e.append('secreto abre puerta inexistente ' + x['id'])
        for q in s.sequences:
            if q['opens'] not in dids: e.append('secuencia abre puerta inexistente')
        for L in s.links:
            if L['a'] not in ids or L['b'] not in ids: e.append('enlace a sala inexistente %s %s' % (L['a'], L['b']))
        ex = s.extent(); vol = (ex[3] - ex[0] + 1) * (ex[4] - ex[1] + 1) * (ex[5] - ex[2] + 1)
        if vol > 600000: e.append('volumen %d > 600000' % vol)
        if s.placement and s.placement.get('entrance'):
            en = s.placement['entrance']
            if not any(r['box'][0] <= en[0] <= r['box'][3] and r['box'][2] == en[1] for r in rs): e.append('entrada fuera de la fila norte de una sala')
        for f in s.features:
            b = f['box']
            if b[0] < ex[0] or b[1] < ex[1] or b[2] < ex[2] or b[3] > ex[3] or b[4] > ex[4] or b[5] > ex[5]: e.append('feature fuera del volumen ' + str(b))
        # connectivity of the room graph (links + doors count as connections)
        adj = {i: set() for i in ids}
        for L in s.links: adj[L['a']].add(L['b']); adj[L['b']].add(L['a'])
        for D in s.doors:
            if D['_a'] and D['_b']: adj[D['_a']].add(D['_b']); adj[D['_b']].add(D['_a'])
        seen = set(); st = [s.order[0]]
        while st:
            n = st.pop()
            if n in seen: continue
            seen.add(n); st.extend(adj[n] - seen)
        if seen != ids: e.append('salas sin conexión: ' + ', '.join(sorted(ids - seen)))
        return e

    def to_json(s):
        d = dict(id=s.id, name=s.name, origin='original', story=s.story, palette=dict(wall=s.wall, floor=s.floor, ceiling=s.ceil))
        d['rooms'] = [dict(id=r['id'], name=r['name'], floor=0 if r['box'][1] >= -1 else (1 if r['box'][1] >= -12 else 2), box=r['box']) for r in s.rooms.values()]
        d['links'] = s.links    # 'step' stays: planos.py draws the stairs with it, SiteDef ignores it
        d['doors'] = [{k: v for k, v in x.items() if not k.startswith('_')} for x in s.doors]; d['props'] = s.props; d['clues'] = s.clues; d['switches'] = s.switches; d['plates'] = s.plates
        d['sequences'] = s.sequences; d['secrets'] = s.secrets; d['events'] = s.events; d['features'] = s.features
        d['creatures'] = s.creatures; d['chests'] = s.chests; d['rewards'] = s.rewards
        if s.placement: d['placement'] = s.placement
        return d

    def write(s, folder):
        os.makedirs(folder, exist_ok=True)
        json.dump(s.to_json(), open(os.path.join(folder, s.id + '.json'), 'w'), ensure_ascii=False, indent=1)
