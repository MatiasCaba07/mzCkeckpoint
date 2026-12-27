package com.mzcheckpoint.cave;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mzcheckpoint.cult.CultRules.Activity;
import com.mzcheckpoint.cult.CultRules.Rank;
import com.mzcheckpoint.cult.CultService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.GenerationStep;

/** Registro de la cueva, comando /rezero cueva y llegada de los cultistas (una sola vez). Petelgeuse todavia no existe como jefe. */
public final class CaveService implements ModInitializer {
    /** Puestos en coordenadas locales: {x, z, x que mira, z que mira}. */
    private static final int[][] POSTS = {{60, 65, 60, 70}, {55, 70, 60, 70}, {66, 72, 60, 70}, {60, 76, 60, 70}, {80, 90, 80, 89}, {60, 100, 58, 88}};
    private static final Rank[] RANKS = {Rank.LEADER, Rank.COMMON, Rank.COMMON, Rank.COMMON, Rank.ADEPT, Rank.COMMON};
    private static final Activity[] ACTS = {Activity.MEET, Activity.MEET, Activity.MEET, Activity.WANDER, Activity.READ, Activity.GUARD};

    private static int ticks;

    @Override
    public void onInitialize() {
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", "cueva_petelgeuse");
        Registry.register(BuiltInRegistries.FEATURE, id, new CaveFeature());
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
            ResourceKey.create(Registries.PLACED_FEATURE, id));
        // los sitios aleatorios del Culto no se construyen encima
        CultService.addExclusion(p -> CaveSite.cached() != null && CaveSite.cached().contains(p.getX(), p.getZ()));
        ServerTickEvents.END_SERVER_TICK.register(CaveService::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> CaveSite.forget());
    }

    private static void tick(MinecraftServer server) {
        if (++ticks % 40 != 0) return;
        CaveSite.Site site = CaveSite.get(server);
        if (site == null || CaveSite.populated()) return;
        ServerLevel level = server.overworld();
        BlockPos meeting = post(site, 60, 70);
        boolean near = false;
        for (ServerPlayer p : level.players()) near |= p.blockPosition().distSqr(meeting) < 48 * 48;
        if (!near) return;
        for (int[] p : POSTS) if (!level.hasChunkAt(post(site, p[0], p[1]))) return;
        for (CaveModel.Item item : CaveModel.ITEMS)
            if (item.prop() == CaveModel.Prop.COFRE && !level.hasChunkAt(site.at(item.x(), 0, item.z()))) return;
        for (CaveModel.Item item : CaveModel.ITEMS) {
            if (item.prop() != CaveModel.Prop.COFRE) continue;
            int floor = CaveModel.floor(item.x(), item.z(), site.wide());
            if (floor != Integer.MIN_VALUE) CultService.stockChest(level, site.at(item.x(), floor + item.up(), item.z()), 3);
        }
        for (int i = 0; i < POSTS.length; i++)
            CultService.spawnAtPost(level, RANKS[i], post(site, POSTS[i][0], POSTS[i][1]), post(site, POSTS[i][2], POSTS[i][3]), ACTS[i], meeting);
        CaveSite.markPopulated(server);
    }

    /** Donde se para alguien en esa columna. */
    private static BlockPos post(CaveSite.Site site, int lx, int lz) {
        int floor = CaveModel.floor(lx, lz, site.wide());
        return site.at(lx, (floor == Integer.MIN_VALUE ? -22 : floor) + 1, lz);
    }

    /** /rezero cueva: donde estan la entrada y los sectores. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("cueva").executes(ctx -> {
            CaveSite.Site s = CaveSite.get(ctx.getSource().getServer());
            if (s == null) {
                ctx.getSource().sendSuccess(() -> Component.literal("Este mundo no tiene la cueva de Petelgeuse (sin sitio adecuado o no es un mundo de regiones)."), false);
                return 0;
            }
            line(ctx.getSource(), "Entrada", s.at(0, 1, -14));
            line(ctx.getSource(), "Sector del Culto", post(s, 60, 70));
            line(ctx.getSource(), "Cámara de Petelgeuse", post(s, 60, 115));
            line(ctx.getSource(), "Acceso a la arena", post(s, 66, 170));
            line(ctx.getSource(), "Arena (lugar reservado para el jefe)", post(s, 66, 196));
            if (s.wide()) {
                line(ctx.getSource(), "Prisión", post(s, -18, 80));
                line(ctx.getSource(), "Santuario del Culto", post(s, 110, 118));
                line(ctx.getSource(), "Biblioteca", post(s, 114, 66));
                line(ctx.getSource(), "Galería de puentes (puente alto)", s.at(3, -15, 103));
                line(ctx.getSource(), "Lago subterráneo", post(s, 12, 162));
                line(ctx.getSource(), "Cámara secreta", post(s, 134, 153));
            }
            return 1;
        });
    }

    private static void line(CommandSourceStack source, String name, BlockPos p) {
        source.sendSuccess(() -> Component.literal(name + ": /tp @s " + p.getX() + " " + p.getY() + " " + p.getZ()), false);
    }
}
