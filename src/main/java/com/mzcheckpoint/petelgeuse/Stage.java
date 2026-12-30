package com.mzcheckpoint.petelgeuse;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mzcheckpoint.cult.CultEntities;
import com.mzcheckpoint.cult.CultRules;
import com.mzcheckpoint.cult.Cultist;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * La puesta en escena del combate: musica, carteles de fase, zonas de peligro avisadas, escombros temporales y los Dedos.
 * Escombros, derrumbes y luces apagadas se recuerdan (tambien al guardar) con el bloque original: al reiniciar el combate
 * (huida, muerte, Return by Death, /zeropetel reiniciar) la cueva vuelve a quedar como estaba. Tras la victoria el derrumbe queda.
 */
final class Stage {
    private static final int MUSIC_TICKS = 320;
    private static final double DOUBLE_PI = Math.PI * 2;

    /** Zona que avisa con particulas y golpea en el tick {@code at}. front != null: solo el semicirculo de delante y saltando se esquiva. */
    private record Hazard(Vec3 pos, double radius, long at, float damage, Vec3 front, boolean falling) { }
    /** Onda expansiva a ras de suelo: se salta. */
    private static final class Wave {
        final Vec3 pos; final long start; final float damage; final Set<UUID> hit = new HashSet<>();
        Wave(Vec3 pos, long start, float damage) { this.pos = pos; this.start = start; this.damage = damage; }
    }
    private record Listening(int track, long until) { }

    private final Petelgeuse boss;
    private final List<Hazard> hazards = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private final Map<UUID, Listening> listeners = new HashMap<>();
    private final List<BlockPos> rubble = new ArrayList<>();
    private final List<Cultist> fingers = new ArrayList<>();

    Stage(Petelgeuse boss) { this.boss = boss; }

    /** Bloque original de cada posicion alterada. */
    record Changed(BlockPos pos, BlockState state) {
        static final Codec<Changed> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(Changed::pos), BlockState.CODEC.fieldOf("state").forGetter(Changed::state)).apply(i, Changed::new));
    }

    private static final int QUIET = 2 | 16;          // avisa al cliente sin que los vecinos se caigan
    private final Map<BlockPos, BlockState> broken = new LinkedHashMap<>(), dimmed = new LinkedHashMap<>();
    private List<BlockPos> lights;
    private int darkTicks;

    // ------------------------------------------------------------------ derrumbe, luces y objetos

    /** Revienta la pared en esa direccion y abre un hueco nuevo detras. */
    void collapse(ServerLevel level, BlockPos center, double angle) {
        Vec3 dir = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        Vec3 from = new Vec3(center.getX() + 0.5, center.getY() + 2.5, center.getZ() + 0.5);
        HitResult hit = level.clip(new ClipContext(from, from.add(dir.scale(38)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss));
        if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(from) < 18) return;     // columna o pared ya abierta
        Vec3 mid = hit.getLocation().add(dir.scale(2.5));
        BlockPos c = BlockPos.containing(mid.x, center.getY() + 2, mid.z);
        for (int x = -5; x <= 5; x++) for (int y = -2; y <= 5; y++) for (int z = -5; z <= 5; z++) {
            if (x * x / 26.0 + (y - 1) * (y - 1) / 16.0 + z * z / 26.0 > 1) continue;
            BlockPos at = c.offset(x, y, z);
            BlockState old = level.getBlockState(at);
            if (at.getY() < center.getY() || old.isAir() || old.hasBlockEntity() || old.getDestroySpeed(level, at) < 0 || nearFluid(level, at)) continue;
            BlockState lit = dimmed.remove(at);                                  // vela apagada por el parpadeo: se guarda encendida
            broken.putIfAbsent(at, lit != null ? lit : old);
            level.setBlock(at, Blocks.AIR.defaultBlockState(), QUIET);
            if (level.getRandom().nextInt(9) == 0) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, old), at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 25, 0.6, 0.6, 0.6, 0.2);
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, mid.x, center.getY() + 3, mid.z, 2, 1, 1, 1, 0);
        level.playSound(null, mid.x, mid.y, mid.z, PetelSounds.SLAM, SoundSource.HOSTILE, 4f, 0.4f);
        for (int i = 0; i < 6; i++) {
            Vec3 at = hit.getLocation().subtract(dir.scale(1.5)).add(level.getRandom().nextDouble() * 4 - 2, level.getRandom().nextDouble() * 3, level.getRandom().nextDouble() * 4 - 2);
            launch(level, at, dir.scale(-0.15 - level.getRandom().nextDouble() * 0.3).add(0, 0.2, 0));
        }
    }

    private static boolean nearFluid(ServerLevel level, BlockPos at) {
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) if (!level.getFluidState(at.relative(d)).isEmpty()) return true;
        return false;
    }

    /** Bloque que vuela solo como efecto: al caer desaparece, nunca queda puesto. */
    private void launch(ServerLevel level, Vec3 from, Vec3 velocity) {
        BlockPos at = BlockPos.containing(from);
        if (!level.getBlockState(at).isAir()) return;
        FallingBlockEntity rock = FallingBlockEntity.fall(level, at, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
        rock.disableDrop();
        rock.setDeltaMovement(velocity);
        rock.hurtMarked = true;
    }

    /** Una mano arranca un pedazo de roca y lo arroja; el circulo avisa donde cae. */
    void throwRock(ServerLevel level, Vec3 from, Vec3 target, int ticks) {
        Vec3 d = target.subtract(from);
        launch(level, from, new Vec3(d.x / ticks * 1.2, d.y / ticks + 0.02 * ticks, d.z / ticks * 1.2));
        circle(target, 2.2, ticks, 7f);
        level.playSound(null, from.x, from.y, from.z, PetelSounds.WHOOSH, SoundSource.HOSTILE, 1.8f, 0.6f);
    }

    /** Las velas y la luz de la arena se apagan unos ticks. */
    void flicker(ServerLevel level, BlockPos center, int ticks) {
        if (lights == null) {
            lights = new ArrayList<>();
            for (BlockPos at : BlockPos.betweenClosed(center.offset(-30, -1, -30), center.offset(30, 27, 30)))
                if (isLight(level.getBlockState(at))) lights.add(at.immutable());
        }
        darkTicks = ticks;
    }

    private static boolean isLight(BlockState s) {
        return s.is(Blocks.LIGHT) || s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT) && s.getLightEmission() > 0;
    }

    /** Llamar cada tick: parpadeo irregular mientras dure y despues todo vuelve a encenderse. */
    void tickLights(ServerLevel level) {
        if (darkTicks <= 0) return;
        darkTicks--;
        if (darkTicks == 0) { putBack(level, dimmed); return; }
        if (darkTicks % 3 != 0) return;
        for (BlockPos at : lights) {
            boolean off = level.getRandom().nextInt(5) < 3;
            BlockState old = dimmed.get(at), now = level.getBlockState(at);
            if (off && old == null && isLight(now)) {
                dimmed.put(at, now);
                level.setBlock(at, now.is(Blocks.LIGHT) ? now.setValue(BlockStateProperties.LEVEL, 0) : now.setValue(BlockStateProperties.LIT, false), QUIET);
            } else if (!off && old != null) {
                level.setBlock(at, old, QUIET);
                dimmed.remove(at);
            }
        }
    }

    private static void putBack(ServerLevel level, Map<BlockPos, BlockState> saved) {
        saved.forEach((at, state) -> level.setBlock(at, state, QUIET));
        saved.clear();
    }

    /** Devuelve la cueva a su estado original; si alguien esta en un hueco que se cierra, sale al centro. */
    void restore(ServerLevel level, BlockPos center) {
        darkTicks = 0;
        lights = null;
        putBack(level, dimmed);
        if (broken.isEmpty()) return;
        for (ServerPlayer p : level.players())
            if (broken.containsKey(p.blockPosition()) || broken.containsKey(p.blockPosition().above())) p.teleportTo(center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5);
        putBack(level, broken);
    }

    List<Changed> saveChanges() {
        List<Changed> out = new ArrayList<>();
        broken.forEach((at, s) -> out.add(new Changed(at, s)));
        dimmed.forEach((at, s) -> out.add(new Changed(at, s)));
        return out;
    }

    void loadChanges(List<Changed> saved) {
        broken.clear();
        dimmed.clear();
        for (Changed c : saved) broken.put(c.pos(), c.state());
    }

    // ------------------------------------------------------------------ peligros

    void circle(Vec3 pos, double radius, int delay, float damage) { hazards.add(new Hazard(pos, radius, boss.level().getGameTime() + delay, damage, null, false)); }
    void arc(Vec3 pos, double radius, Vec3 front, int delay, float damage) { hazards.add(new Hazard(pos, radius, boss.level().getGameTime() + delay, damage, front, false)); }
    void fallingRock(Vec3 pos, int delay, float damage) { hazards.add(new Hazard(pos, 2.0, boss.level().getGameTime() + delay, damage, null, true)); }
    void wave(Vec3 pos, int delay, float damage) { waves.add(new Wave(pos, boss.level().getGameTime() + delay, damage)); }

    /** Cambio de fase: los avisos pendientes no deben estallar despues de la cinematica. */
    void clearHazards() {
        hazards.clear();
        waves.clear();
    }

    void update(ServerLevel level, List<ServerPlayer> fighters) {
        long now = level.getGameTime();
        for (int i = hazards.size() - 1; i >= 0; i--) {
            Hazard h = hazards.get(i);
            if (now < h.at()) {
                if (now % 4 == 0) warn(level, h);
                continue;
            }
            hazards.remove(i);
            burst(level, h.pos(), h.radius());
            for (ServerPlayer p : fighters) {
                Vec3 d = p.position().subtract(h.pos());
                if (d.x * d.x + d.z * d.z > h.radius() * h.radius() || Math.abs(d.y) > 3) continue;
                if (h.front() != null && (!p.onGround() || d.x * h.front().x + d.z * h.front().z < 0)) continue;
                damage(level, p, h.damage(), h.front() != null ? new Vec3(d.x, 0, d.z) : Vec3.ZERO);
            }
        }
        for (int i = waves.size() - 1; i >= 0; i--) {
            Wave w = waves.get(i);
            if (now < w.start) continue;
            double r = (now - w.start) * 0.5;
            if (r > 16) { waves.remove(i); continue; }
            for (int k = 0; k < 48; k++) {
                double a = k * DOUBLE_PI / 48;
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, w.pos.x + Math.cos(a) * r, w.pos.y + 0.15, w.pos.z + Math.sin(a) * r, 1, 0.05, 0.05, 0.05, 0);
            }
            for (ServerPlayer p : fighters) {
                double d = Math.hypot(p.getX() - w.pos.x, p.getZ() - w.pos.z);
                if (Math.abs(d - r) > 0.8 || !p.onGround() || Math.abs(p.getY() - w.pos.y) > 1.5 || !w.hit.add(p.getUUID())) continue;
                damage(level, p, w.damage, new Vec3(p.getX() - w.pos.x, 0, p.getZ() - w.pos.z));
            }
        }
    }

    private void warn(ServerLevel level, Hazard h) {
        int n = (int) Math.max(12, h.radius() * 8);
        for (int k = 0; k < n; k++) {
            double a = k * DOUBLE_PI / n;
            double x = Math.cos(a) * h.radius(), z = Math.sin(a) * h.radius();
            if (h.front() != null && x * h.front().x + z * h.front().z < 0) continue;
            level.sendParticles(ParticleTypes.WITCH, h.pos().x + x, h.pos().y + 0.2, h.pos().z + z, 1, 0, 0, 0, 0);
        }
        if (h.falling()) level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.COBBLED_DEEPSLATE.defaultBlockState()), h.pos().x, h.pos().y + 9, h.pos().z, 8, 0.7, 0.3, 0.7, 0);
    }

    private void burst(ServerLevel level, Vec3 pos, double radius) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLED_DEEPSLATE.defaultBlockState()), pos.x, pos.y + 0.3, pos.z, (int) (radius * 18), radius * 0.5, 0.2, radius * 0.5, 0.15);
        level.playSound(null, pos.x, pos.y, pos.z, PetelSounds.SLAM, SoundSource.HOSTILE, 1.6f, 0.8f + level.getRandom().nextFloat() * 0.3f);
    }

    private void damage(ServerLevel level, ServerPlayer p, float amount, Vec3 away) {
        if (!p.hurtServer(level, level.damageSources().mobAttack(boss), amount)) return;
        Vec3 push = away.lengthSqr() < 0.01 ? Vec3.ZERO : away.normalize().scale(0.8);
        p.push(push.x, 0.4, push.z);
        p.hurtMarked = true;
    }

    // ------------------------------------------------------------------ musica y carteles

    /** Llamar cada tick: envia el bucle de la fase a cada participante y lo corta a quien se va. track 0 = silencio. */
    void music(ServerLevel level, List<ServerPlayer> fighters, int track) {
        long now = level.getGameTime();
        Set<UUID> present = new HashSet<>();
        for (ServerPlayer p : fighters) {
            present.add(p.getUUID());
            Listening l = listeners.get(p.getUUID());
            if (l != null && l.track() == track && now < l.until()) continue;
            if (l != null && l.track() != track) stop(p, l.track());
            listeners.remove(p.getUUID());
            if (track == 0) continue;
            if (l == null) p.connection.send(new ClientboundStopSoundPacket(null, SoundSource.MUSIC));      // calla la musica del juego
            SoundEvent sound = track == 1 ? PetelSounds.MUSIC_1 : track == 2 ? PetelSounds.MUSIC_2 : PetelSounds.MUSIC_3;
            p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.MUSIC, p.getX(), p.getY(), p.getZ(), 0.8f, 1f, level.getRandom().nextLong()));
            listeners.put(p.getUUID(), new Listening(track, now + MUSIC_TICKS));
        }
        for (UUID id : new ArrayList<>(listeners.keySet())) if (!present.contains(id)) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null) stop(p, listeners.get(id).track());
            listeners.remove(id);
        }
    }

    private static void stop(ServerPlayer p, int track) {
        p.connection.send(new ClientboundStopSoundPacket(net.minecraft.resources.Identifier.fromNamespaceAndPath("mzcheckpoint", "petel.music_" + track), SoundSource.MUSIC));
    }

    void title(List<ServerPlayer> players, String title, String subtitle) {
        for (ServerPlayer p : players) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
        }
    }

    // ------------------------------------------------------------------ escenario

    /** Columnas de escombros que bloquean sectores. Solo sobre aire y lejos de los jugadores. */
    void raiseRubble(ServerLevel level, BlockPos center, List<ServerPlayer> fighters, int columns, double turn) {
        BlockState state = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        for (int c = 0; c < columns; c++) {
            double a = turn + c * DOUBLE_PI / columns;
            int x = center.getX() + (int) Math.round(Math.cos(a) * 13), z = center.getZ() + (int) Math.round(Math.sin(a) * 13);
            boolean near = false;
            for (ServerPlayer p : fighters) near |= Math.hypot(p.getX() - x, p.getZ() - z) < 4;
            if (near) continue;
            BlockPos floor = new BlockPos(x, center.getY() + 2, z);
            for (int i = 0; i < 8 && level.getBlockState(floor.below()).isAir(); i++) floor = floor.below();
            for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
                int height = 2 + level.getRandom().nextInt(3);
                for (int dy = 0; dy < height; dy++) {
                    BlockPos at = floor.offset(dx, dy, dz);
                    if (!level.getBlockState(at).isAir()) continue;
                    level.setBlock(at, state, 3);
                    rubble.add(at);
                }
            }
            burst(level, new Vec3(x + 1, floor.getY(), z + 1), 2);
        }
    }

    void clearRubble(ServerLevel level) {
        for (BlockPos at : rubble) {
            if (!level.getBlockState(at).is(Blocks.COBBLED_DEEPSLATE)) continue;
            level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            level.sendParticles(ParticleTypes.POOF, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.02);
        }
        rubble.clear();
    }

    String saveRubble() {
        StringBuilder s = new StringBuilder();
        for (BlockPos p : rubble) s.append(p.asLong()).append(',');
        return s.toString();
    }

    void loadRubble(String saved) {
        rubble.clear();
        for (String n : saved.split(",")) if (!n.isEmpty()) rubble.add(BlockPos.of(Long.parseLong(n)));
    }

    // ------------------------------------------------------------------ los Dedos

    /** Tres seguidores del Culto (entidades ya existentes del mod) como Dedos. */
    void summonFingers(ServerLevel level, BlockPos center) {
        for (int i = 0; i < 3; i++) {
            Cultist c = CultEntities.type(CultRules.Rank.ADEPT, i % 2 == 0).create(level, EntitySpawnReason.MOB_SUMMONED);
            if (c == null) continue;
            double a = i * DOUBLE_PI / 3 + 0.5;
            c.setPos(center.getX() + 0.5 + Math.cos(a) * 10, center.getY() + 0.5, center.getZ() + 0.5 + Math.sin(a) * 10);
            c.setCustomName(Component.literal("Dedo de la Pereza"));
            level.addFreshEntity(c);
            fingers.add(c);
            level.sendParticles(ParticleTypes.SQUID_INK, c.getX(), c.getY() + 1, c.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
        }
    }

    /** Los Dedos atacan a los participantes. */
    void driveFingers(List<ServerPlayer> fighters) {
        if (fighters.isEmpty()) return;
        fingers.removeIf(c -> c.isRemoved() || !c.isAlive());
        for (Cultist c : fingers) if (c.getTarget() == null) c.setTarget(fighters.get(c.getRandom().nextInt(fighters.size())));
    }

    boolean hasFingers() {
        fingers.removeIf(c -> c.isRemoved() || !c.isAlive());
        return !fingers.isEmpty();
    }

    /** Quita un Dedo vivo cuyo lugar sirva y devuelve donde estaba; null si no queda ninguno. */
    Vec3 takeFinger(ServerLevel level, java.util.function.Predicate<Vec3> fits) {
        if (!hasFingers()) return null;
        for (int i = 0; i < fingers.size(); i++) {
            Cultist c = fingers.get(i);
            Vec3 at = c.position();
            if (!fits.test(at)) continue;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 1, at.z, 25, 0.3, 0.6, 0.3, 0.02);
            c.discard();
            fingers.remove(i);
            return at;
        }
        return null;
    }

    void dismissFingers() {
        for (Cultist c : fingers) if (!c.isRemoved()) c.discard();
        fingers.clear();
    }

    /** Fin del combate: se va todo menos el derrumbe. */
    void endFight(ServerLevel level) {
        clearHazards();
        dismissFingers();
        clearRubble(level);
        darkTicks = 0;
        putBack(level, dimmed);
        music(level, List.of(), 0);
    }

    /** Reinicio: ademas la cueva vuelve a como estaba. */
    void reset(ServerLevel level, BlockPos center) {
        endFight(level);
        if (center != null) restore(level, center);
    }
}
