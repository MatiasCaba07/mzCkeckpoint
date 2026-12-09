import json,collections
exec(open('export.py').read().split("def signtext")[0])
D=json.load(open(S+'/manifest_raw.json'));P=S+'/proj/ZeroCheckpoint'
INFO={
'mathers':('Territorio de Mathers','Mansión Roswaal, jardines, aldea de Arlam, cabañas de Amrod, pasadizo secreto, caminos y bosque','Ninguna','Pieza continua; colocar entera para no cortar caminos ni jardines.'),
'sanctuary_village_tomb':('Santuario: aldea y tumba','Aldea, tumba/mausoleo, caminos y bosque','Sistemas Sanctuary del mod usan coordenadas del mapa base','Colinda al sur con Mathers (z -976/-975).'),
'sanctuary_snow_forest':('Santuario: bosque nevado','Bosque nevado del techo del Nether (y 128-178)','Batalla del Gran Conejo (futura)','En el origen está en el techo del Nether: falta decidir dimensión de destino.'),
'petelgeuse_temple':('Templo de Petelgeuse (único)','Templo, acantilado, cuevas y entorno','Ninguna','Requiere terreno alto/acantilado; la pieza trae el suyo.'),
'royal_capital':('Capital Real','Palacio, ciudad amurallada, arrabales (incl. taberna de Rom), puesto de appas, coliseo con sótano y ascensor, torre de vigilancia, granjas, molinos, establos, caminos','Ninguna','Una sola región; no separar. Colinda con Mathers.'),
'great_tree':('Gran Árbol (Flugel)','Árbol, raíces, antorchas, carteles de autor y terreno','MapTree/great_tree.bin usan coordenadas del mapa base','Estatua de la Ballena Blanca eliminada; el jefe no se tocó.'),
'augria_tower_ice':('Atalaya de Pléyades y escudo de hielo','Torre, sistema de cuevas, rampa, escudo de hielo, terreno','Salas remotas (pruebas futuras)','Sin Mediocaballo ni Gran Gusano.'),
'augria_capital':('Capital de las Dunas de Augria','Ciudad y terreno','Ninguna',''),
'augria_room_meadow':('Pléyades: sala pradera','Sala remota completa','Prueba futura; teletransporte original eliminado','Estancia aislada; colocar en zona reservada.'),
'augria_room_tunnel':('Pléyades: túnel luminoso','Túnel remoto completo','Prueba futura; teletransporte original eliminado','Estancia aislada; colocar en zona reservada.'),
'port_bloodsand':('Puerto Bloodsand','Puerto y terreno','Ninguna','Requiere costa/agua.'),
'elven_lake_city':('Ciudad élfica del lago','Ciudad, lago y conexiones','Ninguna','Requiere lago; la pieza trae el suyo.'),
'augria_roads':('Caminos del desierto','Franjas de ±6 bloques sobre los caminos detectados','augria_tower_ice, augria_capital','Selección automática: revisar continuidad en juego.'),
}
anchor=[s for s in D['structures'] if s['name']=='mathers'][0]['origin_source']
out=[]
for s in D['structures']:
    n=s['name'];dim='DIM-1/' if s['dimension_source']=='the_nether' else ''
    bio=collections.Counter()
    for pc in s['pieces']:
        x=s['origin_source'][0]+pc['offset'][0]+pc['size'][0]//2;z=s['origin_source'][2]+pc['offset'][2]+pc['size'][2]//2
        ch=chunk(dim,'region',x>>4,z>>4)
        if ch:
            for sec in ch['sections'][1][1]:
                if sec['Y'][1]==4 and 'biomes' in sec:
                    for b in sec['biomes'][1]['palette'][1][1]: bio[b[10:]]+=1
    removed=s.pop('removed');spec=s.pop('special_blocks')
    t=INFO[n]
    rel=None
    if not dim and not n.startswith('augria_room'): rel=[a-b for a,b in zip(s['origin_source'],anchor)]
    out.append(dict(nombre=t[0],id=n,region=s['region'],dimensiones_xyz=s['size'],punto_origen_en_mapa_original=s['origin_source'],dimension_original=s['dimension_source'],
        posicion_relativa_a_mathers=rel,bioma_terreno_esperado=[b for b,_ in bio.most_common(6)],bloques_especiales=spec,
        entidades_conservadas=s['entities_kept'],entidades_encontradas_no_exportadas=s['entities_excluded'],mecanismos_y_elementos_eliminados=removed,
        elementos_conservados=t[1],dependencias=t[2],observaciones=t[3],piezas=s['pieces']))
json.dump(dict(data_version=3465,nota='offset = [x,y,z] de cada pieza respecto al origen de su estructura. Aire por encima de cada columna omitido.',
    carteles_vaciados_coords=D['signs_cleared'],estructuras=out),open(P+'/ESTRUCTURAS_MANIFEST.json','w'),ensure_ascii=False,separators=(',',':'))
rows='\n'.join(f"| `{o['id']}` | {o['region']} | {'×'.join(map(str,o['dimensiones_xyz']))} | {', '.join(map(str,o['punto_origen_en_mapa_original']))} | {len(o['piezas'])} |" for o in out)
clean='\n'.join(f"| `{o['id']}` | "+('; '.join(f'{k}: {v}' for k,v in o['mecanismos_y_elementos_eliminados'].items()) or 'nada')+' |' for o in out)
ent=collections.Counter();drop=collections.Counter();sp=collections.Counter()
for o in out:
    ent.update(o['entidades_conservadas']);drop.update(o['entidades_encontradas_no_exportadas']);sp.update(o['bloques_especiales'])
fmt=lambda c:', '.join(f'{k} {v}' for k,v in c.most_common())
c=json.load(open(S+'/check.json'))
md=f"""# Estructuras de REZERO MAP en ZeroCheckpoint

Origen: `REZERO MAP` (commit f0692f8, 1.20.1, DataVersion 3465), solo lectura. Detalle por estructura y pieza: `ESTRUCTURAS_MANIFEST.json`.

## Exportado
{len(out)} estructuras, {c['pieces']} piezas de hasta 48×48, {c['blocks']:,} posiciones. En `src/main/resources/data/mzcheckpoint/structure/<región>/<estructura>/`.

| Estructura | Región | X×Y×Z | Origen en el mapa | Piezas |
|---|---|---|---|---|
{rows}

## Conservado / excluido (sobre las 35 entradas del inventario)
- Conservadas (23): 1-10, 12-17, 20-22, 28, 33-35.
- Excluidas por pedido (4): 11 Gran Gusano, 30 mansión nevada y bestia, 31 ciudad moderna, 32 campo del té. Además se quitaron las estatuas del Mediocaballo y de la Ballena Blanca.
- No seleccionadas (7): 18 cresta oeste, 19 ruina del ermitaño, 23 Smials, 24 The Oasis, 25 Torre de Nissus, 26 Darkest Dawn, 27 construcción menor del sur.
- 29 plataforma de teletransporte: sus bloques quedan dentro del palacio; sin comandos.
- La "Casa del botín de Rom" no se identificó con certeza; los arrabales van completos.
- La entrada 6 del inventario es la tumba del Santuario, no un segundo templo: solo se exporta un templo de Petelgeuse.

## Limpieza
| Estructura | Bloques eliminados o modificados |
|---|---|
{clean}

Las cifras de estatuas incluyen bloques sobre el terreno que quedan fuera de las piezas. Un bloque de comandos rodeado de ≥3 bloques macizos se rellena con el material vecino; si no, queda aire. En los carteles vaciados se conserva el bloque.

Conservado a propósito (revisar si molesta): redstone decorativa y del ascensor del coliseo, portales decorativos de ciudades, cofres con contenido, libros, spawners, barreras, bloques de luz, créditos de autores, montón de huesos bajo la torre (se consideró escenografía).

- Bloques especiales / entidades de bloque: {fmt(sp)}
- Entidades conservadas: {fmt(ent)}
- Entidades no exportadas: {fmt(drop)}
- Tablas de botín referenciadas: solo vanilla (`chests/simple_dungeon`, `chests/jungle_temple`).

## Uso y generación futura (NO implementada)
Las plantillas se cargan solas; no hace falta código. Prueba manual en un mundo de prueba:
`/place template mzcheckpoint:territory_mathers/mathers/p00_00 <x y z>` (cada pieza en origen + `offset`).

Para generarlas más adelante:
1. Un colocador propio que lea el manifiesto y ponga las piezas por lotes (varios ticks). Una región entera es demasiado grande para jigsaw.
2. Mantener `posicion_relativa_a_mathers` en las regiones del Overworld.
3. Antes de colocar, despejar por encima de cada columna (el aire superior no está en las piezas).
4. Rechazar zonas con construcciones de jugadores, Santuario o áreas protegidas, y chunks ya generados.
5. Guardar en estado persistente qué piezas ya se pusieron.
6. La generación retroactiva debe ser una tarea aparte y confirmada.

## Pendientes y límites
- **No compilado:** `maven.fabricmc.net` y Mojang responden 403 desde este entorno. No se cambió código Java.
- **No probado en Minecraft.** La conversión 3465 → 1.21.11 la hace el juego al cargar y está sin verificar.
- Las piezas no guardan biomas (el manifiesto lista los de origen).
- El mod tiene coordenadas fijas del mapa base (árbol, Santuario, zonas): si las estructuras se colocan en otro sitio, habrá que parametrizarlas.
- Bordes: unos pocos bloques artificiales quedan justo fuera (≤9 por estructura) y 12 bajo el suelo de la capital.
- Falta una revisión visual en juego de cortes de terreno, caminos del desierto y posibles estatuas de animales pequeñas no detectadas.
- Falta decidir la dimensión del bosque nevado y de las salas remotas.
- El jar crece unos 75 MB.
- El mapa es de terceros: confirmar permiso de los autores antes de distribuir.

## Verificación realizada
Relectura de las {c['pieces']} piezas (tamaño, posiciones únicas y dentro de rango), cero bloques de comandos, sin `clickEvent` ni correos, comparación bloque a bloque con el original (las únicas diferencias son las de la limpieza) y vistas del árbol y la zona del gusano.
"""
open(P+'/ESTRUCTURAS_REZERO.md','w').write(md)
