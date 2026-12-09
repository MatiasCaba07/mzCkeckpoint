# Diagnóstico V3 (prueba real: `probar` se ejecuta y siempre rechaza)
Sin acceso a Minecraft ni al servidor desde el entorno de trabajo: la condición exacta del rechazo **no se puede afirmar** sin las líneas de contadores de tu prueba. V3.1 la hace visible.

## Hallazgos por lectura de código (no por ejecución)
1. **Rechazo silencioso (confirmado en código y simulador):** tras clasificar, `H > Hmax` pone `#cat=0` sin ningún contador. Con huella que baja ≥4 bloques bajo el centro: `H` mínima 2 > `Hmax = 5 − baja = 1`. Ningún contador de V3 lo mostraba (sale `RECHAZADO` con todos en 0). Ahora: `[FALLA] H necesaria=… supera Hmax=…`. Lógica y límites sin cambios.
2. **Alineación de la huella (hipótesis fuerte, sin verificar):** ver LEEME. Afecta a lo que se coloca, no al rechazo de `probar`. `huella` lo mide.
3. **Umbrales de terreno** (pendiente ≥4 entre puntos a 6 bloques, centro−mínimo ≥7, sube ≥9, copa en huella ≥1, agua ≥1, etc.) sobre 85×85 bloques: son estrictos para terreno real. **Sin cambios**; ahora cada uno se informa por separado.
4. Descartado: límite de cadena (`probar` ≈8 600, `colocar` ≈46 500, peor etapa ≈36 700 comandos; límite por defecto 65 536, no verificado en tu mundo); carpeta de tags (`tags/block`, correcta en 1.21); desbordes de macros.
5. Corrección de colocación: `colocar_todo` ya no terraforma si `place structure` falló, e informa el éxito.

## Para cerrar la causa
Ejecuta `probar` y `diag_todo` en el mismo sitio y pega todas las líneas.
