package com.mzcheckpoint.power;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything a player has from the powers system. Pure Java.
 * Return by Death rewinds cooldowns and current resource values. It does NOT rewind which abilities are owned,
 * the slot layout or the resource maximums (progression stays, like memories).
 */
public final class PowerState {
    public static final int SLOTS = 3;

    /** What a checkpoint keeps. */
    public record Snapshot(Map<String, Integer> cooldowns, Map<String, Integer> current) {}

    private final Set<String> granted = new LinkedHashSet<>();
    private final String[] slots = {"", "", ""};
    private final Map<String, Integer> cooldowns = new LinkedHashMap<>();
    private final Map<String, Integer> current = new LinkedHashMap<>();
    private final Map<String, Integer> max = new LinkedHashMap<>();

    public PowerState() {}

    public PowerState(List<String> granted, List<String> slots, Map<String, Integer> cooldowns,
                      Map<String, Integer> current, Map<String, Integer> max) {
        this.granted.addAll(granted);
        for (int i = 0; i < SLOTS && i < slots.size(); i++) this.slots[i] = slots.get(i);
        cooldowns.forEach(this::setCooldown);
        max.forEach((k, v) -> { if (v > 0) this.max.put(k, v); });
        current.forEach((k, v) -> { if (this.max.containsKey(k)) setCurrent(k, v); });
    }

    public List<String> granted() { return new ArrayList<>(granted); }
    public List<String> slots() { return new ArrayList<>(List.of(slots)); }
    public Map<String, Integer> cooldowns() { return new LinkedHashMap<>(cooldowns); }
    public Map<String, Integer> currentValues() { return new LinkedHashMap<>(current); }
    public Map<String, Integer> maxValues() { return new LinkedHashMap<>(max); }

    public boolean has(String ability) { return granted.contains(ability); }
    public boolean grant(String ability) { return granted.add(ability); }

    public boolean revoke(String ability) {
        if (!granted.remove(ability)) return false;
        for (int i = 0; i < SLOTS; i++) if (slots[i].equals(ability)) slots[i] = "";
        cooldowns.remove(ability);
        return true;
    }

    public String slot(int i) { return i < 0 || i >= SLOTS ? "" : slots[i]; }

    /** Empty string clears the slot. An ability sits in one slot at most. */
    public boolean assign(int i, String ability) {
        if (i < 0 || i >= SLOTS || (!ability.isEmpty() && !has(ability))) return false;
        if (!ability.isEmpty())
            for (int j = 0; j < SLOTS; j++) if (slots[j].equals(ability)) slots[j] = "";
        slots[i] = ability;
        return true;
    }

    public int cooldown(String ability) { return cooldowns.getOrDefault(ability, 0); }

    public void setCooldown(String ability, int ticks) {
        if (ticks > 0) cooldowns.put(ability, ticks);
        else cooldowns.remove(ability);
    }

    /** Advances one tick. True when some cooldown finished. */
    public boolean tick() {
        if (cooldowns.isEmpty()) return false;
        int before = cooldowns.size();
        cooldowns.replaceAll((k, v) -> v - 1);
        cooldowns.values().removeIf(v -> v <= 0);
        return cooldowns.size() != before;
    }

    public int current(String resource) { return current.getOrDefault(resource, 0); }
    public int max(String resource) { return max.getOrDefault(resource, 0); }

    /** A new resource starts full. A maximum of 0 removes it. */
    public void setMax(String resource, int value) {
        if (value <= 0) {
            max.remove(resource);
            current.remove(resource);
            return;
        }
        boolean isNew = !max.containsKey(resource);
        max.put(resource, value);
        setCurrent(resource, isNew ? value : current(resource));
    }

    public void setCurrent(String resource, int value) {
        if (max.containsKey(resource)) current.put(resource, Math.max(0, Math.min(value, max(resource))));
    }

    public boolean spend(String resource, int amount) {
        if (amount < 0 || current(resource) < amount) return false;
        setCurrent(resource, current(resource) - amount);
        return true;
    }

    public Snapshot snapshot() {
        return new Snapshot(Map.copyOf(cooldowns), Map.copyOf(current));
    }

    public void restore(Snapshot s) {
        cooldowns.clear();
        s.cooldowns().forEach(this::setCooldown);
        s.current().forEach(this::setCurrent); // resources gained after the checkpoint keep their value
    }
}
