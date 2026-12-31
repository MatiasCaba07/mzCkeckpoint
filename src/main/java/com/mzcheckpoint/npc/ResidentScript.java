package com.mzcheckpoint.npc;

import static com.mzcheckpoint.dialogue.Conversation.END;
import static com.mzcheckpoint.dialogue.Conversation.MENU;

import com.mzcheckpoint.dialogue.Conversation;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Conversación de un habitante sin encargos: saluda, cuenta lo que sabe, habla de sí mismo y de su trabajo. Solo las
 * palabras cambian de uno a otro. Las noticias salen de lo que presenció o le contaron, nunca de otra parte.
 */
public final class ResidentScript implements NpcScript {
    /** first: al acercarse; hello: al presentarse; day: saludos; quiet: cuando no sabe nada nuevo. */
    public record Voice(String first, String hello, String day1, String day2, String night, String self, String work,
                        String alarm, String quiet, String struck) {}

    private final String name;
    private final Voice voice;

    public ResidentScript(String name, Voice voice) {
        this.name = name;
        this.voice = voice;
    }

    /** Cada uno se despide a su manera. */
    private String farewell() {
        return switch (name) {
            case "Benita" -> "Vuelve cuando quieras. El puesto no se mueve.";
            case "Rufo" -> "Cierra bien al salir.";
            case "Tadeo" -> "Ve por el borde, no por los surcos.";
            case "Marga" -> "Adiós. Y si ves a mis chicos, mándalos a casa.";
            case "Petra" -> "La tranquera, no la olvides.";
            case "Elvira" -> "Anda. Y la próxima trae ese cuello, que lo coso.";
            case "Bruno" -> "Si algo cruje, ya sabes a quién buscar.";
            case "Iker" -> "¡Nos vemos! Si tardo en saludar, es que voy corriendo.";
            case "Anselmo" -> "Anda, anda. Yo de aquí no me muevo.";
            case "Nilo" -> "¡Chau! ¡No le digas a mi mamá dónde estoy!";
            case "Ada" -> "Chau. Si ves una hoja rara, me la guardas.";
            case "Hugo" -> "Vaya por lo iluminado.";
            case "Nadia" -> "Buen camino. Voy a estar mirando.";
            case "Ciro" -> "Hasta la próxima vuelta, amigo.";
            case "Lena" -> "Que llegues adonde vas.";
            default -> "Hasta luego.";
        };
    }

    private String greetingFor(Context c) {
        if (!c.progress().met) return "first";
        if (c.returned()) return "back";
        if (c.alarm()) return "alarm";
        if (c.armed()) return "armed";
        if (c.night()) return "night";
        return c.progress().talks % 2 == 0 ? "day1" : "day2";
    }

    private Conversation.Node say(String... lines) {
        List<Conversation.Line> out = new ArrayList<>();
        for (String l : lines) out.add(l.startsWith("*") ? Conversation.Line.action(l.substring(1)) : Conversation.Line.npc(l));
        return new Conversation.Node(out, MENU);
    }

    private Conversation.Node news(Context c) {
        List<Conversation.Line> out = new ArrayList<>();
        for (int i = c.events().size() - 1; i >= 0 && out.size() < 3; i--) {
            VillageLog.Known k = c.events().get(i);
            out.add(Conversation.Line.npc(k.from().isEmpty()
                ? "Lo vi con mis propios ojos: " + Character.toLowerCase(VillageLog.what(k.entry()).charAt(0))
                    + VillageLog.what(k.entry()).substring(1) + ". " + TownScript.when(k.entry().day(), c.day()) + "."
                : VillageLog.hearsay(k, c.day())));
        }
        if (out.isEmpty()) out.add(Conversation.Line.npc(voice.quiet()));
        return new Conversation.Node(out, MENU);
    }

    @Override
    public Conversation.Content content(Supplier<Context> context) {
        return new Conversation.Content() {
            @Override public String greeting() { return greetingFor(context.get()); }

            @Override
            public Conversation.Node node(String id) {
                return switch (id) {
                    case "first" -> say(voice.first());
                    case "hello" -> say(voice.hello());
                    case "again" -> say("*Te mira con extrañeza.", "¿Cómo sabes mi nombre? No recuerdo haber hablado contigo.");
                    case "back" -> say("*Se queda un momento en silencio.", "Qué raro. Siento que esta charla ya la tuvimos.");
                    case "alarm" -> say(voice.alarm());
                    case "armed" -> say("Guarda eso mientras hablamos, por favor.");
                    case "night" -> say(voice.night());
                    case "day1" -> say(voice.day1());
                    case "day2" -> say(voice.day2());
                    case "self" -> say(voice.self());
                    case "work" -> say(voice.work());
                    case "news" -> news(context.get());
                    case "bye" -> new Conversation.Node(List.of(Conversation.Line.npc(farewell())), END);
                    default -> null;
                };
            }

            @Override public String prompt() { return context.get().progress().met ? name : "..."; }

            @Override
            public List<Conversation.Choice> choices() {
                Context c = context.get();
                List<Conversation.Choice> out = new ArrayList<>();
                if (!c.progress().met) {
                    out.add(new Conversation.Choice("hello", "Hola, no soy de por aquí. ¿Cómo te llamas?"));
                    if (!c.remembered().isEmpty()) out.add(new Conversation.Choice("again", "Hola otra vez, " + name + "."));
                } else {
                    out.add(new Conversation.Choice("news", "¿Te enteraste de algo?"));
                    out.add(new Conversation.Choice("self", "Cuéntame de ti."));
                    out.add(new Conversation.Choice("work", "¿Qué estás haciendo?"));
                }
                out.add(new Conversation.Choice("bye", "Me voy."));
                return out;
            }
        };
    }

    @Override
    public Reward enter(String node, NpcProgress p) {
        if (node.equals("hello") || node.equals("again")) p.met = true;
        else if (node.equals("bye") && p.met) p.talks++;
        return null;
    }

    @Override
    public Mood mood(String node) {
        return switch (node) {
            case "first", "hello", "day1", "day2" -> new Mood("happy", "wave");
            case "alarm" -> new Mood("worried", "armed");
            case "armed", "back", "again" -> new Mood("worried", "");
            case "bye" -> new Mood("happy", "nod");
            default -> new Mood("neutral", "talk");
        };
    }

    @Override public boolean memorable(String node) { return node.equals("hello") || node.equals("news") || node.equals("self") || node.equals("work"); }
    @Override public List<int[]> objectives() { return List.of(); }
    @Override public int coalNeeded() { return 0; }
    @Override public String objectiveMessage(int done) { return ""; }
    @Override public String struck() { return voice.struck(); }
    @Override public List<Order> orders() { return List.of(); }
    @Override public String welcome() { return null; }
    @Override public String warning() { return voice.alarm(); }
}
