package com.mzcheckpoint.npc;

import com.mzcheckpoint.campaign.ArcFiles;
import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** mzcheckpoint/npc.properties del mundo abierto. Un archivo dañado detiene a los vecinos y no se sobrescribe. */
final class NpcStore {
    private NpcStore() {}

    private static NpcData data;
    private static boolean loaded, blocked;

    static void forget() {
        data = null;
        loaded = false;
        blocked = false;
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("npc.properties");
    }

    /** Solo para leer; null si está bloqueado. */
    static NpcData get(MinecraftServer server) {
        if (!loaded) {
            var result = ArcFiles.load(file(server), NpcData::read);
            blocked = result.status() == ArcFiles.Status.BLOCKED;
            data = result.status() == ArcFiles.Status.OK ? result.value() : blocked ? null : new NpcData();
            loaded = true;
            if (blocked) System.out.println("[mzcheckpoint] " + result.error());
        }
        return data;
    }

    /** Aplica el cambio a una copia y la adopta solo si se guardó. */
    static boolean update(MinecraftServer server, Consumer<NpcData> change) {
        NpcData current = get(server);
        if (current == null) return false;
        NpcData next = current.copy();
        change.accept(next);
        try {
            ArcFiles.write(file(server), next.write());
        } catch (IOException e) {
            System.out.println("[mzcheckpoint] no se pudo guardar npc.properties: " + e);
            return false;
        }
        data = next;
        return true;
    }
}
