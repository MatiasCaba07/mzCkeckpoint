package com.mzcheckpoint.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.world.item.Items;

/** Real client: create a world, join, leave, join again; inventory and position must survive. Run for the default world and for rezero_map. */
public class PlayerSessionTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        session(context, null);
        session(context, "rezero_map");
    }

    private static void session(ClientGameTestContext context, String preset) {
        var builder = context.worldBuilder();
        if (preset != null) builder.setUseConsistentSettings(false).adjustSettings(ui -> ui.setWorldType(ui.getNormalPresetList().stream()
            .filter(e -> e.preset() != null && e.preset().unwrapKey().map(Object::toString).orElse("").contains(preset))
            .findFirst().orElseThrow(() -> new AssertionError("no aparece el preset " + preset))));
        TestWorldSave save;
        String before;
        try (TestSingleplayerContext world = builder.create()) {
            context.waitTicks(100);
            check(context.computeOnClient(mc -> mc.player != null && mc.getConnection().getCommands().getRoot().getChild("rezero") != null),
                "el jugador no entro o no recibio /rezero");
            world.getServer().runCommand("gamemode creative @a");
            world.getServer().runCommand("give @a minecraft:diamond 5");
            context.waitTicks(40);
            before = state(world);
            check(before.startsWith("5 "), "no recibio los diamantes: " + before);
            save = world.getWorldSave();
        }
        try (TestSingleplayerContext world = save.open()) {
            context.waitTicks(100);
            String after = state(world);
            check(after.equals(before), "datos del jugador distintos tras reentrar: " + before + " -> " + after);
        }
        System.out.println("[mzcheckpoint] prueba de jugador OK (" + (preset == null ? "mundo por defecto" : preset) + "): " + before);
    }

    private static String state(TestSingleplayerContext world) {
        return world.getServer().computeOnServer(server -> {
            var player = server.getPlayerList().getPlayers().get(0);
            return player.getInventory().countItem(Items.DIAMOND) + " " + player.blockPosition().getX() + "," + player.blockPosition().getZ();
        });
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
