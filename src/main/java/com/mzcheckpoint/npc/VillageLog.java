package com.mzcheckpoint.npc;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * La crónica del pueblo (sin clases de Minecraft): solo hechos que de verdad ocurrieron en la partida. Los vecinos hablan de
 * lo que hay aquí; para que un acontecimiento nuevo de la campaña se comente, basta con anotarlo.
 */
public final class VillageLog {
    /** ARRIVAL: jugador. QUEST: vecino|jugador. THREAT: criatura. PLANT: flor. ORDER: objeto. */
    public enum Type { ARRIVAL, QUEST, THREAT, PLANT, ORDER }

    public record Entry(int seq, long day, Type type, String data) {}

    private static final int LIMIT = 60;

    private final List<Entry> entries = new ArrayList<>();
    /** Flores que ya se conocían en el jardín. null: todavía no se hizo el primer recuento. */
    private Set<String> flora;

    public List<Entry> entries() { return List.copyOf(entries); }

    public int lastSeq() { return entries.isEmpty() ? 0 : entries.get(entries.size() - 1).seq(); }

    /** false si ese mismo hecho ya estaba anotado ese día. */
    public boolean add(long day, Type type, String data) {
        for (Entry e : entries) if (e.day() == day && e.type() == type && e.data().equals(data)) return false;
        entries.add(new Entry(lastSeq() + 1, day, type, data));
        if (entries.size() > LIMIT) entries.remove(0);
        return true;
    }

    /**
     * Compara las flores que hay ahora con las conocidas. El primer recuento solo toma nota: esas ya estaban, no son un
     * hallazgo. Devuelve true si cambió algo.
     */
    public boolean survey(long day, Set<String> present) {
        if (flora == null) {
            flora = new LinkedHashSet<>(present);
            return true;
        }
        boolean changed = false;
        for (String f : present)
            if (flora.add(f)) {
                add(day, Type.PLANT, f);
                changed = true;
            }
        return changed;
    }

    /** Return by Death: lo anotado después del punto de control no ocurrió. */
    public void rewind(int seq) {
        for (Entry e : entries) if (e.seq() > seq && e.type() == Type.PLANT && flora != null) flora.remove(e.data());
        entries.removeIf(e -> e.seq() > seq);
    }

    VillageLog copy() {
        VillageLog c = new VillageLog();
        c.entries.addAll(entries);
        c.flora = flora == null ? null : new LinkedHashSet<>(flora);
        return c;
    }

    void write(java.util.Properties p) {
        for (Entry e : entries) p.setProperty("cronica." + e.seq(), e.day() + ";" + e.type() + ";" + e.data());
        if (flora != null) p.setProperty("flora", String.join(",", flora));
    }

    /** Lee las claves "cronica.*" y "flora"; lanza IllegalArgumentException si están mal escritas. */
    static VillageLog read(java.util.Properties p) {
        VillageLog log = new VillageLog();
        for (String key : p.stringPropertyNames()) {
            if (key.equals("flora")) {
                log.flora = new LinkedHashSet<>();
                for (String f : p.getProperty(key).split(",")) if (!f.isEmpty()) log.flora.add(f);
            } else if (key.startsWith("cronica.")) {
                String[] f = p.getProperty(key).split(";", 3);
                if (f.length != 3) throw new IllegalArgumentException("crónica mal escrita: " + key);
                log.entries.add(new Entry(Integer.parseInt(key.substring(8)), Long.parseLong(f[0]), Type.valueOf(f[1]), f[2]));
            }
        }
        log.entries.sort(java.util.Comparator.comparingInt(Entry::seq));
        return log;
    }
}
