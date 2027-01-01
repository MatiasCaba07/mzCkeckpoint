package com.mzcheckpoint.npc;

import java.util.List;

/** Daren, el herrero: frases cortas, desconfiado al principio, habla con las manos ocupadas. Encargo: traer carbón. */
public final class DarenScript extends TownScript {
    public DarenScript() {
        super("El herrero", "Daren", List.of(), 6, new Reward("minecraft:iron_ingot", 3));

        node("first", "neutral", "react", "Mm. Cuidado con las chispas.", "No te conozco.");
        node("first_known", "neutral", "nod", "El forastero. Ya me avisaron.", "Habla, pero no me tapes la luz.");
        node("unnamed", "neutral", "nod", "Volviste.", "Si vas a venir seguido, al menos pregunta a quién molestas.");
        label("first_lost", "Acabo de llegar.");
        node("first_lost", "neutral", "nod", "Se nota. Esas botas no sirven para el barro.");
        label("first_here", "Buena fragua.");
        node("first_here", "happy", "gesture", "Era de mi padre. La levanté dos veces.");
        label("first_rude", "Qué cara de pocos amigos.");
        node("first_rude", "neutral", "", "Tengo los justos.");
        label("name", "¿Cómo te llamas?");
        node("name", "neutral", "nod", "Daren. Herrero.", "Si quieres saber qué hago, mira. Sale más rápido que explicarlo.");
        node("name_rude", "neutral", "", "Daren.", "No toques el yunque.");
        label("again", "Te llamas Daren.");
        node("again", "angry", "armed", "*El martillo se detiene a mitad del aire.", "¿Quién te dijo?", "...Da igual. Si preguntas por mí, pregúntame a mí.");

        node("back", "worried", "react", "Espera.", "Ya templé esta pieza. Me acuerdo de haberlo hecho.", "Y está cruda. ...Demasiado humo aquí.");
        node("alarm", "angry", "armed", "Si entran, que entren por el martillo primero.");
        node("armed", "neutral", "examine", "Si vienes a pelear, afílala antes. Si no, guárdala.");
        node("victory_rude", "neutral", "nod", "Cara de pocos amigos, dijiste.", "Hoy tengo uno más. No lo repitas.");
        node("victory", "neutral", "gesture", "La brea agarró.", "No pensé que viviría para verlo.", "...Buen trabajo. Eso dije.");
        node("ready", "happy", "nod", "Eso que traes pesa como carbón.");
        node("after", "happy", "laugh", "Con tu carbón salió una buena tanda.", "No se lo cuentes a nadie: canté.");
        node("village", "neutral", "nod", "Dicen que ayudas. No dicen mucho más. Basta.");
        node("night", "neutral", "", "La forja se apaga. Yo también.");
        node("friend", "happy", "wave", "Tú. Bien. Sostén esto... no, mejor no.");
        node("day1", "neutral", "nod", "Mm. Buen día.");
        node("day2", "neutral", "", "Habla. Escucho mientras trabajo.");
        node("day3", "neutral", "gesture", "Hoy el hierro está terco.");

        label("news", "¿Cómo va el taller?");
        node("order_tijeras", "neutral", "nod", "Tijeras. Mañana.");
        node("order_cubo", "neutral", "nod", "Un cubo sin goteras. Vuelve mañana.");
        node("order_espada", "neutral", "examine", "Una espada. Mm. Mañana, y la cuidas.");
        node("waiting", "neutral", "", "El hierro no se apura. Mañana.");
        node("collect", "happy", "examine", "Listo. Revísalo. No vas a encontrar fallas.");
        label("place", "¿Qué estás forjando?");
        node("place", "neutral", "examine", "Rejas de arado. Clavos. Bisagras.", "Armas, pocas. Últimamente, menos pocas.");
        label("people", "¿Qué opinas de los demás?");
        node("people", "neutral", "point", "Serah pide puntas de lanza. Paga a tiempo.", "Maelis me corrige la gramática.",
            "Liria me venda. Alden fía. Buena gente.");
        label("self", "¿Te gusta tu trabajo?");
        node("self", "happy", "gesture", "El hierro no miente. Si está mal, se quiebra.", "Con las personas tardas más en saberlo.");
        label("rumor", "¿Algo nuevo en el pueblo?");
        node("rumor0", "neutral", "", "Se me acaba el carbón. Esa es la novedad.");
        node("rumor1", "worried", "gesture", "Un cazador trajo una trampa de hierro. Partida.", "No la partió una piedra. Tenía marcas de dientes.");
        node("rumor2", "worried", "point", "Serah quiere puntas para todo el pueblo.", "No pregunté cuántas. Hice el doble.");
        label("help", "¿Te doy una mano?");
        node("help", "neutral", "nod", "Ya que preguntas: carbón. Seis. Mineral o de leña, me da igual.", "Cuando los tengas, vuelve.");
        label("remind", "¿Qué necesitabas?");
        node("remind", "neutral", "", "Seis de carbón. En la mano o en la mochila.");
        label("thanks", "Aquí está el carbón.");
        node("thanks", "happy", "examine", "Seco. Bien elegido.", "Tres lingotes. Trato justo.");
        node("rumor3", "worried", "examine", "Guardé una astilla de la corteza.",
            "No se parece a ninguna madera que haya quemado.");
        label("delivery", "Alden te manda comida.");
        node("delivery", "happy", "examine", "No tengo ham...", "*Daren huele el pan.", "...Bueno. Déjalo ahí.",
            "*Señala el taller con las tenazas.", "Fuelle: aire parejo. Yunque: golpe corto. Balde: nunca de golpe.",
            "Si quieres aprender, ven cuando no tengas prisa. Se empieza barriendo limaduras.");

        label("barricades_ask", "¿Cómo frenamos esa cosa?");
        node("barricades_ask", "worried", "point", "Barricadas en el camino y brea para prenderla.",
            "La brea la tengo. Madera, no. Tráeme ocho troncos.");
        label("barricades", "Aquí están los troncos.");
        node("barricades", "neutral", "examine", "Buenos. Con esto cerramos el paso.",
            "Seis breas. Se pegan a lo que toques y arden. No juegues con ellas.");
        label("pitch", "Me quedé sin brea.");
        node("pitch", "neutral", "nod", "Hice de más. Siempre hago de más. Toma.");

        label("bye", "Te dejo trabajar.");
        node("bye", "neutral", "nod", "Mm.");
    }

    @Override public String objectiveMessage(int done) { return ""; }

    @Override
    public List<Order> orders() {
        return List.of(new Order("tijeras", "Quiero unas tijeras", 2, "minecraft:shears"),
            new Order("cubo", "Quiero un cubo", 3, "minecraft:bucket"),
            new Order("espada", "Quiero una espada de hierro", 3, "minecraft:iron_sword"));
    }

    @Override
    protected String tell(VillageLog.Entry e, long today) {
        String when = when(e.day(), today);
        return switch (e.type()) {
            case ORDER -> when + " entregué " + e.data() + ". Buen trabajo, aunque lo diga yo.";
            case THREAT -> when + " hubo " + e.data() + ". Dejé el martillo a mano.";
            case QUEST -> e.data().startsWith("daren|") ? when + " llegó carbón bueno. La forja no se apagó." : null;
            default -> null;
        };
    }

    @Override protected String quiet() { return "Clavos. Muchos clavos. Si quieres algo, trae hierro."; }

    @Override
    public List<String> story(Context c) {
        if (c.story() == 18) return List.of(c.logs() >= Story.LOGS ? "barricades" : "barricades_ask");
        if (c.story() == 20 && c.pitch() == 0) return List.of("pitch");
        return c.story() == 2 && c.parcel() ? List.of("delivery") : List.of();
    }

    @Override public String struck() { return "Pega otra vez y te presento al martillo."; }
}
