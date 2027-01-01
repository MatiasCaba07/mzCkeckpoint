package com.mzcheckpoint.petelgeuse;

import com.mzcheckpoint.cave.CaveModel;
import com.mzcheckpoint.cave.CaveSite;
import com.mzcheckpoint.cult.CultItems;
import com.mzcheckpoint.cult.GospelText;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * El final de la pelea: la cueva se derrumba, la arana persigue a los participantes por los tuneles de la cueva (rocas con QTE)
 * y en la salida le tiran su propio Evangelio en llamas a la cara. No es una muerte: al terminar se retira a la arena, derribado.
 * Fallar no mata: resta vida y acerca a la arana; al tercer fallo los atrapa y la huida se repite desde el principio.
 */
final class Escape {
    private static final double START_S = 16, SPEED = 0.3, GAP = 12;
    private static final int RISE_TICKS = 60, QTE_WINDOW = 30, QTE_EVERY = 70, THROW_WINDOW = 50, FLIGHT_TICKS = 20, BURN_TICKS = 110;
    private enum Step { OFF, RISE, RUN, THROW, FLIGHT, BURN }

    /** Recorrido de la arena a la boca en coordenadas locales de la cueva: {x, z, suelo}. Son los nodos de los tuneles de CaveModel. */
    private static final int[][] ROUTE = {
        {66, 198, -52}, {66, 172, -52}, {66, 164, -52}, {56, 150, -43}, {70, 138, -36}, {60, 118, -30}, {60, 106, -30}, {58, 88, -25},
        {60, 70, -22}, {56, 68, -22}, {44, 53, -21}, {22, 45, -18}, {24, 33, -14}, {8, 25, -10}, {14, 11, -6}, {0, 3, 0}, {0, -12, 0}};

    /** Verdadero solo mientras un golpe de la huida atraviesa la proteccion de las cinematicas. */
    static boolean striking;

    private final Petelgeuse boss;
    private final Stage stage;
    private final Map<UUID, Integer> runners = new HashMap<>();          // participante -> fallos
    private final Map<UUID, Integer> answers = new HashMap<>();
    private ChasePath path;
    private Step step = Step.OFF;
    private int t, qteId, qteKind, qteEnd, throwStep;
    private double s, bossS;
    private ItemEntity book;
    private Vec3 bookFrom;

    Escape(Petelgeuse boss, Stage stage) {
        this.boss = boss;
        this.stage = stage;
    }

    void start(ServerLevel level, BlockCenter center, List<ServerPlayer> fighters) {
        runners.clear();
        for (ServerPlayer p : fighters) runners.put(p.getUUID(), 0);
        throwStep = 0;
        qteEnd = 0;
        path = cavePath(level, center);
        if (path != null) rise(level);
        else {                                                               // fuera de la cueva: solo el lanzamiento, donde estan
            Vec3 at = fighters.isEmpty() ? boss.position().add(7, 0, 0) : fighters.get(0).position();
            Vec3 away = boss.position().subtract(at).multiply(1, 0, 1);
            away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
            path = new ChasePath(new double[] {at.x + away.x * 7, at.y, at.z + away.z * 7, at.x, at.y, at.z});
            sendPath(level);
            beginThrow(level);
        }
    }

    /** Centro de la arena del jefe. */
    record BlockCenter(int x, int y, int z) {}

    private static ChasePath cavePath(ServerLevel level, BlockCenter c) {
        CaveSite.Site site = CaveSite.get(level.getServer());
        if (site == null || level != level.getServer().overworld()) return null;
        int ax = (int) CaveModel.ARENA.x(), az = (int) CaveModel.ARENA.z();
        if (Math.abs(site.worldX(ax, az) - c.x()) > 8 || Math.abs(site.worldZ(ax, az) - c.z()) > 8) return null;
        double[] p = new double[ROUTE.length * 3];
        for (int i = 0; i < ROUTE.length; i++) {
            p[i * 3] = site.worldX(ROUTE[i][0], ROUTE[i][1]) + 0.5;
            p[i * 3 + 1] = site.y() + ROUTE[i][2] + 1;
            p[i * 3 + 2] = site.worldZ(ROUTE[i][0], ROUTE[i][1]) + 0.5;
        }
        return new ChasePath(p);
    }

    private void rise(ServerLevel level) {
        step = Step.RISE;
        t = 0;
        s = START_S;
        bossS = START_S - GAP;
        runners.replaceAll((id, f) -> 0);
        sendPath(level);
        for (ServerPlayer p : runners(level)) {
            double[] at = path.at(s);
            p.teleportTo(at[0], at[1], at[2]);
        }
        placeBoss();
        sync(level, 1, 0);
        stage.title(runners(level), "¡HUYE!", "La cueva se derrumba");
        sound(PetelSounds.SCREAM, 3f, 0.6f);
        say(level, "¡No saldrás! ¡Mi Evangelio dice que NO SALDRÁS!", 50);
    }

    /** Devuelve falso cuando la huida ha terminado (o ya no queda nadie). */
    boolean tick(ServerLevel level) {
        List<ServerPlayer> here = runners(level);
        if (here.isEmpty() || path == null) return false;
        t++;
        stage.music(level, here, 3);
        boss.setNoGravity(true);
        boss.noPhysics = true;
        switch (step) {
            case RISE -> {
                if (t % 8 == 0) dust(level, path.at(s + 4), 3);
                if (t % 10 == 0) sync(level, 1, 0);
                if (t >= RISE_TICKS) { step = Step.RUN; t = 0; qteEnd = 0; }
            }
            case RUN -> run(level, here);
            case THROW -> throwing(level, here);
            case FLIGHT -> flight(level, here);
            case BURN -> {
                if (burn(level, here)) return false;
            }
            default -> { return false; }
        }
        if (step != Step.OFF) placeBoss();
        return true;
    }

    private void run(ServerLevel level, List<ServerPlayer> here) {
        s = Math.min(path.length(), s + SPEED);
        int worst = 0;
        for (int f : runners.values()) worst = Math.max(worst, f);
        double want = s - Math.max(4, GAP - worst * 3.5);
        bossS = Math.min(want, bossS + SPEED * 1.5);
        if (t % 5 == 0) sync(level, 1, (float) SPEED);
        if (t % 12 == 0) { sound(PetelSounds.CRACK, 1.5f, 0.6f); dust(level, path.at(bossS), 12); }
        if (t % 4 == 0) dust(level, path.at(s + 6 + boss.getRandom().nextInt(6)), 2);
        for (ServerPlayer p : here) {                                        // red de seguridad si el servidor lo dejo atras
            double[] at = path.at(s);
            if (p.distanceToSqr(at[0], at[1], at[2]) > 36) p.teleportTo(at[0], at[1], at[2]);
        }

        if (qteEnd == 0 && t % QTE_EVERY == 20 && s + SPEED * QTE_WINDOW < path.length() - 3) {
            qteKind = (qteKind + 1 + boss.getRandom().nextInt(3)) % 4;
            String[] text = {"¡SALTA LA ROCA!", "¡ESQUIVA A LA IZQUIERDA!", "¡ESQUIVA A LA DERECHA!", "¡DESLÍZATE POR DEBAJO!"};
            ask(level, qteKind, QTE_WINDOW, text[qteKind]);
        }
        if (qteEnd > 0 && t == qteEnd - 14) rock(level, path.at(s + SPEED * 14 + (qteKind == 1 || qteKind == 2 ? 0 : -1.5)));
        if (qteEnd > 0 && t >= qteEnd) resolveRock(level, here);
        if (step == Step.RUN && s >= path.length()) beginThrow(level);
    }

    private void resolveRock(ServerLevel level, List<ServerPlayer> here) {
        qteEnd = 0;
        boolean caught = false;
        double[] at = path.at(s);
        dust(level, at, 25);
        sound(PetelSounds.SLAM, 2f, 0.7f);
        for (ServerPlayer p : here) {
            if (answers.getOrDefault(p.getUUID(), -1) == qteKind) continue;
            int fails = runners.merge(p.getUUID(), 1, Integer::sum);
            hit(level, p);
            caught |= fails >= 3;
        }
        if (!caught) return;
        rise(level);
        stage.title(runners(level), "¡Te atrapó!", "Vuelve a intentarlo");
    }

    private void hit(ServerLevel level, ServerPlayer p) {
        if (p.getHealth() <= 5) return;                                      // la huida nunca mata
        striking = true;
        try { p.hurtServer(level, level.damageSources().mobAttack(boss), 4f); }
        finally { striking = false; }
    }

    private void rock(ServerLevel level, double[] at) {
        for (int up = 5; up >= 2; up--) {
            Vec3 from = new Vec3(at[0], at[1] + up, at[2]);
            if (!level.getBlockState(net.minecraft.core.BlockPos.containing(from)).isAir()) continue;
            stage.launch(level, from, new Vec3(0, -0.15, 0));
            break;
        }
        sound(PetelSounds.WHOOSH, 2f, 0.5f);
    }

    private void beginThrow(ServerLevel level) {
        step = Step.THROW;
        t = 0;
        s = path.length();
        bossS = path.length() > 20 ? s - 11 : 0;
        qteEnd = 0;
        throwStep = 0;
        sync(level, 2, 0);
        stage.title(runners(level), "¡La salida!", "Su Evangelio... ¡úsalo contra él!");
        say(level, "¡Mi Evangelio! ¡¿Qué haces con MI EVANGELIO?!", 45);
    }

    private void throwing(ServerLevel level, List<ServerPlayer> here) {
        double near = path.length() > 20 ? s - 7 : 0;
        bossS = Math.min(near, bossS + 0.08);
        if (t % 10 == 0) sync(level, 2, 0);
        if (throwStep >= 2 && t % 2 == 0) flames(level, hand(here.get(0)), 3);
        if (qteEnd == 0) {
            if (t < 30) return;
            String[] text = {"¡SACA SU EVANGELIO!", "¡PRÉNDELE FUEGO!", "¡LÁNZASELO A LA CARA!"};
            qteKind = new int[] {3, 0, 2}[throwStep];
            ask(level, qteKind, THROW_WINDOW, text[throwStep]);
            return;
        }
        boolean done = answers.containsValue(qteKind);
        if (!done && t < qteEnd) return;
        qteEnd = 0;
        t = 20;                                                              // pausa corta antes del siguiente aviso
        if (!done) {                                                         // fallo: un zarpazo y se repite el paso
            sound(PetelSounds.SLAM, 2f, 0.9f);
            for (ServerPlayer p : here) hit(level, p);
            return;
        }
        if (throwStep == 0) { spawnBook(level, hand(here.get(0))); level.playSound(null, boss.getX(), boss.getY(), boss.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 3f, 0.8f); }
        if (throwStep == 1) level.playSound(null, book == null ? boss.getX() : book.getX(), boss.getY(), boss.getZ(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 3f, 1f);
        if (++throwStep < 3) return;
        step = Step.FLIGHT;
        t = 0;
        bookFrom = hand(here.get(0));
        sound(PetelSounds.WHOOSH, 2f, 1.2f);
    }

    private Vec3 hand(ServerPlayer p) {
        double[] d = path.dir(s);
        return p.position().add(-d[0] * 0.8, 1.3, -d[1] * 0.8);             // mira hacia atras, hacia el
    }

    private Vec3 face() {
        double[] d = path.dir(bossS);
        return boss.position().add(d[0] * 2.0, 2.4, d[1] * 2.0);
    }

    private void spawnBook(ServerLevel level, Vec3 at) {
        ItemStack stack = new ItemStack(CultItems.item(GospelText.Kind.values()[GospelText.Kind.values().length > 2 ? 2 : 0]));
        book = new ItemEntity(level, at.x, at.y, at.z, stack, 0, 0, 0);
        book.setNeverPickUp();
        book.setNoGravity(true);
        level.addFreshEntity(book);
    }

    private void flight(ServerLevel level, List<ServerPlayer> here) {
        double k = Math.min(1, t / (double) FLIGHT_TICKS);
        Vec3 at = bookFrom.lerp(face(), k).add(0, Math.sin(Math.PI * k) * 1.6, 0);
        if (book != null) { book.setPos(at.x, at.y, at.z); book.setDeltaMovement(Vec3.ZERO); }
        flames(level, at, 8);
        if (t % 4 == 0) sync(level, 2, 0);
        if (k < 1) return;
        discardBook();
        step = Step.BURN;
        t = 0;
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.3, 0.3, 0.3, 0);
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 120, 0.6, 0.6, 0.6, 0.12);
        sound(SoundEvents.GENERIC_BURN, 3f, 0.7f);
        sound(PetelSounds.SCREAM, 4f, 1.1f);
        boss.triggerAnim("action", "contort");
        say(level, "¡¡AAAH!! ¡Mi Evangelio! ¡Mis ojos! ¡ARDE!", 45);
    }

    /** Verdadero al terminar. */
    private boolean burn(ServerLevel level, List<ServerPlayer> here) {
        if (t < 80) {
            flames(level, face(), 10);
            bossS -= 0.05;                                                   // retrocede hacia la oscuridad
        }
        if (t % 10 == 0) sync(level, 2, 0);
        if (t % 25 == 0) sound(SoundEvents.GENERIC_BURN, 2f, 0.6f);
        if (t == 55) say(level, "La diligencia... no conoce final. Volveremos a vernos... ¡desu!", 50);
        if (t < BURN_TICKS) return false;
        sync(level, 0, 0);
        step = Step.OFF;
        return true;
    }

    private void placeBoss() {
        double[] at = path.at(bossS), d = path.dir(bossS);
        boss.setPos(at[0], at[1], at[2]);
        boss.setDeltaMovement(Vec3.ZERO);
        float yaw = (float) Math.toDegrees(Math.atan2(-d[0], d[1]));
        boss.setYRot(yaw);
        boss.yBodyRot = yaw;
        boss.yHeadRot = yaw;
    }

    private void ask(ServerLevel level, int kind, int window, String text) {
        answers.clear();
        qteId++;
        qteEnd = t + window;
        for (ServerPlayer p : runners(level)) send(p, new ChasePackets.Qte(qteId, kind, window, text));
    }

    void press(ServerPlayer p, int id, int kind) {
        if (qteEnd > 0 && id == qteId && runners.containsKey(p.getUUID())) answers.putIfAbsent(p.getUUID(), kind);
    }

    List<ServerPlayer> runners(ServerLevel level) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : runners.keySet()) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null && p.isAlive() && !p.isSpectator() && p.level() == level) out.add(p);
        }
        return out;
    }

    boolean includes(ServerPlayer p) { return runners.containsKey(p.getUUID()); }

    private void sendPath(ServerLevel level) {
        for (ServerPlayer p : runners(level)) send(p, new ChasePackets.Start(path.points()));
    }

    private void sync(ServerLevel level, int mode, float speed) {
        int i = 0;
        for (ServerPlayer p : runners(level)) {
            float lane = (i + 1) / 2 * (i % 2 == 0 ? 0.6f : -0.6f);
            i++;
            send(p, new ChasePackets.Sync(mode, (float) s, speed, lane, boss.getId()));
        }
    }

    private static void send(ServerPlayer p, CustomPacketPayload payload) {
        if (ServerPlayNetworking.canSend(p, payload.type())) ServerPlayNetworking.send(p, payload);
    }

    /** Fin o interrupcion: suelta la camara, quita el libro y devuelve la fisica al jefe. */
    void cancel(ServerLevel level) {
        if (step != Step.OFF) sync(level, 0, 0);
        step = Step.OFF;
        qteEnd = 0;
        discardBook();
        boss.noPhysics = false;
        boss.setNoGravity(false);
        stage.music(level, List.of(), 0);
    }

    private void discardBook() {
        if (book != null) book.discard();
        book = null;
    }

    private void say(ServerLevel level, String text, int ticks) {
        for (ServerPlayer p : runners(level)) com.mzcheckpoint.dialogue.DialogueNet.subtitle(p, 2, "Petelgeuse", text, ticks);
    }

    private void sound(SoundEvent e, float volume, float pitch) {
        boss.level().playSound(null, boss.getX(), boss.getY(), boss.getZ(), e, SoundSource.HOSTILE, volume, pitch);
    }

    private static void dust(ServerLevel level, double[] at, int n) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.COBBLED_DEEPSLATE.defaultBlockState()), at[0], at[1] + 3.5, at[2], n, 1.5, 0.4, 1.5, 0);
    }

    private static void flames(ServerLevel level, Vec3 at, int n) {
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, n, 0.25, 0.25, 0.25, 0.02);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, n / 3 + 1, 0.2, 0.2, 0.2, 0.01);
    }
}
