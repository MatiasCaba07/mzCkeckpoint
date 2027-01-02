package com.mzcheckpoint.worldgen.atlas;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Regiones nuevas en mundos ya creados. Las expansiones se listan en data/mzcheckpoint/atlas/NOMBRE.expansions (una por linea,
 * solo se agregan al final). Un mundo adopta una expansion si ningun archivo de region que toque sus limites existe todavia;
 * la decision queda guardada y nunca se regenera terreno ni construcciones.
 */
public final class AtlasExpansions {
    private AtlasExpansions() {}
    private static final List<String> ATLASES = List.of("lugunica_v1", "lugunica_v2");

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(AtlasExpansions::apply);
    }

    private static void apply(MinecraftServer server) {
        for (String atlas : ATLASES) {
            Path root = server.getWorldPath(LevelResource.ROOT);
            Path record = root.resolve("mzcheckpoint").resolve(atlas + "_expansiones.txt");
            try {
                List<String> adopted = new ArrayList<>(Files.isRegularFile(record) ? Files.readAllLines(record) : List.of());
                List<List<String>> files = new ArrayList<>();
                boolean changed = false;
                for (String entry : read(atlas + ".expansions")) {
                    String name = entry.strip();
                    if (name.isEmpty() || name.startsWith("#")) continue;
                    List<String> lines = read(name + ".txt");
                    if (lines.isEmpty()) throw new IllegalStateException("[mzcheckpoint] falta la expansion " + name);
                    if (!adopted.contains(name)) {
                        if (explored(root.resolve("region"), Atlas.bounds(lines))) {
                            System.out.println("[mzcheckpoint] expansion " + name + " omitida: este mundo ya genero terreno en esa zona");
                            continue;
                        }
                        adopted.add(name);
                        changed = true;
                    }
                    files.add(lines);
                }
                Atlas.get(atlas).adopt(atlas, files);
                if (changed) {
                    Files.createDirectories(record.getParent());
                    Files.write(record, adopted);
                }
            } catch (IOException e) { throw new UncheckedIOException("[mzcheckpoint] expansiones de " + atlas, e); }
        }
    }

    private static boolean explored(Path regions, int[] b) {
        for (int rx = b[0] >> 9; rx <= b[2] >> 9; rx++)
            for (int rz = b[1] >> 9; rz <= b[3] >> 9; rz++)
                if (Files.exists(regions.resolve("r." + rx + "." + rz + ".mca"))) return true;
        return false;
    }

    private static List<String> read(String file) throws IOException {
        try (var in = AtlasExpansions.class.getResourceAsStream("/data/mzcheckpoint/atlas/" + file)) {
            return in == null ? List.of() : new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
    }
}
