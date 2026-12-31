package com.mzcheckpoint.dialogue;

import java.util.List;

/**
 * Pure state machine of a conversation with a villager (no Minecraft imports; tested by ConversationSim).
 * No chair and no ceremony: greeting, lines, menu of topics, goodbye. Each node is started once per visit of it,
 * so its effects (persisted by the host in {@link Out#nodeStarted}) are not repeated by the engine.
 */
public final class Conversation {
    public enum Phase { IDLE, PLAY, MENU, DONE }

    /** Where a node goes: back to the topics, end of the talk, or the id of another node. */
    public static final String MENU = ScriptRunner.MENU, END = "end";
    public static final int MENU_EARLY = 18;

    public record Line(String text, boolean byPlayer, boolean action) {
        public static Line npc(String text) { return new Line(text, false, false); }
        public static Line player(String text) { return new Line(text, true, false); }
        public static Line action(String text) { return new Line(text, false, true); }
        /** Ticks needed to read it. */
        public int hold() { return holdFor(text); }
    }

    /** Cuánto queda una frase en pantalla: unas 17 letras por segundo, entre 1,5 y 9 segundos. */
    public static int holdFor(String text) { return Math.min(180, Math.max(30, 16 + (int) (text.length() * 1.15))); }

    public record Choice(String next, String label, String say) {
        public Choice(String next, String label) { this(next, label, label); }
    }

    public record Node(List<Line> lines, String after) {}

    /** The words of one character. Both lists may depend on the current progress of the player. */
    public interface Content {
        String greeting();
        Node node(String id);
        List<Choice> choices();
        String prompt();
    }

    public interface Out {
        void line(Line line);
        void menu(String prompt, List<Choice> choices);
        void nodeStarted(String id);
        void finished();
    }

    private final Content content;
    private final Out out;
    private final ScriptRunner<Line, Choice> runner = new ScriptRunner<>(Line::hold, Choice::next);
    private Phase phase = Phase.IDLE;

    public Conversation(Content content, Out out) { this.content = content; this.out = out; }

    public Phase phase() { return phase; }

    public void start() { play(content.greeting()); }

    public void tick() {
        if (phase != Phase.PLAY || !runner.step(out::line, MENU_EARLY)) return;
        String after = runner.after();
        if (after.equals(MENU)) openMenu();
        else if (after.equals(END)) finish();
        else play(after);
    }

    /** @return the chosen option, or null when it is not on offer (the request is ignored). */
    public Choice choose(String next) {
        if (phase != Phase.MENU) return null;
        Choice c = runner.find(next);
        if (c == null) return null;
        play(c.next());
        if (phase == Phase.PLAY) runner.pause(sayTicks(c.say()));
        return c;
    }

    /** Lo que se espera antes de la respuesta a algo que dijo el jugador. */
    public static int sayTicks(String text) { return Math.max(14, Math.min(40, 8 + text.length() / 2)); }

    /** El jugador pide seguir: la frase siguiente sale ya. */
    public void skip() { if (phase == Phase.PLAY) runner.skip(); }

    private void openMenu() {
        List<Choice> options = content.choices();
        if (options.isEmpty()) { finish(); return; }
        runner.offer(options);
        phase = Phase.MENU;
        out.menu(content.prompt(), options);
    }

    private void play(String id) {
        Node n = content.node(id);
        if (n == null) { finish(); return; }
        out.nodeStarted(id);
        runner.load(n.lines(), n.after());
        phase = Phase.PLAY;
    }

    private void finish() {
        if (phase == Phase.DONE) return;
        phase = Phase.DONE;
        out.finished();
    }
}
