#!/usr/bin/env python3
"""Genera los complejos del Culto (sitios de exploración). Uso, desde data/mzcheckpoint/explore:  python3 <ruta>/tools/exploracion/culto_complejos.py"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import culto_sitios_1
MODS = [culto_sitios_1]
try:
    import culto_sitios_2; MODS.append(culto_sitios_2)
    import culto_sitios_3; MODS.append(culto_sitios_3)
except ImportError:
    pass
ids = []; bad = 0
for m in MODS:
    for fn in [getattr(m, n) for n in getattr(m, 'SITIOS', ['atalaya', 'peaje'])]:
        s = fn(); err = s.verificar()
        ex = s.extent(); print('%s: %dx%dx%d  salas %d  pistas %d  seguidores %d  cofres %d  %s' % (s.id, ex[3] - ex[0] + 1, ex[5] - ex[2] + 1, ex[4] - ex[1] + 1, len(s.rooms), len(s.clues), len(s.creatures), len(s.chests), 'OK' if not err else 'ERRORES'))
        for e in err: print('   -', e)
        bad += len(err)
        if not err:
            enc = 'history/' + s.id          # entrada de enciclopedia del sitio (EncyclopediaCatalog/Sheets)
            if s.clues and not s.clues[0].get('encyclopedia'): s.clues[0]['encyclopedia'] = enc
            for r in s.rewards:
                if not r.get('encyclopedia'): r['encyclopedia'] = enc
            s.write('sites'); ids.append(s.id)
if bad: sys.exit(1)
idx = json.load(open('index.json'))
for i in ids:
    if i not in idx['sites']: idx['sites'].append(i)
json.dump(idx, open('index.json', 'w'), indent=1)
