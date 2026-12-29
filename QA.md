# Control de calidad sin abrir Minecraft

## Cómo revisar (no compila ni ejecuta el juego)
- `python3 tools/analisis_estatico.py .` (necesita `tree_sitter` y `tree_sitter_java`): sintaxis, imports, existencia y cantidad de argumentos de métodos propios, campos, `private`, clases de cliente en código común, payloads, attachments repetidos, enciclopedia y largos de texto.
- `python3 -I tools/verificar_proyecto.py .`: entrypoints, mixins, sonidos, idiomas, JSON.

No reemplazan al compilador: **no revisan tipos ni las API de Minecraft/Fabric/GeckoLib.**

## Estado al 29/12/2026
- Analizador: 0 hallazgos (detectó los errores sembrados a propósito: import inexistente, sintaxis, método o campo inexistente, aridad, import faltante).
- Verificador: 1063 correctas, 1 fallo: los sonidos `whale.howl` y `whale.charge_roar` están registrados pero ningún ataque los usa (ya era así; no se cambió el sonido de la pelea).

## Riesgos que la inspección no cierra
- Última compilación verificada: `9c4b3a9`; lo posterior (`47fd81a`, Petelgeuse) está sin compilar. El servidor no se arrancó con el código actual: último `smoke` correcto en `44b2619`.
- `smoke.yml` ya instala GeckoLib con `tools/smoke/preparar_servidor.sh` (sin ejecutar todavía). Arranque manual: `ARRANQUE_SERVIDOR.md`.
- `PriestellaBuildSim` pasa (el fallo era de la prueba). `LifausPlainsSim` y `FinaleSim` siguen marcadas como fallos conocidos.
- Algunas farolas de Priestella quedan justo delante de una puerta: se rodean; es solo estético.
- Petelgeuse queda derribado, no muere: nunca genera el registro de liberación de Factor (solo el campeón del Culto) y, como sigue vivo, su cercanía sigue alterando el alma. Es coherente con su final abierto, pero es una decisión a confirmar más adelante.
- Los regresos del alma se cuentan al morir, no al restaurar. Si no hubiera ningún checkpoint (raro: se guarda al entrar), contaría igual.
- Multijugador, persistencia tras reiniciar, orden de eventos, modelos, sonidos, ritmo y equilibrio solo se comprueban jugando.
