package com.mzcheckpoint.soul;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.Codec;

/**
 * The stored part of one player's soul (server side, persistent attachment). Two layers:
 *  - what Return by Death never takes back: returns, marks and what the player has noticed;
 *  - what belongs to the body's timeline and is rewound with the checkpoint: the alterations ({@link #snapshot}).
 */
public final class SoulProfile {
    public static final Codec<SoulProfile> CODEC = Codec.STRING.listOf().xmap(SoulProfile::decode, SoulProfile::encode);

    /** The rewindable layer: alterations of the body's timeline and what the characters have already said. */
    public record Snapshot(Map<SoulModel.Alteration, Integer> alterations, Set<String> told) {}

    private int returns;
    private final Set<String> told = new LinkedHashSet<>();
    private final Map<SoulModel.Alteration, Integer> alterations = new EnumMap<>(SoulModel.Alteration.class);
    private final Set<SoulModel.Mark> marks = EnumSet.noneOf(SoulModel.Mark.class);
    private final Set<String> observed = new LinkedHashSet<>();

    public int returns() { return returns; }
    public int intensity(SoulModel.Alteration a) { return alterations.getOrDefault(a, 0); }
    public boolean has(SoulModel.Mark m) { return marks.contains(m); }
    public Set<SoulModel.Mark> marks() { return Collections.unmodifiableSet(marks); }
    public Set<String> observed() { return Collections.unmodifiableSet(observed); }

    public void markReturn() { if (returns < Integer.MAX_VALUE) returns++; }

    /** @return true only the first time. */
    public boolean addMark(SoulModel.Mark m) { return marks.add(m); }

    /** @return true only the first time. */
    public boolean notice(String id) { return observed.add(id); }

    public void add(SoulModel.Alteration a, int delta) {
        int v = Math.max(0, Math.min(SoulModel.MAX_INTENSITY, intensity(a) + delta));
        if (v == 0) alterations.remove(a); else alterations.put(a, v);
    }

    /** Every alteration fades; {@code calm}: something soothes this soul (a relic), so it fades three times as fast. */
    public void fade(boolean calm) {
        for (SoulModel.Alteration a : SoulModel.Alteration.values()) add(a, -a.decay * (calm ? 3 : 1));
    }

    public void forget() { returns = 0; alterations.clear(); marks.clear(); observed.clear(); told.clear(); }

    public boolean wasTold(String line) { return told.contains(line); }
    public void tell(String line) { told.add(line); }

    /** A copy of the rewindable layer that does not change afterwards. */
    public Snapshot snapshot() { return new Snapshot(Map.copyOf(alterations), Set.copyOf(told)); }

    public void restore(Snapshot snapshot) {
        if (snapshot == null) return;
        alterations.clear();
        alterations.putAll(snapshot.alterations());
        told.clear();
        told.addAll(snapshot.told());
    }

    private List<String> encode() {
        List<String> out = new ArrayList<>();
        out.add("returns=" + returns);
        alterations.forEach((a, v) -> out.add("alt." + a.name() + "=" + v));
        for (SoulModel.Mark m : marks) out.add("mark=" + m.name());
        for (String o : observed) out.add("seen=" + o);
        for (String t : told) out.add("told=" + t);
        return out;
    }

    /** Unknown or damaged lines are ignored: a bad value never prevents the player from loading. */
    private static SoulProfile decode(List<String> lines) {
        SoulProfile p = new SoulProfile();
        for (String line : lines) {
            int eq = line.indexOf('=');
            if (eq < 0) continue;
            String key = line.substring(0, eq), value = line.substring(eq + 1);
            try {
                if (key.equals("returns")) p.returns = Math.max(0, Integer.parseInt(value));
                else if (key.equals("mark")) p.marks.add(SoulModel.Mark.valueOf(value));
                else if (key.equals("seen")) p.observed.add(value);
                else if (key.equals("told")) p.told.add(value);
                else if (key.equals("residue")) p.add(SoulModel.Alteration.FACTOR_RESIDUE, Integer.parseInt(value));
                else if (key.startsWith("alt.")) p.add(SoulModel.Alteration.valueOf(key.substring(4)), Integer.parseInt(value));
            } catch (IllegalArgumentException ignored) { }
        }
        return p;
    }
}
