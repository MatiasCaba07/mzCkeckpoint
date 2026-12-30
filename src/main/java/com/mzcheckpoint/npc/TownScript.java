package com.mzcheckpoint.npc;

import static com.mzcheckpoint.dialogue.Conversation.END;
import static com.mzcheckpoint.dialogue.Conversation.MENU;

import com.mzcheckpoint.dialogue.Conversation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Reglas comunes de conversación: qué saludo toca, qué temas se ofrecen y cómo avanza el encargo. Las palabras, los gestos y
 * el encargo son de cada personaje.
 *
 * Nodos que todo personaje define: first, first_known, first_lost, first_here, first_rude, again, back, alarm, armed, ready,
 * after, village, night, friend, day1, day2, day3, place, people, self, rumor0, rumor1, rumor2, help, remind, thanks, bye.
 * "news" se arma al momento con la crónica: cada uno cuenta, con sus palabras, lo que le toca.
 */
public abstract class TownScript implements NpcScript {
    private final Map<String, Conversation.Node> nodes = new HashMap<>();
    private final Map<String, Mood> moods = new HashMap<>();
    private final Map<String, String> labels = new HashMap<>();
    private final String stranger, name;
    private final List<int[]> objectives;
    private final int coal;
    private final Reward reward;

    protected TownScript(String stranger, String name, List<int[]> objectives, int coal, Reward reward) {
        this.stranger = stranger;
        this.name = name;
        this.objectives = objectives;
        this.coal = coal;
        this.reward = reward;
    }

    /** Una línea que empieza con "*" es una acción, no algo dicho. */
    protected final void node(String id, String expression, String gesture, String... lines) {
        List<Conversation.Line> out = new ArrayList<>();
        for (String l : lines) out.add(l.startsWith("*") ? Conversation.Line.action(l.substring(1)) : Conversation.Line.npc(l));
        nodes.put(id, new Conversation.Node(out, List.of("help", "bye", "patrol", "meeting", "tracks", "hunt", "stay").contains(id) || id.startsWith("errand") ? END : MENU));
        moods.put(id, new Mood(gesture.equals("laugh") ? "laugh" : expression, gesture));
    }

    /** Lo que dice el jugador para pedir un tema. */
    protected final void label(String id, String text) { labels.put(id, text); }

    private Conversation.Choice choice(String id) {
        return new Conversation.Choice(id, labels.get(id.startsWith("rumor") ? "rumor" : id));
    }

    private boolean ready(Context c) {
        NpcProgress p = c.progress();
        if (p.quest != NpcProgress.Quest.ACTIVE) return false;
        return coal > 0 ? c.carried() >= coal : p.objectives.size() >= objectives.size();
    }

    private String greetingFor(Context c) {
        NpcProgress p = c.progress();
        if (!p.met) return c.known() > 0 ? "first_known" : "first";
        if (c.returned()) return "back";
        if (c.alarm()) return "alarm";
        if (c.armed()) return "armed";
        if (ready(c)) return "ready";
        if (p.quest == NpcProgress.Quest.DONE && !c.remembered().contains("after")) return "after";
        if (c.helped() > 0 && !c.remembered().contains("village")) return "village";
        if (c.night()) return "night";
        if (p.trust >= 2 && p.talks % 4 == 0) return "friend";
        return "day" + (1 + p.talks % 3);
    }

    @Override
    public final Conversation.Content content(Supplier<Context> context) {
        return new Conversation.Content() {
            @Override public String greeting() { return greetingFor(context.get()); }

            @Override public Conversation.Node node(String id) { return id.equals("news") ? news(context.get()) : nodes.get(id); }

            @Override public String prompt() { return context.get().progress().met ? name : stranger; }

            @Override
            public List<Conversation.Choice> choices() {
                Context c = context.get();
                NpcProgress p = c.progress();
                List<Conversation.Choice> out = new ArrayList<>();
                if (!p.met) {
                    out.add(choice("first_lost"));
                    out.add(choice("first_here"));
                    out.add(choice("first_rude"));
                    if (!c.remembered().isEmpty()) out.add(choice("again"));
                    return out;
                }
                out.add(choice("news"));
                for (Order o : orders()) {
                    if (p.order.isEmpty() && p.trust >= 1 && c.ingots() >= o.ingots())
                        out.add(new Conversation.Choice("order_" + o.id(), o.label() + " (" + o.ingots() + " lingotes)"));
                    else if (p.order.equals(o.id()))
                        out.add(c.day() > p.orderDay ? new Conversation.Choice("collect", "Vengo por mi pedido.")
                            : new Conversation.Choice("waiting", "¿Y mi pedido?"));
                }
                out.add(choice("place"));
                out.add(choice("people"));
                if (p.trust >= 1) out.add(choice("self"));
                out.add(choice(c.helped() >= 3 ? "rumor2" : c.helped() >= 1 || p.quest == NpcProgress.Quest.DONE ? "rumor1" : "rumor0"));
                if (p.quest == NpcProgress.Quest.NONE) out.add(choice("help"));
                else if (ready(c)) out.add(choice("thanks"));
                else if (p.quest == NpcProgress.Quest.ACTIVE) out.add(choice("remind"));
                for (String topic : story(c)) out.add(choice(topic));
                out.add(choice("bye"));
                return out;
            }
        };
    }

    /** Hasta tres hechos recientes de los que este vecino puede hablar. */
    private Conversation.Node news(Context c) {
        List<Conversation.Line> out = new ArrayList<>();
        for (int i = c.events().size() - 1; i >= 0 && out.size() < 3; i--) {
            VillageLog.Known known = c.events().get(i);
            // lo que vio lo cuenta a su manera; lo que le contaron, diciendo quién
            String told = known.from().isEmpty() ? tell(known.entry(), c.day()) : VillageLog.hearsay(known, c.day());
            if (told != null) out.add(Conversation.Line.npc(told));
        }
        if (out.isEmpty()) out.add(Conversation.Line.npc(quiet()));
        return new Conversation.Node(out, MENU);
    }

    /** Cómo cuenta este vecino un hecho, o null si no es asunto suyo. */
    protected abstract String tell(VillageLog.Entry event, long today);

    /** Lo que dice cuando no tiene nada que contar. */
    protected abstract String quiet();

    protected static String when(long day, long today) {
        long ago = today - day;
        return ago <= 0 ? "Hoy" : ago == 1 ? "Ayer" : "Hace " + ago + " días";
    }

    protected static String capital(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    @Override public List<Order> orders() { return List.of(); }

    @Override public String welcome() { return null; }

    @Override
    public final Reward enter(String node, NpcProgress p) {
        for (Order o : orders())
            if (node.equals("order_" + o.id()) && p.order.isEmpty()) {
                p.order = o.id();
                return null;
            }
        if (node.equals("collect"))
            for (Order o : orders())
                if (p.order.equals(o.id())) {
                    p.order = "";
                    return new Reward(o.item(), 1);
                }
        switch (node) {
            case "first_lost" -> { p.met = true; p.trust(1); }
            case "first_here", "first_rude", "again" -> p.met = true;
            case "bye" -> p.talks++;
            case "sort2_ok", "book_memory" -> p.trust(1); // cada uno se ofrece una sola vez (ver Story)
            case "help" -> {
                if (p.quest == NpcProgress.Quest.NONE) { p.quest = NpcProgress.Quest.ACTIVE; p.objectives.clear(); }
            }
            case "thanks" -> {
                if (p.quest == NpcProgress.Quest.ACTIVE) {
                    p.quest = NpcProgress.Quest.DONE;
                    p.trust(1);
                    return reward;
                }
            }
            default -> { }
        }
        return null;
    }

    @Override public final Mood mood(String node) { return moods.getOrDefault(node, new Mood("neutral", "")); }

    @Override
    public final boolean memorable(String node) {
        return node.startsWith("first_") || node.startsWith("rumor")
            || List.of("news", "place", "people", "self", "after", "village").contains(node);
    }

    @Override public final List<int[]> objectives() { return objectives; }

    @Override public final int coalNeeded() { return coal; }

    @Override public String warning() { return null; }
}
