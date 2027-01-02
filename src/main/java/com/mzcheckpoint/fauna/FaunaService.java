package com.mzcheckpoint.fauna;

import com.mzcheckpoint.worldgen.atlas.LugunicaBiomes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mzcheckpoint.crystal.CrystalService;
import com.mzcheckpoint.ecosystem.EcoProtection;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Registers the fauna (entity types, attributes) and keeps the world populated WITHOUT random spawn rolls: every
 * {@link FaunaRules#SERVICE_PERIOD} ticks, for each player, it looks at ONE spot in a ring around them and, if the biome suits a species and that species has fewer
 * individuals than the habitat supports (live count, so nothing multiplies after Return by Death re-creates mobs), it places a herd there. Too many animals of one
 * species near players are removed (never bonded, named or close-by ones). Nothing is simulated or spawned in unloaded chunks.
 * Zones: never inside {@link EcoProtection} zones (the Sanctuary's map zones are registered by EcosystemService), crystal perimeters, or near villagers / player buildings.
 * The other regions (Priestella, Valdoria, Petelgeuse cave, Witch Cult, Whale zone) have no zone registered in the mod yet: when they do, registering them in
 * EcoProtection protects them here with no change.
 * UNVERIFIED APIs (no Minecraft jars here): EntityType.Builder.of(factory,category).sized/build(key), FabricDefaultAttributeRegistry.register, ServerLevel#hasChunkAt,
 * SharedSuggestionProvider.suggest, Level#getDayTime.
 */
public final class FaunaService implements ModInitializer {
    private static final String OVERWORLD = "minecraft:overworld";
    public static final Map<Species, EntityType<FaunaEntity>> TYPES = new EnumMap<>(Species.class);
    private final Map<UUID, Long> joined = new HashMap<>();

    private static float[] size(Species s) {
        return switch (s) { case FOREST_DEER -> new float[] {0.8F, 1.5F}; case MOSS_HARE -> new float[] {0.5F, 0.5F}; case STRIPED_PARTRIDGE -> new float[] {0.5F, 0.6F};
            case ASH_FOX -> new float[] {0.6F, 0.7F}; case LAND_DRAGON, WATER_DRAGON -> new float[] {1.4F, 2.2F}; case DIANA_BLACK, DIANA_SCARLET, DIANA_DESERT -> new float[] {1.3F, 1.9F}; case GLINT_FROG -> new float[] {0.4F, 0.35F}; };
    }

    @Override
    public void onInitialize() {
        FaunaSounds.init();
        FaunaLoreService.init();
        for (Species sp : Species.values()) {
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", sp.id));
            float[] sz = size(sp);
            EntityType.Builder<FaunaEntity> b = EntityType.Builder.<FaunaEntity>of((type, level) -> new FaunaEntity(type, level, sp), MobCategory.CREATURE).sized(sz[0], sz[1]).clientTrackingRange(sp.isDragon() ? 10 : 8);
            if (sp.isDragon()) b.passengerAttachments(DragonGear.seatHeight(sp));       // where the rider sits (top of the saddle); UNVERIFIED API, value from the model
            EntityType<FaunaEntity> t = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, b.build(key));
            FabricDefaultAttributeRegistry.register(t, FaunaEntity.attributes(sp));
            TYPES.put(sp, t);
        }
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> joined.put(h.getPlayer().getUUID(), (long) s.getTickCount()));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> joined.remove(h.getPlayer().getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> joined.clear());
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] fauna: error: " + t); } });
        CommandRegistrationCallback.EVENT.register((d, r, e) -> register(d));
    }

    // ------------------------------------------------------------------ habitat
    static int habitatBits(ServerLevel lv, BlockPos p) {
        var b = lv.getBiome(p);
        int bits = 0;
        if (b.is(BiomeTags.IS_FOREST)) bits |= Species.FOREST;
        if (b.is(BiomeTags.IS_TAIGA)) bits |= Species.TAIGA;
        if (LugunicaBiomes.is(b, Biomes.PLAINS) || b.is(Biomes.SUNFLOWER_PLAINS) || b.is(Biomes.MEADOW)) bits |= Species.PLAINS;
        if (LugunicaBiomes.is(b, Biomes.SWAMP) || b.is(Biomes.MANGROVE_SWAMP)) bits |= Species.SWAMP;
        if (b.is(BiomeTags.IS_MOUNTAIN) || b.is(BiomeTags.IS_HILL)) bits |= Species.MOUNTAIN;
        if (b.is(BiomeTags.IS_SAVANNA)) bits |= Species.SAVANNA;
        if (LugunicaBiomes.is(b, Biomes.DESERT) || b.is(BiomeTags.IS_BADLANDS)) bits |= Species.DESERT;
        if (b.is(BiomeTags.IS_RIVER)) bits |= Species.WATER_EDGE;
        return bits;
    }

    /** True when there is water within 4 blocks of the spot (sampled), at ground level. */
    static boolean nearWater(ServerLevel lv, BlockPos g) {
        for (int dx = -4; dx <= 4; dx += 2) for (int dz = -4; dz <= 4; dz += 2) {
            BlockPos q = g.offset(dx, 0, dz);
            if (!lv.hasChunkAt(q)) continue;
            if (!lv.getFluidState(q).isEmpty() || !lv.getFluidState(q.below()).isEmpty()) return true;
        }
        return false;
    }

    /** How well a spot suits a species, 0..100 (0 = not its habitat; it is never placed there). The frog needs a swamp or the edge of water. */
    public static int fit(ServerLevel lv, BlockPos g, Species sp) {
        int bits = habitatBits(lv, g);
        if (sp == Species.GLINT_FROG) return (bits & Species.SWAMP) != 0 ? 100 : (nearWater(lv, g) && (bits & (Species.FOREST | Species.WATER_EDGE | Species.PLAINS)) != 0 ? 55 : 0);
        if (sp == Species.WATER_DRAGON) return nearWater(lv, g) && (bits & sp.habitat()) != 0 ? 100 : 0;     // rivers, lakes and their shores
        return (bits & sp.habitat()) != 0 ? 100 : 0;
    }

    /** Sanctuary and other registered zones, plus crystal perimeters. */
    public static boolean protectedAt(ServerLevel lv, int x, int z, int margin) {
        String dim = lv.dimension() == Level.OVERWORLD ? OVERWORLD : "other";
        return EcoProtection.isProtected(dim, x, z, margin) || CrystalService.isProtected(lv, x, z);
    }

    /** Villagers close by, or wooden building blocks / paths in a sampled grid at the surface: a place somebody built; the fauna keeps away from it. */
    public static boolean humanMade(ServerLevel lv, BlockPos g) {
        if (!lv.getEntitiesOfClass(Villager.class, new AABB(g).inflate(48)).isEmpty()) return true;
        for (int dx = -8; dx <= 8; dx += 4) for (int dz = -8; dz <= 8; dz += 4) {
            BlockPos q = g.offset(dx, 0, dz);
            if (!lv.hasChunkAt(q)) continue;
            BlockPos s = new BlockPos(q.getX(), lv.getHeight(Heightmap.Types.MOTION_BLOCKING, q.getX(), q.getZ()) - 1, q.getZ());
            BlockState st = lv.getBlockState(s);
            if (st.is(BlockTags.PLANKS) || st.is(BlockTags.WOODEN_FENCES) || st.is(BlockTags.DOORS) || st.is(BlockTags.STAIRS) || st.is(BlockTags.SLABS) || st.is(BlockTags.WALLS) || st.is(BlockTags.BEDS)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ population
    private void tick(MinecraftServer server) {
        long now = server.getTickCount();
        if (now % FaunaRules.SERVICE_PERIOD != 0 || now < FaunaRules.QUIET_AFTER_JOIN_TICKS) return;
        ServerLevel lv = server.overworld();
        List<ServerPlayer> players = new ArrayList<>(lv.players());
        // one player per period (round robin) keeps the cost flat however many are online
        if (players.isEmpty()) return;
        ServerPlayer p = players.get((int) ((now / FaunaRules.SERVICE_PERIOD) % players.size()));
        if (p.isSpectator() || now - joined.getOrDefault(p.getUUID(), 0L) < FaunaRules.QUIET_AFTER_JOIN_TICKS) return;
        cull(lv, p);
        populate(lv, p);
        AmbientDragons.tick(server, lv, p);
    }

    private static int count(ServerLevel lv, BlockPos c, int r, Species sp) { return lv.getEntitiesOfClass(FaunaEntity.class, new AABB(c).inflate(r), f -> f.species == sp && f.isAlive()).size(); }

    private void populate(ServerLevel lv, ServerPlayer p) {
        if (lv.getEntitiesOfClass(FaunaEntity.class, p.getBoundingBox().inflate(96)).size() >= FaunaRules.PLAYER_FAUNA_CAP) return;
        var rnd = lv.getRandom();
        double a = rnd.nextDouble() * Math.PI * 2, d = FaunaRules.SPAWN_MIN + rnd.nextInt(FaunaRules.SPAWN_MAX - FaunaRules.SPAWN_MIN + 1);
        int x = (int) (p.getX() + Math.cos(a) * d), z = (int) (p.getZ() + Math.sin(a) * d);
        if (!lv.hasChunkAt(new BlockPos(x, 64, z))) return;
        BlockPos g = new BlockPos(x, lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        if (protectedAt(lv, x, z, 8) || humanMade(lv, g)) return;
        List<Species> order = new ArrayList<>(List.of(Species.values()));
        Collections.shuffle(order, new java.util.Random(rnd.nextLong()));
        boolean night = FaunaRules.isNight(lv.getDayTime());
        for (Species sp : order) {
            int fit = fit(lv, g, sp);
            if (fit <= 0) continue;
            if (!FaunaRules.rareConditions(sp, night, lv.isRaining(), (habitatBits(lv, g) & Species.SWAMP) != 0, nearWater(lv, g))) continue;
            if (sp.category == Species.Category.RARE && rnd.nextInt(100) >= FaunaRules.RARE_CHANCE_PERCENT) continue;
            int target = FaunaRules.cellTarget(sp, fit), have = count(lv, g, FaunaRules.POP_RADIUS, sp);
            if (have >= target) continue;
            int n = Math.max(1, Math.min(FaunaRules.herdSize(sp, rnd.nextInt(100)), target - have));
            placeHerd(lv, sp, g, n);
            return;                                                                                    // one herd per check
        }
    }

    /** Places {@code n} animals of a species around {@code g} (on solid ground, two free blocks above, outside protected zones); returns how many were placed. */
    static int placeHerd(ServerLevel lv, Species sp, BlockPos g, int n) {
        EntityType<FaunaEntity> t = TYPES.get(sp);
        int placed = 0;
        for (int i = 0; i < n * 4 && placed < n; i++) {
            int x = g.getX() + lv.getRandom().nextInt(9) - 4, z = g.getZ() + lv.getRandom().nextInt(9) - 4;
            if (!lv.hasChunkAt(new BlockPos(x, 64, z)) || protectedAt(lv, x, z, 4)) continue;
            int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos at = new BlockPos(x, y, z);
            BlockState below = lv.getBlockState(at.below());
            if (!below.isFaceSturdy(lv, at.below(), Direction.UP)) continue;
            if (!lv.getBlockState(at).isAir() && !lv.getBlockState(at).canBeReplaced()) continue;
            FaunaEntity f = t.create(lv, EntitySpawnReason.COMMAND);
            if (f == null) continue;
            f.setPos(x + 0.5, y, z + 0.5);
            f.setYRot(lv.getRandom().nextFloat() * 360.0F);
            f.home = g;
            if (lv.addFreshEntity(f)) placed++;
        }
        return placed;
    }

    /** Removes the excess of a species near the player: the farthest from every player first, never bonded, named or closer than 48 blocks. */
    private void cull(ServerLevel lv, ServerPlayer p) {
        List<FaunaEntity> all = lv.getEntitiesOfClass(FaunaEntity.class, p.getBoundingBox().inflate(100));
        for (Species sp : Species.values()) {
            List<FaunaEntity> mine = new ArrayList<>();
            for (FaunaEntity f : all) if (f.species == sp) mine.add(f);
            int allowed = sp.cellCap * 6;                                                              // ~ the cells inside a 100-block window, with room
            if (mine.size() <= allowed) continue;
            mine.sort((a, b) -> Double.compare(b.distanceToSqr(p), a.distanceToSqr(p)));
            int extra = mine.size() - allowed;
            for (FaunaEntity f : mine) {
                if (extra <= 0) break;
                if (f.bonded() || f.passive() || f.hasCustomName() || f.distanceToSqr(p) < 48 * 48) continue;
                f.discard(); extra--;
            }
        }
    }

    // ------------------------------------------------------------------ command
    private static boolean admin(CommandSourceStack src) { return (src.getServer() != null && src.getServer().isSingleplayer()) || Commands.hasPermission(Commands.LEVEL_ADMINS).test(src); }

    /** /zerofauna lista | info | generar <especie> [cantidad]  (admin). */
    private void register(CommandDispatcher<CommandSourceStack> d) {
        List<String> ids = new ArrayList<>(); for (Species s : Species.values()) ids.add(s.id);
        d.register(Commands.literal("zerofauna").requires(FaunaService::admin)
            .executes(ctx -> { ctx.getSource().sendSuccess(() -> Component.literal("/zerofauna lista  |  /zerofauna info  |  /zerofauna generar <especie> [cantidad]"), false); return 1; })
            .then(Commands.literal("lista").executes(ctx -> list(ctx.getSource())))
            .then(Commands.literal("info").executes(ctx -> info(ctx.getSource())))
            .then(Commands.literal("generar").then(Commands.argument("especie", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(ids, b))
                .executes(ctx -> spawn(ctx.getSource(), StringArgumentType.getString(ctx, "especie"), 1))
                .then(Commands.argument("cantidad", IntegerArgumentType.integer(1, 8)).executes(ctx -> spawn(ctx.getSource(), StringArgumentType.getString(ctx, "especie"), IntegerArgumentType.getInteger(ctx, "cantidad")))))));
    }

    private int list(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException(); ServerLevel lv = (ServerLevel) p.level();
        List<FaunaEntity> all = lv.getEntitiesOfClass(FaunaEntity.class, p.getBoundingBox().inflate(128));
        StringBuilder sb = new StringBuilder("Fauna a 128 bloques:");
        for (Species sp : Species.values()) {
            int n = 0, babies = 0, bonded = 0;
            for (FaunaEntity f : all) if (f.species == sp) { n++; if (f.isBaby()) babies++; if (f.bonded()) bonded++; }
            sb.append("\n").append(sp.id).append(": ").append(n).append(" (crías ").append(babies).append(", vinculados ").append(bonded).append(")");
        }
        String m = sb.toString(); src.sendSuccess(() -> Component.literal(m), false); return all.size();
    }

    private int info(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        FaunaEntity best = null;
        for (FaunaEntity f : ((ServerLevel) p.level()).getEntitiesOfClass(FaunaEntity.class, p.getBoundingBox().inflate(16))) if (best == null || f.distanceToSqr(p) < best.distanceToSqr(p)) best = f;
        if (best == null) { src.sendFailure(Component.literal("No hay fauna a 16 bloques.")); return 0; }
        String m = best.species.id + (best.isBaby() ? " (cría)" : "") + ": hambre " + best.hunger() + ", confianza " + best.trust() + ", miedo " + best.fear + ", vinculado " + (best.bonded() ? "sí" : "no")
            + ", modo " + best.mode() + ", hogar " + (best.home == null ? "-" : best.home.getX() + " " + best.home.getZ()) + ", audacia " + String.format("%.2f", best.boldness());
        src.sendSuccess(() -> Component.literal(m), false); return 1;
    }

    private int spawn(CommandSourceStack src, String id, int n) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        Species sp = Species.of(id);
        if (sp == null) { src.sendFailure(Component.literal("Especie desconocida: " + id)); return 0; }
        ServerPlayer p = src.getPlayerOrException(); ServerLevel lv = (ServerLevel) p.level();
        int placed = placeHerd(lv, sp, p.blockPosition().offset(4, 0, 4), n);
        src.sendSuccess(() -> Component.literal(placed + " de " + n + " generados (" + sp.id + ")."), true);
        return placed;
    }
}
