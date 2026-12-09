package com.mzcheckpoint.client;

import com.mzcheckpoint.RestoreDonePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public final class RestoreDoneClient implements ClientModInitializer {

    private static volatile Boolean restoreResult;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(
            RestoreDonePayload.TYPE,
            (payload, context) -> context.client().execute(() -> {
                restoreResult = payload.success();
            })
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            restoreResult = null;
        });
    }

    public static void clear() {
        restoreResult = null;
    }

    public static Boolean consumeRestoreResult() {
        Boolean result = restoreResult;
        restoreResult = null;
        return result;
    }
}
