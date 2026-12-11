# Olor de la Bruja (M1 del rework de sistemas)

El olor es el **miasma de la Bruja de la Envidia** que queda pegado a quien vuelve de la muerte. No es una barra de corrupción.

## 1. Qué dice el canon

### Confirmado
- **Origen:** el olor procede de Return by Death, el poder que otorga la Bruja de la Envidia.
- **Crece con cada bucle:** "cada vez que vuelve, Subaru apesta más y más al olor de la Bruja de la Envidia" (resúmenes de la novela ligera). La sombra de la Bruja se hace más visible a medida que se acumulan las muertes.
- **Quiénes lo perciben:**
  - las mabeasts (los Wolgarm del arco 2 acuden atraídos por el olor);
  - el Culto;
  - Rem, Garfiel y Ryuzu.
- **Quién no lo percibe:**
  - Ram, porque perdió su cuerno;
  - el propio Subaru.
- **Intentar revelar Return by Death:**
  - unos brazos negros detienen el tiempo y le aprietan el corazón;
  - Subaru llegó a usarlo como cebo ("una forma muy dolorosa de ser cebo"), así que atrae a las mabeasts.
- **El Santuario de Echidna:** su reino está protegido de la influencia de Satella. Allí Subaru puede hablar de su poder.

### No confirmado
- Que el olor **se disipe** con el tiempo. No encontré fuentes que lo afirmen.
- Que lo perciban las criaturas comunes o los animales.

## 2. Reglas implementadas

| Regla | Valor | Estatus |
|---|---|---|
| Sedimento: +20 por cada Return by Death, nunca baja | tope 600 | **Canon** (crece con cada bucle) |
| Olor fresco: +150 por cada Return by Death | — | **Adaptación** |
| El olor fresco se disipa mientras el jugador vive | vida media de 12 min de juego | **Adaptación** |
| Total = sedimento + fresco | 0..1000; niveles 150/400/700/900 sin cambios | Compatibilidad |
| Un cambio negativo (por ejemplo, de una divergencia) | solo resta olor fresco | Adaptación |
| Sin efectos ni eventos de la Bruja en el Jardín | — | **Canon** (el reino de Echidna está protegido) |

### Por qué hay dos capas
- **Sin olor fresco**, todo sería permanente: tras una partida larga, el mundo quedaría siempre en el nivel máximo y las reacciones dejarían de significar algo.
- **Con olor fresco**, el momento más intenso es justo después de volver, y varias muertes seguidas se acumulan. Esto encaja con que el canon ata el olor a cada regreso, pero la disipación **no es canon**, y por eso está marcada como adaptación.
- **El sedimento sí respeta el canon:** crece con cada vuelta y no se borra.
- **El tope de 600** hace que los niveles 3 y 4 solo se alcancen poco después de morir.

### Progresión (muertes seguidas, sin tiempo para que se disipe)

| Nivel | Se alcanza en la muerte |
|---|---|
| 1 | 1 |
| 2 | 3 |
| 3 | 5 |
| 4 | 6 |

- Después de muchas horas de vida, solo queda el sedimento: nivel 1 tras 8 muertes y nivel 2 tras 20.
- Todas las constantes están en `witch/ScentModel.java`.

## 3. Cambios respecto del sistema anterior
- **Ganancia por muerte:** antes era +60, o +100 si la muerte era rápida, con −5 por minuto. Ahora hay dos capas, y el bonus por morir rápido desaparece: las muertes seguidas ya se acumulan solas.
- **Comportamientos retirados** (no hay canon que diga que las criaturas comunes huelen a la Bruja):
  - los monstruos vanilla en 24 bloques ya no te toman como objetivo;
  - los animales vanilla ya no huyen.
  
  Las reacciones de las mabeasts (`mabeast/`, `ecosystem/`) y del Culto (`cult/`) se mantienen. Se profundizan en M3.
- **Lo que no cambia:** los eventos de presencia actuales de `WitchService` (susurro, pulso, silueta, mensaje). Se reemplazan en M2.

## 4. Lo que ve el jugador
- **Qué representa:** la sombra de la Bruja en los bordes de la vista (`client/witch/WitchClient.java`, textura `textures/gui/witch_shadow.png` generada por `tools/generar_sombra_olor.py`). No representa el olor, que el portador no percibe.
- **Intensidad:**
  - en el nivel 0 no aparece;
  - aumenta con el nivel y con el olor fresco;
  - es mucho más fuerte en la oscuridad;
  - respira de forma lenta e irregular.
- **Se oculta:**
  - en el Jardín;
  - con la interfaz oculta;
  - en espectador;
  - durante cualquier cinemática del mod.

## 5. Datos y multijugador
- **Formato del guardado:** sigue siendo ZCM1. Se añade el registro `w2 <sedimento> <fresco>` y se sigue escribiendo el total en `w`, así que una versión anterior del mod lo lee sin problemas.
- **Migración:** un guardado sin `w2` se reparte así: lo que explican las muertes ya sufridas pasa a sedimento y el resto a fresco. El total no cambia.
- **Sincronización:** cada jugador recibe solo su propio olor (`ScentPayload`) cuando cambia, o como mínimo cada 30 s.

## 6. Tabú de Return by Death: propuesta (no implementada)

### Canon
- **Desencadenante:** la intención de contarlo a otra persona, ya sea hablando o por escrito. No basta con pronunciar ciertas palabras.
- **Efecto:** el tiempo se detiene para él, aparecen brazos de sombra y siente un dolor extremo en el corazón. No muere.
- **Si insiste:** puede morir la persona que escucha, como ocurrió con Emilia.
- **Excepción:** no ocurre en el reino de Echidna.
- **Consecuencia:** el olor se intensifica y atrae a las mabeasts.

### Adaptación propuesta
- **Acción deliberada:** el jugador tendría que confesar a alguien concreto, por ejemplo agachado y usando la mano vacía sobre otro jugador o un NPC, o con un comando `/confesar <jugador>`. No habría detección de palabras en el chat.
- **Resultado:**
  - congelación visual del tiempo para el que confiesa;
  - aparición de la mano;
  - dolor no letal;
  - pico de olor fresco;
  - la confesión **nunca llega** al otro jugador.
- **Fuera del alcance:** no se mataría al oyente salvo que lo apruebes expresamente.
- **Excepción del Jardín:** en el Jardín no pasaría nada y la confesión sí llegaría.

**Pendiente de tu aprobación antes de programarla.**

## 7. Fuentes
- [Resúmenes de la novela ligera (Pastebin)](https://pastebin.com/HFsXnrTz)
- [TV Tropes: Subaru Natsuki](https://tvtropes.org/pmwiki/pmwiki.php/Characters/ReZeroSubaruNatsuki)
