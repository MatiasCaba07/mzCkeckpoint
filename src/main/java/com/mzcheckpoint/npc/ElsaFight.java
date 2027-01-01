package com.mzcheckpoint.npc;

import java.util.function.Consumer;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

/**
 * Minijefe de la taberna. Elsa anuncia cada ataque en el piso; después queda expuesta un momento y ahí se la golpea. Con
 * doce golpes pierde el ritmo y llega Reinhard. Tres fases: cada una anuncia menos tiempo y suma ataques; en la tercera
 * encadena dos antes de exponerse. Bloquear con escudo alarga la apertura. Ella no recibe daño (es de la historia).
 * APIs SIN VERIFICAR (1.21.11): ServerBossEvent, AttackEntityCallback, ServerLevel#sendParticles, Level#noCollision.
 */
final class ElsaFight {
    private ElsaFight() {}

    private enum Attack { LUNGE, SWEEP, LEAP, KNIVES }

    private static final int HITS = 12, LIMIT = 20 * 180;

    private static final class Fight {
        UUID player;
        CharacterNpc elsa;
        Consumer<ServerPlayer> win;
        ServerBossEvent bar;
        Vec3 home, from, aim;
        Attack attack;
        int hits, windowHits, timer = 50, windup, exposed, chained, age, lastHit;
        boolean winding;
        /** Lo que quedó de las decisiones del jugador; cada ayuda ocurre una sola vez. */
        boolean warned, feltHelps, emiliaHeals, emiliaFreezes;
    }

    private static Fight fight;

    static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            Fight f = fight;
            if (f != null && player instanceof ServerPlayer p && entity == f.elsa && p.getUUID().equals(f.player)) strike(f, p);
            return InteractionResult.PASS;
        });
    }

    static void reset() {
        if (fight != null) end(fight);
    }

    /** Empieza la pelea si no hay otra en curso. */
    static void begin(ServerPlayer p, CharacterNpc elsa, Consumer<ServerPlayer> win) {
        if (fight != null) return;
        Fight f = new Fight();
        f.player = p.getUUID();
        f.elsa = elsa;
        f.win = win;
        f.home = elsa.position();
        f.bar = new ServerBossEvent(Component.literal("Elsa"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_12);
        f.bar.addPlayer(p);
        MinecraftServer server = p.level().getServer();
        f.warned = Choices.chose(server, f.player, "felt=peligro");
        f.feltHelps = Choices.chose(server, f.player, "felt=precio");
        f.emiliaHeals = Choices.chose(server, f.player, "ayuda=desinteres");
        f.emiliaFreezes = Choices.chose(server, f.player, "ayuda=trato");
        fight = f;
        if (f.warned) MathersMansion.say(p, "felt", "¡Me avisaste y te creo! ¡Yo te grito cuando se mueva!");
        p.displayClientMessage(Component.literal("Esquiva sus ataques y golpéala cuando quede expuesta."), false);
    }

    private static void end(Fight f) {
        f.bar.removeAllPlayers();
        if (f.elsa.isAlive()) f.elsa.teleportTo(f.home.x, f.home.y, f.home.z);
        fight = null;
    }

    private static int phase(Fight f) { return Math.min(3, 1 + f.hits / 4); }

    private static void strike(Fight f, ServerPlayer p) {
        if (f.exposed <= 0 || f.windowHits >= 2 || f.age - f.lastHit < 8) return;
        f.windowHits++;
        f.lastHit = f.age;
        int before = phase(f);
        f.hits++;
        f.bar.setProgress(Math.max(0F, 1F - f.hits / (float) HITS));
        ServerLevel level = (ServerLevel) p.level();
        burst(level, ParticleTypes.CRIT, f.elsa.position().add(0, 1, 0), 14, 0.3);
        sound(level, f.elsa, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F);
        if (phase(f) != before && f.hits < HITS) {
            f.exposed = 0;
            f.timer = 35;
            p.displayClientMessage(Component.literal(before == 1 ? "Elsa: «Ah... ahora sí me estás entreteniendo.»"
                : "Elsa: «No te detengas. Yo no pienso hacerlo.»"), false);
        }
    }

    /** Cada tick. */
    static void tick(MinecraftServer server) {
        Fight f = fight;
        if (f == null) return;
        ServerPlayer p = server.getPlayerList().getPlayer(f.player);
        NpcData data = NpcStore.get(server);
        if (p == null || !p.isAlive() || p.isSpectator() || !f.elsa.isAlive() || data == null || data.story(f.player) != 56) {
            end(f);
            return;
        }
        ServerLevel level = (ServerLevel) p.level();
        f.age++;
        if (f.hits >= HITS || f.age >= LIMIT) { // también llega Reinhard si la pelea se alarga demasiado
            end(f);
            f.win.accept(p);
            return;
        }
        f.elsa.getLookControl().setLookAt(p, 60.0F, 60.0F);
        help(f, level, p);
        if (f.exposed > 0) {
            if (f.exposed % 4 == 0) burst(level, ParticleTypes.HAPPY_VILLAGER, f.elsa.position().add(0, 2.2, 0), 2, 0.2);
            if (--f.exposed == 0) f.timer = 20;
            return;
        }
        if (!f.winding) {
            if (--f.timer > 0) return;
            choose(f, level, p);
            return;
        }
        if (f.windup % 3 == 0) warn(f, level);
        if (--f.windup > 0) return;
        f.winding = false;
        boolean blocked = execute(f, level, p);
        if (phase(f) == 3 && f.chained == 0) {
            f.chained = 1;
            f.timer = 8;
            return;
        }
        f.chained = 0;
        f.windowHits = 0;
        f.exposed = 44 - phase(f) * 6 + (blocked ? 20 : 0);
        p.displayClientMessage(Component.literal("¡Ahora! ¡Golpéala!"), true);
        sound(level, f.elsa, SoundEvents.ANVIL_LAND, 1.8F);
    }

    /** Quien quedó en deuda (o en trato) con el jugador interviene. */
    private static void help(Fight f, ServerLevel level, ServerPlayer p) {
        if (f.emiliaHeals && p.getHealth() < 8.0F) {
            f.emiliaHeals = false;
            p.heal(10.0F);
            burst(level, ParticleTypes.HEART, p.position().add(0, 2, 0), 6, 0.4);
            MathersMansion.say(p, "satella", "Me ayudaste sin pedir nada. ¡No te voy a dejar caer!");
        } else if (f.emiliaFreezes && phase(f) == 3) {
            f.emiliaFreezes = false;
            open(f, level, 70);
            burst(level, ParticleTypes.SNOWFLAKE, f.elsa.position().add(0, 0.5, 0), 40, 0.7);
            MathersMansion.say(p, "satella", "Un trato es un trato. ¡La sujeto, ahora!");
        } else if (f.feltHelps && f.hits >= 6) {
            f.feltHelps = false;
            open(f, level, 60);
            MathersMansion.say(p, "felt", "¡Más vale que tu oferta sea buena! ¡Aprovecha!");
        }
    }

    /** La deja expuesta, cortando el ataque que estuviera preparando. */
    private static void open(Fight f, ServerLevel level, int ticks) {
        f.winding = false;
        f.chained = 0;
        f.windowHits = 0;
        f.exposed = ticks;
        sound(level, f.elsa, SoundEvents.ANVIL_LAND, 1.8F);
    }

    private static void choose(Fight f, ServerLevel level, ServerPlayer p) {
        double far = f.elsa.distanceTo(p);
        int n = phase(f) == 1 ? 3 : 4;
        f.attack = far > 6 ? (n == 4 && p.getRandom().nextBoolean() ? Attack.KNIVES : Attack.LUNGE)
            : Attack.values()[p.getRandom().nextInt(n)];
        f.from = f.elsa.position();
        f.aim = p.position();
        f.windup = 30 - phase(f) * 4 + (f.warned ? 6 : 0); // Felt avisa antes
        f.winding = true;
        p.displayClientMessage(Component.literal(switch (f.attack) {
            case LUNGE -> "Toma impulso: ¡hazte a un lado!";
            case SWEEP -> "Abre el brazo: ¡aléjate o pásale por detrás!";
            case LEAP -> "Salta: ¡sal del círculo!";
            case KNIVES -> "Cuchillas: ¡colócate entre las líneas!";
        }), true);
        sound(level, f.elsa, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F);
    }

    /** Dibuja en el piso por dónde va a pasar. */
    private static void warn(Fight f, ServerLevel level) {
        Vec3 dir = flat(f.aim.subtract(f.from));
        switch (f.attack) {
            case LUNGE -> line(level, f.from, f.from.add(dir.scale(reach(f))));
            case KNIVES -> {
                for (int a = -30; a <= 30; a += 30) line(level, f.from, f.from.add(turn(dir, a).scale(10)));
            }
            case SWEEP -> {
                for (int a = -70; a <= 70; a += 14) burst(level, ParticleTypes.FLAME, f.from.add(turn(dir, a).scale(3.8)).add(0, 0.15, 0), 1, 0.0);
            }
            case LEAP -> {
                for (int a = 0; a < 360; a += 20) burst(level, ParticleTypes.FLAME, f.aim.add(turn(new Vec3(1, 0, 0), a).scale(2.5)).add(0, 0.15, 0), 1, 0.0);
            }
        }
    }

    private static double reach(Fight f) { return Math.min(9.0, f.aim.distanceTo(f.from) + 1.5); }

    /** true si el jugador lo frenó con el escudo. */
    private static boolean execute(Fight f, ServerLevel level, ServerPlayer p) {
        Vec3 dir = flat(f.aim.subtract(f.from)), at = p.position();
        boolean hit = false;
        float damage = 0;
        switch (f.attack) {
            case LUNGE -> {
                hit = distance(at, f.from, f.from.add(dir.scale(reach(f)))) < 1.3;
                damage = 6;
                move(f, level, f.aim);
            }
            case SWEEP -> {
                Vec3 to = at.subtract(f.from);
                hit = to.horizontalDistance() < 4.2 && flat(to).dot(dir) > 0.34;
                damage = 5;
            }
            case LEAP -> {
                move(f, level, f.aim);
                hit = at.subtract(f.aim).horizontalDistance() < 2.5;
                damage = 7;
                burst(level, ParticleTypes.EXPLOSION, f.aim.add(0, 0.3, 0), 3, 0.8);
            }
            case KNIVES -> {
                for (int a = -30; a <= 30; a += 30) hit |= distance(at, f.from, f.from.add(turn(dir, a).scale(10))) < 0.8;
                damage = 4;
            }
        }
        sound(level, f.elsa, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F);
        if (!hit) return false;
        boolean blocking = p.isBlocking();
        p.hurtServer(level, level.damageSources().mobAttack(f.elsa), damage);
        return blocking;
    }

    /** Se mueve solo si cabe y sin salir de la zona de la taberna. */
    private static void move(Fight f, ServerLevel level, Vec3 to) {
        if (to.distanceTo(f.home) > 12) return;
        Vec3 delta = to.subtract(f.elsa.position());
        if (level.noCollision(f.elsa, f.elsa.getBoundingBox().move(delta))) f.elsa.teleportTo(to.x, to.y, to.z);
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 h = new Vec3(v.x, 0, v.z);
        return h.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : h.normalize();
    }

    private static Vec3 turn(Vec3 v, int degrees) {
        double a = Math.toRadians(degrees), c = Math.cos(a), s = Math.sin(a);
        return new Vec3(v.x * c - v.z * s, 0, v.x * s + v.z * c);
    }

    /** Distancia horizontal de un punto a un tramo. */
    private static double distance(Vec3 p, Vec3 a, Vec3 b) {
        double dx = b.x - a.x, dz = b.z - a.z, len = dx * dx + dz * dz;
        double t = len < 1.0E-4 ? 0 : Math.max(0, Math.min(1, ((p.x - a.x) * dx + (p.z - a.z) * dz) / len));
        return Math.hypot(p.x - a.x - dx * t, p.z - a.z - dz * t);
    }

    private static void line(ServerLevel level, Vec3 a, Vec3 b) {
        int n = (int) (a.distanceTo(b) * 2);
        for (int i = 1; i <= n; i++) burst(level, ParticleTypes.FLAME, a.lerp(b, i / (double) n).add(0, 0.15, 0), 1, 0.0);
    }

    private static void burst(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread) {
        level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, 0.0);
    }

    private static void sound(ServerLevel level, CharacterNpc at, net.minecraft.sounds.SoundEvent event, float pitch) {
        level.playSound(null, at.getX(), at.getY(), at.getZ(), event, SoundSource.HOSTILE, 1.0F, pitch);
    }
}
