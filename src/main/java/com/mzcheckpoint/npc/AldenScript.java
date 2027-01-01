package com.mzcheckpoint.npc;

import java.util.List;

/** Alden, el posadero: cálido, observador, habla como quien sirve un plato. Encargo: limpiar las seis mesas del salón. */
public final class AldenScript extends TownScript {
    public AldenScript() {
        // las seis mesas (valdoria/Village#inn)
        super("El posadero", "Alden", List.of(new int[] {21, 1, -17}, new int[] {26, 1, -17}, new int[] {31, 1, -17},
            new int[] {21, 1, -11}, new int[] {26, 1, -11}, new int[] {31, 1, -11}), 0, new Reward("minecraft:bread", 3));

        node("first", "worried", "wave", "Pasa, pasa, que entra frío.", "Vaya, no pareces de por aquí. ¿Estás perdido?");
        node("first_known", "happy", "wave", "Así que eres la cara nueva de la que me hablaron.", "Pasa. Aquí se habla mejor sentado.");
        node("unnamed", "happy", "nod", "Otra vez por aquí. Buena señal.", "Con las prisas ni nos presentamos.");
        label("first_lost", "Creo que sí.");
        node("first_lost", "happy", "nod", "Pues llegaste a buen sitio para estarlo.", "Sea cual sea tu historia, primero necesitas descansar.");
        label("first_here", "Depende de dónde sea «aquí».");
        node("first_here", "neutral", "gesture", "Valdoria. Si el nombre no te dice nada, con más razón: siéntate.");
        label("first_rude", "No te importa.");
        node("first_rude", "neutral", "", "Puede ser. La sopa igual está caliente.");
        label("name", "¿Cómo te llamas?");
        node("name", "happy", "serve", "Alden. Posadero, cocinero y, cuando hace falta, el que separa las peleas.",
            "Esta es mi posada. Pregunta lo que quieras sobre ella, o sobre Valdoria.");
        node("name_rude", "neutral", "nod", "Mira, ahora sí preguntas. Alden.", "Esta es mi posada. Aquí los modales se perdonan una vez.");
        label("again", "Ya me lo dijiste, Alden.");
        node("again", "worried", "", "*Alden deja el trapo y te mira un largo rato.", "¿Cómo sabes mi nombre? No te había visto en mi vida.", "...Siéntate. Estás pálido.");

        node("back", "worried", "react", "*Alden frunce el ceño, como si buscara algo que se le escapa.",
            "Qué raro. Juraría que esta mañana ya habíamos tenido esta charla.", "Será el sueño. Tienes cara de no haber dormido nada.");
        node("alarm", "worried", "armed", "¡Adentro, rápido! Cuando Serah grita, no se discute.");
        node("armed", "worried", "armed", "Eso no te hace falta para hablar conmigo. Guárdalo, ¿sí?");
        node("victory_rude", "happy", "laugh", "¿Te acuerdas de que me dijiste que no me importaba?",
            "Pues resulta que sí. Estuviste en ese camino y volviste. La casa invita.");
        node("victory_lost", "happy", "gesture", "Llegaste preguntándote si estabas perdido.",
            "Anoche sabías muy bien dónde pararte. Hoy la casa invita.");
        node("victory", "happy", "gesture", "Todavía huele a humo, pero el pueblo sigue en pie.",
            "Se cuenta que estuviste en el camino cuando cayó esa cosa.", "Hoy la casa invita.");
        node("ready", "happy", "nod", "Huele a madera limpia. ¿Fuiste tú?");
        node("after", "happy", "laugh", "Desde que limpiaste las mesas, los clientes preguntan qué pasó.", "Les digo que contraté ayuda. No me creen.");
        node("village", "happy", "gesture", "En un pueblo chico todo se sabe.", "Ya me contaron que anduviste dando una mano por ahí.");
        node("night", "worried", "", "Las puertas se cierran temprano últimamente. No es costumbre.");
        node("friend", "happy", "nod", "Ahí estás. Te guardé el lugar junto al fuego.");
        node("day1", "happy", "wave", "Llegas a tiempo, todavía queda pan.");
        node("day2", "neutral", "nod", "¿Otra vuelta por el pueblo? Con las botas limpias, por favor.");
        node("day3", "happy", "gesture", "Hoy hay guiso. Ayer también, pero hoy tiene zanahoria.");

        label("news", "¿Qué hay de nuevo?");
        label("place", "¿Qué es este lugar?");
        node("place", "neutral", "gesture", "Un pueblo chico. Cultivamos, cazamos y vendemos lo que sobra.", "Lo más emocionante del año suele ser una vaca suelta.");
        label("people", "¿Quiénes viven aquí?");
        node("people", "neutral", "point", "Liria cura, Daren golpea hierro, Serah vigila, Maelis lee.", "Yo les doy de comer a todos.");
        label("self", "¿Siempre fuiste posadero?");
        node("self", "neutral", "gesture", "Fui carretero. Dormí en demasiadas posadas malas.", "Un día me dije que alguien tenía que hacer una buena.");
        label("rumor", "¿Se comenta algo raro?");
        node("rumor0", "worried", "", "Un viajero pagó tres noches y durmió una.", "Su mochila sigue arriba.");
        node("rumor1", "worried", "gesture", "Serah dice que por las noches el bosque está demasiado callado.", "Y a Serah no la asusta el silencio así nomás.");
        node("rumor2", "worried", "point", "Ya conoces a medio pueblo, así que te lo digo.", "Si algo pasa, esta posada tiene paredes gruesas. Que vengan todos aquí.");
        node("rumor3", "neutral", "gesture", "Ahora se habla de una sola cosa.",
            "De dónde salió esa bestia, nadie lo sabe. Y prefieren no preguntarlo con la boca llena.");
        label("help", "¿Por dónde empiezo a ayudarte?");
        node("help", "happy", "nod", "Por las mesas, que es por donde empecé yo.",
            "Las seis del salón, una por una. El trapo está donde lo dejes.");
        label("remind", "¿Qué tenía que hacer?");
        node("remind", "neutral", "point", "Las seis mesas del salón. Con clic derecho, una por una.");
        label("thanks", "Las mesas están listas.");
        node("thanks", "happy", "serve", "Buen trabajo. Toma, pan de hoy.", "Aquí el que ayuda, come.");
        label("lodging", "No tengo dinero ni dónde dormir.");
        node("lodging", "worried", "gesture", "*Alden te mira las botas, la ropa, la cara de cansancio.",
            "¿Ni un nombre de pueblo, ni una moneda? Está bien. No voy a sacarte más de lo que tengas.",
            "Tengo una habitación libre y la olla nunca se vacía.", "A cambio me ayudas con el trabajo de la posada. ¿Trato?");
        label("errand", "¿Hay algo más que hacer?");
        node("errand", "happy", "serve", "Ya que preguntas: Daren se olvida de comer cuando la fragua está encendida.",
            "Llévale esto. La forja es donde suena el martillo.", "Y no dejes que te diga que no tiene hambre.");
        label("errand_lost", "Perdí la comida de Daren.");
        node("errand_lost", "neutral", "serve", "Pasa en las mejores posadas. Toma otra, y esta vez no la mires con tantas ganas.");

        label("errand_liria", "¿Hace falta algo más?");
        node("errand_liria", "happy", "serve", "Liria me pidió frascos y todavía los tengo aquí.",
            "Llévaselos. Su casa es la del jardín cercado.", "Si te mira las pupilas, no te asustes. Lo hace con todos.");
        label("errand_liria_lost", "Perdí los frascos de Liria.");
        node("errand_liria_lost", "worried", "serve", "Me quedan unos pocos. Estos con cuidado, ¿sí?");

        label("meeting", "¿Qué estás preparando?");
        node("meeting", "happy", "laugh", "Comida para medio pueblo. Toca reunión en la plaza.",
            "Ve para allá. Yo llevo la olla, y si Daren dice que no viene, viene.");

        label("stay", "Ya pasó todo.");
        node("stay", "happy", "serve", "Pasó. Mañana se levantan las barricadas y se arregla lo que haga falta, entre todos.",
            "Llegaste sin nada y sin que nadie te conociera.", "Hoy te conocen. La habitación es tuya, si quieres quedarte.",
            "No como pago. Como casa.");

        label("bye", "Me voy.");
        node("bye", "happy", "wave", "La puerta queda abierta.");
    }

    @Override
    public String objectiveMessage(int done) {
        return done >= objectives().size() ? "Mesas limpias. Avísale a Alden." : "Mesa limpia (" + done + "/" + objectives().size() + ")";
    }

    @Override
    protected String tell(VillageLog.Entry e, long today) {
        String when = when(e.day(), today);
        return switch (e.type()) {
            case ARRIVAL -> when + " llegó " + e.data() + ". Le guardé un plato caliente.";
            case THREAT -> when + " Serah vio " + e.data() + ". Cerré la puerta con la tranca.";
            case QUEST -> when + " me contaron que " + e.data().substring(e.data().indexOf('|') + 1) + " le dio una mano a "
                + capital(e.data().substring(0, e.data().indexOf('|'))) + ".";
            case PLANT -> when + " Liria entró feliz: encontró " + e.data() + " en su jardín.";
            case ORDER -> null;
        };
    }

    @Override protected String quiet() { return "Nada nuevo. Pan, sopa y la misma gotera. Y así está bien."; }

    @Override public String welcome() { return "¡Bienvenido! Siéntate donde quieras, ahora te atiendo."; }

    @Override
    public List<String> story(Context c) {
        if (c.story() == 0) return List.of("lodging");
        if (c.story() == 1 && c.progress().quest == NpcProgress.Quest.DONE) return List.of("errand");
        if (c.story() == 2 && !c.parcel()) return List.of("errand_lost");
        if (c.story() == 3) return List.of("errand_liria");
        if (c.story() == 13) return List.of("meeting");
        if (c.story() == 21) return List.of("stay");
        return c.story() == 4 && !c.parcel() ? List.of("errand_liria_lost") : List.of();
    }

    /** Alden pide ayuda recién cuando ya le dio techo. */
    @Override protected boolean offersHelp(Context c) { return c.story() >= 1; }

    @Override public String struck() { return "¡Eh! En mi posada no. Eso no se olvida tan fácil."; }
}
