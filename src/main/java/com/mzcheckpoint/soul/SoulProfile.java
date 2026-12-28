package com.mzcheckpoint.soul;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;

/**
 * The stored part of one player's soul (server side, persistent attachment). Two layers:
 *  - what Return by Death never takes back: the marks of each return and what the player has noticed;
 *  - what belongs to the body's timeline and is rewound with the checkpoint: the residue left by a Witch Factor ({@link #snapshot}).
 */
public final class SoulProfile {
    public static final Codec<SoulProfile> CODEC = Codec.STRING.listOf().xmap(SoulProfile::decode, SoulProfile::encode);

    private int returns;
    private int residue;
    private final Set<String> observed = new LinkedHashSet<>();

    public int returns() { return returns; }
    public int residue() { return residue; }
    public int observationCount() { return observed.size(); }

    public void markReturn() { if (returns < Integer.MAX_VALUE) returns++; }

    public void addResidue(int delta) { residue = Math.max(0, Math.min(SoulModel.MAX_RESIDUE, residue + delta)); }

    /** @return true only the first time. */
    public boolean notice(String id) { return observed.add(id); }

    public void forget() { returns = 0; residue = 0; observed.clear(); }

    /** The rewindable layer. */
    public Integer snapshot() { return residue; }

    public void restore(Integer snapshot) { if (snapshot != null) residue = Math.max(0, Math.min(SoulModel.MAX_RESIDUE, snapshot)); }

    private List<String> encode() {
        List<String> out = new ArrayList<>();
        out.add("returns=" + returns);
        out.add("residue=" + residue);
        for (String o : observed) out.add("seen=" + o);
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
                switch (key) {
                    case "returns" -> p.returns = Math.max(0, Integer.parseInt(value));
                    case "residue" -> p.restore(Integer.parseInt(value));
                    case "seen" -> p.observed.add(value);
                    default -> { }
                }
            } catch (NumberFormatException ignored) { }
        }
        return p;
    }
}
