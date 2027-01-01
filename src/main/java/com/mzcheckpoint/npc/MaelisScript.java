package com.mzcheckpoint.npc;

import java.util.List;

/** Maelis, la bibliotecaria: culta, curiosa, corrige y pregunta, todo le recuerda un libro. Encargo: revisar el catálogo. */
public final class MaelisScript extends TownScript {
    public MaelisScript() {
        // tres estantes de la planta baja (valdoria/Village#library)
        super("La bibliotecaria", "Maelis", List.of(new int[] {25, 1, -40}, new int[] {34, 1, -40}, new int[] {31, 1, -45}), 0,
            new Reward("minecraft:writable_book", 1));

        node("first", "neutral", "react", "Oh. Un ejemplar sin catalogar.", "Perdón: una persona. Paso demasiado tiempo aquí.");
        node("first_known", "happy", "gesture", "¡Tú! El rumor con piernas.", "Tengo unas catorce preguntas.");
        node("unnamed", "happy", "write", "Volviste. Te anoté como «visitante sin nombre, ida y vuelta».",
            "Y yo tampoco te di el mío. Imperdonable para alguien que cataloga.");
        label("first_lost", "No recuerdo de dónde vengo.");
        node("first_lost", "happy", "gesture", "Qué terrible. Y qué interesante, si me permites.", "Lo investigaremos con método.");
        label("first_here", "¿Tienen mapas?");
        node("first_here", "happy", "point", "Tenemos tres, y dos se contradicen.", "Alguien que pide mapas me cae bien.");
        label("first_rude", "No vine a charlar.");
        node("first_rude", "neutral", "nod", "Excelente: es una biblioteca.");
        label("name", "¿Cómo te llamas?");
        node("name", "happy", "gesture", "Maelis. Bibliotecaria, cronista y la única que corrige los carteles del pueblo.",
            "Pregúntame por lo que se guarda aquí. Es mi tema favorito.");
        node("name_rude", "neutral", "nod", "Maelis. Por si la necesidad de charlar te sorprende.");
        label("again", "Ya me preguntaste eso, Maelis.");
        node("again", "worried", "react", "*Maelis deja la pluma sin mirar dónde cae.", "Fascinante. Yo anoto a cada visitante y tu nombre no figura.",
            "O falla mi registro, o falla algo mucho más grande.");

        node("back", "worried", "write", "Hay una página con mi letra que no recuerdo haber escrito.", "No. Está en blanco. Pero yo esperaba verla llena.",
            "¿A ti te pasa algo parecido?");
        node("alarm", "worried", "armed", "La campana. Cierra la puerta, por favor, y aléjate de las velas.");
        node("armed", "worried", "armed", "Entre libros, los filos se guardan. Es la regla más antigua que acabo de inventar.");
        node("victory_rude", "happy", "write", "El primer día no venías a charlar.", "Anoche defendiste mi biblioteca. Puedes no charlar cuanto quieras.");
        node("victory_lost", "happy", "write", "Anoté que no recordabas de dónde venías.", "Hoy agrego una línea: ya sabemos por quién peleas.");
        node("victory", "happy", "write", "Estoy escribiendo la crónica de esa noche.",
            "Intento no exagerar. Es difícil: la verdad ya suena exagerada.", "Tu parte la dejé tal como fue.");
        node("ready", "happy", "nod", "Tienes polvo de estante en los dedos. Buena señal.");
        node("after", "happy", "give", "El catálogo cuadra por primera vez en once años.", "Estoy considerando enmarcarlo.");
        node("village", "happy", "gesture", "He empezado una crónica de tu estadía.", "Hasta ahora eres un personaje bastante servicial.");
        node("night", "neutral", "read", "De noche los libros crujen. Es la madera. Casi siempre.");
        node("friend", "happy", "wave", "Te aparté un volumen. Trata de un viajero; pensé en ti.");
        node("day1", "happy", "nod", "Bienvenido. Habla bajo, o al menos con buena gramática.");
        node("day2", "neutral", "write", "Un momento, termino la frase. ...Ya.");
        node("day3", "happy", "gesture", "¿Sabías que «Valdoria» tiene tres etimologías posibles? Dos son mías.");

        label("news", "¿Qué escribiste en la crónica?");
        label("place", "¿Qué se guarda aquí?");
        node("place", "neutral", "point", "Registros de cosechas, cartas, crónicas y mucha poesía mala.", "La poesía mala está arriba, por dignidad.");
        label("people", "¿Qué dicen tus registros de los vecinos?");
        node("people", "happy", "gesture", "Daren devuelve los libros tarde y con hollín.", "Alden pide recetarios. Serah, tratados de asedio, lo cual me inquieta.",
            "Liria ilustra los márgenes con hojas. Se lo perdono.");
        label("self", "¿Qué estás investigando?");
        node("self", "neutral", "read", "Los huecos. Años enteros que las crónicas saltan.", "Quien escribe calla cuando tiene miedo. Quiero saber de qué.");
        label("rumor", "¿Encontraste algo en los libros?");
        node("rumor0", "neutral", "read", "Unas ruinas al oeste, anteriores a la primera crónica. Nadie las describe.");
        node("rumor1", "worried", "gesture", "Un acta antigua habla de un lobo que no cabía entre dos casas.", "La archivaron como exageración. Yo ya no estoy segura.");
        node("rumor2", "worried", "point", "Las ausencias de las crónicas se repiten cada tantas décadas.", "Si el patrón es correcto, este año toca una. No me gusta tener razón.");
        label("help", "¿Puedo ayudar con la biblioteca?");
        node("help", "happy", "shelve", "Encantada. Revisa tres estantes de la planta baja contra mi catálogo.",
            "El del muro oeste, el interior del este y el del fondo. Clic derecho.");
        label("remind", "¿Qué estantes eran?");
        node("remind", "neutral", "point", "Muro oeste, estante interior del este y muro del fondo. Planta baja.");
        label("thanks", "Los estantes están revisados.");
        node("thanks", "happy", "give", "Impecable. Toma un libro en blanco.", "Escribe lo que recuerdes. Sobre todo lo que nadie más recuerde.");
        node("rumor3", "worried", "read", "Ahora la bestia sí está en un acta. La mía.",
            "Lo que no encuentro es ninguna anterior. No sé si eso me tranquiliza.");
        label("books", "¿Necesitas ayuda con los libros?");
        node("books", "happy", "shelve", "Siempre. Hay tres pilas: registros, correspondencia y poesía mala.",
            "Primero: un acta con el recuento de una cosecha. ¿Dónde va?");
        label("shelf1_ok", "El acta: con los registros.");
        node("shelf1_ok", "happy", "nod", "Correcto y sin dudar. Me conmueves.",
            "Segundo: una carta de amor, sin firma, en versos espantosos.");
        label("shelf1_bad", "El acta: con la poesía mala.");
        node("shelf1_bad", "neutral", "gesture", "He visto cosechas tristes, pero no tanto.", "Otra vez.");
        label("shelf2_ok", "La carta: con la correspondencia.");
        node("shelf2_ok", "happy", "give", "Exacto. Primero es carta; lo espantoso es opinión.",
            "Ya ordenaste, ya puedes consultar. Tengo algo sobre el reino y algo sobre la memoria.");
        label("shelf2_bad", "La carta: con la poesía mala.");
        node("shelf2_bad", "neutral", "nod", "Tentador. Pero una carta sigue siendo una carta.", "Prueba de nuevo.");
        label("book_kingdom", "El libro sobre el reino.");
        node("book_kingdom", "neutral", "read", "Caminos, impuestos, cosechas. Útil y aburrido.",
            "Tiene huecos: años enteros sin una sola línea. Eso no es aburrido.");
        label("book_memory", "El libro sobre la memoria.");
        node("book_memory", "worried", "read", "Recoge casos de gente que olvidó quién era.",
            "Algunos recuperaron algo con un olor, un nombre, un lugar. Otros nunca.",
            "El autor no promete nada. Yo tampoco.", "Pero si algo te resulta familiar, ven y lo anotamos juntos.",
            "Ah, y deberías pasar por la posada. Alden está preparando algo y finge que no.");

        label("report", "Encontramos huellas enormes.");
        node("report", "worried", "read", "Descríbelas. Despacio.", "*Maelis pasa páginas cada vez más rápido.",
            "No está. Ni en los bestiarios, ni en las actas. No es nada conocido.",
            "Lo único que puedo decir: la tierra trae astillas de corteza. Habla con Daren. La corteza arde.");

        label("bye", "Hasta luego.");
        node("bye", "happy", "wave", "Que la memoria te acompañe. Y cierra despacio.");
    }

    @Override
    public String objectiveMessage(int done) {
        return done >= objectives().size() ? "Catálogo revisado. Avísale a Maelis." : "Estante revisado (" + done + "/" + objectives().size() + ")";
    }

    @Override
    protected String tell(VillageLog.Entry e, long today) {
        String entry = "Anotación del día " + (e.day() + 1) + ": ";
        return switch (e.type()) {
            case ARRIVAL -> entry + e.data() + " llegó a Valdoria.";
            case THREAT -> entry + "la guardia avistó " + e.data() + ".";
            case PLANT -> entry + "la herbolaria registró " + e.data() + " en su jardín.";
            case ORDER -> entry + "salió de la herrería " + e.data() + ".";
            case QUEST -> entry + e.data().substring(e.data().indexOf('|') + 1) + " cumplió un encargo de "
                + capital(e.data().substring(0, e.data().indexOf('|'))) + ".";
        };
    }

    @Override protected String quiet() { return "Todavía no hay nada que anotar. No escribo lo que no ha pasado."; }

    @Override
    public List<String> story(Context c) {
        return switch (c.story()) {
            case 9 -> List.of("books");
            case 10 -> List.of("shelf1_ok", "shelf1_bad");
            case 11 -> List.of("shelf2_bad", "shelf2_ok");
            case 12 -> List.of("book_kingdom", "book_memory");
            case 17 -> List.of("report");
            default -> List.of();
        };
    }

    @Override public String struck() { return "¡Violencia en una biblioteca! Voy a documentarlo con todo detalle."; }
}
