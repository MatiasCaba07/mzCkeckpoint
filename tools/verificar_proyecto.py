#!/usr/bin/env python3
"""Static project checks that need no Minecraft: resources, identifiers, entrypoints, mixins, brace balance.
Usage: python3 tools/verificar_proyecto.py [project_root]"""
import json, os, re, sys
root = sys.argv[1] if len(sys.argv) > 1 else '.'
ok = fail = 0
def check(c, m):
    global ok, fail
    if c: ok += 1
    else: fail += 1; print('FALLO:', m)
res = os.path.join(root, 'src/main/resources')
java = os.path.join(root, 'src/main/java')
javas = [java, os.path.join(root, 'src/client/java')]
fm = json.load(open(os.path.join(res, 'fabric.mod.json')))
check(fm['id'] == 'mzcheckpoint', 'id del mod')
def cls(n): return os.path.isfile(os.path.join(res, n.replace('.', '/') + '.class')) or any(os.path.isfile(os.path.join(j, n.replace('.', '/') + '.java')) for j in javas)
for k, v in fm.get('entrypoints', {}).items():
    for e in v:
        n = e if isinstance(e, str) else e['value']
        check(cls(n.split('::')[0]), f'entrypoint {k}: {n} existe')
for f in os.listdir(res):
    if f.endswith('.mixins.json'):
        m = json.load(open(os.path.join(res, f)))
        pk = m['package']
        for sec in ('mixins', 'client', 'server'):
            for n in m.get(sec, []): check(cls(pk + '.' + n), f'mixin {pk}.{n} existe')
assets = os.path.join(res, 'assets/mzcheckpoint')
sj = json.load(open(os.path.join(assets, 'sounds.json')))
for ev, d in sj.items():
    for s in d['sounds']:
        n = s if isinstance(s, str) else s['name']
        check(os.path.isfile(os.path.join(assets, 'sounds', n.split(':')[-1] + '.ogg')), f'sonido {ev} -> {n}.ogg existe')
for ev in sj: check(re.fullmatch(r'[a-z0-9_./-]+', ev), f'id de sonido valido {ev}')
lang = {l: json.load(open(os.path.join(assets, 'lang', l + '.json'))) for l in ('en_us', 'es_es')}
check(set(lang['en_us']) == set(lang['es_es']), 'en_us y es_es tienen las mismas claves: faltan ' + str(set(lang['en_us']) ^ set(lang['es_es']))[:200])
for dp, _, fs in os.walk(assets):
    for f in fs:
        if f.endswith('.json'):
            try: json.load(open(os.path.join(dp, f)))
            except Exception as e: check(False, f'json invalido {f}: {e}')
# braces balance (rough, ignoring strings/comments)
for dp, _, fs in (x for j in javas for x in os.walk(j)):
    for f in fs:
        if f.endswith('.java'):
            t = open(os.path.join(dp, f), encoding='utf8').read()
            t = re.sub(r'//[^\n]*|/\*.*?\*/|"(\\.|[^"\\\n])*"|\'(\\.|[^\'\\\n])*\'', '', t, flags=re.S)
            check(t.count('{') == t.count('}') and t.count('(') == t.count(')'), f'llaves/parentesis balanceados en {f}')
# ---- cinematicas de la Ballena Blanca: cada constante de WhaleSounds registra su evento, existe en sounds.json y su OGG; cada evento usado existe
ws = open(os.path.join(java_root, 'leviathan/WhaleSounds.java'), encoding='utf8').read() if 'java_root' in globals() else None
if ws is None:
    for j in javas:
        q = os.path.join(j, 'com/mzcheckpoint/leviathan/WhaleSounds.java')
        if os.path.isfile(q): ws = open(q, encoding='utf8').read()
check(ws is not None, 'WhaleSounds.java existe')
if ws:
    ids = re.findall(r'(\w+) = reg\("(whale\.[a-z0-9_.]+)"\)', ws)
    check(len(ids) >= 18, f'WhaleSounds registra {len(ids)} eventos (>=18)')
    for const, ev in ids:
        check(ev in sj, f'sounds.json tiene {ev}')
        check(re.search(r'\b' + const + r'\b', ws.split('public static SoundEvent')[1].split(';')[0]) is not None, f'constante {const} declarada')
    used = set()
    for j in javas:
        for dp, _, fs in os.walk(j):
            for f in fs:
                if f.endswith('.java'):
                    used |= set(re.findall(r'WhaleSounds\.([A-Z0-9_]+)', open(os.path.join(dp, f), encoding='utf8').read()))
    declared = {c for c, _ in ids}
    check(used <= declared, 'todo WhaleSounds.X usado esta declarado: ' + str(used - declared))
    check(declared <= used, 'todo sonido declarado se usa en alguna escena (no hay sonidos huerfanos): ' + str(declared - used))
fm = open(os.path.join(res, 'fabric.mod.json'), encoding='utf8').read()
for c in ('com.mzcheckpoint.leviathan.WhaleScenes', 'com.mzcheckpoint.client.cinematic.SceneClient'): check(c in fm, f'fabric.mod.json registra {c}')
print(f'verificar_proyecto: {ok} correctas, {fail} fallos'); sys.exit(1 if fail else 0)
