package com.mzcheckpoint.power;

import com.mzcheckpoint.PlayerStateRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Pure tests: power state, ability activation and the Return by Death hook. */
public class PowerSim {
    private static int checks, failures;

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) { failures++; System.out.println("FAIL: " + what); }
    }

    public static void main(String[] args) {
        PowerState s = new PowerState();
        AbilityBook<String> book = new AbilityBook<>();
        boolean[] works = {true};
        book.register("hand", 5, p -> works[0]);
        List<String> errors = new ArrayList<>();
        book.register("broken", 5, p -> { throw new IllegalStateException("x"); });

        check(book.use("p", s, "nope", (i, t) -> {}) == AbilityBook.Result.UNKNOWN, "unknown");
        check(book.use("p", s, "hand", (i, t) -> {}) == AbilityBook.Result.NOT_OWNED, "not owned");
        check(!s.assign(0, "hand"), "cannot slot what is not owned");
        s.grant("hand");
        s.grant("broken");
        check(s.assign(0, "hand") && s.assign(2, "hand") && s.slot(0).isEmpty() && s.slot(2).equals("hand"), "one slot per ability");
        check(s.slot(-1).isEmpty() && s.slot(99).isEmpty() && !s.assign(99, "hand"), "slot out of range");
        works[0] = false;
        check(book.use("p", s, "hand", (i, t) -> {}) == AbilityBook.Result.REFUSED && s.cooldown("hand") == 0, "refused: no cooldown");
        works[0] = true;
        check(book.use("p", s, "hand", (i, t) -> {}) == AbilityBook.Result.USED && s.cooldown("hand") == 5, "used");
        check(book.use("p", s, "hand", (i, t) -> {}) == AbilityBook.Result.COOLDOWN, "cooling down");
        check(book.use("p", s, "broken", (i, t) -> errors.add(i)) == AbilityBook.Result.REFUSED && errors.equals(List.of("broken")), "errors contained");
        for (int i = 0; i < 4; i++) check(!s.tick(), "not finished yet");
        check(s.tick() && s.cooldown("hand") == 0, "cooldown finishes");

        s.setMax("mana", 100);
        check(s.current("mana") == 100, "new resource starts full");
        check(!s.spend("mana", 101) && !s.spend("mana", -1) && s.spend("mana", 30) && s.current("mana") == 70, "spend");
        s.setCurrent("ghost", 5);
        check(s.current("ghost") == 0, "no value without a maximum");

        // Return by Death: checkpoint, then spend, cool down and grow, then rewind
        PlayerStateRegistry<PowerState> hook = new PlayerStateRegistry<>();
        hook.register("powers", PowerState::snapshot, (p, snap) -> p.restore(snap));
        hook.register("faulty", p -> { throw new IllegalStateException("y"); }, (p, snap) -> {});
        List<String> failed = new ArrayList<>();
        s.setCooldown("broken", 40);
        Map<String, Object> cp = hook.capture(s, (i, t) -> failed.add(i));
        check(failed.equals(List.of("faulty")) && cp.containsKey("powers") && !cp.containsKey("faulty"), "a failing system does not stop the others");
        s.spend("mana", 70);
        s.setCooldown("hand", 500);
        s.setCooldown("broken", 0);
        s.setMax("od", 20);
        s.spend("od", 5);
        s.grant("later");
        hook.restore(s, cp, (i, t) -> failed.add(i));
        check(s.current("mana") == 70, "mana rewinds");
        check(s.cooldown("hand") == 0 && s.cooldown("broken") == 40, "cooldowns rewind");
        check(s.current("od") == 15 && s.max("od") == 20, "resource gained later is kept");
        check(s.has("later") && s.slot(2).equals("hand"), "owned abilities and slots stay");
        s.tick();
        hook.restore(s, cp, (i, t) -> {});
        check(s.cooldown("broken") == 40, "the same checkpoint can be restored again");
        s.setMax("mana", 50);
        hook.restore(s, cp, (i, t) -> {});
        check(s.current("mana") == 50, "clamped to the current maximum");

        // persistence round trip through the constructor used by the codec
        PowerState copy = new PowerState(s.granted(), s.slots(), s.cooldowns(), s.currentValues(), s.maxValues());
        check(copy.granted().equals(s.granted()) && copy.slots().equals(s.slots()) && copy.cooldowns().equals(s.cooldowns())
                && copy.currentValues().equals(s.currentValues()) && copy.maxValues().equals(s.maxValues()), "round trip");
        s.revoke("hand");
        check(!s.has("hand") && s.slot(2).isEmpty(), "revoke clears the slot");

        System.out.println((checks - failures) + "/" + checks + " comprobaciones OK");
        if (failures > 0) System.exit(1);
    }
}
