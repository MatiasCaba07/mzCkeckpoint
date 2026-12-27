# Enciclopedia: ampliación del Registro de Memorias

> **Desactualizado (26-dic-2026):** `main` ya incluye una Enciclopedia propia (`encyclopedia/`, ítem `mzcheckpoint:encyclopedia`, ver `ENCICLOPEDIA_AUDITORIA.md`). Este diseño se hizo sin verla. Antes del paso del libro y el atril hay que decidir si se reutiliza en lugar de ampliar el Registro.

## Hoy
`RegistryBook` (8 capítulos), `SanctuaryScreen`, un solo paquete servidor → cliente de hasta 32.767 caracteres, sin peticiones del cliente. Se abre en el atril del Santuario o con `/zerosanctuary` (un jugador o admin).

**Problema encontrado:** en un mundo de regiones el atril probablemente no existe: `StructureService` se pausa ahí y la posición del atril nunca se calcula. Para «consultarlo en el Santuario» hay que colocar un atril en la región `sanctuary` y apuntar `lecternPos()` a él.

## Estructura
Dos secciones en la misma pantalla:
- **Memorias** (los 8 capítulos actuales, sin cambios).
- **Enciclopedia:** Criaturas · Personajes · Objetos · Recetas · Lugares · Misiones · Historia.

Ficha: identificador, categoría, título, texto por niveles (visto, investigado, completo), icono, y un campo reservado para el modelo 3D.

| Categoría | Se desbloquea |
|---|---|
| Criaturas | Ver, derrotar, investigar |
| Personajes | Hablar; más con confianza |
| Objetos | Obtener |
| Recetas | Aprenderlas (incluye el cristal) |
| Lugares | Entrar |
| Misiones | Iniciar y completar; **refleja la línea temporal actual** |
| Historia | Leer documentos |

Lo demás persiste entre ciclos: el protagonista recuerda.

## Objeto
`mzcheckpoint:memory_book` («Registro de Memorias»). Lo entrega Maelis en 2.6; receta de reposición: libro + fragmento de amatista. Clic derecho → el servidor valida y abre.

## Red
El cliente pide una categoría; el servidor valida (tiene el libro o está en el atril, con enfriamiento) y responde paginado. Nunca se envían entradas bloqueadas.

## Más adelante
Modelos 3D animados, portada y transiciones.
