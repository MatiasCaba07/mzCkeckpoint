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
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Builds a site from its definition at an anchor (controlled template: rooms and corridors are boxes carved into the ground with a shell of the site's palette;
 * doors, props and clue blocks are placed by hand-written coordinates). Refuses to touch anything that looks built by someone (houses, roads, chests...) or that is
 * inside a protected place (map zones, Valdoria, the Petelgeuse cave, the Sanctuary). Construction is WORLD data: it is written outside the Return by Death journal.
 * Blocks are written with Block.UPDATE_CLIENTS only (no neighbour updates, no physics). Block specs: {@code namespace:id[@north|south|east|west|hanging|top|x|z]}.
 * A site is never rebuilt over itself: its own bricks count as a human build, so a second build is refused.
 */
public final class SiteBuilder {
    private SiteBuilder() { }

    public static final long MAX_VOLUME = 600_000L;
    public static final int SANCTUARY_RADIUS = 200;
    /** Prefix of the reason when only unloaded chunks stop the build: the caller may try again later instead of giving up. */
    public static final String UNLOADED = "Hay chunks sin cargar";
    /** Chunks that players have lived in for longer than this (ticks) are treated as possibly modified in strict mode. */
    public static final long STRICT_INHABITED_TICKS = 3600L;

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
        if (mod.equals("top") && st.hasProperty(BlockStateProperties.HALF)) st = st.setValue(BlockStateProperties.HALF, Half.TOP);             // upside-down stairs (arches)
        if (mod.equals("top") && st.hasProperty(BlockStateProperties.SLAB_TYPE)) st = st.setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP);
        if ((mod.equals("x") || mod.equals("z")) && st.hasProperty(BlockStateProperties.AXIS)) st = st.setValue(BlockStateProperties.AXIS, mod.equals("x") ? Direction.Axis.X : Direction.Axis.Z);   // beams
        return st;
    }

    /** Every block spec used by the definition (palette variants included), so a typo is found BEFORE touching the world. */
    static List<String> badBlocks(SiteDef d) {
        List<String> specs = new ArrayList<>(List.of(d.wall, d.floor, d.ceiling));
        if (d.placement != null) for (var v : d.placement.palettes()) { specs.add(v.wall()); specs.add(v.floor()); specs.add(v.ceiling()); }
        for (var x : d.doors) specs.add(x.block());
        for (var x : d.props) specs.add(x.block());
        for (var x : d.features) if (x.op().equals("fill")) specs.add(x.block());
        for (var x : d.clues) if (!x.block().isEmpty()) specs.add(x.block());
        for (var x : d.switches) if (!x.block().isEmpty()) specs.add(x.block());
        specs.add("minecraft:ladder@south");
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
            || b.is(Blocks.GLASS) || b.is(Blocks.GLASS_PANE) || b.is(Blocks.HAY_BLOCK) || b.is(Blocks.COBBLESTONE) || b.is(Blocks.MOSSY_COBBLESTONE) || b.is(Blocks.SPAWNER)
            || b.is(Blocks.LADDER) || b.is(Blocks.CAMPFIRE) || b.is(Blocks.SOUL_CAMPFIRE) || b.is(Blocks.BELL) || b.is(Blocks.RAIL);
    }

    /** True when (x, z) is inside a protected place. Margin in blocks. Uses cached() on purpose: get(server) would CHOOSE and write Valdoria/cave places as a side effect. */
    public static boolean protectedColumn(ServerLevel lv, int x, int z, int margin) {
        if (com.mzcheckpoint.map.MapZones.contains(x, z, margin)) return true;
        var v = com.mzcheckpoint.valdoria.ValdoriaSite.cached(); if (v != null && v.contains(x, z, margin)) return true;
        var c = com.mzcheckpoint.cave.CaveSite.cached(); if (c != null && c.contains(x, z)) return true;
        BlockPos lec = com.mzcheckpoint.structure.StructureService.lecternPos();
        return lec != null && Math.hypot(x - lec.getX(), z - lec.getZ()) < SANCTUARY_RADIUS;
    }

    /** Checks only (no writes): null when it can be built at {@code a}, otherwise the reason. {@code strict}: the automatic placement, where any doubt cancels. */
    public static String check(ServerLevel lv, SiteDef d, ExploreWorld.Anchor a, boolean strict) {
        List<String> errors = d.validate(); if (!errors.isEmpty()) return "La definición del sitio es inválida: " + errors.get(0);
        List<String> bad = badBlocks(d); if (!bad.isEmpty()) return "Bloque desconocido en la definición: " + bad.get(0);
        Box e = d.extent();
        if (e.volume() > MAX_VOLUME) return "El sitio es demasiado grande (" + e.volume() + " bloques, máximo " + MAX_VOLUME + ").";
        int minY = a.y() + e.y1(), maxY = a.y() + e.y2();
        if (minY < lv.getMinY() + 2 || maxY > lv.getMaxY() - 2) return "Fuera de los límites de altura del mundo (Y " + minY + " a " + maxY + ").";
        int x1 = a.x() + e.x1(), x2 = a.x() + e.x2(), z1 = a.z() + e.z1(), z2 = a.z() + e.z2(), cx = (x1 + x2) / 2, cz = (z1 + z2) / 2, margin = 8;
        int[][] pts = {{x1, z1}, {x1, z2}, {x2, z1}, {x2, z2}, {cx, cz}, {cx, z1}, {cx, z2}, {x1, cz}, {x2, cz}};
        for (int[] p : pts) {
            if (!lv.hasChunkAt(new BlockPos(p[0], a.y(), p[1]))) return UNLOADED + " en la zona; acércate al centro del sitio y vuelve a intentarlo.";
            if (protectedColumn(lv, p[0], p[1], margin)) return "La zona toca un lugar protegido (mapa, Santuario, Valdoria, cueva de Petelgeuse...).";
        }
        for (int cxk = x1 >> 4; cxk <= x2 >> 4; cxk++) for (int czk = z1 >> 4; czk <= z2 >> 4; czk++)
            if (!lv.hasChunkAt(new BlockPos(cxk << 4, a.y(), czk << 4))) return UNLOADED + " en la zona (hacen falta todos los chunks del sitio; acércate a su centro).";
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) {
            for (int y = minY; y <= maxY; y++) {
                BlockState st = lv.getBlockState(mp.set(x, y, z));
                if (foreign(st)) return "Hay una construcción en " + x + " " + y + " " + z + " (" + BuiltInRegistries.BLOCK.getKey(st.getBlock()) + "); no se construye encima.";
                if (strict && st.hasBlockEntity()) return "Hay un bloque con datos (cofre, cartel...) en " + x + " " + y + " " + z + "; ante la duda no se construye.";
            }
        }
        // a Witch Cult camp or hideout nearby (ZeroCheckpoint's own placement): never overlap it, the audit of the cult says they are small but dense
        int halfDiag = (int) Math.ceil(Math.hypot(x2 - x1, z2 - z1) / 2) + 24;
        if (com.mzcheckpoint.cult.CultService.nearSite(lv, new BlockPos(cx, a.y(), cz), halfDiag)) return "Hay un sitio del Culto cerca; ante la duda no se construye.";
        if (strict) {                                                   // chunks where players have lived for a while may have been modified
            for (int cxk = x1 >> 4; cxk <= x2 >> 4; cxk++) for (int czk = z1 >> 4; czk <= z2 >> 4; czk++)
                if (lv.getChunk(cxk, czk).getInhabitedTime() > STRICT_INHABITED_TICKS) return "Un jugador pasó tiempo en esa zona; ante la duda no se construye.";
        }
        return null;
    }

    public static Result build(ServerLevel lv, SiteDef d, ExploreWorld.Anchor a, boolean strict, int variant) {
        String why = check(lv, d, a, strict);
        if (why != null) return new Result(false, why);
        SiteDef.Palette pal = d.placement != null && !d.placement.palettes().isEmpty() && variant >= 0 ? d.placement.palettes().get(variant % d.placement.palettes().size()) : null;
        BlockState wall = state(pal == null ? d.wall : pal.wall()), floor = state(pal == null ? d.floor : pal.floor()), ceil = state(pal == null ? d.ceiling : pal.ceiling()), air = Blocks.AIR.defaultBlockState();
        List<Box> interiors = new ArrayList<>();
        for (var r : d.rooms) { interiors.add(r.box()); interiors.addAll(r.extra()); }
        for (var l : d.links) interiors.add(l.box());
        for (var x : d.doors) interiors.add(x.box());
        BlockJournal.unrecorded(() -> {
            for (Box b : interiors) fill(lv, a, new Box(b.x1() - 1, b.y1() - 1, b.z1() - 1, b.x2() + 1, b.y2() + 1, b.z2() + 1), wall);   // shell
            for (Box b : interiors) {                                                                                                         // floors and ceilings BEFORE carving, so that the
                fill(lv, a, new Box(b.x1(), b.y1() - 1, b.z1(), b.x2(), b.y1() - 1, b.z2()), floor);                                          // air of a neighbouring room (stairs
                fill(lv, a, new Box(b.x1(), b.y2() + 1, b.z1(), b.x2(), b.y2() + 1, b.z2()), ceil);                                           // inside a yard, corridors ending in
                foundation(lv, a, b, wall);                                                                                                   // a hall) cleans what it overlaps
            }
            for (Box b : interiors) fill(lv, a, b, air);                                                                                      // carve (last of the structure)
            for (var x : d.doors) fill(lv, a, x.box(), state(x.block()));                                                                     // doors start closed
            for (var f : d.features) fill(lv, a, f.box(), f.op().equals("carve") ? air : state(f.block()));                                  // architecture details
            for (var p : d.props) set(lv, a.at(p.pos()), state(p.block()));
            for (var c : d.clues) if (!c.block().isEmpty()) set(lv, a.at(c.pos()), state(c.block()));
            for (var w : d.switches) if (!w.block().isEmpty()) set(lv, a.at(w.pos()), state(w.block()));
            for (var p : d.plates) set(lv, a.at(p.pos()), Blocks.STONE_PRESSURE_PLATE.defaultBlockState());
            for (var c : d.chests) { BlockPos at = a.at(c.pos()); set(lv, at, state("minecraft:chest@" + c.facing())); com.mzcheckpoint.cult.CultService.stockChest(lv, at, c.tier()); }   // Witch Cult loot (same tiers as its camps)
            if (d.placement != null && d.placement.entrance() != null) shaft(lv, d, a, wall);
        });
        return new Result(true, "Sitio '" + d.name + "' construido en " + a.x() + " " + a.y() + " " + a.z() + " (" + d.rooms.size() + " salas, " + d.clues.size() + " pistas, " + d.secrets.size() + " secretos).");
    }

    /** Pillars of wall block under the floor where the ground is missing (air or water), at most 6 deep: a building on uneven ground does not float. */
    private static void foundation(ServerLevel lv, ExploreWorld.Anchor a, Box b, BlockState wall) {
        for (int x = b.x1(); x <= b.x2(); x++) for (int z = b.z1(); z <= b.z2(); z++)
            for (int k = 1; k <= 6; k++) {
                BlockPos p = a.at(x, b.y1() - 1 - k, z);
                var st = lv.getBlockState(p);
                if (!(st.isAir() || !st.getFluidState().isEmpty())) break;
                set(lv, p, wall);
            }
    }

    /** Ladder from the floor of the entrance room up to the open air. The entrance must lie on the north row of its room (z = room z1) so the shell is the backing of the ladder
     *  inside the room; above the ceiling the shaft gets its own wall block on three sides, so it never opens into a cave. The ladder faces south. */
    private static void shaft(ServerLevel lv, SiteDef d, ExploreWorld.Anchor a, BlockState wall) {
        int ex = d.placement.entrance()[0], ez = d.placement.entrance()[1];
        Box room = null;
        for (var r : d.rooms) if (ex >= r.box().x1() && ex <= r.box().x2() && ez == r.box().z1()) { room = r.box(); break; }
        if (room == null) return;
        int wx = a.x() + ex, wz = a.z() + ez, bottom = a.y() + room.y1(), roomTop = a.y() + room.y2();
        int top = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz);
        BlockState ladder = state("minecraft:ladder@south"), air = Blocks.AIR.defaultBlockState();
        for (int y = roomTop + 1; y <= top; y++) {
            set(lv, new BlockPos(wx, y, wz), air);
            set(lv, new BlockPos(wx, y, wz - 1), wall);                       // backing of the ladder
            if (y < top) { set(lv, new BlockPos(wx - 1, y, wz), wall); set(lv, new BlockPos(wx + 1, y, wz), wall); set(lv, new BlockPos(wx, y, wz + 1), wall); }
        }
        for (int y = bottom; y <= top; y++) set(lv, new BlockPos(wx, y, wz), ladder);
    }

    private static void fill(ServerLevel lv, ExploreWorld.Anchor a, Box b, BlockState st) {
        for (int x = b.x1(); x <= b.x2(); x++) for (int y = b.y1(); y <= b.y2(); y++) for (int z = b.z1(); z <= b.z2(); z++) set(lv, a.at(x, y, z), st);
    }

    private static void set(ServerLevel lv, BlockPos p, BlockState st) { lv.setBlock(p, st, Block.UPDATE_CLIENTS); }
}
