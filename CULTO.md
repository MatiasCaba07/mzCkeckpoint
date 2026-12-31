# Culto de la Bruja (Cuenta 7)

Facción enemiga del Overworld. Paquete `com.mzcheckpoint.cult` (+ `client/cult`). **Compila en CI; sin probar en Minecraft** (ver ESTADO_DEL_PROYECTO.md).

## Seguidores (`Cultist`, 7 entidades, mismo cerebro)
Hombres y mujeres: cada rango tiene forma masculina y femenina (50 % al aparecer; se cuentan por rango, no por sexo). La mujer es más esbelta, con dobladillo acampanado, solapas rojas en los hombros y punteras rojas, como en la hoja de referencia.
| Id | Rango | Vida / armadura / daño | Notas |
|---|---|---|---|
| `cultist` / `cultist_female` | Común | 20 / 0 / 4 | patrulla, guardia, calienta junto al fuego |
| `cultist_adept` / `cultist_adept_female` | Adepto/a | 32 / 4 / 6, resist. 0,2 | lleva un tomo; custodia lectores y depósitos (correa 20) |
| `cultist_leader` / `cultist_leader_female` | Guía | 46 / 6 / 8, resist. 0,4 | capa lineada en rojo y medallón; coordina el grupo |
| `cultist_champion` | **Campeón de seis brazos (raro)** | 90 / 9 / 13, resist. 0,75 | musculoso y grande (0,95x2,7), 6 brazos (2 mangas + 4 azules), dos espadones; manda sobre cualquier grupo |
Rareza del campeón: ~1 de cada 7 reuniones, ~1 de cada 5 archivos, y 2,5 % (+2 %/nivel de olor) de las patrullas lo tienen de jefe; nunca en campamentos ni bodegas.
**Armas** (dibujadas en el modelo y equipadas; función pura de rango, sexo y UUID → servidor y cliente coinciden sin sincronizar nada, `CultRules.weaponOf`):
- **Dagas**: todos los hombres sin excepción y la mayoría de las mujeres.
- **Espada de empuñadura dorada**: solo mujeres y poco frecuente (~1 de cada 5).
- **Espadones** oscuros dentados: solo el campeón (uno en cada mano principal; dagas en el segundo par de brazos).
Modelo cúbico propio (capucha cónica, rostro vacío con ojos rojos y sigilo, manga con puño rojo, guantes claros, raya clara), una textura original por modelo (`tools/art/gen_cult.py`). Sin sonidos propios (opcional, no incluido).

## IA
Estados: INACTIVO, PATRULLANDO, INVESTIGANDO, ALERTADO, HOSTIL, REGRESANDO (`CultRules.next`, función pura probada). Se evalúa cada 10 ticks (desfasado por entidad); el ataque es melé vanilla.
- Detección: base 14/17/20 (común/adepto/guía; campeón 24) + olor {0,1,3,6,9} + 2 de noche; agacharse la divide a la mitad; mínimo 8, tope 30. Requiere línea de visión.
- Olor (`MabeastGoals.scentOf` → `MemoryBook` → `WitchModel.levelOf`; no hay segundo sistema): nivel ≥3 salta INVESTIGANDO y amplía el rango instantáneo (6→10); más olor aumenta la probabilidad de encuentros y reduce el de transportes.
- Grupo = seguidores a ≤24 bloques; **líder activo** = mayor rango, luego menor UUID. Nada se guarda: si muere el guía, manda el adepto; si desaparecen todos, no quedan referencias inválidas. Una orden de alerta pone en ALERTA a los cercanos y comparte objetivo.
- Los de patrulla se descartan solos pasados ~8 min si no hay jugador a <64 bloques. Los de sitio son persistentes y no se duplican (se cuentan localmente).

## Sitios (`CultRules.candidate`, `CultPlan`, `CultService`)
Rejilla de 140 bloques; cada celda tiene ~42 % de contener un sitio (determinista por semilla). Se construye UNA vez cuando un jugador está a 36-110 bloques y todos los chunks están cargados; la celda queda “decidida” en `<mundo>/mzcheckpoint/cult/sites.zcc` (aunque se rechace), así que cargar chunks nunca regenera. Máx. 300 sitios, separación 90.
| Tipo | Bioma | Contenido |
|---|---|---|
| `CAMP` campamento | bosque/taiga | claro, fogata con asientos, 2 tiendas (una con cofre), mesa de lectura con velas, estandarte con sigilo, barriles |
| `MEETING` reunión | bosque/taiga | círculo ritual de deepslate/blackstone, sigilo central, 8 velas, 4 pilares con faroles de alma, atril + cofre del botín, 2 estandartes |
| `CELLAR` bodega | bosque/taiga/pantano | trampilla a ras de suelo entre podzol y helechos con tronco caído; escalera de mano; vestíbulo, sala de reunión con pilares y estanterías, depósito, estudio con alquimia |
| `ARCHIVE` archivo | bosque oscuro/taiga/pantano | misma entrada; escalera diagonal; rotonda-biblioteca con atril, depósito y estudio |
Cada plan se rota 0-3 cuartos de vuelta (por hash) → no hay dos iguales. Terreno: pendiente ≤2, sin agua, ≤3 troncos; se descartan zonas del Santuario (radio bosque 150 + 96), aldeanos a <64 y otros sitios a <90.
Población: se genera al acercarse (≤52 bloques) y como mucho cada 30 min (1800 s) por sitio. Reunión 4 comunes+1 adepto+1 guía; campamento 3+0+1 / 3+1+0 / 2+1+0; bodega 3+1; archivo 2+2+1. Asignan puestos (LEER, GUARDIA, CALENTARSE, REUNIÓN, DEAMBULAR) que miran un punto de interés.
Todo se coloca con `BlockJournal.unrecorded`: Return by Death nunca lo revierte.

## Encuentros (dinámicos)
Cada 10 s por jugador: prob. 7 % + 2,5 %/nivel de olor (×1,25 de noche), cooldown 11,7-19,4 min, tope 10 seguidores a 128 bloques, bosque/taiga, fuera de zona del Santuario, sin aldeanos a 64, a 30-46 bloques.
- **Patrulla inesperada**: guía + 2-3 comunes (+1 adepto con olor ≥3), ronda de 18 bloques.
- **Transporte de documentos**: adepto portador + 2 comunes (+30 % guía) que marchan hacia el sitio más cercano; el portador siempre suelta un documento.
Campamento ocupado, escondite protegido y reunión = población de sitios.

## Evangelios y documentos
Ítems: `witch_gospel_1/2/3` (Evangelio de la Ceniza / de los Caminos / de los Que Velan) y `cult_orders`, `cult_ledger`, `cult_map`. Clic derecho abre `GospelScreen` (cubierta de cuero con esquinas doradas, papel, marca de agua del ojo, paginación). Textos originales en `GospelText` (español); incluyen una página según tu nivel de olor y una **pista dinámica**: el servidor busca el sitio más cercano (≤700) que ese jugador aún no conoce y la precisión crece con el volumen (redondeo a 200/50/20 bloques). Una pista nueva por jugador cada 5 min; flags `cult_clue_<id>`, `cult_read_<ítem>` en el `MemoryBook` (persistente, sobrevive a Return by Death; máx. 60) y memorias EVENT en el Registro. Botín: cofres por nivel (1 camp, 2 bodega, 3 reunión/archivo con Evangelio asegurado); drops de cultistas (común 8 % doc; adepto 22 % doc/6 % evangelio; guía 60 %/25 %), solo si mata un jugador.

## Integración y límites
- Mabeasts: sin cambios de comportamiento. Único cambio: Wolgarm y Wagpig no aparecen naturalmente a <28 bloques de un sitio del culto (`CultService.nearSite`).
- Cristales de aldea (Cuenta 6): **no existen en este ZIP**; no se tocó nada. Punto de enganche: `CultService.addExclusion(Predicate<BlockPos>)`.
- Arzobispos/Autoridades/magia: no implementados. `CultRules.Rank` es el sitio para añadir un rango.
- Comando de prueba (un jugador u OP): `/zerocult info|sites|tp|patrol|transport|site <camp|meeting|cellar|archive>|repopulate|clear`.
- Estado de IA/puestos no se guarda: tras recargar, un seguidor de sitio vuelve a su sitio más cercano y deambula; un seguidor re-creado por Return by Death pierde puesto pero conserva grupo/jerarquía (por proximidad).

## Complejos grandes (30-dic-2026, SIN COMPILAR NI PROBAR)
Auditoría: campamento (~15x15), reunión (~17x17), bodega (~19x14) y archivo (~25x19) se conservan como encuentros pequeños, sin cambios. Encima se añaden 6 complejos como sitios de exploración (`culto_atalaya_ceniza`, `culto_peaje_camino`, `culto_convento_silencio`, `culto_cantera_hundida`, `culto_fortaleza_velos`, `culto_catacumbas_ojo`). Usan las entidades `Cultist` (común, adepto, guía, campeón), cofres con `CultService.stockChest` y los documentos canónicos (`witch_gospel_1/2/3`, `cult_orders`, `cult_ledger`, `cult_map`). Dependen de `ExploreService`/`PlacementService`. Detalle en `EXPLORACION.md` §11.
