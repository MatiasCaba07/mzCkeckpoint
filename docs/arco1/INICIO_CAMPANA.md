# Inicio de campaña, despertar y llegada a Valdoria

**Sin compilar ni probar. Pendiente de revisión del diff.**

## Qué hay
| Parte | Estado |
|---|---|
| Valdoria, Gran Bosque, sendero y aparición en los árboles gigantes | Ya existían (`valdoria/`, ver `VALDORIA.md`). No se modificaron |
| Campaña única, despertar y llegada, migración, `/zeroarco` | Nuevo (`campaign/`) |
| NPC, diálogos, misiones, confianza, Mabeasts, jefe, ataques, cinemáticas | No implementado |

## Condiciones de inicio
Hace falta todo esto:
1. El mundo usa las regiones de RezeroMap. Incluye el mundo Predeterminado desde `edde45f`.
2. Hay `mzcheckpoint/origen.properties` válido (`nuevo` o `migrado`).
3. `valdoria.properties` está completo y con sitio.
4. Solo para origen `nuevo` sin campaña: la aparición en el bosque quedó fijada.

Con eso, cada jugador queda registrado al entrar, sin moverlo ni mostrar escenas. Si la condición es temporal (sin origen, Valdoria aún sin registrar o ilegible, jugador no apto, fallo de disco) queda pendiente y se reintenta cada segundo.

Origen compatible: solo la versión `2.0.0` del mod. Al subir la versión hay que agregarla en `ArcOrigin`.

### Origen `nuevo`
Se escribe solo si en ese mismo arranque:
- antes de crear los niveles, `overworldData().isInitialized()` era `false` (prueba principal);
- no había archivos `.mca` (control adicional);
- al terminar de arrancar, el mundo ya estaba inicializado y usa las regiones.

Si no se pudo guardar, ese mundo solo entra por migración.

Contenido: `formato`, `origen`, `mod`, `fecha`, `biomas`, `semilla`. Es un registro de procedencia, no una protección: se puede editar a mano, y una copia del mundo conserva la semilla.

### Migración de un mundo existente
- `/zeroarco migrar`: diagnostica sin escribir.
- `/zeroarco migrar confirmar`: escribe `origen=migrado`. No mueve a nadie, no toca bloques ni inventarios y no reemplaza archivos existentes. No hay orden para deshacerlo.

Exige regiones y Valdoria con sitio. No exige haber aparecido en el bosque.

## Comandos
Para un jugador local o nivel de administrador.

| Orden | Efecto |
|---|---|
| `/zeroarco start [jugador]` | Registra el despertar o informa. **Nunca mueve** |
| `/zeroarco recuperar [jugador]` | Única orden que mueve: lleva al punto de despertar |
| `/zeroarco migrar [confirmar]` | Ver arriba |
| `/zeroarco info` | Origen, despertar, Valdoria, contadores y si se puede leer Return by Death |

`start` para alguien sin registrar exige que esté vivo, en el mundo principal y sin modo espectador.

`recuperar` exige: despertar registrado, no haber llegado, vivo, mundo principal, sin modo espectador, 10 segundos desde la última reaparición y ninguna restauración en curso.

## Lectura de Return by Death (provisional)
`campaign/RbdProbe` lee por reflexión, sin escribir. Exige la estructura completa de `ZeroCheckpoint` y de sus trabajos; cualquier diferencia da `UNKNOWN` y `recuperar` se niega.

Frena solo al jugador que tiene una restauración en curso (`jobs`), una muerte compartida sin reaparecer (`sharedDeaths`) o un bucle sin atender (`loopPending`).

No puede detectar un cambio de comportamiento que conserve los mismos campos.

## Llegada a Valdoria
Cada segundo, para quien ya despertó: `x` de −70 a 54 y `z` de −57 a 70 respecto de la plaza, pies entre 0,5 y 24 bloques sobre el bloque base, en el suelo, vivo, sin montura, sin volar, sin élitros y sin modo espectador. El aviso sale solo después de guardar.

## Persistencia
`arco1.properties` (versión 2) y `origen.properties`, en `<mundo>/mzcheckpoint/`.
- Se escribe un temporal, se fuerza a disco y se mueve con `ATOMIC_MOVE`. Si el disco no lo admite, se mueve sin atomicidad y queda en el registro.
- El estado nuevo solo se adopta si se guardó. Ante un fallo se reintenta a los 30 segundos.
- Un archivo ilegible o inválido bloquea la campaña y no se sobrescribe. Se vuelve a leer al reiniciar el mundo.
- Solo un archivo que no existe cuenta como ausente.

## Multijugador y Return by Death
Una campaña por mundo y progreso por UUID. El progreso no se revierte con una muerte. No cambia Return by Death.

## Limitaciones
- Si `valdoria.properties` está incompleto, el código de Valdoria puede fallar al generar; la campaña se detiene, pero eso no se corrige sin tocar `valdoria/`.
- Los límites del pueblo están copiados en `ArcState`: si cambia `Village.java`, hay que actualizarlos.
- En un servidor sin UUID de cuenta, cambiar el nombre crea otro progreso.

## Prueba manual
- [ ] Mundo nuevo: `info` dice origen `nuevo`, 1 despertar y lectura `IDLE`.
- [ ] Mundo existente: `start` se niega; `migrar` no cambia nada; `migrar confirmar` registra `migrado`.
- [ ] `start` dos veces: no mueve ni cambia números.
- [ ] `recuperar` antes de llegar mueve; después de llegar se niega.
- [ ] Entrar al pueblo a pie: aviso una vez. Volando o por una cueva: nada.
- [ ] Reiniciar: se conservan los números.
- [ ] Segundo jugador: progreso aparte; su muerte no frena `recuperar` del primero.
- [ ] Entrar a caballo: no cuenta hasta desmontar.
- [ ] Tras `migrar confirmar`, los conectados quedan registrados sin volver a entrar.
- [ ] `arco1.properties` con `jugador.abc=1`: campaña bloqueada y archivo intacto.
