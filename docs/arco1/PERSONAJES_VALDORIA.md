# Personajes de Valdoria

## Principales
| | Alden | Liria | Daren | Serah | Maelis |
|---|---|---|---|---|---|
| Oficio | Posadero | Herbolaria | Herrero | Guardia | Bibliotecaria |
| Carácter | Amable, observador | Curiosa, reservada | Directo, desconfiado al principio | Seria, protectora | Paciente, enigmática |
| Silueta | Corpulento, delantal, mangas arremangadas | Capa corta verde, bolsas de hierbas | Hombros anchos, mandil de cuero, guantes | Peto, capa azul oscura, lanza | Túnica larga, lentes, libro |
| Actividad al hablar | Limpia una mesa o sirve | Tritura hierbas | Deja el martillo | Se apoya en la lanza, mira al bosque | Marca la página |
| Gestos | Asentir, servir, señalar | Examinar, mostrar muestra, pensar | Cruzar brazos, mostrar pieza, negar | Señalar, mirar alrededor, negar | Pasar página, señalar mapa, pensar |
| Expresiones | Neutral, alegre, preocupado | Neutral, pensativa, sorprendida | Serio, neutral, alegre (tarde) | Seria, preocupada, sorprendida | Neutral, pensativa, enigmática |
| Se gana su confianza | Ayudando en la posada | Trayendo muestras | Cumpliendo encargos | No huyendo y avisando | Preguntando y leyendo |

## Secundarios
| Nombre | Oficio | Función | Sector |
|---|---|---|---|
| Elian | Comerciante | Trueque de alimentos y materiales | Plaza |
| Mira | Agricultora | Recolección | Campos |
| Tomas | Carpintero | Barricadas | Residencial |
| Nessa | Cocinera | Comida | Posada |
| Orven | Cazador | Información de criaturas, presagio | Entrada al bosque |
| Ruen | Mensajero | Noticias, pista final | Plaza, camino |

## Rutinas (hora de juego, en ticks)
| Tramo | Alden | Liria | Daren | Serah | Maelis |
|---|---|---|---|---|---|
| Mañana 0–5999 | Prepara posada | Jardín | Abre herrería | Patrulla | Ordena libros |
| Mediodía 6000–8999 | Atiende | Recoge ingredientes | Recibe materiales | Revisa caminos | Biblioteca |
| Tarde 9000–12999 | Cocina | Mesa de trabajo | Forja | Última inspección | Estudia |
| Noche 13000–23999 | Salón | Descansa | Posada, luego casa | Torre | Biblioteca, luego casa |

Prioridad: escena o ataque > conversación > misión > rutina. Al liberar al NPC vuelve al punto de su tramo actual. Si su punto no está cargado, no se mueve.

## Reglas técnicas
Entidad propia `village_npc` con identificador de personaje; invulnerable fuera de guion; no desaparece; una sola instancia por identificador. Modelo humano cúbico común con texturas, accesorios y poses distintas.
