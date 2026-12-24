# P0 — Estado de la rama y referencia (24/12/2026)

## Estado
- `priestella` sale de `665d09a`. Commit de documentos: `4d71614`.
- `feature/worldgen-regiones` avanzó a `df5d5a5` (ballena). No se tocó.
- Pruebas puras antes de P1 (`python3 tools/run_pure_tests.py`): 43/45 OK; 2 fallos marcados como heredados (`LifausPlainsSim`, `FinaleSim`), 0 nuevos; 2 archivos sin `main`.

## Referencia: capital real (`royal_capital`)
Leída de `regions/regions.tsv` y de los `.nbt`, **sin ejecutar Minecraft**.

| Dato | Valor |
|---|---|
| Huella | 1206 × 1151 |
| Plantillas | 443, 30,0 MB comprimidos |
| Chunks cubiertos por piezas | 3.957 (3.773 con bloques) |
| Plantilla comprimida por chunk cubierto | ≈ 7,6 KB (**no** es peso en disco `.mca`) |
| Bloques no aire por chunk | media ≈ 2.013 |
| Block entities por chunk | media 3,9; p95 22; máx. 521 |

**Falta:** tiempo de generación y peso `.mca` por chunk. Aquí `maven.fabricmc.net`, `piston-meta.mojang.com` y `libraries.minecraft.net` dan 403. Se pueden medir en CI o en tu PC; no se escribió ese flujo.

## Hallazgos
1. `rezero_proto` **no limita grupos**, al revés de lo que supone el plan. `RegionFeature.java:26` sale si el mundo no es `rezero_map` (`NaturalWorldgen.java:24-25`); el prototipo usa `RezeroBiomeSource` y solo coloca el templo (`PetelgeuseSliceFeature.java:24-41`). El preset de pruebas de Priestella (P2) necesitará su propia marca (fuente de biomas) y su propia feature.
2. Un grupo que falta en el layout guardado queda `unplaced` (`RegionLayout.java:56-64`) y `/rezero retry` puede ubicarlo (`RegionLayout.java:137`) sin revisar chunks ya generados (la sonda, línea 172, solo consulta el generador). Lo cubre P7.
3. El planificador ordena por área (`RegionPlanner.java:62`): Priestella debe planificarse aparte, al final.
4. `.github/workflows/build.yml` solo corre en `main`, `feature/**`, PR o a mano: **un push a `priestella` no compila en CI**. Desde P2 hará falta decidir cómo compilar.
