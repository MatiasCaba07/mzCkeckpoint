# Informe breve para la cuenta de WORLD-01 (actualizado 1-ene-2027 23:10)

De: trabajo de escala (`docs/world/escala/`). Solo diseño; no se tocó `worldgen/`, coordenadas, caminos ni estructuras. Sin compilar ni probar. **Sin publicar**: espera autorización del usuario.

## Decisiones APROBADAS por el usuario
1. Capital Real y Mathers son **contiguas** (mapa base). Se descarta el requisito de 6 km.
2. Los núcleos no están pegados: transición natural entre construcciones principales.
3. La mansión Roswaal conserva su espacio territorial propio.
4. Sin modificar estructuras.
5. Reglas de distancia entre grupos **sin valor universal**: contiguas, cercanas, distantes y separadas por accidente geográfico.
6. **(23:10) Desfase del clúster: opción B (+32 bloques).** Verificado: 0 celdas de 16 × 16 compartidas ni vecinas.
7. **(23:10) El Santuario queda dentro del territorio Mathers**, apartado: escondido entre bosques, accesos discretos, no pegado a la mansión ni a Irlam.
8. Siguen vigentes: contigüidad, sin 6 km, núcleos con identidad, mansión con espacio y jardines, estructuras intactas, reservas de expansión.
9. Se autoriza diseñar y planificar; **no** publicar ni sincronizar.

## PROPUESTAS que necesitan revisión (detalle en `REGLAS_DISTANCIA_WORLD01.md`)
- **Clúster rígido «Reino central»** (desfase B **aprobado**): `reino_central` = `mathers` (144,0,0) + `petelgeuse_temple` (0,13,395) + `royal_capital` (287,0,187); huella 1.493 × 1.338. Mansión ≈ 279 de la Capital.
- **Santuario como hijo del territorio Mathers:** centro a 1.000–1.600 de la mansión, ≥ 1.000 de Arlam (sin medir: proxy la mansión), ≥ 1.500 de la Capital, semiplano opuesto a la Capital, cinturón de bosque ≥ 80 % en radio 800, sin camino principal a menos de 600, 1–2 senderos. Territorio Mathers: disco de radio 2.600 menos la Capital.
- **Zona propia de la mansión:** caja + 120 (N/E/O) + 260 (S, jardines).
- **Cuatro clases de relación** con parámetros propios: R1 contigua, R2 cercana (600–2.500), R3 distante (bandas por par: p. ej. Capital ↔ Priestella 8.000–14.000), R4 separada por accidente.
- Separación mínima por clase (E ↔ E 1.000, E ↔ otra 400, aldeas 300, complejos 150; 256 queda como piso), transición natural 150–400, corredores de 24 de ancho, rutas comerciales con paradas cada 1.000–1.500, reserva del 25 % y ≥ 30 % del anillo libre, orden de colocación y comprobaciones anti-solapamiento.

## Qué necesitamos de ustedes
1. ¿Puede el planificador tratar un **grupo compuesto** `reino_central` (1.493 × 1.338) y aceptar **grupos hijos** con banda de distancia (Santuario)? Especificación y lista de cambios en `INTEGRACION_PLANIFICADOR_WORLD01.md`.
   **No se escribió código en `worldgen/`**: queda para su cuenta (o para esta, si el usuario lo pide expresamente).
2. **Reserva de territorio, no solo huella** (clúster con entorno ≈ 4,9 km²; territorio Mathers con Santuario ≈ 21 km²; Bosque del Santuario Ø 2.000; Lifaus 3.000²; Augria 6.000²; acceso a la Torre 700²).
3. **Priestella** no está en `regions.json`: ¿cómo se reserva su lago de Ø 3.000?
4. **GEO-01:** canon con certeza para Mirula, Irlam/Arlam (ya está dentro de `mathers`), distritos de la Capital y distancias relativas.
5. Dimensión del bosque nevado y de las salas remotas de Pléyades.
6. Confirmar que los mundos ya creados **no se reubican** (decisión 5 de `COORDINACION/DECISIONES.md`).

## Qué les damos
`MATRIZ_UBICACIONES.md`, `ESCALA_REGIONES.md`, `REGLAS_DISTANCIA_WORLD01.md` y estas mediciones (solo lectura): la Capital ocupa 0,98 km² de su caja de 1,39; Mathers 0,33 de 0,39; solo se tocan en 35 celdas de 16 × 16; mansión ↔ bloque más cercano de la Capital ≈ 247.

## Posibles conflictos
- Un planificador que coloque Capital y Mathers por separado rompería la contigüidad aprobada.
- Entornos solapados si se mantiene solo la separación de 256.
- Opción A: precedencia de bloques en las 35 celdas de contacto (regla propuesta: gana Mathers).
- Renombrar grupos (`mathers_group`, `royal_capital` → `reino_central`) puede romper código y guardados: migración y mundos existentes sin reubicar.
- Santuario: el territorio Mathers necesario (≈ 21 km²) puede no tener bosque suficiente en alguna semilla: quedaría «sin colocar».

## Lo que NO pedimos
Cambiar terreno, generación de chunks, caminos ni estructuras. Todo puede ignorarse o ajustarse sin rehacer nada.
