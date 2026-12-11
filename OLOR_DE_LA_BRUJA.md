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
  - según la wiki, revelarlo **aumenta la densidad del factor de bruja durante un tiempo corto** y eso atrae a las mabeasts;
  - Subaru llegó a usarlo como cebo ("una forma muy dolorosa de ser cebo").
- **El Santuario de Echidna:** su reino (el Castillo de los Sueños) está protegido de la influencia de Satella. Allí Subaru puede hablar de su poder y el castigo no funciona.

### No confirmado
- Que el olor **acumulado por las muertes** se disipe con el tiempo. No encontré fuentes que lo afirmen. El único aumento temporal documentado es el de revelar Return by Death (ver arriba), no el de morir.
- Que lo perciban las criaturas comunes o los animales.

## 2. Reglas implementadas

| Regla | Valor | Estatus |
|---|---|---|
| Sedimento: +20 por cada Return by Death, nunca baja | tope 600 | **Canon** (crece con cada bucle) |
| Olor fresco: +150 por cada Return by Death | — | **Adaptación** |
| El olor fresco se disipa mientras el jugador vive | vida media **configurable**, 12 min de juego por defecto | **Adaptación** (no es canon ni definitiva) |
| Total = sedimento + fresco | 0..1000; niveles 150/400/700/900 sin cambios | Compatibilidad |
| Un cambio negativo (por ejemplo, de una divergencia) | solo resta olor fresco | Adaptación |
| Sin efectos ni eventos de la Bruja en el Jardín | — | **Canon** (el reino de Echidna está protegido) |

### Por qué hay dos capas
- **Sin olor fresco**, todo sería permanente: tras una partida larga, el mundo quedaría siempre en el nivel máximo y las reacciones dejarían de significar algo.
- **Con olor fresco**, el momento más intenso es justo después de volver, y varias muertes seguidas se acumulan. Esto encaja con que el canon ata el olor a cada regreso, pero la disipación **no es canon**, y por eso está marcada como adaptación.
- **Apoyo parcial en el canon:** la única intensificación temporal documentada del olor es la de revelar Return by Death. Aplicar una capa temporal también a la muerte es una extrapolación nuestra.
- **La vida media es configurable y no definitiva.** Se ajusta en `<mundo>/mzcheckpoint/witch.properties`, clave `freshHalfLifeMinutes` (de 1 a 1440). El archivo se crea con el valor por defecto la primera vez que arranca el mundo. `/zerowitch status` muestra el valor activo.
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
- Todas las constantes están en `witch/ScentModel.java`; la configuración del mundo, en `witch/ScentConfig.java`.

## 3. Cambios respecto del sistema anterior
- **Ganancia por muerte:** antes era +60, o +100 si la muerte era rápida, con −5 por minuto. Ahora hay dos capas, y el bonus por morir rápido desaparece: las muertes seguidas ya se acumulan solas.
- **Comportamientos retirados** (no hay canon que diga que las criaturas comunes huelen a la Bruja):
  - los monstruos vanilla en 24 bloques ya no te toman como objetivo;
  - los animales vanilla ya no huyen.
  
  Las reacciones de las mabeasts (`mabeast/`, `ecosystem/`) y del Culto (`cult/`) se mantienen. Se profundizan en M3.
- **Lo que no cambia:** los eventos de presencia actuales de `WitchService` (susurro, pulso, silueta, mensaje). Se reemplazan en M2.

## 4. Lo que ve el jugador (revisado: presencia sutil en segundo plano)
- **Qué representa:** la sombra negra de la Bruja en los bordes de la vista (`client/witch/WitchClient.java`; reglas en `witch/ShadowVeil.java`; textura `textures/gui/witch_shadow.png` de `tools/generar_sombra_olor.py`). **Es una adaptación:** el olor es olfativo y quien lo lleva no lo percibe. Usa como referencia canónica la sombra negra de la Bruja, más presente cuantas más muertes se acumulan.
- **Pautas de comodidad (las del usuario):**

| Pauta | Cómo se cumple |
|---|---|
| Centro despejado | El 60 % × 60 % central de la textura tiene alfa 0. Solo el 26 % de la pantalla, en la franja exterior, puede oscurecerse. |
| No tapar nada importante | Se dibuja **debajo** del HUD (barra rápida, vida, chat y menús quedan encima). Solo toca los bordes. |
| Sin parpadeos, flashes, distorsión ni movimiento | Es una sola imagen fija. Solo cambia su opacidad, y despacio. |
| Intensidad máxima muy baja | 16 % en las esquinas y de noche con el olor al máximo; unos 8 % de día; el oscurecimiento medio de la pantalla es de unos 3 %. |
| Crece sin llamar la atención | Tarda unos 25 s en llegar a su máximo. El nivel 1 permanente no dibuja nada. |
| Se retira en combate, cinemáticas y visión difícil | Se retira en ~1 s en estos casos: recibir daño o atacar en los últimos 10 s, criatura hostil a menos de 16 bloques, cinemáticas del mod, ceguera, efecto Oscuridad, bajo el agua, en lava, vida ≤ 3 corazones, F1, espectador y el Jardín. |
| Regulable o desactivable | `config/mzcheckpoint-client.properties` (`witchShadow=0..100`, 0 = desactivada) o `/zerosombra <0-100>` / `/zerosombra off` / `/zerosombra`. **Solo es visual:** el olor y sus consecuencias en el servidor no cambian. |

- **Sesión larga simulada** (`ScentSim`, 4 h con ciclo día/noche, muertes y combates):
  - pico de 0,149;
  - visible el 89 % del tiempo, casi siempre por debajo de 0,1;
  - sin saltos: el paso máximo por tick es de 0,0086;
  - unos 200 cambios de dirección en 4 h, todos lentos, provocados por entrar y salir de combate o por la luz.
- **La comodidad real en el juego no está comprobada.** No puedo ejecutar Minecraft; está en la lista de pruebas manuales.

## 5. Datos y multijugador
- **Formato del guardado:** sigue siendo ZCM1. Se añade el registro `w2 <sedimento> <fresco>` y se sigue escribiendo el total en `w`, así que una versión anterior del mod lo lee sin problemas.
- **Migración:** un guardado sin `w2` se reparte así: lo que explican las muertes ya sufridas pasa a sedimento y el resto a fresco. El total no cambia.
- **Sincronización:** cada jugador recibe solo su propio olor (`ScentPayload`) cuando cambia, o como mínimo cada 30 s.

## 6. Tabú de Return by Death: propuesta (no implementada)

### Lo que dicen las referencias

| Hecho | Fuente | Grado |
|---|---|---|
| Al intentar contarlo, unos brazos negros aparecen, detienen el tiempo y le causan un dolor extremo | Resúmenes de la novela ligera; wiki ("la Bruja de la Envidia detendrá el tiempo y le apretará el corazón") | Confirmado |
| No puede contárselo a nadie | Resúmenes de la novela ligera | Confirmado |
| Revelarlo aumenta durante un tiempo corto la densidad del factor de bruja y atrae a las mabeasts | Wiki; TV Tropes (lo usó como cebo) | Confirmado |
| El castigo puede recaer sobre quien escucha: a Emilia le aplasta el corazón la mano de la Bruja | Wiki ("confirmado solo para Emilia", con la explicación exacta desconocida); TV Tropes | Confirmado solo para Emilia; las reglas exactas no se conocen |
| En el Castillo de los Sueños de Echidna no hay castigo | Wiki; resúmenes de la novela ligera | Confirmado |
| Tras revelárselo a Echidna, fuera del Castillo la Bruja poseyó a Emilia y la sombra lo devoró todo | Wiki | Confirmado (arco 4) |
| Si se activa por escrito o por gestos | No lo encontré en las fuentes consultadas | **Sin confirmar** |
| Si cada intento posterior es igual o más grave | No encontrado | **Sin confirmar** |

### Adaptación propuesta
1. **Desencadenante:** una **acción deliberada de confesar** a un destinatario concreto. Por ejemplo, un comando `/confesar <jugador>`, o agacharse y usar la mano vacía sobre otro jugador.
   - **No** se analiza el chat ni se buscan palabras. Así se evita la penalización arbitraria que señalaste, y además el canon ata el castigo a la intención de contarlo, no a un vocabulario.
2. **Efecto sobre quien confiesa** (canon, adaptado):
   - el tiempo se detiene solo para él: congelación visual y silencio durante unos segundos;
   - una mano de sombra;
   - dolor no letal: pérdida de vida con un mínimo de 1 corazón.
3. **La confesión nunca llega** al destinatario (canon: no puede contarlo).
4. **Pico temporal de olor:** se suma a la capa fresca (canon: aumento temporal del factor de bruja que atrae a las mabeasts).
5. **En el Jardín** no hay castigo y la confesión sí llega (canon: excepción del Castillo de los Sueños).
6. **Fuera de la propuesta:**
   - la muerte del oyente: el canon solo la confirma con Emilia y sin reglas conocidas;
   - la posesión o la marea de sombra del arco 4.

   Ambas quedarían como decisiones tuyas. La marea de sombra encaja mejor como manifestación canónica excepcional en M2.

**Pendiente de tu revisión antes de programarla.**

## 7. Fuentes
- [Re:Zero Wiki: Natsuki Subaru](https://rezero.fandom.com/wiki/Natsuki_Subaru) (tabú, factor de bruja, excepción de Echidna)
- [Resúmenes de la novela ligera (Pastebin)](https://pastebin.com/HFsXnrTz)
- [TV Tropes: Subaru Natsuki](https://tvtropes.org/pmwiki/pmwiki.php/Characters/ReZeroSubaruNatsuki)
