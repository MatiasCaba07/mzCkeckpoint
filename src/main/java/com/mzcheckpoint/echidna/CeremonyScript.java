package com.mzcheckpoint.echidna;

import java.util.List;
import java.util.function.Supplier;

import com.mzcheckpoint.dialogue.ScriptRunner;
import com.mzcheckpoint.echidna.EchidnaDialogue.Beat;
import com.mzcheckpoint.echidna.EchidnaDialogue.Ctx;
import com.mzcheckpoint.echidna.EchidnaDialogue.Node;
import com.mzcheckpoint.echidna.EchidnaDialogue.Opt;

/**
 * Pure state machine of the tea ceremony (no Minecraft imports; tested by EchidnaSim). {@link TeaCeremony} feeds it one tick at a time plus
 * "is the player seated" and "chose X", and implements {@link Out} with the real effects.
 * Flow: greeting -> wait for the player to sit -> pour -> intro (first time) or welcome_back -> menu of topics -> closing (tea shared) or leave_early.
 * Standing up mid-ceremony plays {@code dismount_note} and waits for the player to sit again (without pouring twice).
 */
public final class CeremonyScript {
    public enum Phase { IDLE, PLAY, WAIT_SEAT, MENU, DONE }

    public interface Out {
        void beat(Beat b);
        void menu(String prompt, List<Opt> options);
        /** The script finished: {@code tea} = true when the tea was shared (closing), false when the player left early. */
        void finished(boolean tea);
        /** A node began (lets the host persist what it means: intro done, topic seen). */
        void nodeStarted(String id);
    }

    /** The menu opens this many ticks before her last line ends. */
    public static final int MENU_EARLY = 18;
    public static final int REMIND_TICKS = 20 * 25;
    /** Ticks of silence with the menu open before Echidna nudges the conversation. */
    public static final int NUDGE_TICKS = 20 * 40;

    private final Supplier<Ctx> ctx;
    private final Out out;
    private final ScriptRunner<Beat, Opt> runner = new ScriptRunner<>(Beat::hold, Opt::next);
    private Phase phase = Phase.IDLE;
    private int waited, idle, nudges;
    private boolean poured, wasSeated, reminded, wake;

    public CeremonyScript(Supplier<Ctx> ctx, Out out) { this.ctx = ctx; this.out = out; }

    public Phase phase() { return phase; }
    public boolean poured() { return poured; }
    /** True once the player asked to wake up: the host starts the exit cinematic when {@code finished} arrives. */
    public boolean wakeRequested() { return wake; }
    /** The label of an option of the open menu (what the player "says"), or null when it is not on offer. */
    public String labelOf(String next) { Opt o = onOffer(next); return o == null ? null : o.label(); }
    /** Clip name of the player's line for that option (null when none / not on offer). */
    public String voiceOf(String next) { Opt o = onOffer(next); return o == null ? null : o.voice(); }
    /** What the player's character says when picking that option (richer than the button label), or null when it is not on offer. */
    public String sayOf(String next) { Opt o = onOffer(next); return o == null ? null : o.say(); }

    private Opt onOffer(String next) { return phase == Phase.MENU ? runner.find(next) : null; }

    public void start() {
        poured = false; wasSeated = false; reminded = false; wake = false; nudges = 0; idle = 0;
        play(ctx.get().introDone() ? "greet_return" : "greet_first");
    }

    private void play(String id) {
        if (id.equals("menu_again")) { openMenu(); return; }
        Node n = EchidnaDialogue.node(id, ctx.get());
        if (n == null) { phase = Phase.DONE; out.finished(false); return; }
        out.nodeStarted(id);
        runner.load(n.beats(), n.after());
        phase = Phase.PLAY;
        if (id.equals("pour")) poured = true;
    }

    /** Call once per server tick. */
    public void tick(boolean seated) {
        if (phase == Phase.IDLE || phase == Phase.DONE) return;
        boolean stoodUp = wasSeated && !seated;
        wasSeated = seated;
        if (stoodUp && poured && phase != Phase.PLAY) { play("dismount_note"); return; }
        switch (phase) {
            case PLAY -> { if (runner.step(out::beat, MENU_EARLY)) resolveAfter(seated); }   // the menu appears while her last words fade: no dead air
            case WAIT_SEAT -> {
                if (seated) play(poured ? "menu_again" : "pour");
                else if (++waited >= REMIND_TICKS && !reminded) { reminded = true; waited = 0; play("invite"); }
            }
            case MENU -> {
                // silence: she speaks up (at most 3 times per ceremony) and offers the menu again
                if (++idle >= NUDGE_TICKS && nudges < 3) { nudges++; idle = 0; play("nudge_" + nudges); }
            }
            default -> { }
        }
    }

    private void resolveAfter(boolean seated) {
        String after = runner.after();
        switch (after) {
            case "menu" -> {
                if (poured && !seated) { play("dismount_note"); return; }
                openMenu();
            }
            case "wait_seat" -> { phase = Phase.WAIT_SEAT; waited = 0; if (seated) play(poured ? "menu_again" : "pour"); }
            case "end_done" -> { phase = Phase.DONE; out.finished(true); }
            case "end_leave" -> { phase = Phase.DONE; out.finished(false); }
            case "end_wake" -> { wake = true; phase = Phase.DONE; out.finished(ctx.get().topics() != 0); }   // waking up after talking counts as the tea shared (the old "closing" did)
            default -> play(after);
        }
    }

    private void openMenu() {
        Ctx c = ctx.get();
        runner.offer(EchidnaDialogue.options(c));
        phase = Phase.MENU; idle = 0;
        out.menu(EchidnaDialogue.menuPrompt(c), runner.offered());
    }

    /** The player picked an option of the current menu. @return false if it was not on offer (or no menu is open). */
    public boolean choose(String next) { return choose(next, 0); }

    /** Same, and her answer waits {@code pauseTicks} (the player's own line is being said first). */
    public boolean choose(String next, int pauseTicks) {
        if (onOffer(next) == null) return false;
        play(next);
        runner.pause(pauseTicks);
        return true;
    }

}
