package com.mzcheckpoint.videotest;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import com.mzcheckpoint.echidna.TeaCeremony;
import com.mzcheckpoint.garden.GardenService;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;

/** Construye el Jardin, lleva al jugador, corre /zerovideo y comprueba que salgan 48 fotogramas. */
public final class VideoClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext game = context.worldBuilder().create()) {
            game.getClientWorld().waitForChunksRender();
            game.getServer().runOnServer(server -> {
                try {
                    Field building = GardenService.class.getDeclaredField("building");
                    building.setAccessible(true);
                    building.setBoolean(null, true);
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            });
            context.waitFor(mc -> gardenFlag("built"), 1200);
            game.getServer().runCommand("time set 6000");
            game.getServer().runCommand("execute in mzcheckpoint:garden run tp @a 0.5 129 5.5 180 5");
            context.waitTicks(40);
            game.getServer().runOnServer(server -> TeaCeremony.ensurePresent(server.getLevel(GardenService.DIM)));
            context.waitTicks(100);
            context.takeScreenshot("antes");
            context.runOnClient(mc -> mc.getConnection().sendCommand("zerovideo"));
            context.waitFor(mc -> report(mc) != null, 1200);
            context.takeScreenshot("despues");
            context.waitTicks(100);
            context.runOnClient(mc -> mc.getConnection().sendCommand("zerovideo repetir"));
            context.waitTicks(100);
            context.runOnClient(mc -> mc.getConnection().sendCommand("zerovideo rapido"));
            context.waitFor(mc -> reports(mc) == 2, 1200);
            context.waitTicks(80);
            context.runOnClient(mc -> {
                try (Stream<Path> files = Files.walk(mc.gameDirectory.toPath().resolve("zerovideo"))) {
                    for (Path f : files.filter(x -> x.endsWith("informe.txt")).sorted().toList())
                        for (String line : Files.readAllLines(f)) System.out.println("[informe] " + line);
                } catch (IOException e) { throw new AssertionError(e); }
            });
            context.runOnClient(mc -> {
                Path dir = report(mc).getParent();
                try {
                    System.out.println("[videotest] " + Files.readString(report(mc)));
                } catch (IOException e) { throw new AssertionError(e); }
                try (Stream<Path> files = Files.list(dir)) {
                    long png = files.filter(f -> f.toString().endsWith(".png")).count();
                    if (png != 48) throw new AssertionError("fotogramas: " + png);
                } catch (IOException e) { throw new AssertionError(e); }
            });
        }
    }

    private static boolean gardenFlag(String name) {
        try {
            Field f = GardenService.class.getDeclaredField(name);
            f.setAccessible(true);
            return f.getBoolean(null);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static long reports(Minecraft mc) {
        try (Stream<Path> files = Files.walk(mc.gameDirectory.toPath().resolve("zerovideo"))) {
            return files.filter(f -> f.endsWith("informe.txt")).count();
        } catch (IOException e) { return 0; }
    }

    private static Path report(Minecraft mc) {
        Path root = mc.gameDirectory.toPath().resolve("zerovideo");
        if (!Files.isDirectory(root)) return null;
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(f -> f.endsWith("informe.txt")).findFirst().orElse(null);
        } catch (IOException e) { return null; }
    }
}
