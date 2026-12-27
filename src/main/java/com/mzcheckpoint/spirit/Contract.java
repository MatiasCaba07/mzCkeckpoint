package com.mzcheckpoint.spirit;

import java.util.Locale;

/**
 * A pact with a spirit, stored as {@code kind:element:practice}. Kinds: lesser, quasi, normal, great, puck,
 * beatrice. Ordinary spirits grow with practice (15, 40 and 80 deeds), as in hahueuh 2.6.3 by NoiiLive.
 */
public record Contract(String kind, Element element, int practice) {
    public static final String PUCK = "puck", BEATRICE = "beatrice";
    private static final String[] RANKS = {"lesser", "quasi", "normal", "great"};

    public static Contract parse(String s) {
        String[] p = s.split(":");
        return new Contract(p[0], Element.byName(p.length > 1 ? p[1] : "yin"), p.length > 2 ? Integer.parseInt(p[2]) : 0);
    }

    public String save() { return kind + ':' + element.name().toLowerCase(Locale.ROOT) + ':' + practice; }

    public boolean named() { return kind.equals(PUCK) || kind.equals(BEATRICE); }

    /** 0 lesser .. 3 great; the named spirits are above them (4). */
    public int rank() {
        if (named()) return 4;
        for (int i = 0; i < RANKS.length; i++) if (RANKS[i].equals(kind)) return i;
        return 0;
    }

    /** One more deed; the spirit may rise a rank. */
    public Contract practised() {
        int n = practice + 1, r = rank();
        if (!named() && r < 3 && n >= new int[]{15, 40, 80}[r]) r++;
        return new Contract(named() ? kind : RANKS[r], element, n);
    }

    /** Rank found by a commune for a roll in 0..99, or null when nobody answers (rates 54/25/10/1). */
    public static String roll(int roll) {
        return roll < 54 ? "lesser" : roll < 79 ? "quasi" : roll < 89 ? "normal" : roll < 90 ? "great" : null;
    }
}
