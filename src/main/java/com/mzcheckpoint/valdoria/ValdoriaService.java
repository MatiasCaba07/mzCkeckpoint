package com.mzcheckpoint.valdoria;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mzcheckpoint.cult.CultService;
import com.mzcheckpoint.ecosystem.EcoProtection;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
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
import net.minecraft.world.level.levelgen.GenerationStep;

/** Registro de Valdoria: generacion, proteccion, aparicion en mundos nuevos y /rezero valdoria. Sin habitantes ni enemigos. */
public final class ValdoriaService implements ModInitializer {
    @Override
    public void onInitialize() {
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", "valdoria");
        Registry.register(BuiltInRegistries.FEATURE, id, new ValdoriaFeature());
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
            ResourceKey.create(Registries.PLACED_FEATURE, id));
        CultService.addExclusion(p -> ValdoriaSite.cached() != null && ValdoriaSite.cached().contains(p.getX(), p.getZ(), 32));
        EcoProtection.register((dim, x, z, margin) -> dim.equals("minecraft:overworld") && ValdoriaSite.cached() != null
            && ValdoriaSite.cached().contains(x, z, margin));
        ServerLifecycleEvents.SERVER_STARTED.register(ValdoriaService::spawn);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ValdoriaSite.forget());
    }

    /** Solo en un mundo recien creado: el punto de aparicion pasa al claro de los arboles gigantes. */
    private static void spawn(MinecraftServer server) {
        ValdoriaSite.Site site = ValdoriaSite.get(server);
        if (site == null || ValdoriaSite.spawnDone() || server.overworld().getGameTime() > 200) return;
        BlockPos p = site.at(ValdoriaModel.SPAWN, 1);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
            "setworldspawn " + p.getX() + " " + p.getY() + " " + p.getZ());
        ValdoriaSite.markSpawn(server);
    }

    /** /rezero valdoria: donde estan el pueblo y los lugares del bosque. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("valdoria").executes(ctx -> {
            ValdoriaSite.Site s = ValdoriaSite.get(ctx.getSource().getServer());
            if (s == null) {
                ctx.getSource().sendSuccess(() -> Component.literal("Este mundo no tiene Valdoria (no se encontró un sitio adecuado)."), false);
                return 0;
            }
            for (ValdoriaModel.Poi poi : ValdoriaModel.POIS) {
                BlockPos p = s.at(poi, poi.id().equals("mirador") ? ValdoriaModel.HILL_H + 2 : 1);
                ctx.getSource().sendSuccess(() -> Component.literal(poi.name() + ": /tp @s " + p.getX() + " " + p.getY() + " " + p.getZ()), false);
            }
            return 1;
        });
    }
}
