# Extraido del mod "Hah! Ueuh~" (NoiiLive, Forge 1.20.1) — ver ../CREDITOS_MOD_AMIGO.md (licencia All Rights Reserved: pedir permiso antes de distribuir)

Como se extrajo: los modelos son codigo Java compilado (no hay .geo.json). `tools/mod_amigo/extraer_modelos.py` lee con `javap` el bytecode de `createBodyLayer()` de cada modelo
(partes, poses, cajas con UV, inflado y espejo) y `tools/mod_amigo/exportar_bbmodels.py` genera los `.bbmodel`.

## Contenido
- `modelos/*.bbmodel`: rem, ram, emilia, reinhard, subaru, satella + armaduras `emilia_outfit`, `maid_outfit` (doncella), `reinhard_armor`, `subaru_armor`. Box UV, textura incrustada, 128x128, grupos con la jerarquia original. Incluyen la animacion `caminar`.
- `texturas/`: PNG originales (las armaduras usan `emiliaoutfit`, `maidoutfit`, y las texturas de `reinhard`/`subaru`).
- `vistas/*.png`: vistas previas (frente, 3/4, perfil, espalda) hechas con mi renderizador por software para comprobar la extraccion. NO estan abiertas en Blockbench ni en Minecraft.
- `sonidos/`: `hahh.ogg`, `ueuh.ogg`, `aishiteru.ogg` + `sounds.json` (eventos `hah`, `ueuh`, `satella_love`).
- `items/`: texturas y modelos de los items (ropa, espadas, etc.), `armaduras_capa_vacia/` (capas vacias de armadura), `bloques/`, `en_us.json` (nombres).

## Animaciones (lo que existe de verdad)
Solo la de MCreator: cabeza sigue la mirada (yaw/pitch); brazo derecho `cos(swing*0.6662+pi)*amount`, brazo izquierdo `cos(swing*0.6662)*amount`, pierna izquierda `-cos(swing)*amount`,
pierna derecha `cos(swing)*amount` (Satella solo tiene brazos; las armaduras no tienen animacion propia, siguen al cuerpo). No hay animaciones por keyframes. El `caminar` del .bbmodel
es una aproximacion (misma amplitud, una sola frecuencia para poder hacer bucle).

## Sonidos
Solo hay 3 y no son voces de Rem, Ram, Emilia ni Reinhard: `hah`/`ueuh` suenan en la muerte del jugador (Return by Death del mod original) y `satella_love` (aishiteru) al encontrar a Satella.
Los personajes no tienen sonidos propios (no hay frases ni pasos personalizados).

## Escalas del renderizador original
Rem 0.85, Ram 0.85, Emilia 0.9, Subaru 0.95, Reinhard y Satella 1.0 (sin escala). Sombra 0.5 en todos.

## Armaduras (que parte del modelo usa cada pieza; leido del codigo de cada item)
- Emilia (`emilia_outfit`): casco = `head`; pechera = `torso` + brazos; botas = `left_leg` + `right_leg` (no hay pantalon).
- Doncella (`maid_outfit`): casco, pechera (`torso` + brazos), pantalon (piernas) y botas (`left_shoe`/`right_shoe`).
- Reinhard (`reinhard_armor`) y Subaru (`subaru_armor`): pechera (`torso` + brazos), pantalon (piernas) y botas (`left_shoe`/`right_shoe`); sin casco.
