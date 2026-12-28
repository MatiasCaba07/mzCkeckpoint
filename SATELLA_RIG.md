# Satella — rig y animacion (Blockbench)

Archivos: `Satella.bbmodel` (editable), `Satella.png` (textura 2048x2048), generador `tools/satella_rig/crear_satella.py`, vista previa `tools/satella_rig/vista_rig.py`.
Referencia: `tools/satella_referencia_2.png`. Textura dibujada por codigo (no se copian pixeles de la imagen); espalda/costados/piernas son diseño propio porque la imagen solo muestra el frente.
Lados: `_der` = derecha del PERSONAJE (izquierda de la imagen); `_izq` = izquierda del personaje.

## Jerarquia de huesos (pivotes en articulaciones)
- `raiz` (0 cubos)
  - `cadera` (0 cubos)
    - `torso` (2 cubos)
      - `cuello` (1 cubos)
        - `cabeza` (1 cubos)
          - `capucha` (23 cubos)
          - `mechon_1_der` (7 cubos)
          - `mechon_2_der` (8 cubos)
            - `mechon_4_der` (5 cubos)
              - `mechon_5_der` (2 cubos)
              - `mechon_6_der` (3 cubos)
              - `mechon_7_der` (1 cubos)
          - `mechon_3_der` (6 cubos)
          - `mechon_1_izq` (7 cubos)
          - `mechon_2_izq` (8 cubos)
            - `mechon_4_izq` (5 cubos)
              - `mechon_5_izq` (2 cubos)
              - `mechon_6_izq` (3 cubos)
              - `mechon_7_izq` (1 cubos)
          - `mechon_3_izq` (6 cubos)
      - `capa` (8 cubos)
        - `capa_inferior` (8 cubos)
        - `ala_der` (61 cubos)
        - `ala_izq` (62 cubos)
      - `brazo_der` (8 cubos)
        - `antebrazo_der` (1 cubos)
          - `mano_der` (1 cubos)
      - `brazo_izq` (8 cubos)
        - `antebrazo_izq` (1 cubos)
          - `mano_izq` (1 cubos)
    - `falda` (7 cubos)
    - `pierna_der` (1 cubos)
      - `pie_der` (1 cubos)
    - `pierna_izq` (1 cubos)
      - `pie_izq` (1 cubos)

## Que permite animar
- **Caminar/correr:** `pierna_*` (cadera), `pie_*` (tobillo), `brazo_*`/`antebrazo_*` (hombro/codo) en contrafase; `cadera` y `torso` para balanceo; `falda` y `capa` para oscilacion.
- **Idle:** respiracion con `torso` y `capa`; leve balanceo de `mechon_*` (cadena `mechon_2` → `mechon_4` → `mechon_5/6/7`) y `capa_inferior`.
- **Mirar / girar la cabeza / hablar:** `cuello` y `cabeza` (la `capucha` y los `mechon_1..3` van con la cabeza); la boca es una linea pintada, asi que hablar se haria cambiando la textura o con un hueso extra.
- **Gesticular:** `brazo_*` + `antebrazo_*` + `mano_*`.
- **Capa:** `capa` (panel trasero), `capa_inferior` (tramo bajo), `ala_der`/`ala_izq` (alas laterales).
- Probado en la vista previa de software: poses de caminar y gesto mueven las cadenas correctas (ver capturas). No se incluyeron animaciones guardadas en el .bbmodel.

## Limites
- No validado en Blockbench ni en Minecraft; las capturas son de mi renderizador (sin iluminacion).
- Al balancear las piernas la bota puede salir por debajo del volado (la falda es rigida).
- La cara, el ojo y el encaje estan mas simples que en la imagen; no hay sombreado; humo y particulas del fondo no estan.
- Silueta frontal: IoU 0,94 contra la imagen (metrica propia, solo silueta).
