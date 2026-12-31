package com.mzcheckpoint.fauna;

import java.util.List;

import com.mzcheckpoint.npc.CharacterNpc;
import com.mzcheckpoint.npc.NpcEntities;
import com.mzcheckpoint.worldgen.NaturalWorldgen;
import com.mzcheckpoint.worldgen.RegionLayout;
import com.mzcheckpoint.worldgen.RegionPlanner;
import com.mzcheckpoint.worldgen.priestella.PriestellaPlan;
import com.mzcheckpoint.worldgen.priestella.PriestellaSite;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * Dragones pasivos de las ciudades (la parte de "fauna" que no depende del bioma):
 * <ul>
 * <li><b>Lugunica</b>: dragones terrestres mansos (Diana negra y escarlata) junto a la entrada sur de la capital (el punto de llegada de {@code /rezero tp lugunica}, el mismo que usa el Arco 3);
 * algunos llevan encima a un guardia real (silla + {@code royal_guard}). Es el único punto medido del repositorio: más entradas se añaden a {@link #LUGUNICA_POSTS} con coordenadas medidas.</li>
 * <li><b>Priestella</b>: dragones acuáticos mansos en el agua de la ciudad y su lago (radio {@link PriestellaPlan#LAKE_RADIUS} alrededor de su centro).</li>
 * </ul>
 * "Pasivo" = {@link FaunaEntity#passive()}: nunca fija un objetivo, no avisa ni ataca ni se defiende; sigue siendo domesticable. No inventa posiciones: parte de lo medido
 * (llegada de la capital, centro de Priestella) y de lo que realmente hay en el mundo (suelo firme, agua). Solo actúa con un jugador cerca y nunca pisa zonas protegidas.
 * SIN COMPILAR NI PROBAR. APIs sin verificar: Entity#addTag/getTags, Entity#startRiding(Entity), Level#getHeight, EntityType#create(Level, EntitySpawnReason) (usado igual en FaunaService).
 */
final class AmbientDragons {
    private AmbientDragons() {}

    static final String GUARD_TAG = "mzcheckpoint_dragon_guard";

    /** Un puesto de dragones terrestres: estructura de la región, desplazamiento medido dentro de ella, cuántos dragones y cuántos con guardia. */
    private record Post(String group, String structure, int dx, int dz, int dragons, int guarded) {}

    /** Entrada sur de la capital: ARRIVAL de CapitalArc = (379, 915) dentro de «royal_capital». */
    private static final List<Post> LUGUNICA_POSTS = List.of(new Post("royal_capital", "royal_capital", 379, 915, 3, 2));

    private static final int NEAR = 96, POST_RADIUS = 48, WATER_TARGET = 2;

    static void tick(MinecraftServer server, ServerLevel lv, ServerPlayer p) {
        guards(lv, p);
        if (NaturalWorldgen.regionsActive(server)) {
            RegionLayout.ensure(server);
            for (Post post : LUGUNICA_POSTS) landPost(lv, p, post);
        }
        priestella(server, lv, p);
    }

    // ------------------------------------------------------------------ Lugunica
    private static void landPost(ServerLevel lv, ServerPlayer p, Post post) {
        RegionPlanner.Placement placed = RegionLayout.placement(post.group());
        if (placed == null || placed.y().get(post.structure()) == null) return;
        int cx = placed.x() + post.dx(), cz = placed.z() + post.dz();
        double dx = p.getX() - cx, dz = p.getZ() - cz;
        if (dx * dx + dz * dz > NEAR * NEAR || !lv.hasChunkAt(new BlockPos(cx, 64, cz))) return;
        AABB box = new AABB(cx - POST_RADIUS, -64, cz - POST_RADIUS, cx + POST_RADIUS, 320, cz + POST_RADIUS);
        List<FaunaEntity> have = lv.getEntitiesOfClass(FaunaEntity.class, box, f -> f.species.ridesOnLand() && f.passive() && f.isAlive());
        if (have.size() >= post.dragons()) return;
        int guarded = 0;
        for (FaunaEntity f : have) if (f.getFirstPassenger() instanceof CharacterNpc) guarded++;
        var rnd = lv.getRandom();
        for (int i = 0; i < 24; i++) {                                                            // sample a ring 4..24 blocks around the post
            double a = rnd.nextDouble() * Math.PI * 2, d = 4 + rnd.nextInt(21);
            int x = (int) (cx + Math.cos(a) * d), z = (int) (cz + Math.sin(a) * d);
            if (!lv.hasChunkAt(new BlockPos(x, 64, z)) || FaunaService.protectedAt(lv, x, z, 4)) continue;
            int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos at = new BlockPos(x, y, z);
            if (!lv.getBlockState(at.below()).isFaceSturdy(lv, at.below(), Direction.UP) || !lv.getFluidState(at.below()).isEmpty()) continue;
            if (!lv.getBlockState(at).isAir() || !lv.getBlockState(at.above()).isAir() || !lv.getBlockState(at.above(2)).isAir()) continue;
            Species kind = lv.getRandom().nextInt(3) == 0 ? Species.DIANA_SCARLET : Species.DIANA_BLACK;          // Lugunica's mounts: black Diana (common here) and scarlet Diana
            FaunaEntity f = spawn(lv, kind, x + 0.5, y, z + 0.5, at);
            if (f == null) continue;
            if (guarded < post.guarded()) { f.equipSaddle(); if (mountGuard(lv, f)) guarded++; }
            return;                                                                                 // one per check
        }
    }

    // ------------------------------------------------------------------ Priestella
    private static void priestella(MinecraftServer server, ServerLevel lv, ServerPlayer p) {
        PriestellaSite.Origin o = PriestellaSite.origin(server);
        if (o == null) return;
        double ox = p.getX() - o.x(), oz = p.getZ() - o.z(), r = PriestellaPlan.LAKE_RADIUS + NEAR;
        if (ox * ox + oz * oz > r * r) return;                                                      // the player is not in or next to the city lake
        if (lv.getEntitiesOfClass(FaunaEntity.class, p.getBoundingBox().inflate(80), f -> f.species == Species.WATER_DRAGON && f.passive() && f.isAlive()).size() >= WATER_TARGET) return;
        var rnd = lv.getRandom();
        for (int i = 0; i < 24; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = 24 + rnd.nextInt(48);
            int x = (int) (p.getX() + Math.cos(a) * d), z = (int) (p.getZ() + Math.sin(a) * d);
            double qx = x - o.x(), qz = z - o.z();
            if (qx * qx + qz * qz > (double) PriestellaPlan.LAKE_RADIUS * PriestellaPlan.LAKE_RADIUS) continue;
            if (!lv.hasChunkAt(new BlockPos(x, 64, z)) || FaunaService.protectedAt(lv, x, z, 4)) continue;
            int h = lv.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);                              // first free block above the surface (water included)
            BlockPos top = new BlockPos(x, h - 1, z);
            if (lv.getFluidState(top).isEmpty() || lv.getFluidState(top.below()).isEmpty()) continue;        // real water, at least two blocks deep
            if (!lv.getBlockState(top.above()).isAir() || !lv.getBlockState(top.above(2)).isAir()) continue;
            spawn(lv, Species.WATER_DRAGON, x + 0.5, h - 1, z + 0.5, top);
            return;
        }
    }

    // ------------------------------------------------------------------ shared
    private static FaunaEntity spawn(ServerLevel lv, Species sp, double x, double y, double z, BlockPos home) {
        EntityType<FaunaEntity> t = FaunaService.TYPES.get(sp);
        FaunaEntity f = t.create(lv, EntitySpawnReason.COMMAND);
        if (f == null) return null;
        f.setPos(x, y, z);
        f.setYRot(lv.getRandom().nextFloat() * 360.0F);
        f.home = home;
        f.makePassive();
        return lv.addFreshEntity(f) ? f : null;
    }

    private static boolean mountGuard(ServerLevel lv, FaunaEntity dragon) {
        EntityType<CharacterNpc> gt = NpcEntities.TYPES.get("royal_guard");
        if (gt == null) return false;
        CharacterNpc g = gt.create(lv, EntitySpawnReason.COMMAND);
        if (g == null) return false;
        g.setPos(dragon.getX(), dragon.getY(), dragon.getZ());
        g.addTag(GUARD_TAG);
        if (!lv.addFreshEntity(g)) return false;
        if (!g.startRiding(dragon)) { g.discard(); return false; }
        return true;
    }

    /** Guards that lost their dragon (Return by Death re-creates mobs without their passengers, or the dragon died): they climb onto a free saddled city dragon nearby, or leave after 30 s. */
    private static void guards(ServerLevel lv, ServerPlayer p) {
        for (CharacterNpc g : lv.getEntitiesOfClass(CharacterNpc.class, p.getBoundingBox().inflate(NEAR), e -> e.getTags().contains(GUARD_TAG) && e.getVehicle() == null)) {
            FaunaEntity best = null;
            for (FaunaEntity f : lv.getEntitiesOfClass(FaunaEntity.class, g.getBoundingBox().inflate(8), q -> q.species.ridesOnLand() && q.passive() && q.saddled() && q.getPassengers().isEmpty()))
                if (best == null || f.distanceToSqr(g) < best.distanceToSqr(g)) best = f;
            if (best != null) { g.startRiding(best); continue; }
            if (g.tickCount > 600) g.discard();
        }
    }
}
