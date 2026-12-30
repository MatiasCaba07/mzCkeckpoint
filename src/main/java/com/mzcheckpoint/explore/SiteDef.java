package com.mzcheckpoint.explore;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Definition of an explorable site, read from {@code data/mzcheckpoint/explore/sites/<id>.json} (pure: no Minecraft classes, so it can be checked on its own).
 * Coordinates are LOCAL to the anchor of the site (x east, y up, z south, no rotation); the anchor is chosen at build time, never written here.
 * A site without its story (who built it, what for, who lived there, what happened, why it deserves to be explored) is rejected by {@link #validate()}.
 * Conditions are strings: {@code clue:ID}, {@code secret:ID}, {@code room:ID}, {@code enc:ENTRY}, {@code deaths>=N}, {@code item:namespace:id}.
 */
public final class SiteDef {
    public record Box(int x1, int y1, int z1, int x2, int y2, int z2) {
        static Box of(JsonArray a) {
            int[] v = new int[6]; for (int i = 0; i < 6; i++) v[i] = a.get(i).getAsInt();
            return new Box(Math.min(v[0], v[3]), Math.min(v[1], v[4]), Math.min(v[2], v[5]), Math.max(v[0], v[3]), Math.max(v[1], v[4]), Math.max(v[2], v[5]));
        }
        public boolean contains(int x, int y, int z) { return x >= x1 && x <= x2 && y >= y1 && y <= y2 && z >= z1 && z <= z2; }
        public long volume() { return (long) (x2 - x1 + 1) * (y2 - y1 + 1) * (z2 - z1 + 1); }
    }
    public record Pos(int x, int y, int z) {
        static Pos of(JsonArray a) { return new Pos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()); }
    }
    public record Story(String who, String purpose, String lived, String happened, String why) { }
    public record Room(String id, String name, int floor, Box box, List<Box> extra) {
        public boolean contains(int x, int y, int z) { if (box.contains(x, y, z)) return true; for (Box b : extra) if (b.contains(x, y, z)) return true; return false; }
    }
    public record Link(String a, String b, Box box) { }
    public record Door(String id, Box box, String block, List<String> requires, String hint, boolean secret) { }
    public record Prop(Pos pos, String block) { }
    public record Clue(String id, Pos pos, String block, String kind, String title, List<String> text, String encyclopedia, String room) { }
    public record Switch(String id, Pos pos, String block, List<String> requires, String opens, boolean hidden, String hint) { }
    public record Plate(String id, Pos pos, String opens) { }
    public record Sequence(String id, List<String> order, String opens, String hint) { }
    public record Secret(String id, List<String> requires, int atLeast, List<String> text, String encyclopedia, String opens) { }
    public record Effect(String type, String id, String text, float volume, float pitch, int count, int ticks, int amplifier) { }
    public record Event(String id, String room, String when, int cooldownSeconds, List<String> requires, List<Effect> effects) { }
    /** Architecture detail applied after the rooms are carved: op 'fill' (pillars, arches, balconies, rubble, wells' rims) or 'carve' (air: windows, skylights, shafts, collapsed passages). */
    /** A creature that lives in a room for a stated reason (no creature without a reason). entity: wagpig | black_winged_rat. Spawns the first time somebody enters the room in a loop. */
    public record Creature(String id, String entity, Pos pos, String room, String reason, String activity, Pos look) { }
    /** Entities that exist today: the two Mabeasts and the four ranks of the Witch Cult (spawned through CultService, so they keep their AI, weapons and drops). */
    public static final Set<String> CREATURES = Set.of("wagpig", "black_winged_rat", "cultist", "cultist_adept", "cultist_leader", "cultist_champion");
    public static boolean isCult(String entity) { return entity.startsWith("cultist"); }
    /** A chest with Witch Cult loot (the existing tiers: 1 camp, 2 cellar, 3 meeting/archive/boss), placed on the floor facing north|south|east|west. */
    public record Chest(Pos pos, String facing, int tier) { }
    /** Palette variant for repeated copies of a site (so copies are not identical). */
    public record Palette(String wall, String floor, String ceiling) { }
    /**
     * Where and how often the site may appear on its own (normal Minecraft worlds only; in a Re:Zero map world sites are placed by hand or from a list of predefined places).
     * rarity: narrativo (unique, very rare) | secundario (rare, may repeat up to maxInstances) | menor (less rare, may repeat). Unique sites search a spot in a ring around 0,0
     * (minDist..maxDist) derived from the world seed; repeatable ones use a seeded grid (one roll of {@code chance} percent per square of {@code cell} blocks).
     * biomes: ids or '#tags'; empty = any land biome. sink: how many blocks the first floor lies below the surface (0 = on the ground). entrance: local x,z of a ladder shaft up
     * to the surface (needed when the site is buried). palettes: material variants for copies.
     */
    public record Placement(String rarity, boolean unique, int maxInstances, int cell, int chance, int minDist, int maxDist, List<String> biomes, int maxSlope, int sink, int[] entrance, List<Palette> palettes) { }
    public record Feature(String op, Box box, String block) { }
    public record Reward(String on, String encyclopedia, String itemId, int itemCount, String itemName, List<String> itemLore, List<String> text) { }

    public String id, name, origin;
    public Story story;
    public String wall, floor, ceiling;
    public final List<Room> rooms = new ArrayList<>();
    public final List<Link> links = new ArrayList<>();
    public final List<Door> doors = new ArrayList<>();
    public final List<Prop> props = new ArrayList<>();
    public final List<Clue> clues = new ArrayList<>();
    public final List<Switch> switches = new ArrayList<>();
    public final List<Plate> plates = new ArrayList<>();
    public final List<Sequence> sequences = new ArrayList<>();
    public final List<Secret> secrets = new ArrayList<>();
    public final List<Event> events = new ArrayList<>();
    public final List<Feature> features = new ArrayList<>();
    public final List<Creature> creatures = new ArrayList<>();
    public final List<Chest> chests = new ArrayList<>();
    public Placement placement;   // null = manual only
    public final List<Reward> rewards = new ArrayList<>();

    private static String s(JsonObject o, String k, String def) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : def; }
    private static int i(JsonObject o, String k, int def) { return o.has(k) ? o.get(k).getAsInt() : def; }
    private static boolean b(JsonObject o, String k, boolean def) { return o.has(k) ? o.get(k).getAsBoolean() : def; }
    private static List<String> list(JsonObject o, String k) {
        List<String> l = new ArrayList<>();
        if (o.has(k)) for (JsonElement e : o.getAsJsonArray(k)) l.add(e.getAsString());
        return List.copyOf(l);
    }
    private static Iterable<JsonObject> objs(JsonObject o, String k) {
        List<JsonObject> l = new ArrayList<>();
        if (o.has(k)) for (JsonElement e : o.getAsJsonArray(k)) l.add(e.getAsJsonObject());
        return l;
    }

    public static SiteDef parse(JsonObject j) {
        SiteDef d = new SiteDef();
        d.id = s(j, "id", ""); d.name = s(j, "name", ""); d.origin = s(j, "origin", "");
        JsonObject st = j.has("story") ? j.getAsJsonObject("story") : new JsonObject();
        d.story = new Story(s(st, "who", ""), s(st, "purpose", ""), s(st, "lived", ""), s(st, "happened", ""), s(st, "why", ""));
        JsonObject pal = j.has("palette") ? j.getAsJsonObject("palette") : new JsonObject();
        d.wall = s(pal, "wall", "minecraft:stone_bricks"); d.floor = s(pal, "floor", "minecraft:stone_bricks"); d.ceiling = s(pal, "ceiling", d.wall);
        for (JsonObject o : objs(j, "rooms")) { List<Box> ex = new ArrayList<>(); if (o.has("extra")) for (JsonElement x : o.getAsJsonArray("extra")) ex.add(Box.of(x.getAsJsonArray())); d.rooms.add(new Room(s(o, "id", ""), s(o, "name", ""), i(o, "floor", 0), Box.of(o.getAsJsonArray("box")), List.copyOf(ex))); }
        for (JsonObject o : objs(j, "links")) d.links.add(new Link(s(o, "a", ""), s(o, "b", ""), Box.of(o.getAsJsonArray("box"))));
        for (JsonObject o : objs(j, "doors")) d.doors.add(new Door(s(o, "id", ""), Box.of(o.getAsJsonArray("box")), s(o, "block", "minecraft:stone_bricks"), list(o, "requires"), s(o, "hint", ""), b(o, "secret", false)));
        for (JsonObject o : objs(j, "props")) d.props.add(new Prop(Pos.of(o.getAsJsonArray("pos")), s(o, "block", "minecraft:air")));
        for (JsonObject o : objs(j, "clues")) d.clues.add(new Clue(s(o, "id", ""), Pos.of(o.getAsJsonArray("pos")), s(o, "block", ""), s(o, "kind", "document"), s(o, "title", ""), list(o, "text"), s(o, "encyclopedia", ""), s(o, "room", "")));
        for (JsonObject o : objs(j, "switches")) d.switches.add(new Switch(s(o, "id", ""), Pos.of(o.getAsJsonArray("pos")), s(o, "block", ""), list(o, "requires"), s(o, "opens", ""), b(o, "hidden", false), s(o, "hint", "")));
        for (JsonObject o : objs(j, "plates")) d.plates.add(new Plate(s(o, "id", ""), Pos.of(o.getAsJsonArray("pos")), s(o, "opens", "")));
        for (JsonObject o : objs(j, "sequences")) d.sequences.add(new Sequence(s(o, "id", ""), list(o, "order"), s(o, "opens", ""), s(o, "hint", "")));
        for (JsonObject o : objs(j, "secrets")) { List<String> req = list(o, "requires"); d.secrets.add(new Secret(s(o, "id", ""), req, i(o, "at_least", req.size()), list(o, "text"), s(o, "encyclopedia", ""), s(o, "opens", ""))); }
        for (JsonObject o : objs(j, "events")) {
            List<Effect> fx = new ArrayList<>();
            for (JsonObject e : objs(o, "effects")) fx.add(new Effect(s(e, "type", ""), s(e, "id", ""), s(e, "text", ""), e.has("volume") ? e.get("volume").getAsFloat() : 1f, e.has("pitch") ? e.get("pitch").getAsFloat() : 1f, i(e, "count", 8), i(e, "ticks", 60), i(e, "amplifier", 0)));
            d.events.add(new Event(s(o, "id", ""), s(o, "room", ""), s(o, "when", "enter"), i(o, "cooldown_s", 120), list(o, "requires"), List.copyOf(fx)));
        }
        if (j.has("placement")) {
            JsonObject o = j.getAsJsonObject("placement");
            List<Palette> pal2 = new ArrayList<>(); for (JsonObject q : objs(o, "palettes")) pal2.add(new Palette(s(q, "wall", d.wall), s(q, "floor", d.floor), s(q, "ceiling", d.ceiling)));
            int[] ent = null; if (o.has("entrance")) { JsonArray ea = o.getAsJsonArray("entrance"); ent = new int[] {ea.get(0).getAsInt(), ea.get(1).getAsInt()}; }
            d.placement = new Placement(s(o, "rarity", ""), b(o, "unique", false), i(o, "max_instances", 1), i(o, "cell", 0), i(o, "chance", 0), i(o, "min_dist", 800), i(o, "max_dist", 4000), list(o, "biomes"), i(o, "max_slope", 3), i(o, "sink", 0), ent, List.copyOf(pal2));
        }
        for (JsonObject o : objs(j, "creatures")) d.creatures.add(new Creature(s(o, "id", ""), s(o, "entity", ""), Pos.of(o.getAsJsonArray("pos")), s(o, "room", ""), s(o, "reason", ""), s(o, "activity", "guard"), o.has("look") ? Pos.of(o.getAsJsonArray("look")) : null));
        for (JsonObject o : objs(j, "chests")) d.chests.add(new Chest(Pos.of(o.getAsJsonArray("pos")), s(o, "facing", "south"), i(o, "tier", 1)));
        for (JsonObject o : objs(j, "features")) d.features.add(new Feature(s(o, "op", "fill"), Box.of(o.getAsJsonArray("box")), s(o, "block", "minecraft:stone_bricks")));
        for (JsonObject o : objs(j, "rewards")) {
            JsonObject it = o.has("item") ? o.getAsJsonObject("item") : null;
            d.rewards.add(new Reward(s(o, "on", ""), s(o, "encyclopedia", ""), it == null ? "" : s(it, "id", ""), it == null ? 0 : i(it, "count", 1), it == null ? "" : s(it, "name", ""), it == null ? List.of() : list(it, "lore"), list(o, "text")));
        }
        return d;
    }

    private static final Set<String> COND_KINDS = Set.of("clue", "secret", "room", "enc", "item");

    /** Every problem found (empty = consistent). Checks the story, the references between parts and the conditions. */
    public List<String> validate() {
        List<String> e = new ArrayList<>();
        if (id.isBlank() || !id.matches("[a-z0-9_]+")) e.add("id inválido: '" + id + "'");
        if (name.isBlank()) e.add(id + ": sin nombre");
        if (!origin.equals("original") && !origin.equals("adaptado")) e.add(id + ": origin debe ser 'original' o 'adaptado'");
        if (story.who.isBlank() || story.purpose.isBlank() || story.lived.isBlank() || story.happened.isBlank() || story.why.isBlank())
            e.add(id + ": falta la historia (quién la construyó, para qué, quién vivió, qué ocurrió, por qué explorarla)");
        Map<String, Room> room = new LinkedHashMap<>(); for (Room r : rooms) if (room.put(r.id(), r) != null) e.add(id + ": sala repetida " + r.id());
        if (rooms.isEmpty()) e.add(id + ": sin salas");
        for (Link l : links) { if (!room.containsKey(l.a()) || !room.containsKey(l.b())) e.add(id + ": enlace a sala inexistente " + l.a() + "→" + l.b()); }
        Set<String> doorIds = new LinkedHashSet<>(); for (Door d : doors) if (!doorIds.add(d.id())) e.add(id + ": puerta repetida " + d.id());
        Set<String> clueIds = new LinkedHashSet<>(); for (Clue c : clues) { if (!clueIds.add(c.id())) e.add(id + ": pista repetida " + c.id()); if (c.text().isEmpty()) e.add(id + ": pista sin texto " + c.id()); if (!c.room().isEmpty() && !room.containsKey(c.room())) e.add(id + ": pista en sala inexistente " + c.id()); }
        Set<String> secretIds = new LinkedHashSet<>(); for (Secret x : secrets) if (!secretIds.add(x.id())) e.add(id + ": secreto repetido " + x.id());
        Set<String> switchIds = new LinkedHashSet<>(); for (Switch w : switches) if (!switchIds.add(w.id())) e.add(id + ": interruptor repetido " + w.id());
        for (Switch w : switches) if (!w.opens().isEmpty() && !doorIds.contains(w.opens())) e.add(id + ": interruptor " + w.id() + " abre puerta inexistente " + w.opens());
        for (Plate p : plates) if (!doorIds.contains(p.opens())) e.add(id + ": placa " + p.id() + " abre puerta inexistente " + p.opens());
        for (Sequence q : sequences) {
            if (!doorIds.contains(q.opens())) e.add(id + ": secuencia " + q.id() + " abre puerta inexistente " + q.opens());
            if (q.order().size() < 2) e.add(id + ": secuencia " + q.id() + " necesita al menos 2 interruptores");
            for (String w : q.order()) if (!switchIds.contains(w)) e.add(id + ": secuencia " + q.id() + " usa interruptor inexistente " + w);
        }
        for (Secret x : secrets) {
            if (x.requires().size() < 2) e.add(id + ": el secreto " + x.id() + " debe reunir al menos 2 pistas (no se revela por entrar a una sala)");
            if (x.atLeast() < 1 || x.atLeast() > x.requires().size()) e.add(id + ": at_least fuera de rango en " + x.id());
            if (!x.opens().isEmpty() && !doorIds.contains(x.opens())) e.add(id + ": el secreto " + x.id() + " abre puerta inexistente " + x.opens());
            for (String c : x.requires()) cond(e, "secreto " + x.id(), c, clueIds, secretIds, room.keySet());
        }
        for (Door d : doors) for (String c : d.requires()) cond(e, "puerta " + d.id(), c, clueIds, secretIds, room.keySet());
        for (Switch w : switches) for (String c : w.requires()) cond(e, "interruptor " + w.id(), c, clueIds, secretIds, room.keySet());
        for (Event v : events) {
            if (!v.room().isEmpty() && !room.containsKey(v.room())) e.add(id + ": evento " + v.id() + " en sala inexistente");
            if (v.when().startsWith("clue:") || v.when().startsWith("secret:")) cond(e, "evento " + v.id(), v.when(), clueIds, secretIds, room.keySet()); else if (!v.when().equals("enter")) e.add(id + ": evento " + v.id() + " con 'when' desconocido");
            for (String c : v.requires()) cond(e, "evento " + v.id(), c, clueIds, secretIds, room.keySet());
            for (Effect f : v.effects()) if ((f.type().equals("open_door") || f.type().equals("cinematic")) && !doorIds.contains(f.id())) e.add(id + ": evento " + v.id() + " abre puerta inexistente " + f.id());
            for (Effect f : v.effects()) if (!Set.of("sound", "particles", "actionbar", "effect", "whisper", "open_door", "cinematic").contains(f.type())) e.add(id + ": efecto desconocido " + f.type());
        }
        for (Creature c : creatures) {
            if (!CREATURES.contains(c.entity())) e.add(id + ": criatura desconocida " + c.entity());
            if (isCult(c.entity()) && !Set.of("guard", "read", "meet", "warm", "wander").contains(c.activity())) e.add(id + ": criatura " + c.id() + " con actividad desconocida " + c.activity());
            if (!room.containsKey(c.room())) e.add(id + ": criatura " + c.id() + " en sala inexistente");
            else if (!room.get(c.room()).contains(c.pos().x(), c.pos().y(), c.pos().z())) e.add(id + ": criatura " + c.id() + " fuera de su sala");
            if (c.reason().isBlank()) e.add(id + ": criatura " + c.id() + " sin motivo para estar ahí");
        }
        for (Chest c : chests) {
            if (c.tier() < 1 || c.tier() > 3) e.add(id + ": cofre con nivel fuera de 1..3");
            if (!Set.of("north", "south", "east", "west").contains(c.facing())) e.add(id + ": cofre con orientación inválida " + c.facing());
            if (roomAt(c.pos().x(), c.pos().y(), c.pos().z()) == null) e.add(id + ": cofre fuera de toda sala en " + c.pos());
        }
        if (placement != null) {
            Placement p = placement;
            if (!Set.of("narrativo", "secundario", "menor").contains(p.rarity())) e.add(id + ": placement.rarity debe ser narrativo, secundario o menor");
            if (p.rarity().equals("narrativo") && !p.unique()) e.add(id + ": un sitio narrativo debe ser único por mundo");
            if (p.unique() && (p.minDist() < 200 || p.maxDist() <= p.minDist())) e.add(id + ": rango de distancias inválido");
            if (!p.unique() && (p.cell() < 300 || p.chance() < 1 || p.chance() > 100 || p.maxInstances() < 1)) e.add(id + ": un sitio repetible necesita cell>=300, chance 1..100 y max_instances>=1");
            if (p.maxSlope() < 0 || p.sink() < 0 || p.sink() > 40) e.add(id + ": max_slope o sink fuera de rango");
            for (String b2 : p.biomes()) if (!b2.matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+")) e.add(id + ": bioma inválido " + b2);
            if (p.sink() > 0 && p.entrance() == null) e.add(id + ": un sitio enterrado necesita 'entrance' (pozo de acceso)");
            if (p.entrance() != null) { boolean in = false; for (Room r : rooms) { Box b3 = r.box(); if (p.entrance()[0] >= b3.x1() && p.entrance()[0] <= b3.x2() && p.entrance()[1] == b3.z1()) in = true; } if (!in) e.add(id + ": 'entrance' debe estar en la fila norte (z = z1) de una sala"); }
        }
        Box ext = extent();
        for (Feature f : features) {
            if (!f.op().equals("fill") && !f.op().equals("carve")) e.add(id + ": feature con op desconocida " + f.op());
            Box b = f.box(); if (b.x1() < ext.x1() || b.y1() < ext.y1() || b.z1() < ext.z1() || b.x2() > ext.x2() || b.y2() > ext.y2() || b.z2() > ext.z2()) e.add(id + ": feature fuera del volumen del sitio " + b);
        }
        for (Reward r : rewards) if (!r.on().startsWith("secret:") && !r.on().startsWith("clue:")) e.add(id + ": recompensa con 'on' inválido " + r.on()); else cond(e, "recompensa", r.on(), clueIds, secretIds, room.keySet());
        return e;
    }

    private void cond(List<String> e, String where, String c, Set<String> clues, Set<String> secrets, Set<String> rooms) {
        if (c.startsWith("deaths>=")) { try { Integer.parseInt(c.substring(8)); } catch (NumberFormatException x) { e.add(id + ": " + where + ": condición inválida " + c); } return; }
        int k = c.indexOf(':');
        if (k < 0 || !COND_KINDS.contains(c.substring(0, k))) { e.add(id + ": " + where + ": condición inválida " + c); return; }
        String kind = c.substring(0, k), v = c.substring(k + 1);
        if (kind.equals("clue") && !clues.contains(v)) e.add(id + ": " + where + ": pista inexistente " + v);
        if (kind.equals("secret") && !secrets.contains(v)) e.add(id + ": " + where + ": secreto inexistente " + v);
        if (kind.equals("room") && !rooms.contains(v)) e.add(id + ": " + where + ": sala inexistente " + v);
    }

    /** Bounding box of everything the builder writes (with the 1-block shell), local coordinates. */
    public Box extent() {
        int x1 = Integer.MAX_VALUE, y1 = x1, z1 = x1, x2 = Integer.MIN_VALUE, y2 = x2, z2 = x2;
        List<Box> all = new ArrayList<>(); for (Room r : rooms) { all.add(r.box()); all.addAll(r.extra()); } for (Link l : links) all.add(l.box()); for (Door d : doors) all.add(d.box());
        for (Box b : all) { x1 = Math.min(x1, b.x1() - 1); y1 = Math.min(y1, b.y1() - 1); z1 = Math.min(z1, b.z1() - 1); x2 = Math.max(x2, b.x2() + 1); y2 = Math.max(y2, b.y2() + 1); z2 = Math.max(z2, b.z2() + 1); }
        return new Box(x1, y1, z1, x2, y2, z2);
    }

    public Room roomAt(int x, int y, int z) { for (Room r : rooms) if (r.contains(x, y, z)) return r; return null; }
    public Door door(String id) { for (Door d : doors) if (d.id().equals(id)) return d; return null; }
    public Secret secret(String id) { for (Secret s : secrets) if (s.id().equals(id)) return s; return null; }

    // ---------------- conditions ----------------
    /** What a condition can ask about the player; implemented by the server side. */
    public interface Knowledge {
        boolean clue(String id); boolean secret(String id); boolean room(String id); boolean enc(String id); long deaths(); boolean hasItem(String id);
    }

    public static boolean holds(String c, Knowledge k) {
        if (c.startsWith("deaths>=")) return k.deaths() >= Integer.parseInt(c.substring(8));
        int i = c.indexOf(':'); String v = c.substring(i + 1);
        return switch (c.substring(0, i)) { case "clue" -> k.clue(v); case "secret" -> k.secret(v); case "room" -> k.room(v); case "enc" -> k.enc(v); case "item" -> k.hasItem(v); default -> false; };
    }
    public static boolean all(List<String> req, Knowledge k) { for (String c : req) if (!holds(c, k)) return false; return true; }
    /** A secret is revealed when at least {@code atLeast} of its clues are known. */
    public static boolean revealed(Secret s, Knowledge k) { int n = 0; for (String c : s.requires()) if (holds(c, k)) n++; return n >= s.atLeast(); }
}
