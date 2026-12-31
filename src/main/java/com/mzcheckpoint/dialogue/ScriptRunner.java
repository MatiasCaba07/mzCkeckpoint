package com.mzcheckpoint.dialogue;

import java.util.ArrayDeque;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * Shared core of every conversation (no Minecraft imports): the queue of lines with their pauses, and the options on offer.
 * Used by Echidna's tea ceremony ({@code CeremonyScript}) and by {@link Conversation} (villagers).
 * {@code B} is a line, {@code O} an option.
 */
public final class ScriptRunner<B, O> {
    public static final String MENU = "menu";

    private final ArrayDeque<B> queue = new ArrayDeque<>();
    private final ToIntFunction<? super B> holdOf;
    private final Function<? super O, String> idOf;
    private String after = MENU;
    private int hold;
    private List<O> offered = List.of();

    public ScriptRunner(ToIntFunction<? super B> holdOf, Function<? super O, String> idOf) { this.holdOf = holdOf; this.idOf = idOf; }

    public void load(List<? extends B> lines, String next) { queue.clear(); queue.addAll(lines); after = next; hold = 0; }

    public String after() { return after; }

    /** Corta la pausa en curso. */
    public void skip() { hold = 0; }

    /**
     * One tick: emits the next line when the previous pause is over.
     * @param menuEarly the menu opens this many ticks before the last line ends
     * @return true when the node is over and the caller has to resolve {@link #after()}
     */
    public boolean step(Consumer<? super B> out, int menuEarly) {
        if (hold > 0) {
            hold--;
            if (queue.isEmpty() && hold <= menuEarly && after.equals(MENU)) hold = 0;
            else return false;
        }
        B line = queue.poll();
        if (line == null) return true;
        out.accept(line);
        hold = holdOf.applyAsInt(line);
        return false;
    }

    /** At least {@code ticks} of silence before the next line (the player's own line is being said). */
    public void pause(int ticks) { hold = Math.max(hold, ticks); }

    public void offer(List<O> options) { offered = options; }

    public List<O> offered() { return offered; }

    /** The offered option with that id, or null. */
    public O find(String id) {
        for (O o : offered) if (idOf.apply(o).equals(id)) return o;
        return null;
    }
}
