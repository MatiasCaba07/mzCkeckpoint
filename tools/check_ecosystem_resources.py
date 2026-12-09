#!/usr/bin/env python3
"""Comprueba que cada bloque registrado en EcoBlocks tenga blockstate, modelo, item, loot table, nombres (en/es) y texturas 32x32 RGB. Uso: python3 tools/check_ecosystem_resources.py"""
import json, os, re, sys
R = 'src/main/resources'
src = open('src/main/java/com/mzcheckpoint/ecosystem/EcoBlocks.java', encoding='utf-8').read()
names = re.findall(r'= reg\("(\w+)"', src)
bad = 0
def need(path):
    global bad
    if not os.path.exists(path): print('FALTA', path); bad += 1; return False
    return True
tex = set()
for n in names:
    for f in (f'assets/mzcheckpoint/blockstates/{n}.json', f'assets/mzcheckpoint/models/block/{n}.json', f'assets/mzcheckpoint/items/{n}.json', f'data/mzcheckpoint/loot_table/blocks/{n}.json'):
        need(f'{R}/{f}')
    bs = json.load(open(f'{R}/assets/mzcheckpoint/blockstates/{n}.json'))
    for v in bs['variants'].values():
        if not need(f"{R}/assets/mzcheckpoint/models/block/{v['model'].split(':')[1].split('/')[-1]}.json"): pass
    for t in json.load(open(f'{R}/assets/mzcheckpoint/models/block/{n}.json'))['textures'].values(): tex.add(t.split(':')[1])
    for lang in ('en_us', 'es_es'):
        if f'block.mzcheckpoint.{n}' not in json.load(open(f'{R}/assets/mzcheckpoint/lang/{lang}.json', encoding='utf-8')): print('FALTA lang', n, lang); bad += 1
from PIL import Image
for t in sorted(tex):
    p = f'{R}/assets/mzcheckpoint/textures/{t}.png'
    if need(p):
        im = Image.open(p)
        if im.size != (32, 32) or im.mode != 'RGB': print('TEXTURA MAL', t, im.size, im.mode); bad += 1
tags = {}
for t in ('logs', 'mineable/axe', 'mineable/shovel', 'mineable/pickaxe', 'mineable/hoe'):
    p = f'{R}/data/minecraft/tags/block/{t}.json'
    if need(p): tags[t] = json.load(open(p))['values']
if 'mzcheckpoint:clawed_log' not in tags.get('logs', []): print('clawed_log no esta en el tag logs'); bad += 1
print(len(names), 'bloques,', len(tex), 'texturas referenciadas,', bad, 'problemas')
sys.exit(1 if bad else 0)
