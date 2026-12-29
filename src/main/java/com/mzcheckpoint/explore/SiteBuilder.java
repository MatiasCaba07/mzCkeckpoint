package com.mzcheckpoint.explore;

import com.mzcheckpoint.BlockJournal;
import com.mzcheckpoint.explore.SiteDef.Box;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Builds a site from its definition at an anchor (controlled template: rooms and corridors are boxes carved into the ground with a shell of the site's palette;
 * doors, props and clue blocks are placed by hand-written coordinates). Refuses to touch anything that looks built by someone (houses, roads, chests...) or that is
 * inside a protected place (map zones, Valdoria, the Petelgeuse cave, the Sanctuary). Construction is WORLD data: it is written outside the Return by Death journal.
 * Blocks are written with Block.UPDATE_CLIENTS only (no neighbour updates, no physics). Block specs: {@code namespace:id[@north|south|east|west|hanging]}.
 */
public final class SiteBuilder {
    private SiteBuilder() { }

    public static final long MAX_VOLUME = 600_000L;
    public static final int SANCTUARY_RADIUS = 200;

    public record Result(boolean ok, String message) { }

    /** UNVERIFIED API: BuiltInRegistries.BLOCK.getValue(Identifier) (1.21.2+ name of Registry#get). */
    static BlockState state(String spec) {
        String id = spec, mod = "";
        int at = spec.indexOf('@'); if (at >= 0) { id = spec.substring(0, at); mod = spec.substring(at + 1); }
        int c = id.indexOf(':');
        Block b = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(c < 0 ? "minecraft" : id.substring(0, c), c < 0 ? id : id.substring(c + 1)));
        if (b == Blocks.AIR && !id.equals("minecraft:air") && !id.equals("air")) return null;
        BlockState st = b.defaultBlockState();
        Direction d = switch (mod) { case "north" -> Direction.NORTH; case "south" -> Direction.SOUTH; case "east" -> Direction.EAST; case "west" -> Direction.WEST; default -> null; };
        if (d != null && st.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) st = st.setValue(BlockStateProperties.HORIZONTAL_FACING, d);
        if (mod.equals("hanging") && st.hasProperty(BlockStateProperties.HANGING)) st = st.setValue(BlockStateProperties.HANGING, true);
        return st;
    }

    /** Every block spec used by the definition, so a typo is found BEFORE touching the world. */
    static List<String> badBlocks(SiteDef d) {
        List<String> specs = new ArrayList<>(List.of(d.wall, d.floor, d.ceiling));
        for (var x : d.doors) specs.add(x.block());
        for (var x : d.props) specs.add(x.block());
        for (var x : d.features) if (x.op().equals("fill")) specs.add(x.block());
        for (var x : d.clues) if (!x.block().isEmpty()) specs.add(x.block());
        for (var x : d.switches) if (!x.block().isEmpty()) specs.add(x.block());
        List<String> bad = new ArrayList<>();
        for (String s : specs) if (state(s) == null) bad.add(s);
        return bad;
    }

    /** True for blocks that point to a human build (same family of checks as MapGuard, but over the whole volume). */
    static boolean foreign(BlockState b) {
        return b.is(BlockTags.PLANKS) || b.is(BlockTags.DOORS) || b.is(BlockTags.FENCES) || b.is(BlockTags.STAIRS) || b.is(BlockTags.SLABS) || b.is(BlockTags.WALLS)
            || b.is(BlockTags.BEDS) || b.is(BlockTags.WOOL) || b.is(BlockTags.STONE_BRICKS) || b.is(BlockTags.CANDLES) || b.is(BlockTags.SIGNS)
            || b.is(Blocks.CHEST) || b.is(Blocks.TRAPPED_CHEST) || b.is(Blocks.BARREL) || b.is(Blocks.TORCH) || b.is(Blocks.WALL_TORCH) || b.is(Blocks.LANTERN) || b.is(Blocks.SOUL_LANTERN)
            || b.is(Blocks.CRAFTING_TABLE) || b.is(Blocks.FURNACE) || b.is(Blocks.LECTERN) || b.is(Blocks.BOOKSHELF) || b.is(Blocks.FARMLAND) || b.is(Blocks.DIRT_PATH)
            || b.is(Blocks.GLASS) || b.is(Blocks.GLASS_PANE) || b.is(Blocks.HAY_BLOCK) || b.is(Blocks.COBBLESTONE) || b.is(Blocks.MOSSY_COBBLESTONE) || b.is(Blocks.SPAWNER);
    }

    /** Checks only (no writes): null when it can be built at {@code a}, otherwise the reason. */
    public static String check(ServerLevel lv, SiteDef d, ExploreWorld.Anchor a) {
        List<String> errors = d.validate(); if (!errors.isEmpty()) return "La definición del sitio es inválida: " + errors.get(0);
        List<String> bad = badBlocks(d); if (!bad.isEmpty()) return "Bloque desconocido en la definición: " + bad.get(0);
        Box e = d.extent();
        if (e.volume() > MAX_VOLUME) return "El sitio es demasiado grande (" + e.volume() + " bloques, máximo " + MAX_VOLUME + ").";
        int minY = a.y() + e.y1(), maxY = a.y() + e.y2();
        if (minY < lv.getMinY() + 2 || maxY > lv.getMaxY() - 2) return "Fuera de los límites de altura del mundo (Y " + minY + " a " + maxY + ").";
        int x1 = a.x() + e.x1(), x2 = a.x() + e.x2(), z1 = a.z() + e.z1(), z2 = a.z() + e.z2(), cx = (x1 + x2) / 2, cz = (z1 + z2) / 2, margin = 8;
        int[][] pts = {{x1, z1}, {x1, z2}, {x2, z1}, {x2, z2}, {cx, cz}, {cx, z1}, {cx, z2}, {x1, cz}, {x2, cz}};
        for (int[] p : pts) {
            if (!lv.hasChunkAt(new BlockPos(p[0], a.y(), p[1]))) return "Hay chunks sin cargar en la zona; acércate al centro del sitio y vuelve a intentarlo.";
            if (com.mzcheckpoint.map.MapZones.contains(p[0], p[1], margin)) return "La zona toca un lugar protegido del mapa (Santuario, Árbol, capital...).";
            var v = com.mzcheckpoint.valdoria.ValdoriaSite.cached(); if (v != null && v.contains(p[0], p[1], margin)) return "La zona toca Valdoria.";
            var c = com.mzcheckpoint.cave.CaveSite.cached(); if (c != null && c.contains(p[0], p[1])) return "La zona toca la cueva de Petelgeuse.";
            BlockPos lec = com.mzcheckpoint.structure.StructureService.lecternPos();
            if (lec != null && Math.hypot(p[0] - lec.getX(), p[1] - lec.getZ()) < SANCTUARY_RADIUS) return "La zona está dentro del radio del Santuario.";
        }
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) {
            if (!lv.hasChunkAt(new BlockPos(x, a.y(), z))) return "Hay chunks sin cargar en la zona.";
            for (int y = minY; y <= maxY; y++) {
                if (foreign(lv.getBlockState(new BlockPos(x, y, z)))) return "Hay una construcción en " + x + " " + y + " " + z + " (" + BuiltInRegistries.BLOCK.getKey(lv.getBlockState(new BlockPos(x, y, z)).getBlock()) + "); no se construye encima.";
            }
        }
        return null;
    }

    public static Result build(ServerLevel lv, SiteDef d, ExploreWorld.Anchor a) {
        String why = check(lv, d, a);
        if (why != null) return new Result(false, why);
        BlockState wall = state(d.wall), floor = state(d.floor), ceil = state(d.ceiling), air = Blocks.AIR.defaultBlockState();
        List<Box> interiors = new ArrayList<>();
        for (var r : d.rooms) { interiors.add(r.box()); interiors.addAll(r.extra()); }
        for (var l : d.links) interiors.add(l.box());
        for (var x : d.doors) interiors.add(x.box());
        BlockJournal.unrecorded(() -> {
            for (Box b : interiors) fill(lv, a, new Box(b.x1() - 1, b.y1() - 1, b.z1() - 1, b.x2() + 1, b.y2() + 1, b.z2() + 1), wall);   // shell
            for (Box b : interiors) fill(lv, a, b, air);                                                                                      // carve
            for (Box b : interiors) {
                fill(lv, a, new Box(b.x1(), b.y1() - 1, b.z1(), b.x2(), b.y1() - 1, b.z2()), floor);
                fill(lv, a, new Box(b.x1(), b.y2() + 1, b.z1(), b.x2(), b.y2() + 1, b.z2()), ceil);
            }
            for (var x : d.doors) fill(lv, a, x.box(), state(x.block()));                                                                     // doors start closed
            for (var f : d.features) fill(lv, a, f.box(), f.op().equals("carve") ? air : state(f.block()));                                  // architecture details
            for (var p : d.props) set(lv, a.at(p.pos()), state(p.block()));
            for (var c : d.clues) if (!c.block().isEmpty()) set(lv, a.at(c.pos()), state(c.block()));
            for (var w : d.switches) if (!w.block().isEmpty()) set(lv, a.at(w.pos()), state(w.block()));
            for (var p : d.plates) set(lv, a.at(p.pos()), Blocks.STONE_PRESSURE_PLATE.defaultBlockState());
        });
        return new Result(true, "Sitio '" + d.name + "' construido en " + a.x() + " " + a.y() + " " + a.z() + " (" + d.rooms.size() + " salas, " + d.clues.size() + " pistas, " + d.secrets.size() + " secretos).");
    }

    private static void fill(ServerLevel lv, ExploreWorld.Anchor a, Box b, BlockState st) {
        for (int x = b.x1(); x <= b.x2(); x++) for (int y = b.y1(); y <= b.y2(); y++) for (int z = b.z1(); z <= b.z2(); z++) set(lv, a.at(x, y, z), st);
    }

    private static void set(ServerLevel lv, BlockPos p, BlockState st) { lv.setBlock(p, st, Block.UPDATE_CLIENTS); }
}
