# Porte de First Aid Enhanced 2.0.0 (MC 1.21.1, GPL-3.0-only) → ZeroCheckpoint (1.21.11)

Código fuente de referencia: jar decompilado con Vineflower (≈74.000 líneas, 473 clases con código; el resto son mixins y utilidades). Decisión del usuario: portar todo y eliminar lo que se sacó del First Aid original, reemplazándolo por su equivalente de Enhanced en cada etapa (no se borra nada antes de que exista el reemplazo; Return by Death y el resto del mod no se tocan).

| Etapa | Contenido | Estado |
|---|---|---|
| 1 | Náuseas y vómitos (`NauseaRules`, `NauseaState`, `VomitingState`, controlador del servidor) | Núcleo y servidor hechos (sin compilar en CI ni probar). Falta: pose de vomitar, temblor de cámara y fuentes alcohol/hemorragia/conmoción/intoxicación (llegan en sus etapas) |
| 2 | Sangrado, fracturas, torniquete, férula, vendaje de presión, manchas de sangre | Hecho (sin compilar ni probar en juego): motor `MedicalState` + `BodyTrauma` + ítems `TraumaAidItem`; manchas de sangre pendientes |
| 3 | Infección, antibióticos, kit quirúrgico, kit de trauma, suero, jeringas | Pendiente |
| 4 | Conmoción, estrés, tinnitus, latidos, fatiga, explosiones | Pendiente |
| 5 | Inconsciencia (reemplaza el derribo actual) | Pendiente |
| 6 | Plantas y opio (amapola, seda), bolsas de sangre | Pendiente |
| 7 | Ragdoll y rendirse (`surrender`) | Pendiente |

Lo que se elimina al reemplazar (del First Aid original): `MedState`, `BodyMedicine`, `MedicineItem`, `BodyEffects` (efectos propios), derribo/rescate (`BodyRescue`), etc. Se quita pieza por pieza cuando la de Enhanced la sustituye.

Licencia: ver `LICENSE_FIRSTAID_ENHANCED.md`.
