package com.mzcheckpoint.npc;

import static com.mzcheckpoint.dialogue.Conversation.END;
import static com.mzcheckpoint.dialogue.Conversation.MENU;

import com.mzcheckpoint.dialogue.Conversation;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Las conversaciones del pueblo Mathers (Arco 2, capítulo 1). Cada uno habla solo de lo que vive. Los temas que empiezan
 * con "mz_" mueven la historia ({@link MathersArc}).
 */
final class MathersScript implements NpcScript {
    private final String id, name;

    MathersScript(String id, String name) {
        this.id = id.substring("mathers_".length());
        this.name = name;
    }

    private static Conversation.Node say(String after, String... lines) {
        List<Conversation.Line> out = new ArrayList<>();
        for (String l : lines) {
            if (l.startsWith("*")) out.add(Conversation.Line.action(l.substring(1)));
            else if (l.startsWith(">")) out.add(Conversation.Line.player(l.substring(1)));
            else out.add(Conversation.Line.npc(l));
        }
        return new Conversation.Node(out, after);
    }

    /** Sin nombre propio en el guion: cada uno se presenta por lo que hace. */
    private String[] intro() {
        return switch (id) {
            case "posadero" -> new String[] {"Llevo esta posada. Aquí me dicen el posadero, y con eso alcanza.",
                "Si necesita saber algo de la zona, pregunte con confianza."};
            case "comerciante" -> new String[] {"Comerciante. Compro, vendo y cargo lo que otros no quieren cargar.",
                "Si eres de fiar, quizá tenga algo para ti."};
            case "vecino" -> new String[] {"Vivo junto a la plaza. Toda la vida, que se dice pronto."};
            case "vecina" -> new String[] {"La del camino sur, me dicen. Desde mi puerta veo quién llega y quién se va."};
            case "pastora" -> new String[] {"Cuido las ovejas, subiendo al oeste. Disculpa, pierdo la cuenta si hablo."};
            case "aldeano" -> new String[] {"Yo soy de aquí. Mi oficio es esta plaza."};
            default -> new String[] {"Yo vivo al lado. Alguien tiene que escucharlo a él."};
        };
    }

    /** Encargo propio de algunos vecinos: qué piden, cuánto, qué dan y cómo lo dicen. */
    record Need(String kind, int count, String item, int reward, String ask, String remind, String thanks) {}

    static Need need(String id) {
        return switch (id) {
            case "vecino" -> new Need("carbon", 4, "minecraft:bread", 4, "El fogón se me apaga. Si consigues cuatro carbones, te lo agradezco con pan.",
                "Cuatro carbones, cuando puedas.", "Con esto hay fuego toda la semana. Toma, pan recién hecho.");
            case "vecina" -> new Need("flores", 3, "minecraft:honey_bottle", 2, "Mi mesa está triste. Tráeme tres flores pequeñas y te doy miel.",
                "Tres flores pequeñas. No hace falta que sean finas.", "Ah, ahora sí parece una casa. La miel es tuya.");
            case "aldeana" -> new Need("troncos", 6, "minecraft:torch", 16, "El banco de la plaza se cae a pedazos y él no piensa arreglarlo. Seis troncos bastan.",
                "Seis troncos. El banco sigue esperando.", "Con esto lo arreglo yo misma. Lleva antorchas, que los caminos son oscuros.");
            default -> null;
        };
    }

    Need need() { return need(id); }

    private static int carried(Need n, Context c) {
        return n.kind().equals("carbon") ? c.carried() : n.kind().equals("flores") ? c.flowers() : c.logs();
    }

    private String chat() {
        return switch (id) {
            case "posadero" -> "Tranquila. La gente cena temprano y discute poco. Casi siempre por la sopa.";
            case "comerciante" -> "Se vende lo justo. La mansión compra harina y té, y paga a tiempo.";
            case "vecino" -> "Del trabajo a la casa y de la casa a la plaza. No me quejo.";
            case "vecina" -> "Aquí todos saben qué cocinas. Tiene sus ventajas cuando se te quema.";
            case "pastora" -> "Con las ovejas no hay dos días iguales. Con la gente, casi todos.";
            case "aldeano" -> "Lenta. La recomiendo.";
            default -> "Sería más tranquila si alguien arreglara el banco de la plaza.";
        };
    }

    private String hello() {
        return switch (id) {
            case "posadero" -> "Adelante. Hay sopa y una cama, si no eres exigente.";
            case "comerciante" -> "Cuidado con las cajas. ¿Buscas algo?";
            case "vecino" -> "Buenas. No se ven muchas caras nuevas por aquí.";
            case "vecina" -> "¿Vienes de lejos? Traes medio camino en las botas.";
            case "pastora" -> "Hola. Perdona, estoy contando.";
            case "aldeano" -> "Qué buen lugar es la plaza para no hacer nada.";
            default -> "No le hagas caso. Lleva aquí desde el desayuno.";
        };
    }

    /** El tema de la historia que este vecino tiene ahora: id y texto del jugador, o null. */
    private Conversation.Choice topic(Context c) {
        int s = c.story();
        String[] t = switch (id) {
            case "posadero" -> s == 23 ? new String[] {"mz_curse", "¿Alguien aquí sabe quitar una maldición?"}
                : s == 33 && c.night() ? new String[] {"mz_dinner", "Vengo a cenar."}
                : s == 33 ? new String[] {"mz_later", "¿A qué hora se cena?"}
                : s == 34 && !c.night() ? new String[] {"mz_farewell", "Me voy a la mansión."}
                : s == 34 ? new String[] {"mz_sleep", "¿Conviene salir ahora?"} : null;
            case "comerciante" -> s == 25 ? new String[] {"mz_errand", "¿Necesitas una mano?"}
                : s >= 26 && s <= 28 && !c.parcel() ? new String[] {"mz_lost", "Perdí las provisiones."}
                : s == 29 ? new String[] {"mz_warning", "Ya entregué todo."} : null;
            case "vecino" -> s == 26 ? new String[] {"mz_parcel_a", "Te traigo provisiones."} : null;
            case "vecina" -> s == 27 ? new String[] {"mz_parcel_b", "Te traigo provisiones."} : null;
            case "pastora" -> s == 28 ? new String[] {"mz_parcel_c", "Te traigo provisiones."}
                : s == 31 ? new String[] {"mz_animals", "Te veo preocupada."} : null;
            case "aldeano", "aldeana" -> s == 30 ? new String[] {"mz_rumor", "¿Roswaal ayuda a quien lo visita?"} : null;
            default -> null;
        };
        return t == null ? null : new Conversation.Choice(t[0], t[1]);
    }

    private Conversation.Node line(String node) {
        return switch (node) {
            case "first", "hi" -> say(MENU, hello());
            case "mz_who" -> say(MENU, intro());
            case "mz_chat" -> say(MENU, chat());
            case "help" -> say(MENU, need().ask());
            case "remind" -> say(MENU, need().remind());
            case "thanks" -> say(MENU, need().thanks());
            case "mz_curse" -> say(MENU, "¿Una maldición? Aquí sabemos de goteras y de fiebres. De eso, no.",
                "Pero en la mansión vive Roswaal L. Mathers. Un mago de los grandes.", "Si alguien puede, será él.",
                ">Entonces me quedo esta noche. Mañana veo cómo llegar.", "Tómate un día. El camino no se mueve.");
            case "mz_errand" -> say(END, "Me vendría bien. Tres paquetes: el vecino de junto a la plaza, la vecina del camino sur",
                "y la pastora, subiendo al oeste. En ese orden, que así van cargados.");
            case "mz_lost" -> say(END, "Pasa. Toma otros, y agárralos con las dos manos.");
            case "mz_parcel_a" -> say(MENU, "Gracias. ¿Vas para la mansión? Allá no reciben a nadie sin un motivo.",
                "Eso dicen. Yo nunca tuve uno.");
            case "mz_parcel_b" -> say(MENU, "Justo a tiempo. Siéntate un momento... ¿no? Bueno.",
                "Al señor Roswaal no se lo visita porque sí. Lleva algo que contar.");
            case "mz_parcel_c" -> say(MENU, "El último, ¿eh? Gracias. Dile al comerciante que la harina llegó entera.");
            case "mz_warning" -> say(END, "Buen trabajo. Y un consejo gratis, ya que vas a la mansión:",
                "Roswaal es peculiar. Cuesta entender qué quiere, incluso cuando lo dice.");
            case "mz_rumor" -> say(END, "Si el asunto es de magia, puede que te escuche.", "Puede. Con él nunca se sabe.",
                "Lo que piensa de verdad... eso no lo sabe nadie de esta plaza.");
            case "mz_animals" -> say(END, "Tres ovejas no volvieron. Ya deberían estar en el corral.",
                ">Puedo buscarlas.", "Por el sendero hay huellas. Si te ven cerca, te siguen. Son confiadas de más.");
            case "mz_later" -> say(END, "Cuando oscurezca. La sopa no se apura.");
            case "mz_dinner" -> say(END, "Siéntate. El camino a la mansión es largo.", "Si sales de mañana, llegas con luz.",
                ">Entonces salgo mañana.");
            case "mz_sleep" -> say(END, "¿De noche? No. Duerme y sal cuando aclare.");
            case "mz_farewell" -> say(END, "Buen camino. Ojalá encuentres lo que buscas.", "*Te da un pedazo de pan envuelto en un paño.");
            case "bye" -> say(END, "Hasta luego.");
            default -> null;
        };
    }

    @Override
    public Conversation.Content content(Supplier<Context> context) {
        return new Conversation.Content() {
            @Override public String greeting() { return context.get().progress().met ? "hi" : "first"; }
            @Override public Conversation.Node node(String node) { return line(node); }
            @Override public String prompt() { return name; }

            @Override
            public List<Conversation.Choice> choices() {
                List<Conversation.Choice> out = new ArrayList<>();
                Context c = context.get();
                // los encargos y las preguntas delicadas, recién después de presentarse
                if (!c.progress().met) out.add(new Conversation.Choice("mz_who", "¿Quién es usted?"));
                else {
                    Conversation.Choice t = topic(c);
                    if (t != null) out.add(t);
                    out.add(new Conversation.Choice("mz_chat", "¿Cómo es la vida aquí?"));
                    Need n = need();
                    NpcProgress.Quest quest = c.progress().quest;
                    // los encargos aparecen cuando ya se ayudó al comerciante y el pueblo te conoce un poco
                    if (n != null && quest == NpcProgress.Quest.NONE && c.story() >= 29)
                        out.add(new Conversation.Choice("help", "¿Necesita algo?"));
                    else if (n != null && quest == NpcProgress.Quest.ACTIVE)
                        out.add(carried(n, c) >= n.count() ? new Conversation.Choice("thanks", "Aquí está lo que me pidió.")
                            : new Conversation.Choice("remind", "¿Qué era lo que necesitaba?"));
                }
                out.add(new Conversation.Choice("bye", "Me voy."));
                return out;
            }
        };
    }

    @Override
    public Reward enter(String node, NpcProgress p) {
        if (node.equals("mz_who")) p.met = true;
        if (node.equals("help") && p.quest == NpcProgress.Quest.NONE) p.quest = NpcProgress.Quest.ACTIVE;
        if (node.equals("thanks") && p.quest == NpcProgress.Quest.ACTIVE) {
            p.quest = NpcProgress.Quest.DONE;
            p.trust(1);
            return new Reward(need().item(), need().reward());
        }
        return null;
    }

    @Override
    public Mood mood(String node) {
        return switch (node) {
            case "first", "hi", "mz_who" -> new Mood("happy", "wave");
            case "mz_animals" -> new Mood("worried", "talk");
            case "bye", "mz_farewell" -> new Mood("happy", "nod");
            default -> new Mood("neutral", "talk");
        };
    }

    @Override public boolean memorable(String node) { return node.startsWith("mz_"); }
    @Override public List<int[]> objectives() { return List.of(); }
    @Override public int coalNeeded() { return 0; }
    @Override public String objectiveMessage(int done) { return ""; }
    @Override public String struck() { return "¡Oye! ¿Qué te pasa?"; }
    @Override public List<Order> orders() { return List.of(); }
    @Override public String welcome() { return null; }
    @Override public String warning() { return "¡Adentro, rápido!"; }
}
