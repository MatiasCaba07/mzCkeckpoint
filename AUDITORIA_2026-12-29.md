# Auditoría del estado del proyecto (29-dic-2026)

Sobre `main` = `9c4b3a9`. **Actualización:** antes de subir este informe entró `47fd81a` (Petelgeuse: pulido y barra propia, sin compilar), que no está auditado. Solo lectura de código, documentación, Git y la API de GitHub. No se compiló ni se ejecutó nada.

## Para decidir

**Integrar:** no hay nada pendiente. Todas las ramas están contenidas en `main`.

**Corregir (en este orden):**
1. `smoke.yml` no instalaba GeckoLib (obligatoria). Corregido después de esta auditoría, sin commit ni ejecución.
2. El código actual nunca se arrancó en un servidor (último `smoke` correcto: `44b2619`, 28-dic). Compilar no comprueba mixins, registros ni JSON de datos.
3. Cuota de GitHub Actions llena: 123 artefactos `mzcheckpoint-jars`, 11,3 GB. El paso que sube el `.jar` falla y el CI queda en rojo aunque compile. Propuesta (requiere tu permiso): borrar los antiguos y poner `retention-days` en `build.yml`.

**Desarrollar después:** ver «Solo documentado» y «Pendiente».

**Cosas del pedido que no existen en ninguna rama subida:** las seis especies de fauna con GeckoLib, `DeathContext`, la pérdida de miembros en código, una barra de vida propia de Petelgeuse (llegó después, en `47fd81a`) y las misiones de Mathers. Si otra sesión las tiene, no las subió.

## Git y CI
- Ramas remotas: `main`, `feature/enciclopedia` (18 commits atrás), `feature/worldgen-regiones` (147 atrás). Las dos sin commits propios.
- Ramas locales `backup/*`, `feature/hahueuh*`, `feature/od-lagna`, `feature/worldgen-regiones`: sin commits propios. Sin stash ni worktrees extra.
- Después de `9c4b3a9`: ningún commit.
- Esta auditoría y las correcciones de documentación se subieron después a `main`.
- Otra sesión subió a `main` el sistema de exploración (`3c87c6d`, `64274df`, `9c4b3a9`) mientras yo subía; se integró por rebase sin conflictos. Cada push cancela el CI anterior.
- En `9c4b3a9` pasaron pruebas puras, integridad de regiones y `clean build`. Falló la subida del `.jar` y de los informes.
- Dependencias obligatorias: Java 21, Minecraft 1.21.11, Fabric Loader ≥0.17.3, Fabric API (compila con 0.141.1), GeckoLib ≥5.4.4. Respawn Recap es opcional (sus 5 mixins son `@Pseudo`).
- Riesgo 1.21.11: solo en ejecución (mixins con `defaultRequire: 1` que no sean `@Pseudo`, datos JSON, plantillas `.nbt` en DataVersion 3465, render).

## Estado por sistema
«Sin verificación» = integrado en `main` y compila, pero nadie confirmó que funcione en el juego. Todo lo de la tabla está en `main`. Rutas relativas a `src/main/java/com/mzcheckpoint/`.

### Terminado e integrado (probado por ti)
| Sistema | Archivos | Último commit | Estado técnico | Problemas | Próximo paso |
|---|---|---|---|---|---|
| Templo de Petelgeuse (preset prototipo) | `worldgen/` | `765c4e4` (paquete) | Visto bien en el juego (`CLAUDE.md`) | Sin nueva prueba tras cambios del paquete | No tocar |
| Motor de diálogos, ceremonia del té | `dialogue/`, `echidna/` | `7a36dcc` | Probado según `docs/arco1/REPORTE_COMPILACION.md` | Od Lagna añadió opciones después, sin probar | Revisar el menú de Echidna |
| Return by Death y checkpoints (base) | `ZeroCheckpoint`, `Rewind`, `CheckpointLock` | `d845d15` | Probado individual y multijugador (mismo reporte) | Petelgeuse, exploración y almas se engancharon después | Prueba de regresión |

### Implementado pero sin verificación
| Sistema | Archivos | Último commit | Estado técnico | Problemas | Próximo paso |
|---|---|---|---|---|---|
| Cinemáticas de muerte | `cinematic/`, `client/cinematic/`, `direct/` | `24b9abd` | La muerte se clasifica en `RbdService.begin`: caída, ahogo, fuego, criatura, otra | Sin causa propia para jefes; conviven varios motores (`direct/`, escenas de la Ballena, RbD, Jardín), ninguno duplicado nuevo | Ver las cinco causas en el juego |
| Petelgeuse, 3 fases | `petelgeuse/`, `client/petelgeuse/` | `90491b3` | 500 de vida, cortes en 60 % y 25 %, usa `direct/` | Barra propia añadida en `47fd81a`, sin compilar; queda derribado y sigue alterando almas | Combate completo |
| Cueva de Petelgeuse | `cave/` | `c044f0c` | Generación junto a Mathers y en mundo normal | — | Recorrerla |
| Ballena Blanca | `leviathan/`, `client/leviathan/` | `a7c8673` | Fases, clones, ojo, interior, caída del árbol, barra propia | `howl` y `charge_roar` sin uso; cinemáticas nunca revisadas completas | `/zeroleviathan`, `/zeroescenas` |
| Od Lagna y almas | `soul/` | `c125791` | Persistencia, marcas, fenómenos, reacciones | Regresos se cuentan al morir; sin voces | Probar persistencia y reinicio |
| Culto de la Bruja | `cult/`, `client/cult/` | `4f222a1` | 7 tipos de cultista, sitios y objetos | — | Probar campamentos |
| Mabeasts (3 especies) | `mabeast/`, `client/mabeast/` | `9c92233` | Wolgarm, rata de alas negras, wagpig; modelos propios, no GeckoLib | Sin botín propio | Probar manadas y maldición |
| Ecosistema | `ecosystem/` | `82fb910` o anterior | Nidos, guaridas, bloques | No se audita a fondo: es de otra cuenta | Probar |
| Priestella | `worldgen/priestella/` | `7e715a9` | Ciudad completa; medición de rendimiento hecha en servidor | En el juego solo se probó la franja; documento de decisiones viejo | Confirmar la decisión y recorrerla |
| Regiones y estructuras | `worldgen/`, `map/`, `structure/`, `data/mzcheckpoint/regions/` | `765c4e4` | 8 grupos, 6 carpetas de estructuras; dimensiones `garden` y `pocket` | Sin probar visualmente; permiso de los autores del mapa sin confirmar | Mundo nuevo con `rezero_map` |
| Jardín, Santuario, barrera, cristales, Lifaus, brujas | `garden/`, `sanctuary/`, `barrier/`, `crystal/`, `lifaus/`, `witch/` | anteriores | En `main` | Sin revisión nueva en esta auditoría | Regresión |
| Port de armas, magia, protecciones, espíritus, trajes | `weapon/`, `arsenal/`, `spirit/`, `outfit/` | `ec75470` | Errores de compilación ya corregidos | Recursos de otro mod sin permiso de distribución (`CREDITOS_MOD_AMIGO.md`) | Decidir qué se distribuye |
| Enciclopedia | `encyclopedia/` | `c125791` | Catálogo y fichas consistentes (analizador) | — | Probar desbloqueos |

### Implementado en ramas sin integrar
Nada.

### Parcialmente implementado
| Sistema | Archivos | Último commit | Qué hay | Qué falta | Próximo paso |
|---|---|---|---|---|---|
| Exploración | `explore/`, `data/mzcheckpoint/explore/` | `64274df` | 5 sitios, pistas, secretos, 2 criaturas, por comando | Colocación automática (solo diseño: `docs/exploracion/DISENO_COLOCACION.md`), NPC, misiones | Probar un sitio antes de automatizar |
| Valdoria | `valdoria/` | `3f4f85d` | Pueblo y bosque generados por código | NPC, diálogos, misiones | Recorrer el pueblo |
| NPC de personajes | `npc/` | `7dc5ffc` | Rem, Ram, Emilia, Reinhard con `/summon` | Comportamiento, ubicación, relación con Valdoria | Decidir dónde viven |
| Campaña del Arco 1 | `campaign/` | `765c4e4` | Origen, despertar, llegada, `/zeroarco` | Misiones, confianza, ataque, jefe, cinemáticas | Aprobar decisiones |

### Solo documentado
| Sistema | Documento | Último commit | Problemas | Próximo paso |
|---|---|---|---|---|
| Daño localizado y pérdida de miembros | `DANO_LOCALIZADO_ETAPA1.md` | `200de89` | Sin código; el diseño no prevé cinemática de pérdida, solo de muerte | Confirmar antes de implementar |
| Misiones y personajes de Valdoria | `docs/arco1/` | — | Sin motor de misiones | Diseñar el motor primero |

### Pendiente de desarrollo
Sistema de misiones (incluido Mathers, que hoy es solo terreno y estructuras), habitantes de Valdoria, atril, gemas de protección, generación automática de sitios, voces de las líneas nuevas, seis especies con GeckoLib (sin código, diseño ni recursos en el repositorio).

### Bloqueado por decisiones de diseño
| Tema | Decisión necesaria |
|---|---|
| Arco 1 | Las 9 de `docs/arco1/APROBACIONES_PENDIENTES.md` (el código ya asume algunas) |
| Priestella | Confirmar que la ciudad completa queda aprobada |
| Petelgeuse | Desenlace definitivo y qué pasa con su Factor |
| Echidna | Las tres pruebas (aplazadas a pedido tuyo) |
| Fauna de seis especies | Cuáles son y si las tiene otra sesión |
| Distribución | Permisos del mapa y de los recursos de otro mod |
| «Cuña de Resonancia de Flugel» | El nombre del objeto revela «Flugel»: renombrar o no |

## Documentación corregida
Encabezados «sin compilar» de Petelgeuse, cueva, Valdoria, Culto, exploración, Od Lagna y `QA.md`; contradicción sobre criaturas en `EXPLORACION.md`; nota en `docs/priestella/ESTADO_Y_DECISIONES.md`. No se reescribió el historial de `CAMBIOS.md`: sus «sin compilar» valen para su fecha.

## Límites
El historial de la copia es parcial (clon superficial), así que «`82fb910` o anterior» indica que no hay un commit más preciso. «Sin problemas» significa que no encontré ninguno leyendo, no que no los haya.
