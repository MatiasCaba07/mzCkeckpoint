package com.mzcheckpoint.npc;

import java.util.List;

/** Liria, la herbolaria: suave, precisa, mira la salud antes que la cara y piensa en plantas. Encargo: revisar el jardín. */
public final class LiriaScript extends TownScript {
    public LiriaScript() {
        // cuatro matas del jardín cercado (valdoria/Village#herbalist)
        super("La herbolaria", "Liria", List.of(new int[] {-50, 1, -52}, new int[] {-47, 1, -45}, new int[] {-44, 1, -50},
            new int[] {-41, 1, -43}), 0, new Reward("minecraft:honey_bottle", 2));

        node("first", "neutral", "react", "Un momento, no te muevas.", "Pupilas normales, sin fiebre a la vista. Bien. Ahora sí: hola.");
        node("first_known", "happy", "wave", "Ya me hablaron de ti. No mencionaron las ojeras.");
        node("unnamed", "happy", "nod", "Volviste, y caminando derecho. Me alegro.", "La otra vez te revisé sin presentarme. Mala costumbre.");
        label("first_lost", "No me siento del todo bien.");
        node("first_lost", "worried", "gesture", "Gracias por decirlo. Casi nadie lo hace.", "Siéntate. Manzanilla primero, preguntas después.");
        label("first_here", "¿Siempre revisas a los desconocidos?");
        node("first_here", "happy", "laugh", "A las plantas también. Ninguna se ha quejado.");
        label("first_rude", "Déjame en paz.");
        node("first_rude", "neutral", "nod", "Está bien. Las ortigas dicen lo mismo y aquí siguen.");
        label("name", "¿Cómo te llamas?");
        node("name", "happy", "nod", "Liria. Curo lo que se puede curar con lo que crece.", "Si algo te duele, dímelo antes de que se note.");
        node("name_rude", "neutral", "nod", "Liria. Para cuando se te pase y necesites una venda.");
        label("again", "Ya me revisaste antes, Liria.");
        node("again", "worried", "react", "*Liria baja la ramita que tenía en la mano.", "No. Yo recuerdo a todos mis pacientes.", "Si tú me recuerdas y yo no... quiero oírlo con calma, otro día.");

        node("back", "worried", "sniff", "*Liria te observa y huele el aire con disimulo.", "Hueles a algo que no crece en mi jardín.",
            "No sé nombrarlo. Siéntate un rato, por favor.");
        node("alarm", "worried", "armed", "Si hay heridos, que vengan aquí. Tú no te hagas herir primero.");
        node("armed", "worried", "armed", "Guarda eso, por favor. Después me toca a mí coser.");
        node("victory_rude", "happy", "nod", "Me pediste que te dejara en paz.", "Me alegra no haber hecho caso del todo. Déjame ver esas manos.");
        node("victory_lost", "happy", "sniff", "El primer día no te sentías bien. Hoy tienes mejor color.", "Gastamos todas las vendas y ninguna fue para enterrar a nadie.");
        node("victory", "happy", "sniff", "Déjame verte las manos.", "Enteras. Gastamos todas las vendas y ninguna fue para enterrar a nadie.",
            "Eso ayer no lo habría apostado.");
        node("ready", "happy", "nod", "Vienes con polen en la manga. ¿Ya revisaste las matas?");
        node("after", "happy", "sniff", "La flor que revisaste abrió esta mañana.", "Probablemente fue casualidad. Me gusta pensar que no.");
        node("village", "happy", "gesture", "Los pueblos sanan como las plantas: de a poco y por varios lados.", "Sé que has estado ayudando.");
        node("night", "neutral", "nod", "De noche huelen distinto las hierbas. Hoy huelen a lluvia.");
        node("friend", "happy", "wave", "Justo pensaba en ti. Hice infusión de más, a propósito.");
        node("day1", "happy", "nod", "Buen día. ¿Dormiste? La verdad, por favor.");
        node("day2", "neutral", "gesture", "Cuidado con el balde, tiene raíces en remojo.");
        node("day3", "happy", "sniff", "Huele esto. No, no lo comas. Solo huele.");

        label("news", "¿Algún hallazgo en el jardín?");
        label("place", "¿Qué haces aquí?");
        node("place", "neutral", "point", "Secar, moler, mezclar. Lo que el jardín da, yo lo vuelvo remedio.", "Y lo que no da, lo busco al borde del bosque.");
        label("people", "¿Cómo es la gente del pueblo?");
        node("people", "happy", "gesture", "Daren se quema y dice que no. Serah no duerme y dice que sí.",
            "Alden alimenta cualquier mal con sopa. A veces funciona.", "Maelis estornuda con el polen. Le mando hojas de menta.");
        label("self", "¿Quién te enseñó?");
        node("self", "neutral", "nod", "Mi abuela. Decía que una planta te avisa antes de envenenarte.", "Yo todavía estoy aprendiendo a escuchar la advertencia.");
        label("rumor", "¿Notaste algo extraño?");
        node("rumor0", "neutral", "gesture", "Las flores azules del lado del bosque se cierran a mediodía.", "No deberían.");
        node("rumor1", "worried", "point", "Encontré musgo arrancado en el sendero. Huellas anchas, de cuatro patas.");
        node("rumor2", "worried", "gesture", "Los animales bajan del bosque sin heridas. Huyen de algo que no los alcanzó todavía.", "Estoy preparando más vendas.");
        label("help", "¿Necesitas ayuda?");
        node("help", "happy", "point", "Me vendría bien. Revisa cuatro matas del jardín y mira que no tengan plaga.", "La puerta de la cerca es la del este. Clic derecho en las flores, sin arrancarlas.");
        label("remind", "¿Qué plantas reviso?");
        node("remind", "neutral", "point", "Cuatro matas repartidas por el jardín. Recorre los surcos.");
        label("thanks", "Las matas están sanas.");
        node("thanks", "happy", "brew", "Qué alivio. Toma, miel con hierbas.", "Para la garganta, y para las malas noches.");
        node("rumor3", "neutral", "gesture", "El bosque volvió a sonar: pájaros, insectos.",
            "Me preocupa más lo que tardó en callarse sin que lo entendiéramos.");
        label("supplies", "Alden te manda estos frascos.");
        node("supplies", "happy", "nod", "Justo a tiempo. Me quedaba uno, y tenía una grieta.",
            "¿Me ayudas un poco más? Necesito tres flores pequeñas, las que encuentres.", "Córtalas con cuidado y tráelas.");
        label("herbs_remind", "¿Qué tenía que juntar?");
        node("herbs_remind", "neutral", "point", "Tres flores pequeñas. Las grandes déjalas donde están.");
        label("herbs", "Aquí están las flores.");
        node("herbs", "happy", "sniff", "Frescas. Bien. Ahora a ordenar.",
            "Hay tres estantes: descanso, heridas y fiebre.", "La manzanilla, ¿en cuál va?");
        label("sort1_ok", "Manzanilla: en descanso.");
        node("sort1_ok", "happy", "nod", "Sí. Calma y ayuda a dormir.", "Queda la miel. ¿Dónde la pones?");
        label("sort1_bad", "Manzanilla: en heridas.");
        node("sort1_bad", "neutral", "gesture", "Para lavar puede servir, pero yo la guardo para las noches.", "Piénsalo otra vez.");
        label("sort2_ok", "Miel: en heridas.");
        node("sort2_ok", "happy", "brew", "Exacto. Cubre la herida y la protege.",
            "Ya está todo en su lugar. Toma, este es para ti.", "Gracias. De verdad. Se me hace menos larga la tarde contigo.",
            "Si vas a salir del pueblo, habla antes con Serah, la guardia. Ella sabe qué caminos evitar.");
        label("sort2_bad", "Miel: en fiebre.");
        node("sort2_bad", "neutral", "gesture", "Con fiebre, agua primero y paciencia después.", "La miel tiene otro trabajo. Prueba de nuevo.");

        label("bye", "Tengo que irme.");
        node("bye", "happy", "wave", "Ve con cuidado. Bebe agua.");
    }

    @Override
    public String objectiveMessage(int done) {
        return done >= objectives().size() ? "Jardín revisado. Cuéntale a Liria." : "Mata sana (" + done + "/" + objectives().size() + ")";
    }

    @Override
    protected String tell(VillageLog.Entry e, long today) {
        String when = when(e.day(), today);
        return switch (e.type()) {
            case PLANT -> when + " apareció " + e.data() + " en el jardín. Ya la anoté en mi cuaderno.";
            case THREAT -> when + " rondaba " + e.data() + ". Preparé vendas por si acaso.";
            default -> null;
        };
    }

    @Override protected String quiet() { return "Las mismas de siempre, y creciendo bien. Si ves una flor distinta, plántala cerca de las mías."; }

    @Override
    public List<String> story(Context c) {
        return switch (c.story()) {
            case 4 -> c.parcel() ? List.of("supplies") : List.of();
            case 5 -> List.of(c.flowers() >= Story.FLOWERS ? "herbs" : "herbs_remind");
            case 6 -> List.of("sort1_ok", "sort1_bad");
            case 7 -> List.of("sort2_bad", "sort2_ok");
            default -> List.of();
        };
    }

    @Override public String struck() { return "Eso duele. Y yo soy la que cura aquí."; }
}
