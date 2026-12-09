#!/usr/bin/env python3
"""Genera modelos, blockstates, items, loot, lang y tags del catalogo del Santuario (Etapa 9).
Uso: python3 tools/art/gen_catalog_resources.py src/main/resources   (idempotente)"""
import json, os, sys
R = sys.argv[1].rstrip('/') + '/'; A = R + 'assets/mzcheckpoint/'
def w(p, d):
    os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'w').write(json.dumps(d, indent=2) + '\n')
# familia -> (textura, nombre_en, nombre_es, id de escalera)
FAM = {'stone': ('sanctuary_stone', 'Sanctuary Stone', 'Piedra del Santuario', 'sanctuary_stone_stairs'),
       'bricks': ('sanctuary_bricks', 'Sanctuary Brick', 'Ladrillo del Santuario', 'sanctuary_bricks_stairs'),
       'mossy': ('sanctuary_mossy_stone', 'Mossy Sanctuary Stone', 'Piedra musgosa del Santuario', 'sanctuary_mossy_stone_stairs'),
       'cracked': ('sanctuary_cracked_stone', 'Cracked Sanctuary Stone', 'Piedra agrietada del Santuario', 'sanctuary_cracked_stone_stairs'),
       'overgrown': ('sanctuary_overgrown_stone', 'Overgrown Sanctuary Stone', 'Piedra cubierta de musgo del Santuario', 'sanctuary_overgrown_stairs')}
names = {}; stairs_ids = []; slab_ids = []; wall_ids = []; all_new = []
def item(b, model=None): w(A + f'items/{b}.json', {"model": {"type": "minecraft:model", "model": model or f"mzcheckpoint:block/{b}"}})
def stairs(st, tex):
    t = f"mzcheckpoint:block/{tex}"
    for suf, par in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
        w(A + f'models/block/{st}{suf}.json', {"parent": f"minecraft:block/{par}", "textures": {"bottom": t, "top": t, "side": t}})
    v = {}
    for f, r in {'east': 0, 'south': 90, 'west': 180, 'north': 270}.items():
        for half in ('bottom', 'top'):
            for shape in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                left = shape.endswith('left')
                add = 0 if shape == 'straight' else ((270 if left else 0) if half == 'bottom' else (0 if left else 90))
                m = f'mzcheckpoint:block/{st}' + ('' if shape == 'straight' else '_' + shape.split('_')[0])
                e = {"model": m, "y": (r + add) % 360, "uvlock": True}
                if half == 'top': e["x"] = 180
                if e["y"] == 0: del e["y"]
                v[f'facing={f},half={half},shape={shape}'] = e
    w(A + f'blockstates/{st}.json', {"variants": v}); item(st)
def slab(sl, tex, full):
    t = f"mzcheckpoint:block/{tex}"
    w(A + f'models/block/{sl}.json', {"parent": "minecraft:block/slab", "textures": {"bottom": t, "top": t, "side": t}})
    w(A + f'models/block/{sl}_top.json', {"parent": "minecraft:block/slab_top", "textures": {"bottom": t, "top": t, "side": t}})
    w(A + f'blockstates/{sl}.json', {"variants": {"type=bottom": {"model": f"mzcheckpoint:block/{sl}"}, "type=top": {"model": f"mzcheckpoint:block/{sl}_top"},
        "type=double": {"model": f"mzcheckpoint:block/{full}"}}}); item(sl)
def wall(wl, tex):
    t = {"wall": f"mzcheckpoint:block/{tex}"}
    for suf, par in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'), ('_side_tall', 'template_wall_side_tall')):
        w(A + f'models/block/{wl}{suf}.json', {"parent": f"minecraft:block/{par}", "textures": t})
    w(A + f'models/block/{wl}_inventory.json', {"parent": "minecraft:block/wall_inventory", "textures": t})
    mp = [{"when": {"up": "true"}, "apply": {"model": f"mzcheckpoint:block/{wl}_post"}}]
    for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for kind, mdl in (('low', '_side'), ('tall', '_side_tall')):
            ap = {"model": f"mzcheckpoint:block/{wl}{mdl}", "uvlock": True}
            if y: ap["y"] = y
            mp.append({"when": {d: kind}, "apply": ap})
    w(A + f'blockstates/{wl}.json', {"multipart": mp}); item(wl, f"mzcheckpoint:block/{wl}_inventory")
for key, (tex, en, es, st) in FAM.items():
    full = tex; base = tex.replace('sanctuary_', '')
    sl = f'sanctuary_{key}_slab' if key == 'overgrown' else st.replace('_stairs', '_slab')
    wl = st.replace('_stairs', '_wall')
    stairs(st, tex); slab(sl, tex, full); wall(wl, tex)
    for b, n_en, n_es in ((st, en + ' Stairs', 'Escaleras de ' + es.lower()), (sl, en + ' Slab', 'Losa de ' + es.lower()), (wl, en + ' Wall', 'Muro de ' + es.lower())):
        names[b] = (n_en, n_es); all_new.append(b)
    stairs_ids.append(st); slab_ids.append(sl); wall_ids.append(wl)
# bloques simples
w(A + 'models/block/sanctuary_cornice.json', {"parent": "minecraft:block/cube_bottom_top", "textures": {"side": "mzcheckpoint:block/sanctuary_cornice", "top": "mzcheckpoint:block/sanctuary_stone", "bottom": "mzcheckpoint:block/sanctuary_stone"}})
w(A + 'models/block/sanctuary_window_grille.json', {"parent": "minecraft:block/cube_all", "textures": {"all": "mzcheckpoint:block/sanctuary_window_grille"}})
w(A + 'models/block/sanctuary_inscription.json', {"parent": "minecraft:block/cube_all", "textures": {"all": "mzcheckpoint:block/sanctuary_inscription"}})
for b, en, es in (('sanctuary_cornice', 'Sanctuary Cornice', 'Moldura del Santuario'), ('sanctuary_window_grille', 'Sanctuary Window Grille', 'Reja de ventana del Santuario'),
                  ('sanctuary_inscription', 'Sanctuary Inscription', 'Inscripcion del Santuario')):
    w(A + f'blockstates/{b}.json', {"variants": {"": {"model": f"mzcheckpoint:block/{b}"}}}); item(b); names[b] = (en, es); all_new.append(b)
# loot (losa doble da 2), lang, tags
for b in all_new:
    ent = {"type": "minecraft:item", "name": f"mzcheckpoint:{b}"}
    pool = {"rolls": 1, "bonus_rolls": 0, "entries": [ent], "conditions": [{"condition": "minecraft:survives_explosion"}]}
    if b in slab_ids:
        ent["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [{"condition": "minecraft:block_state_property", "block": f"mzcheckpoint:{b}", "properties": {"type": "double"}}]},
                            {"function": "minecraft:explosion_decay"}]
    w(R + f'data/mzcheckpoint/loot_table/blocks/{b}.json', {"type": "minecraft:block", "pools": [pool], "random_sequence": f"mzcheckpoint:blocks/{b}"})
for f, i in (('en_us', 0), ('es_es', 1)):
    p = A + f'lang/{f}.json'; d = json.load(open(p))
    for b, n in names.items(): d[f'block.mzcheckpoint.{b}'] = n[i]
    w(p, d)
def tag(path, add):
    p = R + f'data/minecraft/tags/block/{path}.json'
    d = json.load(open(p)) if os.path.exists(p) else {"replace": False, "values": []}
    for v in add:
        if f'mzcheckpoint:{v}' not in d['values']: d['values'].append(f'mzcheckpoint:{v}')
    w(p, d)
tag('mineable/pickaxe', all_new); tag('stairs', stairs_ids); tag('slabs', slab_ids); tag('walls', wall_ids)
print(len(all_new), 'bloques nuevos de catalogo')
