# Diálogos

## 1. Motor común (sin cambiar a Echidna)

Piezas propuestas en `dialogue/`: los records `Beat`, `Opt`, `Node` salen de `EchidnaDialogue`; `DialogueScript` contiene la parte genérica de `CeremonyScript` (cola de frases, menú, pausas); una sesión por jugador.

- `TeaCeremony` conserva su flujo (sentarse, servir té, avisos, despertar), textos, voces y `/zerotea pick`.
- `DialogueMenuPayload` gana un campo con el comando de respuesta; por defecto `zerotea pick`.
- El menú admite 16 opciones; aquí no se pasa de 6.
- El servidor valida: sesión propia, opción ofrecida, distancia ≤ 6 y NPC libre. Las acciones se ejecutan al entrar al nodo, una sola vez.
- Verificación: `EchidnaSim` debe dar lo mismo antes y después.

Notación: `[condición]` · `→nodo` · `{acción}` · T = confianza (0–3).

## 2. Alden
**Primer encuentro**
> Vaya, no pareces de por aquí. ¿Estás perdido?
- «Creo que sí.» → *Bueno, sea cual sea tu historia, primero necesitas descansar.* {T+1}
- «Depende de dónde sea «aquí».» → *Valdoria. Si el nombre no te dice nada, con más razón: siéntate.*
- «No te importa.» → *Puede ser. La sopa igual está caliente.*

**Saludo diario:** *Llegas a tiempo, todavía queda pan.* / [noche] *Las puertas se cierran temprano últimamente. No es costumbre.*

| Tema | Desbloqueo | Respuesta |
|---|---|---|
| ¿Qué es este lugar? | inicio | *Un pueblo chico. Cultivamos, cazamos y vendemos lo que sobra. Lo más emocionante del año suele ser una vaca suelta.* |
| ¿Quiénes viven aquí? | inicio | *Liria cura, Daren golpea hierro, Serah vigila, Maelis lee. Yo les doy de comer a todos.* |
| ¿Qué ocurre en el bosque? | 1.4 | *Un viajero pagó tres noches y durmió una. Su mochila sigue arriba.* |
| ¿Puedo ayudarte? | 2.1 | {inicia A2} *Siempre. Empieza por las mesas.* |
| Sobre la reunión | 2.7 | *Cuando la gente tiene miedo, conviene que coma junta.* |
| Me voy | siempre | *La puerta queda abierta.* |

**Ataque:** *¡Todos dentro! ¡No se queden en la calle!* · *Tú también. …No, ya veo que no vas a entrar. Vuelve, ¿me oyes?*
**Tras el jefe:** *No sé de dónde viniste, pero Valdoria te debe mucho.*
**Despedida:** [T≥2] *Tu habitación no la voy a alquilar.* [T<2] *Buen viaje. Come algo antes.*

## 3. Liria
**Primer encuentro**
> No recuerdo haberte visto antes. ¿Vienes de otra región?
- «No me acuerdo.» → *¿No te acuerdas, o no quieres? …Me creo lo primero. Te tiembla la mano.* {T+1}
- «De muy lejos.» → *Tan lejos que miras el tomillo como si fuera un animal raro.*
- «Del bosque.» → *Entonces ten cuidado. Últimamente pasan cosas extrañas.*

| Tema | Desbloqueo | Respuesta |
|---|---|---|
| ¿Qué plantas usas? | inicio | *Las que no te matan si me equivoco un poco. Las otras están en el estante de arriba.* |
| ¿Puedes enseñarme? | 2.3 | {inicia recolección} *Mira primero la hoja por debajo.* |
| ¿Qué sabes de las criaturas? | 3.1 | *Un lobo muerde para comer. Lo que mordió a esta oveja no la tocó después.* |
| ¿Qué es una maldición? | 3.4 | *Un lazo. Algo entra por la herida y sigue unido a quien la hizo.* |
| ¿Cómo estoy? | 3.5 | [T≥2] *Peor de lo que te dije ayer. No quería asustarte sin estar segura.* [T<2] *Vivo. Vuelve mañana.* |

**Descubrimiento:** *Esto no es una herida normal. Hay algo en la muestra que no debería estar aquí.*
**Ataque:** *Trae a los heridos. ¡Y deja de sangrar en mi mesa limpia!*
**Tras el jefe:** *Derrotamos a la criatura, pero eso no significa que hayas quedado curado.*
**Despedida:** *Te anoté qué hojas sirven. Hice dibujos; no confío en tu memoria.*

## 4. Daren
**Primer encuentro**
> Si vienes buscando armas gratis, llegaste al lugar equivocado.
- «Busco trabajo.» → *Eso es otra cosa. Siempre hay algo que hacer.* {T+1}
- «¿Y con descuento?» → *Fuera de mi yunque.*
- «Solo estoy mirando.» → *Mira desde ahí. Lo rojo quema.*

| Tema | Desbloqueo | Respuesta |
|---|---|---|
| ¿Qué puedes fabricar? | inicio | *Azadas, clavos, herraduras. Espadas, poco: aquí nadie peleaba.* |
| ¿Cómo funciona la herrería? | inicio | *Calientas, golpeas, repites. El secreto es no tener prisa.* |
| ¿Qué materiales necesitas? | 2.4 | {inicia D1} *Hierro y carbón. Sin excusas.* |
| ¿Sabes de las Mabeasts? | 3.1 | *Sé que rompieron una reja que hice yo. Eso no pasa.* |
| Los cristales | 4.1 | *No es forja corriente. Maelis pone el papel, yo las manos, tú las piedras.* |

**Preparación:** *No voy a dejar que esas cosas destruyan lo que construimos.*
**Ataque:** *¡Toma y no lo rompas!*
**Tras el jefe:** *No fue un mal trabajo. Pero no te acostumbres a enfrentarte a cosas así sin preparación.*
**Despedida:** [T≥2] *Le puse una marca mía. Si se rompe, me lo traes.*

## 5. Serah
**Primer encuentro**
> Detente un momento. No te había visto antes. ¿De dónde vienes?
- «No lo sé.» → *Respuesta mala. Pero nadie inventa una tan mala.*
- «Del camino.» → *El camino viene de dos lados. ¿De cuál?*
- «¿Hay algún problema?» → *Todavía no. No es buena idea caminar solo por aquí.*

| Tema | Desbloqueo | Respuesta |
|---|---|---|
| ¿Qué ocurre en la región? | inicio | *Menos pájaros, menos viajeros, más ruidos de noche.* |
| ¿Puedo acompañarte? | 2.3 | [T<1] *No.* [T≥1] *Detrás de mí. Si digo atrás, es atrás.* |
| ¿Qué sabes del bosque? | 2.5 | *Las ruinas son más viejas que el pueblo. No llevo a nadie ahí.* |
| ¿Hay peligro? | 3.3 | *Te miraban a ti. Había tres personas y te miraban a ti.* |
| Las defensas | 4.3 | *Un cristal que falta apaga todo su sector. Cuéntalos.* |

**Ataque:** *¡Mantengan las posiciones!* · *¡No dejen que lleguen a las casas!*
**Tras el jefe:** *No entiendo por qué esa criatura te perseguía, pero no voy a fingir que no lo vi.*
**Despedida:** *Si vuelves, avisa antes de entrar al bosque.*

## 6. Maelis
**Primer encuentro**
> Bienvenido. Si buscas algo sobre esta región, quizá pueda ayudarte. Aunque algunos documentos son bastante antiguos.
- «¿Qué tan antiguos?» → *Algunos usan palabras que ya nadie dice.* {T+1}
- «Busco saber dónde estoy.» → *Empecemos por un mapa.*
- «No me gusta mucho leer.» → *Qué pena. Los libros tienen paciencia.*

| Tema | Desbloqueo | Respuesta |
|---|---|---|
| ¿Qué libros tienes? | inicio | *Cuentas de cosechas, sobre todo. Y unos pocos que no son de nadie de aquí.* |
| ¿Qué sabes de la región? | 2.6 | *El pueblo es joven. El bosque no.* |
| El símbolo de las ruinas | 1.3 + T≥1 | *¿Dónde viste eso? …No, dibújalo otra vez.* |
| ¿Qué son las Mabeasts? | 3.1 | *Bestias con mana. Este registro dice que algunas cazan a través de sus marcas.* |
| ¿Qué son las maldiciones? | 3.5 | *Los textos coinciden en algo: se cortan en el origen. Casi todas.* |
| ¿Qué es Mathers? | 7.3 | ver abajo |

**Descubrimiento de Mathers:** *Conozco a alguien que estudió fenómenos similares. Vive en territorio de Mathers. No puedo asegurarte que pueda ayudarte, pero es nuestra mejor posibilidad.*
**Ataque:** *Los libros primero… no. Las personas primero. Ayúdame con la puerta.*
**Despedida:** *Escribe lo que recuerdes. Aunque parezca poco.*

## 7. Secundarios (saludo · ataque · después)
| | Saludo | Ataque | Después |
|---|---|---|---|
| Elian | *Tengo de todo, menos de lo que vas a pedir.* | *¡Dejen la mercancía!* | *Hoy no cobro. Hoy.* |
| Mira | *Si pisas el surco, lo replantas.* | *Los niños están conmigo.* | *El trigo se recupera.* |
| Tomas | *Esa cerca no se arregla mirándola.* | *¡Trabo la puerta!* | *Voy a necesitar mucha madera.* |
| Nessa | *Prueba y dime si falta sal.* | *Hay agua hirviendo, por si acaso.* | *Coman. Todos.* |
| Orven | *El bosque avisa antes.* | *No es un lobo. Es demasiado grande.* | *Nunca había visto huellas así.* |
| Ruen | *Sin cartas para ti. Todavía.* | *¡Voy a avisar a la torre!* | *Llevo tu nombre en las noticias.* |

## 8. Reacciones a Return by Death
Los NPC no recuerdan. El protagonista puede responder con lo que sabe: una opción extra `[ya lo viví]` cuando la memoria lo permite. El NPC reacciona con extrañeza, sin entender: *¿Cómo sabes eso?*
