package com.mzcheckpoint.explore;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * What a player has found while exploring, in two parts with different fates in Return by Death:
 * <ul>
 * <li>{@code known}: clues ("clue:site:id"), secrets, rooms visited, and sequences solved. KNOWLEDGE: it is a player attachment (persistent, kept on death) and the
 * checkpoint does not touch it, so dying never erases a discovery.</li>
 * <li>{@code claimed}: physical rewards already handed over ("site:rewardIndex"). It IS taken in the checkpoint snapshot and restored with it (see
 * {@link ExploreService}): when the loop rewinds, the item given after the checkpoint is gone from the inventory, so it can be claimed again.</li>
 * </ul>
 */
public final class ExploreState {
    public static final Codec<ExploreState> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.listOf().fieldOf("known").forGetter(s -> new ArrayList<>(s.known)),
        Codec.STRING.listOf().fieldOf("claimed").forGetter(s -> new ArrayList<>(s.claimed))
    ).apply(i, (k, c) -> new ExploreState(new LinkedHashSet<>(k), new LinkedHashSet<>(c))));

    private final Set<String> known, claimed;

    public ExploreState() { this(new LinkedHashSet<>(), new LinkedHashSet<>()); }
    private ExploreState(Set<String> k, Set<String> c) { known = k; claimed = c; }

    public static String clue(String site, String id) { return "clue:" + site + ":" + id; }
    public static String secret(String site, String id) { return "secret:" + site + ":" + id; }
    public static String room(String site, String id) { return "room:" + site + ":" + id; }

    public boolean has(String key) { return known.contains(key); }
    public boolean add(String key) { return known.add(key); }
    public int count(String prefix) { int n = 0; for (String k : known) if (k.startsWith(prefix)) n++; return n; }
    public Set<String> all() { return java.util.Collections.unmodifiableSet(known); }

    public boolean claim(String key) { return claimed.add(key); }
    public boolean claimed(String key) { return claimed.contains(key); }
    public Set<String> claimedCopy() { return new LinkedHashSet<>(claimed); }
    public void setClaimed(Set<String> c) { claimed.clear(); claimed.addAll(c); }
}
