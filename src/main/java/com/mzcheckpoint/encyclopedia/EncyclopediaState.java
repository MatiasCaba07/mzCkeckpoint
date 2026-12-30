package com.mzcheckpoint.encyclopedia;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import com.mojang.serialization.Codec;

/** Per-player discovered entries (persistent attachment: each player keeps their own set; it survives death and Return by Death — discoveries are knowledge, not world state). */
public final class EncyclopediaState {
    public static final Codec<EncyclopediaState> CODEC = Codec.STRING.listOf().xmap(l -> new EncyclopediaState(new LinkedHashSet<>(l)), s -> new ArrayList<>(s.found));
    private final Set<String> found;
    public EncyclopediaState() { this(new LinkedHashSet<>()); }
    private EncyclopediaState(Set<String> f) { found = f; }
    public boolean add(String id) { return (EncyclopediaCatalog.find(id) != null || FaunaLore.validKey(id)) && found.add(id); }
    public boolean remove(String id) { return found.remove(id); }
    public boolean has(String id) { return found.contains(id); }
    /** Discovered entries (internal markers starting with "_" are not entries). */
    public Set<String> all() { Set<String> o = new LinkedHashSet<>(); for (String f : found) if (!f.startsWith("_")) o.add(f); return java.util.Collections.unmodifiableSet(o); }
    /** Internal one-shot marker (e.g. the book was already handed out); persisted with the entries, never shown. */
    public boolean mark(String key) { return found.add("_" + key); }
    public void clear() { found.clear(); }
    public int size() { return all().size(); }
}
