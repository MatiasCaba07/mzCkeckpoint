package com.mzcheckpoint.worldgen.priestella;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mzcheckpoint.lifaus.LifausService;
import com.mzcheckpoint.map.RezeroMap;
import com.mzcheckpoint.worldgen.NaturalWorldgen;
import com.mzcheckpoint.worldgen.RegionData;
import com.mzcheckpoint.worldgen.RegionLayout;
import com.mzcheckpoint.worldgen.priestella.PriestellaSurveyMath.Area;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/** /rezero survey priestella [x z]: estudio de solo lectura del sitio de la ciudad. No reserva ni escribe nada. */
public final class PriestellaSurvey {
    private PriestellaSurvey() {}

    /** Origen del Santuario y del Gran Arbol en el mundo del mapa (ESTRUCTURAS_MANIFEST.json). */
    private static final int[][] MAP_POINTS = {{-508, -1246}, {80, -1388}};
    private static final String[] MAP_NAMES = {"Santuario", "Gran Árbol"};
    /** Arena del encuentro con la ballena. */
    private static final int WHALE_RADIUS = 130;
    /** Estimacion del diseno para el mundo completo, seccion 10. */
    private static final long NEEDED_BYTES = 550L * 1024 * 1024;

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("survey").then(Commands.literal("priestella")
            .executes(ctx -> run(ctx.getSource(), 0, 0))
            .then(Commands.argument("x", IntegerArgumentType.integer(-29_000_000, 29_000_000))
                .then(Commands.argument("z", IntegerArgumentType.integer(-29_000_000, 29_000_000))
                    .executes(ctx -> run(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "x"), IntegerArgumentType.getInteger(ctx, "z"))))));
    }

    private static int run(CommandSourceStack source, int x, int z) {
        MinecraftServer server = source.getServer();
        ServerLevel level = server.overworld();
        Area city = Area.circle(x, z, PriestellaSurveyMath.CITY_RADIUS).grow(PriestellaSurveyMath.MARGIN);
        List<String> report = new ArrayList<>(), problems = new ArrayList<>();
        Path root = server.getWorldPath(LevelResource.ROOT);
        try {
            int saved = PriestellaSurveyMath.generated(root.resolve("region"), city);
            report.add("Chunks ya generados en disco: " + saved);
            if (saved > 0) problems.add(saved + " chunks generados");
        } catch (IOException e) {
            problems.add("no se pudieron leer las regiones (" + e.getMessage() + ")");
        }
        int loaded = 0;   // cargados y quiza aun sin guardar
        for (int cx = city.minX() >> 4; cx <= city.maxX() >> 4; cx++)
            for (int cz = city.minZ() >> 4; cz <= city.maxZ() >> 4; cz++)
                if (city.chunk(cx, cz) && level.getChunkSource().hasChunk(cx, cz)) loaded++;
        report.add("Chunks cargados ahora: " + loaded);
        if (loaded > 0) problems.add(loaded + " chunks cargados");

        if (NaturalWorldgen.regionsActive(server)) {
            RegionLayout.ensure(server);
            for (RegionData.Group g : RegionLayout.groups()) {
                var p = RegionLayout.placement(g.name());
                if (p != null && !g.nether() && city.touches(p.x(), p.z(), p.x() + g.w() - 1, p.z() + g.d() - 1))
                    problems.add("se solapa con la región " + g.name());
            }
        }
        if (RezeroMap.active() && !NaturalWorldgen.regionsActive(server))
            for (int i = 0; i < MAP_POINTS.length; i++) {
                int px = MAP_POINTS[i][0], pz = MAP_POINTS[i][1];
                if (city.touches(px, pz, px, pz)) problems.add("incluye el " + MAP_NAMES[i] + " del mapa");
            }
        BlockPos whale = LifausService.centre();
        if (whale != null && city.touches(whale.getX() - WHALE_RADIUS, whale.getZ() - WHALE_RADIUS, whale.getX() + WHALE_RADIUS, whale.getZ() + WHALE_RADIUS))
            problems.add("incluye la zona de la Ballena Blanca");
        BlockPos spawn = level.getLevelData().getRespawnData().pos();
        if (city.touches(spawn.getX(), spawn.getZ(), spawn.getX(), spawn.getZ())) problems.add("el punto de aparición cae dentro");
        int inside = 0;
        for (ServerPlayer p : level.players())
            if (city.touches(p.getBlockX(), p.getBlockZ(), p.getBlockX(), p.getBlockZ())) inside++;
        if (inside > 0) problems.add(inside + " jugadores dentro");
        try {
            long free = Files.getFileStore(root).getUsableSpace();
            report.add("Espacio libre: " + free / (1024 * 1024) + " MB (la ciudad completa se estima en hasta 550 MB)");
            if (free < NEEDED_BYTES) problems.add("poco espacio en disco");
        } catch (IOException e) {
            report.add("Espacio libre: no se pudo consultar");
        }

        report.add(0, "Estudio de Priestella en x=" + x + " z=" + z + " (radio " + city.radius() + ", solo lectura)");
        report.add(problems.isEmpty() ? "Resultado: sitio libre." : "Resultado: NO apto: " + String.join("; ", problems) + ".");
        report.add("El Jardín está en otra dimensión y no se ve afectado. No se reservó ni se escribió nada.");
        for (String line : report) {
            source.sendSuccess(() -> Component.literal(line), false);
            System.out.println("[mzcheckpoint] " + line);
        }
        return problems.isEmpty() ? 1 : 0;
    }
}
