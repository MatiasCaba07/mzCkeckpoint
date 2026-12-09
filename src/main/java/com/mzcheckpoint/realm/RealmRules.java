package com.mzcheckpoint.realm;

import java.util.ArrayList;
import java.util.List;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryEntry;
import com.mzcheckpoint.memory.MemoryType;
import com.mzcheckpoint.witch.WitchModel;

/** Which stage of the Sanctuary a player has reached, from what they have lived (pure, read-only). */
public final class RealmRules {
    private RealmRules() {}

    /** Ordered: each phase includes the previous ones. WORTHY = may cross the barrier. */
    public enum Phase { NONE, SIGNS, HINTS, REACTION, WORTHY;
        public static Phase of(int ord) { Phase[] v = values(); return ord < 0 || ord >= v.length ? NONE : v[ord]; }
    }

    public enum Req { DEATHS, PLACES, SCENT, DIVERGENCE, SECRET }

    public record Stats(long deaths, int places, int scentLevel, long divergences, int secrets) {
        /**
         * What counts for the requirements of ONE player: if {@code rp} has a baseline (after /zerorealm reset) only deaths,
         * places, secrets and divergences gained since then count; the scent level stays absolute. Read-only on the book.
         */
        public static Stats of(MemoryBook b, RealmProgress rp) {
            if (rp == null || !rp.hasBaseline() || b == null) return of(b);
            int places = 0, secrets = 0;
            for (MemoryEntry m : b.memories()) {
                if (!RealmProgress.countsForRequirements(m) || rp.predatesBaseline(m)) continue;
                if (m.type == MemoryType.PLACE) places++; else secrets++;
            }
            return new Stats(Math.max(0, b.deaths() - rp.baseDeaths()), places, WitchModel.levelOf(b.scent()),
                Math.max(0, b.divergences() - rp.baseDivergences()), secrets);
        }

        public static Stats of(MemoryBook b) {
            if (b == null) return new Stats(0, 0, 0, 0, 0);
            int secrets = 0;
            for (MemoryEntry m : b.memories()) if (m.type == MemoryType.EVENT && m.key.startsWith("secret:")) secrets++;
            return new Stats(b.deaths(), b.memoryCount(MemoryType.PLACE), WitchModel.levelOf(b.scent()), b.divergences(), secrets);
        }
    }

    /** The one rule for crossing the barrier (used by BarrierService): the player's CURRENT phase must be WORTHY. */
    public static boolean mayCross(RealmProgress rp) { return rp != null && rp.phase() == Phase.WORTHY; }

    public static Phase phaseOf(Stats s, RealmConfig c) {
        if (s.deaths() < c.signsDeaths || s.deaths() <= 0) return Phase.NONE;
        if (s.deaths() < c.hintsDeaths || s.places() < c.hintsPlaces) return Phase.SIGNS;
        if (s.deaths() < c.reactionDeaths || s.scentLevel() < c.reactionScentLevel) return Phase.HINTS;
        if (s.divergences() < c.passDivergences || s.secrets() < c.passSecrets) return Phase.REACTION;
        return Phase.WORTHY;
    }

    /** What is still missing for the NEXT phase (empty at WORTHY). Only for vague, in-world hints. */
    public static List<Req> unmet(Stats s, RealmConfig c) {
        List<Req> out = new ArrayList<>();
        switch (phaseOf(s, c)) {
            case NONE -> out.add(Req.DEATHS);
            case SIGNS -> { if (s.deaths() < c.hintsDeaths) out.add(Req.DEATHS); if (s.places() < c.hintsPlaces) out.add(Req.PLACES); }
            case HINTS -> { if (s.deaths() < c.reactionDeaths) out.add(Req.DEATHS); if (s.scentLevel() < c.reactionScentLevel) out.add(Req.SCENT); }
            case REACTION -> { if (s.divergences() < c.passDivergences) out.add(Req.DIVERGENCE); if (s.secrets() < c.passSecrets) out.add(Req.SECRET); }
            case WORTHY -> { }
        }
        return out;
    }
}
