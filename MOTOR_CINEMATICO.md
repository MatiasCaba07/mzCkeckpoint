# Motor cinematográfico de ZeroCheckpoint (rama `feature/motor-cinematico`)

Estado: **fase 1 = núcleo + demo de prueba**. Ninguna cinemática existente usa todavía el motor. Sin probar en el juego.
Backup: rama `backup/pre-motor-cinematico` (estado de `feature/worldgen-regiones` antes de empezar).

## 1. Qué hace realmente Immersive Cinematics (IC 0.4.0, NeoForge 1.21.1, licencia MIT, © ShanZhi)

Analizado el código descompilado (520 clases). Resumen verificado en el código:

- **Guion en JSON** con pistas (CAMERA, AUDIO, ADJUST, EVENT) y *clips* en segundos. Un clip de cámara es un contenedor de propiedades animadas por *keyframes*
  (`position.x/y/z`, `yaw`, `pitch`, `roll`, `fov`, `zoom`, `look_at*`...).
- **Interpolación entre keyframes: siempre lineal** (ángulos por el camino corto, `zoom` geométrico, enums en escalón). **No hay easing por keyframe.**
- **Trayectorias curvas** (Bezier, Catmull-Rom, B-spline, NURBS, Hermite, clotoide, elipse, Fourier...) existen, pero solo actúan si el guion declara un
  `PathBinding` entre **dos** nodos de posición adyacentes; no es el comportamiento por defecto. Reparametrizadas por longitud de arco.
- **Ángulos con Euler escalar** (`wrap180`), sin cuaterniones ni slerp. En transiciones el *pitch* se mezcla linealmente.
- **Mirar a entidades/puntos**: `look_at` (jugador, coordenada, entidad con punto de la caja, bloque), selectores con *lock*, refresco, cambio suave entre
  objetivos (smoothstep, en tiempo de pared). **No hay suavizado continuo del seguimiento** (hay que añadir un modelo `motion_*` de resorte/inercia).
- **Transiciones** `cut` / `morph` entre clips adyacentes, **centradas en la frontera**, por canal (BLEND/HOLD/CUT), curva por canal, interrupción BLEND/SNAP.
  La posición se mezcla lineal por componente.
- **Handheld** (`cam_breath_*`): ruido Perlin/seno/trauma sumado a yaw/pitch/roll con el tiempo local del clip (determinista). Sin ruido de posición.
- **Modelos de suavizado** (`motion_*`): exponencial, resorte analítico, inercia, curvas CSS-bezier; encadenables y mezclables.
- **Modificadores** (`camera/cover`): offsets constantes por clip o por regla (ADD/MULTIPLY/REPLACE) con prioridad; sin fundido.
- **Tiempo**: segundos de pared por *frame* de render (no ticks, no partialTick); congelado en pausa. `partialTick` solo interpola la posición de las entidades seguidas.
- **FOV/zoom**: `fov / zoom` acotado a [0,1; 170] vía `GameRenderer#getFov`. **Roll** aplicado en el renderizado de *lanes*.
- **Overlays**: barras (letterbox), fundido, imagen, subtítulos, máscara de color; ajuste de color con LUT `.cube` y shaders propios (`ic_*`).
- **Chunks sin cargar**: el cliente informa la posición de la cámara al servidor cada `cameraCenterReportInterval` ticks; el servidor, durante
  `ServerChunkCache#move`, sustituye temporalmente la posición del jugador por la de la cámara para que carguen y se sigan chunks/entidades alrededor
  de ella (`ServerChunkCacheCameraMixin`, `ChunkMapMixin`, `CameraCenterManager`; también permite el *spawning* cerca de la cámara). Se libera por
  fin de guion, timeout, desconexión o fallo.
- **Lanes**: varias cámaras renderizadas a la vez y compuestas en pantalla (picture-in-picture, máscaras). No mezcla estados entre cámaras.
- **Audio**: pistas de audio y modo de oyente (cámara o jugador); silencia ambiente/música según mixins.
- **Eventos**: reglas/triggers en servidor (comandos con límite de ritmo); *skip* con votación; salida por razones tipificadas.
- **No hace**: quaterniones/slerp, easing por keyframe, spline multi-punto por defecto, órbita dedicada, colisión de cámara contra bloques, shake de
  posición/FOV, predicción del objetivo, cámara de respaldo si la entidad no existe, fundido de modificadores.

## 2. Nuestro sistema actual (auditado)

- Cada cinemática calcula su cámara a mano en su propio cliente (`GardenIntroClient`, `GardenExitClient`, `ReviveCinematic`) con líneas de tiempo puras
  (`GardenEntryTimeline`, `GardenExitTimeline`, `RbdTimeline`) y constantes. Funciona y está probado en juego, pero **no hay motor común**.
- Las escenas de la Ballena (`SceneClient`/`SceneScript`, de otra instancia) son lo más cercano a un motor: tiros con FOV y *roll*. **No se tocan.**
- Carencias frente a IC / a la dirección real de cine: sin keyframes con easing por tramo reutilizables, sin trayectorias multi-punto con velocidad
  controlada, sin *look-at* a entidades con seguimiento suave, sin morph entre planos (solo cortes con *flash*), sin *handheld* determinista común, sin
  *roll* ni FOV animados fuera de la Ballena, sin guarda contra paredes/chunks sin cargar, sin devolución suave de la cámara.
- Ventajas que se **conservan**: sincronización por ticks con sonido y animaciones de entidades en servidor, props en `block_display`, skins reales,
  recuperación segura ante muerte/desconexión.

## 3. Qué se adoptó de IC y qué se mejoró

| Técnica | IC | ZeroCheckpoint (`com.mzcheckpoint.direct`) |
|---|---|---|
| Keyframes | lineales | **por tramo con easing** (`Track`, smoother/bezier CSS) |
| Trayectoria | recta salvo `PathBinding` | **spline Catmull-Rom centrípeta multi-punto por defecto**, velocidad por longitud de arco, extensión recta fuera de 0..1 (`Spline`, `Orbit`) |
| Look-at | punto crudo | **objetivo vivo + resorte exacto** (`Spring3`), independiente de los fps |
| Transiciones | morph centrado, lineal por componente | morph centrado (igual idea) + **FOV en dominio logarítmico**, flash y dip bajo overlay (`Sequence`) |
| Handheld | Perlin en yaw/pitch/roll | ruido determinista + **trauma que decae** + bamboleo de posición mínimo (`Handheld`) |
| Chunks | cámara informada al servidor, centro virtual | **guarda en cliente**: bloque con colisión o chunk sin cargar = pared; la cámara se frena (`CameraGuard`). Para cámaras lejos del jugador haría falta un ancla de servidor (no implementado) |
| Devolución | — | **morph suave** de la cámara a los ojos del jugador al terminar o abortar |
| Control | bloquea entrada | **nunca bloquea**: saltar/agacharse 0,4 s, daño, muerte, cambio de nivel o desconexión terminan la escena |
| Formato | JSON + editor web | **código** (planos con builder); sin editor ni lanes (fuera de alcance) |

Licencia: IC es MIT. No se copió código; se adaptaron las ideas. Si en fases futuras se copia algún fragmento, hay que conservar el aviso de copyright de MIT.

## 4. Demo de prueba (`/zerocine demo`, `/zerocine stop`)

Comando de cliente. 4 planos, 21 s, con el jugador y la entidad viva más cercana (o un punto 5 bloques delante):
1. **Grúa** con *look-at* entre el jugador y el sujeto (spline de 3 puntos, FOV 52→66, handheld calmo).
2. **Órbita** alrededor del sujeto (75°, radio 6→4, roll ±2,5°, push-in de FOV 68→56). Transición anterior: *morph* de 1,2 s.
3. **Sobre el hombro** del jugador mirando al sujeto (handheld con temblor inicial que decae). Transición anterior: *flash* blanco de 0,3 s.
4. **Dolly zoom** (la cámara se aleja 3,2→7,5 y el FOV se cierra 70→~33 para mantener el tamaño del sujeto). Transición anterior: *morph* de 1 s.
Barras de letterbox (0→11 %→0). Al final, la cámara vuelve a los ojos del jugador con un morph de 0,9 s.

Qué mirar al probarla: suavidad del arranque y frenado de cada plano; que el *look-at* tenga peso (no clave de golpe); que los morphs no salten; que el flash
quede natural; que la cámara no atraviese paredes; que al final no haya salto al volver.

## 5. Límites conocidos de esta fase

- **No probado en el juego.** Solo hay pruebas puras (`DirectorSim`, 89 comprobaciones) y compilación en CI. APIs de 1.21.11 sin verificar: `Level#hasChunk`,
  `BlockState#getCollisionShape`, `Minecraft#isPaused`, `GameRenderer#getFov` (el mixin usa `require = 0`), rotación del `Camera` por reflexión para el roll.
- El HUD de Minecraft no se oculta (las barras lo tapan en parte). Ocultarlo requiere el gancho de overlay compartido con `GameRendererMemoryMixin`; queda para la integración.
- Sin sonido ni eventos de servidor sincronizados todavía (la demo es solo cámara). La sincronización por ticks con el servidor sigue en los sistemas actuales.
- Los dos mixins nuevos se añadieron a `mzcheckpoint.mixins.json` (archivo compartido): solo se agregaron dos líneas; los mixins existentes no se tocaron.
- Sin cámara lejos del jugador (necesitaría el ancla de servidor).

## 6. Próximos pasos (tras evaluar la demo)

1. Ajustar curvas/tiempos según tu opinión de la demo.
2. Ocultar HUD y bloquear solo lo imprescindible, con recuperación segura.
3. Puente de eventos: plano ↔ ticks de servidor (sonido, gestos de Echidna).
4. Migrar, de a una y con tu aprobación, las cinemáticas del Jardín y Return by Death al motor (conservando sus ventajas actuales).
