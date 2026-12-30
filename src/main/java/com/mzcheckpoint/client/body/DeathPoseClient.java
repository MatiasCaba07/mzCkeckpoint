package com.mzcheckpoint.client.body;

import com.mzcheckpoint.cinematic.DeathPosePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Pose the body of a dying player takes (sent by the server to everybody tracking him). Entries expire: they only matter while the body is dying. */
public final class DeathPoseClient implements ClientModInitializer {
    private record Entry(int pose, long at) {}
    private static final Map<Integer, Entry> POSES = new ConcurrentHashMap<>();
    private static final long EXPIRE_MS = 90_000L;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(DeathPosePayload.TYPE, (p, ctx) -> ctx.client().execute(() -> POSES.put(p.entityId(), new Entry(p.pose(), System.currentTimeMillis()))));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> POSES.clear());
    }

    /** Pose id for a body (0 = none). Only meaningful while {@code dying}; an old entry of a living entity is dropped. */
    public static int pose(int entityId, boolean dying) {
        if (POSES.isEmpty()) return 0;
        Entry e = POSES.get(entityId);
        if (e == null) return 0;
        long age = System.currentTimeMillis() - e.at();
        if (age > EXPIRE_MS || (!dying && age > 3000L)) { POSES.remove(entityId); return 0; }
        return dying ? e.pose() : 0;
    }
}
