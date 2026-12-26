package com.mzcheckpoint.power;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** Registered abilities and the rules to activate one. Pure Java; each power registers its own here. */
public final class AbilityBook<P> {
    public enum Result { UNKNOWN, NOT_OWNED, COOLDOWN, REFUSED, USED }

    /** {@code action} returns false when it could not act (no target, not enough mana): then no cooldown starts. */
    public record Ability<P>(String id, int cooldownTicks, Predicate<P> action) {}

    private final Map<String, Ability<P>> abilities = new LinkedHashMap<>();

    public void register(String id, int cooldownTicks, Predicate<P> action) {
        if (id.isEmpty() || abilities.containsKey(id)) throw new IllegalArgumentException("ability id: '" + id + "'");
        abilities.put(id, new Ability<>(id, cooldownTicks, action));
    }

    public boolean exists(String id) { return abilities.containsKey(id); }
    public Collection<String> ids() { return abilities.keySet(); }

    public Result use(P player, PowerState state, String id, BiConsumer<String, Throwable> onError) {
        Ability<P> a = abilities.get(id);
        if (a == null) return Result.UNKNOWN;
        if (!state.has(id)) return Result.NOT_OWNED;
        if (state.cooldown(id) > 0) return Result.COOLDOWN;
        try {
            if (!a.action().test(player)) return Result.REFUSED;
        } catch (Throwable t) {
            onError.accept(id, t);
            return Result.REFUSED;
        }
        state.setCooldown(id, a.cooldownTicks());
        return Result.USED;
    }
}
