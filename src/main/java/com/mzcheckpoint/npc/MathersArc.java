package com.mzcheckpoint.npc;

import com.mzcheckpoint.dialogue.DialogueNet;
import com.mzcheckpoint.leviathan.SceneCamPayload;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Arco 2, capítulo 1: «Un día más en el pueblo». Etapas 23 a 35 de {@link Story}. No modifica bloques.
 * APIs SIN VERIFICAR: EntityType#create(Level, EntitySpawnReason), PathNavigation#moveTo(Entity, double).
 */
final class MathersArc {
    private MathersArc() {}

    static final String PROVISIONS = "Provisiones";
    /** Distancia a la plaza para llegar; zona de pastoreo y corral, relativos a la plaza. */
    private static final int ARRIVE = 60, PASTURE_X = -53, PASTURE_Z = 60, PEN_X = -35, PEN_Z = 72, UP = 9, SHEEP = 3;
    /** Centro de la mansión visto desde la plaza. */
    private static final int MANSION_X = 52, MANSION_Y = 47, MANSION_Z = -340;

    private static final List<UUID> flock = new ArrayList<>();

    static void reset() { flock.clear(); }

    // ------------------------------------------------------------------ conversaciones

    static void topic(ServerPlayer p, MinecraftServer server, String node) {
        int stage = NpcStore.get(server).story(p.getUUID());
        if (node.equals("mz_lost")) {
            if (stage >= 26 && stage <= 28 && slot(p) < 0) give(p, 29 - stage);
            return;
        }
        int next = Story.after(node, stage);
        if (next == stage) return;
        boolean parcel = node.startsWith("mz_parcel_");
        int at = slot(p);
        if (parcel && at < 0) return;
        long today = server.overworld().getDayTime() / 24000L;
        if (!NpcStore.update(server, d -> {
            d.story(p.getUUID(), next);
            if (node.equals("mz_curse")) d.restDay(p.getUUID(), today);
        })) return;
        if (parcel) p.getInventory().getItem(at).shrink(1);
        if (node.equals("mz_errand")) give(p, 3);
        ValdoriaSite.Site site = NpcSites.mathers(server);
        if (site != null && node.equals("mz_dinner")) evening(p, site);
        if (site != null && node.equals("mz_farewell")) departure(p, site);
        if (node.equals("mz_curse")) hint(p, "Pasa la noche en el pueblo. Duerme o espera hasta mañana.");
        String title = Story.title(next);
        if (title != null) hint(p, title);
    }

    static int slot(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Items.BREAD) && s.getHoverName().getString().equals(PROVISIONS)) return i;
        }
        return -1;
    }

    private static void give(ServerPlayer p, int count) {
        ItemStack stack = new ItemStack(Items.BREAD, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(PROVISIONS));
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    // ------------------------------------------------------------------ lo que pasa sin hablar

    /** Se llama una vez por segundo. */
    static void tick(MinecraftServer server) {
        NpcData data = NpcStore.get(server);
        if (data == null) return;
        ServerLevel level = server.overworld();
        ValdoriaSite.Site site = null;
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            int stage = data.story(p.getUUID());
            if (stage != 22 && stage != 24 && stage != 32) continue;
            if (site == null && (site = NpcSites.mathers(server)) == null) return;
            double d = Math.hypot(p.getX() - site.x(), p.getZ() - site.z());
            if (d > ARRIVE + 40) continue;
            if (stage == 22 && d <= ARRIVE) arrive(server, p, site);
            else if (stage == 24) morning(server, level, p, site);
            else if (stage == 32) herd(server, level, p, site);
        }
    }

    private static void arrive(MinecraftServer server, ServerPlayer p, ValdoriaSite.Site site) {
        if (!NpcStore.update(server, d -> d.story(p.getUUID(), 23))) return;
        double x = site.x(), y = site.y(), z = site.z();
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(110).cam(x + 40, y + 34, z + 110, x + 20, y + 30, z + 90).look(x, y + 4, z + 20, x, y + 4, z)
            .fade(1.0F, 0.0F));
        s.add(new SceneScript.Shot(90).cam(x + 3, y + 28, z + 75, x + 3, y + 22, z + 55).look(x, y + 2, z, x, y + 2, z));
        send(p, s);
        think(p, "Según el mapa, este es el territorio Mathers. Sigo sin recordar de dónde vengo... Ojalá aquí puedan ayudarme.");
        hint(p, Story.title(23));
    }

    private static void morning(MinecraftServer server, ServerLevel level, ServerPlayer p, ValdoriaSite.Site site) {
        long time = level.getDayTime();
        if (time / 24000L <= NpcStore.get(server).restDay(p.getUUID()) || time % 24000L >= 6000L) return;
        if (!NpcStore.update(server, d -> d.story(p.getUUID(), 25))) return;
        double x = site.x(), y = site.y(), z = site.z();
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(80).cam(x + 40, y + 20, z + 55, x - 10, y + 18, z + 60).look(x, y + 6, z + 40, x - 5, y + 4, z + 40)
            .fade(1.0F, 0.0F));
        s.add(new SceneScript.Shot(70).cam(x + 24, y + 8, z + 32, x + 20, y + 6, z + 24).look(x + 12, y + 2, z + 21, x + 12, y + 2, z + 21));
        send(p, s);
        think(p, "Un día más no cambia nada. Puedo aprovecharlo.");
        hint(p, "El comerciante de la plaza parece ocupado.");
    }

    private static void herd(MinecraftServer server, ServerLevel level, ServerPlayer p, ValdoriaSite.Site site) {
        int x = site.x() + PASTURE_X, y = site.y() + UP, z = site.z() + PASTURE_Z;
        if (!level.hasChunk(x >> 4, z >> 4)) return;
        flock.removeIf(id -> !(level.getEntity(id) instanceof Mob m) || !m.isAlive());
        while (flock.size() < SHEEP) {
            Mob sheep = EntityType.SHEEP.create(level, EntitySpawnReason.EVENT);
            if (sheep == null) return;
            sheep.setPos(x + 0.5 + flock.size(), y, z + 0.5);
            sheep.setPersistenceRequired();
            sheep.setInvulnerable(true);
            if (!level.addFreshEntity(sheep)) return;
            flock.add(sheep.getUUID());
        }
        var dirt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());
        for (int i = 1; i < 8; i++)
            level.sendParticles(dirt, site.x() - 39 + (PASTURE_X + 39) * i / 8.0 + 0.5, y + 0.1,
                site.z() + 68 + (PASTURE_Z - 68) * i / 8.0 + 0.5, 8, 0.4, 0.05, 0.4, 0.0);
        int home = 0;
        for (UUID id : flock) {
            Entity found = level.getEntity(id);
            if (!(found instanceof Mob sheep)) continue;
            if (Math.hypot(sheep.getX() - (site.x() + PEN_X), sheep.getZ() - (site.z() + PEN_Z)) <= 8) home++;
            else if (sheep.distanceToSqr(p) < 12 * 12) sheep.getNavigation().moveTo(p, 1.0);
        }
        if (home < SHEEP || !NpcStore.update(server, d -> d.story(p.getUUID(), 33))) return;
        flock.clear(); // ya están en casa: quedan como ovejas comunes
        think(p, "Las tres. Ya pueden dejar de preocuparse por ellas.");
        hint(p, "Vuelve a la posada al anochecer.");
    }

    // ------------------------------------------------------------------ cinemáticas

    private static void evening(ServerPlayer p, ValdoriaSite.Site site) {
        double x = site.x(), y = site.y(), z = site.z();
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(80).cam(x - 30, y + 24, z + 70, x - 20, y + 20, z + 80).look(x, y + 3, z + 35, x + 5, y + 3, z + 45)
            .fade(1.0F, 0.0F));
        s.add(new SceneScript.Shot(70).cam(x + 2, y + 5, z + 46, x + 5, y + 4, z + 49).look(x + 11, y + 2, z + 51, x + 11, y + 2, z + 51));
        send(p, s);
    }

    private static void departure(ServerPlayer p, ValdoriaSite.Site site) {
        double x = site.x(), y = site.y(), z = site.z();
        double mx = x + MANSION_X, my = y + MANSION_Y, mz = z + MANSION_Z;
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(70).cam(x + 6, y + 6, z + 40, x + 2, y + 6, z + 20).look(x, y + 3, z, x, y + 3, z).fade(1.0F, 0.0F));
        s.add(new SceneScript.Shot(130).cam(x, y + 16, z + 10, x + 10, y + 34, z - 40).look(x, y + 6, z - 60, mx, my, mz).fov(1.0F, 0.6F));
        send(p, s);
        think(p, "Ahí está. Si alguien puede ayudarme, vive en esa casa.");
    }

    private static void send(ServerPlayer p, SceneScript s) {
        if (!ServerPlayNetworking.canSend(p, SceneCamPayload.TYPE)) return;
        com.mzcheckpoint.cinematic.SceneShield.on(p, s.total());
        ServerPlayNetworking.send(p, new SceneCamPayload(s));
    }

    private static void hint(ServerPlayer p, String text) { p.displayClientMessage(Component.literal(text), true); }

    private static void think(ServerPlayer p, String text) {
        String name = p.getName().getString();
        if (DialogueNet.hasSubtitles(p)) DialogueNet.subtitle(p, 1, name, text, 120);
        else p.sendSystemMessage(Component.literal(name + ": " + text));
    }
}
