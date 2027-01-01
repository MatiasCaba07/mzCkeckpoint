package com.mzcheckpoint.npc;

import java.util.List;

/** Serah, la guardia: trata de usted, habla como si diera un parte y no baja la guardia. Encargo: revisar los faroles. */
public final class SerahScript extends TownScript {
    public SerahScript() {
        // los faroles de los cuatro cruces (valdoria/Village#outskirts)
        super("La guardia", "Serah", List.of(new int[] {-69, 1, 6}, new int[] {6, 1, -68}, new int[] {70, 1, -13},
            new int[] {13, 1, 68}), 0, new Reward("minecraft:shield", 1));

        node("first", "neutral", "react", "Alto. Nombre y procedencia.", "*Espera. No tienes una respuesta que darle.", "Anotado: desconocido. Se queda a la vista.");
        node("first_known", "neutral", "nod", "Me informaron de su llegada.");
        node("unnamed", "neutral", "look", "El desconocido de nuevo.", "Sigue en mi registro sin más datos. El suyo y el mío.");
        label("first_lost", "No sé cómo llegué.");
        node("first_lost", "worried", "nod", "Eso es un parte honesto. Lo prefiero a una buena mentira.", "Esta noche duerma en la posada.");
        label("first_here", "Vengo en paz.");
        node("first_here", "neutral", "nod", "Todos dicen eso. Algunos lo cumplen.");
        label("first_rude", "¿Y tú quién eres?");
        node("first_rude", "angry", "point", "La que decide si cruza esta plaza.", "Modere el tono.");
        label("name", "¿Con quién tengo el gusto?");
        node("name", "neutral", "nod", "Serah, guardia de Valdoria.", "Si ve algo raro, me lo dice a mí antes que a nadie.");
        node("name_rude", "neutral", "nod", "Serah. Guardia.", "Ahora que pregunta bien, respondo bien.");
        label("again", "Ya me diste el alto, Serah.");
        node("again", "angry", "armed", "*La lanza baja apenas un dedo, apuntando hacia ti.", "No he registrado ese encuentro. Y yo registro todo.",
            "Lo tendré presente.");

        node("back", "worried", "look", "Un momento.", "Tengo la sensación de haber hecho ya esta ronda.", "Usted me mira como si supiera algo. No se aleje.");
        node("alarm", "angry", "point", "¡Bajo techo, ahora! Las preguntas después.");
        node("armed", "neutral", "armed", "Arma a la vista dentro del pueblo. Envaine.");
        node("victory_rude", "neutral", "nod", "Su primer registro decía: tono inadecuado.", "Lo corregí: estuvo en el camino cuando hacía falta.");
        node("victory", "neutral", "nod", "Conté a los vecinos tres veces al amanecer.", "No falta nadie.",
            "Usted tuvo parte en eso. Queda registrado, y esta vez lo digo con gusto.");
        node("ready", "happy", "nod", "Viene de los cruces. ¿Informe?");
        node("after", "happy", "nod", "Anoche se vio cada camino desde la torre.", "Buen trabajo. No lo digo seguido.");
        node("village", "neutral", "nod", "Los vecinos hablan bien de usted. Sigo atenta, pero menos.");
        node("night", "neutral", "look", "Turno de noche. Si oye la campana, no salga a mirar.");
        node("friend", "happy", "wave", "Sin novedad. Me alegra verlo entero.");
        node("day1", "neutral", "nod", "Sin novedad.");
        node("day2", "neutral", "look", "Camine por lo iluminado.");
        node("day3", "neutral", "nod", "Lo vi llegar desde la torre. Veo casi todo.");

        label("news", "¿Algún parte?");
        label("place", "¿Qué vigilas?");
        node("place", "neutral", "point", "Cuatro caminos, un bosque y cincuenta personas que dejan la puerta abierta.");
        label("people", "¿Algún vecino problemático?");
        node("people", "neutral", "gesture", "Alden sirve después del toque de queda. Daren forja de noche.",
            "Maelis lee con una vela junto a las cortinas. Liria sale sola al bosque.", "Los cinco faltamos a alguna norma. Yo, a la de dormir.");
        label("self", "¿No descansas nunca?");
        node("self", "worried", "shift", "Descansé una vez. Faltaron dos ovejas y un chico.", "Al chico lo encontré. Desde entonces descanso de pie.");
        label("rumor", "¿Cuál es el estado del pueblo?");
        node("rumor0", "neutral", "look", "Tranquilo. Demasiado, del lado del bosque.");
        node("rumor1", "worried", "point", "Rastros nuevos al oeste, pasando el campamento abandonado. No vaya solo.");
        node("rumor2", "angry", "point", "Algo grande está midiendo nuestras luces.", "Necesito que cada vecino sepa adónde correr. Usted incluido.");
        label("help", "¿Puedo colaborar con la guardia?");
        node("help", "neutral", "point", "Revise los faroles de los cuatro cruces: oeste, norte, este y sur.", "Clic derecho en cada poste. Si alguno falla, quiero saberlo.");
        label("remind", "¿Cuál era la orden?");
        node("remind", "neutral", "point", "Cuatro faroles, uno en cada cruce de salida.");
        label("thanks", "Los faroles están en orden.");
        node("thanks", "happy", "nod", "Recibido. Tome, era de repuesto.", "Espero que no le haga falta.");
        label("roads", "¿Qué caminos conviene evitar?");
        node("roads", "neutral", "point", "El bosque del norte, siempre que pueda. El oeste, pasado el campamento abandonado, nunca solo.",
            "De noche, ningún camino sin farol.", "Si oye aullidos, no investigue. Vuelva y avise.",
            "La guardia no es valentía. Es contar quién falta.",
            "Si busca saber qué había antes de estos caminos, pregunte a la bibliotecaria. Maelis guarda los registros.");
        node("rumor3", "neutral", "look", "Sin rastros nuevos al oeste.",
            "Igual sigo la ronda. Una cosa que nadie conoce puede no venir sola.");
        label("patrol", "¿Puedo acompañarte en la ronda?");
        node("patrol", "neutral", "nod", "Puede. A mi lado, no adelante.", "Si me detengo, usted también.");

        label("tracks", "Pareces preocupada.");
        node("tracks", "worried", "point", "Algo cruzó el camino del oeste, pasado el cruce. No es lobo ni jabalí.",
            "Necesito otros ojos. Mire las huellas, no las siga.");
        label("hunt", "Estoy listo para defender el pueblo.");
        node("hunt", "angry", "armed", "Bien. La esperaremos en el camino del oeste, antes de que llegue a las casas.",
            "Lleve la brea de Daren. Cuando esté ahí, no habrá aviso.");

        label("bye", "Sigue con tu ronda.");
        node("bye", "neutral", "nod", "Circule.");
    }

    @Override
    protected String tell(VillageLog.Entry e, long today) {
        String when = when(e.day(), today);
        return switch (e.type()) {
            case THREAT -> when + ": avisté " + e.data() + " cerca del pueblo. Alarma dada.";
            case ARRIVAL -> when + ": ingresó " + e.data() + ". Registrado.";
            default -> null;
        };
    }

    @Override protected String quiet() { return "Sin avistamientos que informar."; }

    @Override
    public String objectiveMessage(int done) {
        return done >= objectives().size() ? "Faroles revisados. Informa a Serah." : "Farol en orden (" + done + "/" + objectives().size() + ")";
    }

    @Override
    public List<String> story(Context c) {
        if (c.story() == 8) return List.of("roads");
        List<String> out = new java.util.ArrayList<>();
        if (c.story() == 15) out.add("tracks");
        if (c.story() == 19) out.add("hunt");
        if (c.story() >= 9 && c.patrol() == 0) out.add("patrol");
        return out;
    }

    @Override public String struck() { return "Agresión a la guardia. Queda registrado."; }

    @Override public String warning() { return "¡Amenaza cerca! ¡Todos bajo techo!"; }
}
