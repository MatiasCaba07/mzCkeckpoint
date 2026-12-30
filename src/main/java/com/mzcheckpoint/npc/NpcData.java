package com.mzcheckpoint.npc;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

/**
 * Todo lo guardado de los vecinos de un mundo (sin clases de Minecraft): la entidad de cada uno, el progreso por jugador y
 * lo que cada jugador recuerda. Se modifica sobre una copia y solo se adopta si se pudo guardar.
 */
public final class NpcData {
    public final Map<String, UUID> entities = new HashMap<>();
    private final Map<String, NpcProgress> progress = new HashMap<>();
    private final Map<String, Set<String>> memories = new HashMap<>();
    private final Map<UUID, Integer> story = new HashMap<>();
    private final Map<UUID, Integer> patrol = new HashMap<>();
    private final Map<UUID, Long> restDay = new HashMap<>();
    private final Map<UUID, Integer> loop = new HashMap<>();
    /** Valdoria fue destruida (Arco 3, parte F), y qué chunks ya quedaron en ruinas. Return by Death no lo deshace. */
    public boolean ruined;
    public final Set<Long> ruinedChunks = new LinkedHashSet<>();
    public VillageLog log = new VillageLog();

    private static String key(String npc, UUID player) { return npc + "." + player; }

    /** El progreso guardado; si no existe, uno nuevo que queda incluido. */
    public NpcProgress progress(String npc, UUID player) { return progress.computeIfAbsent(key(npc, player), k -> new NpcProgress()); }

    public void progress(String npc, UUID player, NpcProgress value) { progress.put(key(npc, player), value); }

    public Set<String> memories(String npc, UUID player) { return memories.computeIfAbsent(key(npc, player), k -> new LinkedHashSet<>()); }

    /** Etapa de la historia principal ({@link Story}). */
    public int story(UUID player) { return story.getOrDefault(player, 0); }

    public void story(UUID player, int stage) { story.put(player, stage); }

    /** La ronda con Serah: 0 sin pedir, 1 en curso, 2 hecha. */
    public int patrol(UUID player) { return patrol.getOrDefault(player, 0); }

    public void patrol(UUID player, int state) { patrol.put(player, state); }

    /** El día en que cada jugador decidió quedarse en el pueblo Mathers. */
    public long restDay(UUID player) { return restDay.getOrDefault(player, -1L); }

    public void restDay(UUID player, long day) { restDay.put(player, day); }

    /** Cuántas muertes lleva el jugador en la mansión. Return by Death no lo deshace. */
    public int loop(UUID player) { return loop.getOrDefault(player, 0); }

    public void loop(UUID player, int count) { loop.put(player, count); }

    public NpcData copy() {
        NpcData c = new NpcData();
        c.entities.putAll(entities);
        c.log = log.copy();
        c.story.putAll(story);
        c.patrol.putAll(patrol);
        c.restDay.putAll(restDay);
        c.loop.putAll(loop);
        c.ruined = ruined;
        c.ruinedChunks.addAll(ruinedChunks);
        progress.forEach((k, v) -> c.progress.put(k, v.copy()));
        memories.forEach((k, v) -> c.memories.put(k, new LinkedHashSet<>(v)));
        return c;
    }

    public Properties write() {
        Properties p = new Properties();
        p.setProperty("version", "1");
        entities.forEach((npc, id) -> p.setProperty("entidad." + npc, id.toString()));
        progress.forEach((k, v) -> p.setProperty("progreso." + k, v.met + ";" + v.trust + ";" + v.quest + ";" + v.hitDay + ";" + String.join(",", v.objectives) + ";" + v.talks + ";" + v.order + ";" + v.orderDay));
        memories.forEach((k, v) -> p.setProperty("recuerdo." + k, String.join(",", v)));
        story.forEach((id, stage) -> p.setProperty("historia." + id, Integer.toString(stage)));
        patrol.forEach((id, state) -> p.setProperty("ronda." + id, Integer.toString(state)));
        restDay.forEach((id, day) -> p.setProperty("descanso." + id, Long.toString(day)));
        loop.forEach((id, n) -> p.setProperty("bucle." + id, Integer.toString(n)));
        if (ruined) p.setProperty("ruina.estado", "si");
        if (!ruinedChunks.isEmpty())
            p.setProperty("ruina.chunks", String.join(",", ruinedChunks.stream().map(String::valueOf).toList()));
        log.write(p);
        return p;
    }

    /** Lanza IllegalArgumentException ante contenido desconocido o mal escrito. */
    public static NpcData read(Properties p) {
        if (!"1".equals(p.getProperty("version"))) throw new IllegalArgumentException("versión de npc desconocida");
        NpcData d = new NpcData();
        for (String key : p.stringPropertyNames()) {
            String value = p.getProperty(key);
            if (key.startsWith("entidad.")) d.entities.put(key.substring(8), UUID.fromString(value));
            else if (key.startsWith("historia.")) d.story.put(UUID.fromString(key.substring(9)), Integer.parseInt(value));
            else if (key.startsWith("ronda.")) d.patrol.put(UUID.fromString(key.substring(6)), Integer.parseInt(value));
            else if (key.startsWith("descanso.")) d.restDay.put(UUID.fromString(key.substring(9)), Long.parseLong(value));
            else if (key.startsWith("bucle.")) d.loop.put(UUID.fromString(key.substring(6)), Integer.parseInt(value));
            else if (key.equals("ruina.estado")) d.ruined = value.equals("si");
            else if (key.equals("ruina.chunks")) {
                for (String o : value.split(",")) if (!o.isEmpty()) d.ruinedChunks.add(Long.parseLong(o));
            } else if (key.startsWith("progreso.")) {
                String[] f = value.split(";", -1);
                if (f.length != 5 && f.length != 6 && f.length != 8) throw new IllegalArgumentException("progreso mal escrito: " + key);
                NpcProgress n = new NpcProgress();
                n.met = Boolean.parseBoolean(f[0]);
                n.trust = Integer.parseInt(f[1]);
                if (n.trust < 0 || n.trust > 3) throw new IllegalArgumentException("confianza fuera de rango: " + key);
                n.quest = NpcProgress.Quest.valueOf(f[2]);
                n.hitDay = Long.parseLong(f[3]);
                for (String o : f[4].split(",")) if (!o.isEmpty()) n.objectives.add(o);
                if (f.length >= 6) n.talks = Integer.parseInt(f[5]);
                if (f.length == 8) {
                    n.order = f[6];
                    n.orderDay = Long.parseLong(f[7]);
                }
                d.progress.put(key.substring(9), n);
            } else if (key.startsWith("recuerdo.")) {
                Set<String> set = new LinkedHashSet<>();
                for (String o : value.split(",")) if (!o.isEmpty()) set.add(o);
                d.memories.put(key.substring(9), set);
            } else if (!key.equals("version") && !key.equals("flora") && !key.startsWith("cronica.")) throw new IllegalArgumentException("clave desconocida: " + key);
        }
        d.log = VillageLog.read(p);
        return d;
    }
}
