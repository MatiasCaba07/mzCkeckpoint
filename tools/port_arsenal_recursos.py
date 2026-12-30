#!/usr/bin/env python3
"""Convierte a formato 1.21.11 los recursos de armas y equipo del JAR de hahueuh (autorizados por su autor, NoiiLive).
Uso: python3 -I tools/port_arsenal_recursos.py <carpeta del JAR extraido>"""
import json, os, shutil, subprocess, sys

SRC = sys.argv[1]
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources')
A = os.path.join(ROOT, 'assets/mzcheckpoint')
D = os.path.join(ROOT, 'data')
SA = os.path.join(SRC, 'assets/hahueuh')

def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(obj, indent=2, ensure_ascii=False) + '\n')

def copy(a, b):
    os.makedirs(os.path.dirname(b), exist_ok=True); shutil.copy(a, b)

def ref(model):
    return {"type": "minecraft:model", "model": "mzcheckpoint:item/" + model}

def model(name):
    """Copia un modelo de item. Devuelve (id en mano, id de icono o None)."""
    m = json.load(open(f'{SA}/models/item/{name}.json', encoding='utf-8'))
    def conv(part, out):
        part = {k: v for k, v in part.items() if k in ('parent', 'textures', 'display', 'elements', 'texture_size', 'gui_light')}
        part.setdefault('parent', 'minecraft:item/generated')
        if ':' not in part['parent']:
            part['parent'] = 'minecraft:' + part['parent']
        for key, tex in part.get('textures', {}).items():
            if tex.startswith('hahueuh:'):
                t = tex.split(':', 1)[1]
                copy(f'{SA}/textures/{t}.png', f'{A}/textures/{t}.png')
                part['textures'][key] = 'mzcheckpoint:' + t
        write(f'{A}/models/item/{out}.json', part)
    if m.get('loader') == 'neoforge:separate_transforms':
        conv(m['base'], name + '_hand'); conv(m['perspectives']['gui'], name)
        return name + '_hand', name
    m.pop('overrides', None)
    conv(m, name)
    return name, None

def item(name, hand, icon):
    node = ref(hand) if not icon else {"type": "minecraft:select", "property": "minecraft:display_context",
        "cases": [{"when": ["gui", "ground", "fixed"], "model": ref(icon)}], "fallback": ref(hand)}
    write(f'{A}/items/{name}.json', {"model": node})

for n in ('bowel_hunter_kukri', 'bowel_hunter_white_blade', 'bowel_hunter_black_blade', 'spiked_club',
          'subaru_jacket', 'subaru_pants', 'subaru_shoes', 'glintstone', 'salt'):
    item(n, *model(n))

# espada del dragon: envainada/desenvainada x normal/bloqueando
def reid(state):
    node = {}
    parts = {}
    for blocking in (False, True):
        suffix = '_blocking' if blocking else ''
        parts[blocking] = model(f'dragon_sword_reid_{state}{suffix}')
    def pick(i):
        return {"type": "minecraft:condition", "property": "minecraft:using_item",
                "on_true": ref(parts[True][i] or parts[True][0]), "on_false": ref(parts[False][i] or parts[False][0])}
    return {"type": "minecraft:select", "property": "minecraft:display_context",
            "cases": [{"when": ["gui", "ground", "fixed"], "model": ref(parts[False][1] or parts[False][0])}], "fallback": pick(0)}

write(f'{A}/items/dragon_sword_reid.json', {"model": {"type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": 0,
      "on_true": reid('drawn'), "on_false": reid('sheathed')}})

# ropa puesta
subprocess.run([sys.executable, '-I', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'convertir_ropa_subaru.py'),
                f'{SA}/textures/armor/subaru_tracksuit.png'], check=True)
write(f'{A}/equipment/subaru_tracksuit.json', {"layers": {k: [{"texture": "mzcheckpoint:subaru_tracksuit"}] for k in ('humanoid', 'humanoid_leggings')}})

# menas
copy(f'{SA}/textures/block/glintstone_ore.png', f'{A}/textures/block/glintstone_ore.png')
copy(f'{SA}/textures/block/glintstone_deeplsate_ore.png', f'{A}/textures/block/deepslate_glintstone_ore.png')
for n in ('glintstone_ore', 'deepslate_glintstone_ore'):
    write(f'{A}/blockstates/{n}.json', {"variants": {"": {"model": f"mzcheckpoint:block/{n}"}}})
    write(f'{A}/models/block/{n}.json', {"parent": "minecraft:block/cube_all", "textures": {"all": f"mzcheckpoint:block/{n}"}})
    write(f'{A}/items/{n}.json', {"model": {"type": "minecraft:model", "model": f"mzcheckpoint:block/{n}"}})
    loot = open(f'{SRC}/data/hahueuh/loot_table/blocks/{n}.json', encoding='utf-8').read().replace('hahueuh:', 'mzcheckpoint:')
    write(f'{D}/mzcheckpoint/loot_table/blocks/{n}.json', json.loads(loot))
for kind in ('configured_feature', 'placed_feature'):
    raw = open(f'{SRC}/data/hahueuh/worldgen/{kind}/ore_glintstone.json', encoding='utf-8').read().replace('hahueuh:', 'mzcheckpoint:')
    write(f'{D}/mzcheckpoint/worldgen/{kind}/ore_glintstone.json', json.loads(raw))

# recetas
for f in os.listdir(f'{SRC}/data/hahueuh/recipe'):
    if not f.startswith(('salt', 'glintstone')):
        continue
    r = json.loads(open(f'{SRC}/data/hahueuh/recipe/{f}', encoding='utf-8').read().replace('hahueuh:', 'mzcheckpoint:'))
    if isinstance(r.get('ingredient'), dict):
        r['ingredient'] = r['ingredient']['item']
    write(f'{D}/mzcheckpoint/recipe/{f}', r)

def tag(path, *values):
    o = json.load(open(path, encoding='utf-8')) if os.path.exists(path) else {"replace": False, "values": []}
    o['values'] += [v for v in values if v not in o['values']]
    write(path, o)

blades = ['mzcheckpoint:bowel_hunter_' + n for n in ('kukri', 'white_blade', 'black_blade')]
T = f'{D}/minecraft/tags/item'
tag(f'{T}/swords.json', *blades)
for n in ('sharp_weapon', 'fire_aspect', 'weapon', 'durability', 'vanishing'):
    tag(f'{T}/enchantable/{n}.json', 'mzcheckpoint:spiked_club')
tag(f'{T}/enchantable/mace.json', 'mzcheckpoint:spiked_club')
tag(f'{T}/chest_armor.json', 'mzcheckpoint:subaru_jacket')
tag(f'{T}/leg_armor.json', 'mzcheckpoint:subaru_pants')
tag(f'{T}/foot_armor.json', 'mzcheckpoint:subaru_shoes')
ores = ['mzcheckpoint:glintstone_ore', 'mzcheckpoint:deepslate_glintstone_ore']
tag(f'{D}/minecraft/tags/block/mineable/pickaxe.json', *ores)
tag(f'{D}/minecraft/tags/block/needs_iron_tool.json', *ores)
tag(f'{D}/mzcheckpoint/tags/entity_type/dragon_sword_worthy.json', 'mzcheckpoint:leviathan')

# textos
NAMES = {
    'item.mzcheckpoint.bowel_hunter_kukri': ('Kukri de la Cazadora de Entrañas', 'Bowel Hunter Kukri'),
    'item.mzcheckpoint.bowel_hunter_white_blade': ('Hoja blanca de la Cazadora de Entrañas', 'Bowel Hunter White Blade'),
    'item.mzcheckpoint.bowel_hunter_black_blade': ('Hoja negra de la Cazadora de Entrañas', 'Bowel Hunter Black Blade'),
    'item.mzcheckpoint.spiked_club': ('Garrote con púas', 'Spiked Club'),
    'item.mzcheckpoint.subaru_jacket': ('Chaqueta deportiva de Subaru', "Subaru's Track Jacket"),
    'item.mzcheckpoint.subaru_pants': ('Pantalones deportivos de Subaru', "Subaru's Track Pants"),
    'item.mzcheckpoint.subaru_shoes': ('Zapatillas de Subaru', "Subaru's Sneakers"),
    'item.mzcheckpoint.glintstone': ('Piedra centella', 'Glintstone'),
    'item.mzcheckpoint.salt': ('Sal', 'Salt'),
    'block.mzcheckpoint.glintstone_ore': ('Mena de piedra centella', 'Glintstone Ore'),
    'block.mzcheckpoint.deepslate_glintstone_ore': ('Mena de piedra centella de pizarra', 'Deepslate Glintstone Ore'),
    'item.mzcheckpoint.dragon_sword_reid': ('Espada del Dragón Reid', 'Dragon Sword Reid'),
    'item.mzcheckpoint.dragon_sword_reid.lore_1': ('Una espada encantada forjada', 'An enchanted sword forged'),
    'item.mzcheckpoint.dragon_sword_reid.lore_2': ('por un herrero desconocido y bendecida', 'by an unknown smith and blessed'),
    'item.mzcheckpoint.dragon_sword_reid.lore_3': ('por el mismísimo Dios de la Espada.', 'by the Sword God himself.'),
    'message.mzcheckpoint.sword_not_saint': ('La Espada del Dragón solo responde al Santo de la Espada', 'The Dragon Sword only answers the Sword Saint'),
    'message.mzcheckpoint.sword_unworthy': ('La espada se niega a salir: no hay un rival digno', 'The sword refuses: no worthy opponent'),
    'message.mzcheckpoint.sword_can_draw': ('La Espada del Dragón reconoce a tu rival', 'The Dragon Sword acknowledges your opponent'),
    'message.mzcheckpoint.sword_resheath': ('La Espada del Dragón vuelve a su vaina', 'The Dragon Sword returns to its sheath'),
}
for i, lang in enumerate(('es_es', 'en_us')):
    p = f'{A}/lang/{lang}.json'
    raw = open(p, encoding='utf-8').read(); have = json.loads(raw)
    extra = ',\n'.join('  ' + json.dumps(k) + ': ' + json.dumps(v[i], ensure_ascii=False) for k, v in NAMES.items() if k not in have)
    if extra:
        new = raw.rstrip()[:-1].rstrip() + ',\n' + extra + '\n}\n'; json.loads(new)
        open(p, 'w', encoding='utf-8').write(new)
