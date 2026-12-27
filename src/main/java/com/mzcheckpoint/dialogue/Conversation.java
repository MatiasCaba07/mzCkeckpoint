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
        public int hold() { return Math.min(260, Math.max(30, 14 + (int) (text.length() * 1.7))); }
    }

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
        if (phase == Phase.PLAY) runner.pause(Math.max(30, Math.min(170, 20 + (int) (c.say().length() * 1.8))));
        return c;
    }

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
