package com.mzcheckpoint.npc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * La crónica del pueblo (sin clases de Minecraft): solo hechos que de verdad ocurrieron en la partida, y quién los sabe. Un
 * vecino habla únicamente de lo que presenció o de lo que alguien le contó.
 */
public final class VillageLog {
    /** ARRIVAL: jugador. QUEST: vecino|jugador. THREAT: criatura. PLANT: flor. ORDER: objeto. */
    public enum Type { ARRIVAL, QUEST, THREAT, PLANT, ORDER }

    /** "knows": quién lo sabe (id del vecino) y quién se lo contó (nombre; vacío si lo presenció). */
    public record Entry(int seq, long day, Type type, String data, Map<String, String> knows) {}

    /** Un hecho tal como lo conoce un vecino. */
    public record Known(Entry entry, String from) {}

    private static final int LIMIT = 60;

    private final List<Entry> entries = new ArrayList<>();
    /** Flores que ya se conocían en el jardín. null: todavía no se hizo el primer recuento. */
    private Set<String> flora;

    public List<Entry> entries() { return List.copyOf(entries); }

    private int lastSeq() { return entries.isEmpty() ? 0 : entries.get(entries.size() - 1).seq(); }

    /** Anota un hecho y quiénes lo presenciaron. false si no cambió nada. */
    public boolean add(long day, Type type, String data, Collection<String> witnesses) {
        for (Entry e : entries)
            if (e.day() == day && e.type() == type && e.data().equals(data)) {
                boolean changed = false;
                for (String w : witnesses) changed |= e.knows().putIfAbsent(w, "") == null;
                return changed;
            }
        Map<String, String> knows = new LinkedHashMap<>();
        for (String w : witnesses) knows.put(w, "");
        entries.add(new Entry(lastSeq() + 1, day, type, data, knows));
        if (entries.size() > LIMIT) entries.remove(0);
        return true;
    }

    /** Alguien le cuenta un hecho a un vecino. */
    public boolean tell(int seq, String npc, String from) {
        for (Entry e : entries) if (e.seq() == seq) return e.knows().putIfAbsent(npc, from) == null;
        return false;
    }

    /** Lo que sabe un vecino, del hecho más antiguo al más nuevo. */
    public List<Known> knowledge(String npc) {
        List<Known> out = new ArrayList<>();
        for (Entry e : entries) {
            String from = e.knows().get(npc);
            if (from != null) out.add(new Known(e, from));
        }
        return out;
    }

    /** Lo más nuevo que "speaker" sabe y "listener" no, de hoy o de los últimos tres días; null si no hay nada. */
    public Entry news(String speaker, String listener, long today) {
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry e = entries.get(i);
            if (today - e.day() <= 3 && e.knows().containsKey(speaker) && !e.knows().containsKey(listener)) return e;
        }
        return null;
    }

    /**
     * Compara las flores que hay ahora con las conocidas. El primer recuento solo toma nota: esas ya estaban, no son un
     * hallazgo. Devuelve true si cambió algo.
     */
    public boolean survey(long day, Set<String> present, String witness) {
        if (flora == null) {
            flora = new LinkedHashSet<>(present);
            return true;
        }
        boolean changed = false;
        for (String f : present)
            if (flora.add(f)) {
                add(day, Type.PLANT, f, List.of(witness));
                changed = true;
            }
        return changed;
    }

    /** El hecho en sí, sin opinión: para pasarlo de boca en boca. */
    public static String what(Entry e) {
        int bar = e.data().indexOf('|');
        return switch (e.type()) {
            case ARRIVAL -> "llegó al pueblo " + e.data();
            case THREAT -> "se vio " + e.data() + " cerca del pueblo";
            case PLANT -> "Liria encontró " + e.data() + " en su jardín";
            case ORDER -> "de la herrería salió " + e.data();
            case QUEST -> e.data().substring(bar + 1) + " le dio una mano a " + TownScript.capital(e.data().substring(0, bar));
        };
    }

    public static String hearsay(Known k, long today) {
        String when = TownScript.when(k.entry().day(), today);
        return k.from() + " me contó que " + Character.toLowerCase(when.charAt(0)) + when.substring(1) + " " + what(k.entry()) + ".";
    }

    VillageLog copy() {
        VillageLog c = new VillageLog();
        for (Entry e : entries) c.entries.add(new Entry(e.seq(), e.day(), e.type(), e.data(), new LinkedHashMap<>(e.knows())));
        c.flora = flora == null ? null : new LinkedHashSet<>(flora);
        return c;
    }

    void write(java.util.Properties p) {
        for (Entry e : entries) {
            List<String> knows = new ArrayList<>();
            e.knows().forEach((npc, from) -> knows.add(npc + ">" + from));
            p.setProperty("cronica." + e.seq(), e.day() + ";" + e.type() + ";" + e.data() + ";" + String.join(",", knows));
        }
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
                String[] f = p.getProperty(key).split(";", 4);
                if (f.length < 3) throw new IllegalArgumentException("crónica mal escrita: " + key);
                Map<String, String> knows = new LinkedHashMap<>();
                if (f.length == 4)
                    for (String one : f[3].split(",")) {
                        int mark = one.indexOf('>');
                        if (mark > 0) knows.put(one.substring(0, mark), one.substring(mark + 1));
                    }
                log.entries.add(new Entry(Integer.parseInt(key.substring(8)), Long.parseLong(f[0]), Type.valueOf(f[1]), f[2], knows));
            }
        }
        log.entries.sort(java.util.Comparator.comparingInt(Entry::seq));
        return log;
    }
}
