package com.mzcheckpoint.magic;

import com.mzcheckpoint.map.MapZones;
import com.mzcheckpoint.sloth.SlothService;
import com.mzcheckpoint.weapon.whip.WhipService;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What each spell does. Effects that last are kept in memory and undone when the server stops. */
public class SpellEffects implements ModInitializer {
    private static final ResourceKey<Level> POCKET =
            ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("mzcheckpoint", "pocket"));
    private static final Identifier GRAVITY = Identifier.fromNamespaceAndPath("mzcheckpoint", "spell_gravity");
    private static final Identifier FALL = Identifier.fromNamespaceAndPath("mzcheckpoint", "spell_fall");

    /** A field, zone or delayed blow that acts every tick until it runs out. */
    private interface Lasting {
        boolean tick(int age);
        default void end() {}
    }

    private static final class Running {
        final UUID owner;
        final Spell spell;
        final Lasting effect;
        int age;
        Running(UUID owner, Spell spell, Lasting effect) { this.owner = owner; this.spell = spell; this.effect = effect; }
    }

    /** A creature held by Ol Shamak (seal) or Al Shamak (banishment). */
    private static final class Held {
        final LivingEntity target;
        final boolean banished, noAi, invisible, silent;
        final Vec3 at;
        float seal = 40;
        int ticks;
        Held(LivingEntity t, boolean banished, int ticks) {
            target = t;
            this.banished = banished;
            this.ticks = ticks;
            at = t.position();
            noAi = t instanceof Mob m && m.isNoAi();
            invisible = t.isInvisible();
            silent = t.isSilent();
        }
    }

    /** Where a traveller of the Door Crossing came from. */
    private record Origin(ResourceKey<Level> dim, Vec3 at, float yaw) {}

    private static final List<Running> RUNNING = new ArrayList<>();
    private static final Map<UUID, Held> HELD = new HashMap<>();
    private static final Map<UUID, Origin> ORIGINS = new HashMap<>();
    private static final Set<UUID> ARMED_DOOR = new HashSet<>();

    @Override
    public void onInitialize() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            Held h = HELD.get(entity.getUUID());
            if (h != null) {
                if (!h.banished && (h.seal -= amount) <= 0) h.ticks = 0;    // the seal takes the blows until it breaks
                return false;
            }
            if (running(entity.getUUID(), Spell.EMM)) return false;
            return !(source.getEntity() instanceof LivingEntity attacker) || !HELD.containsKey(attacker.getUUID());
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer p) || !level.getBlockState(hit.getBlockPos()).is(BlockTags.DOORS)) return InteractionResult.PASS;
            if (level.dimension() == POCKET) {
                leave(p);
                return InteractionResult.SUCCESS;
            }
            if (!ARMED_DOOR.remove(p.getUUID())) return InteractionResult.PASS;
            enter(p);
            return InteractionResult.SUCCESS;
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (Running r : RUNNING) r.effect.end();
            for (Held h : HELD.values()) free(h);
            RUNNING.clear();
            HELD.clear();
            ARMED_DOOR.clear();
        });
    }

    // ------------------------------------------------------------------ state used by the casting system

    private static boolean running(UUID owner, Spell spell) {
        for (Running r : RUNNING) if (r.spell == spell && r.owner.equals(owner)) return true;
        return false;
    }

    /** Using an ongoing self spell again ends it. */
    static boolean release(ServerPlayer p, Spell spell) {
        for (Iterator<Running> it = RUNNING.iterator(); it.hasNext(); ) {
            Running r = it.next();
            if (r.spell != spell || !r.owner.equals(p.getUUID()) || !sustained(spell)) continue;
            r.effect.end();
            it.remove();
            return true;
        }
        return false;
    }

    private static boolean sustained(Spell s) {
        return s == Spell.MURAK || s == Spell.VITA || s == Spell.EL_VITA || s == Spell.EMM || s == Spell.EMT;
    }

    /** E.M.T. nullifies magic around its caster; a sealed player cannot cast either. */
    static boolean silenced(ServerPlayer p) {
        if (HELD.containsKey(p.getUUID())) return true;
        for (Running r : RUNNING) {
            if (r.spell != Spell.EMT || r.owner.equals(p.getUUID())) continue;
            ServerPlayer o = p.level().getServer().getPlayerList().getPlayer(r.owner);
            if (o != null && o.level() == p.level() && o.distanceToSqr(p) <= 625) return true;
        }
        return false;
    }

    /** Return by Death: nothing of the caster survives the loop. */
    static void reset(ServerPlayer p) {
        ARMED_DOOR.remove(p.getUUID());
        RUNNING.removeIf(r -> {
            if (!r.owner.equals(p.getUUID())) return false;
            r.effect.end();
            return true;
        });
        Held h = HELD.remove(p.getUUID());
        if (h != null) free(h);
    }

    static void tick(MinecraftServer server) {
        for (Running r : new ArrayList<>(RUNNING)) {
            if (!r.effect.tick(r.age++)) {
                r.effect.end();
                RUNNING.remove(r);
            }
        }
        for (Iterator<Held> it = HELD.values().iterator(); it.hasNext(); ) {
            Held h = it.next();
            LivingEntity t = h.target;
            if (t.isRemoved() || !t.isAlive() || --h.ticks <= 0) {
                free(h);
                it.remove();
                continue;
            }
            t.setDeltaMovement(Vec3.ZERO);
            t.teleportTo(h.at.x, h.at.y, h.at.z);
            if (!h.banished && h.ticks % 5 == 0) particles((ServerLevel) t.level(), ParticleTypes.SQUID_INK, t.position().add(0, 1, 0), 8, 0.6);
        }
    }

    private static void free(Held h) {
        LivingEntity t = h.target;
        if (!h.banished && t.level() instanceof ServerLevel l) Fx.send(l, Fx.SEAL, t.position(), t.getId(), 0, 0);
        if (t instanceof Mob m) m.setNoAi(h.noAi);
        t.setInvisible(h.invisible);
        t.setSilent(h.silent);
    }

    // ------------------------------------------------------------------ helpers

    private static void particles(ServerLevel l, ParticleOptions o, Vec3 at, int count, double spread) {
        l.sendParticles(o, at.x, at.y, at.z, count, spread, spread, spread, 0.01);
    }

    private static void add(ServerPlayer p, Spell spell, Lasting effect) { RUNNING.add(new Running(p.getUUID(), spell, effect)); }

    private static boolean hostileTo(ServerPlayer p, LivingEntity e) {
        return e != p && e.isAlive() && !e.isSpectator() && !e.getType().is(WhipService.IMMUNE)
                && (!(e instanceof ServerPlayer other) || p.canHarmPlayer(other));
    }

    private static List<LivingEntity> around(ServerPlayer p, ServerLevel level, Vec3 at, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                e -> hostileTo(p, e) && e.position().distanceTo(at) <= radius + e.getBbWidth());
    }

    private static void hurt(ServerPlayer p, ServerLevel level, LivingEntity e, float damage) {
        e.invulnerableTime = 0;
        e.hurtServer(level, level.damageSources().indirectMagic(p, p), damage);
    }

    private static void effect(LivingEntity e, Holder<net.minecraft.world.effect.MobEffect> effect, int ticks, int level) {
        e.addEffect(new MobEffectInstance(effect, ticks, level));
    }

    private static Vec3 lookPoint(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        BlockHitResult hit = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : end;
    }

    private static LivingEntity target(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = lookPoint(p, range);
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), e -> hostileTo(p, e))) {
            Optional<Vec3> clip = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (clip.isPresent() && clip.get().distanceToSqr(eye) < bestDist) {
                best = e;
                bestDist = clip.get().distanceToSqr(eye);
            }
        }
        return best;
    }

    /** Real blocks are only torn with the world's destruction setting, never in protected zones. */
    private static boolean breakable(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return SlothService.destruction(level.getServer()) && !s.isAir() && !s.hasBlockEntity() && s.getFluidState().isEmpty()
                && s.getDestroySpeed(level, pos) >= 0 && !MapZones.contains(pos.getX(), pos.getZ(), 4);
    }

    private static void modify(LivingEntity e, Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation op) {
        AttributeInstance i = e.getAttribute(attribute);
        if (i == null) return;
        i.removeModifier(id);
        if (amount != 0) i.addTransientModifier(new AttributeModifier(id, amount, op));
    }

    // ------------------------------------------------------------------ casting

    /** @return false when there was nothing to cast on (no cooldown starts) */
    static boolean cast(ServerPlayer p, Spell spell) {
        ServerLevel level = (ServerLevel) p.level();
        com.mzcheckpoint.port.PortSounds.play(p, switch (spell) {
            case SHAMAK -> "shamak_use";
            case EL_SHAMAK, OL_SHAMAK -> "el_shamak_use";
            case UL_SHAMAK, AL_KARUM -> "blackhole_summon";
            case AL_SHAMAK -> "al_shamak_use";
            case MINYA -> "minya_summon";
            case EL_MINYA -> "minya_shoot";
            case UL_MINYA -> "minya_explode";
            case EMM, EMT -> "emm_activate";
            case DOOR_CROSSING -> "door_crossing_open";
            case MURAK, VITA, EL_VITA, TELEPORTATION -> "material_freeze_air";
        });
        return switch (spell) {
            case SHAMAK -> fog(p, spell, 16, 200, false);
            case EL_SHAMAK -> fog(p, spell, 10, 160, true);
            case UL_SHAMAK -> blackHole(p, spell, 20, 12, 3, 3);
            case AL_KARUM -> blackHole(p, spell, 24, 24, 6, 6);
            case MINYA -> minya(p, spell);
            case EL_MINYA -> elMinya(p, spell);
            case UL_MINYA -> ulMinya(p, spell);
            case MURAK -> gravity(p, spell, -0.875, 0, 1200);
            case VITA -> gravity(p, spell, 0.5, 0.5, 1200);
            case EL_VITA -> gravity(p, spell, 1.0, 1.0, 600);
            case AL_SHAMAK -> banish(p);
            case OL_SHAMAK -> seal(p);
            case TELEPORTATION -> teleport(p);
            case DOOR_CROSSING -> ARMED_DOOR.add(p.getUUID()) || true;
            case EMM -> ward(p, spell, ParticleTypes.END_ROD, 1.2);
            case EMT -> ward(p, spell, ParticleTypes.ENCHANT, 8);
        };
    }

    /** Black smoke that steals sight; the strong one steals the rest of the senses too. */
    private static boolean fog(ServerPlayer p, Spell spell, double radius, int ticks, boolean deep) {
        ServerLevel level = (ServerLevel) p.level();
        Vec3 at = p.position();
        for (LivingEntity e : around(p, level, at, radius)) {
            effect(e, MobEffects.BLINDNESS, ticks, 0);
            if (deep) {
                effect(e, MobEffects.DARKNESS, ticks, 0);
                effect(e, MobEffects.SLOWNESS, ticks, 2);
                effect(e, MobEffects.WEAKNESS, ticks, 1);
            }
            if (e instanceof Mob m) m.setTarget(null);
        }
        add(p, spell, age -> {
            double r = radius * Math.min(1, age / 24.0);
            particles(level, ParticleTypes.LARGE_SMOKE, at.add(0, 1, 0), 60, r / 2);
            return age < 60;
        });
        return true;
    }

    private static boolean blackHole(ServerPlayer p, Spell spell, double range, double pull, double horizon, float damage) {
        ServerLevel level = (ServerLevel) p.level();
        Vec3 at = lookPoint(p, range).add(0, 1, 0);
        Fx.send(level, Fx.HOLE, at, -1, horizon, 120);
        add(p, spell, age -> {
            particles(level, ParticleTypes.SQUID_INK, at, 40, horizon / 3);
            particles(level, ParticleTypes.PORTAL, at, 30, pull / 4);
            for (LivingEntity e : around(p, level, at, pull)) {
                Vec3 to = at.subtract(e.position());
                if (to.length() <= horizon) {
                    if (age % 10 == 0) hurt(p, level, e, damage);
                }
                e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(to.normalize().scale(0.2)));
                e.hurtMarked = true;
            }
            int eaten = 0, r = (int) horizon;
            for (int i = 0; i < 24 && eaten < r * 2; i++) {
                BlockPos pos = BlockPos.containing(at.add(level.random.nextInt(2 * r + 1) - r,
                        level.random.nextInt(2 * r + 1) - r, level.random.nextInt(2 * r + 1) - r));
                if (breakable(level, pos) && level.mayInteract(p, pos)) {
                    level.destroyBlock(pos, false);
                    eaten++;
                }
            }
            return age < 120;
        });
        return true;
    }

    /** Three crystal stakes that arrive after a moment and leave the target stiff. */
    private static boolean minya(ServerPlayer p, Spell spell) {
        LivingEntity t = target(p, 24);
        if (t == null) return false;
        ServerLevel level = (ServerLevel) p.level();
        Fx.send(level, Fx.SPIKES, p.getEyePosition(), t.getId(), 1.2, 13);
        add(p, spell, age -> {
            if (!t.isAlive()) return false;
            particles(level, ParticleTypes.END_ROD, p.getEyePosition().lerp(t.getEyePosition(), Math.min(1, age / 13.0)), 6, 0.15);
            if (age < 13) return true;
            for (int i = 0; i < 3; i++) hurt(p, level, t, 6);
            effect(t, MobEffects.SLOWNESS, 40, 4);
            if (p.getRandom().nextInt(5) == 0) {       // the crystal shatters into those nearby
                for (LivingEntity e : around(p, level, t.position(), 5)) if (e != t) hurt(p, level, e, 1.5F);
                particles(level, ParticleTypes.CRIT, t.getEyePosition(), 30, 1);
            }
            return false;
        });
        return true;
    }

    /** Fifteen stakes in a chain; three in a second end in a burst. */
    private static boolean elMinya(ServerPlayer p, Spell spell) {
        LivingEntity t = target(p, 24);
        if (t == null) return false;
        ServerLevel level = (ServerLevel) p.level();
        add(p, spell, age -> {
            if (!t.isAlive()) return false;
            if (age % 4 != 0) return true;
            int n = age / 4;
            particles(level, ParticleTypes.END_ROD, t.position().add(0, 1, 0), 10, 0.8);
            if (n < 15) {
                Fx.send(level, Fx.SPIKES, p.getEyePosition(), t.getId(), 0.9, 4);
                hurt(p, level, t, 4);
                return true;
            }
            for (LivingEntity e : around(p, level, t.position(), 4)) hurt(p, level, e, 8);
            particles(level, ParticleTypes.EXPLOSION, t.position().add(0, 1, 0), 3, 1);
            return false;
        });
        return true;
    }

    /** A ring binds the target for three seconds and then closes. */
    private static boolean ulMinya(ServerPlayer p, Spell spell) {
        LivingEntity t = target(p, 24);
        if (t == null) return false;
        ServerLevel level = (ServerLevel) p.level();
        Vec3 at = t.position();
        Fx.send(level, Fx.RING, at.add(0, t.getBbHeight() / 2, 0), -1, 2.2 + t.getBbWidth(), 60);
        add(p, spell, age -> {
            if (!t.isAlive()) return false;
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8 + age * 0.15, r = 2.2 * (1 - age / 90.0) + t.getBbWidth();
                particles(level, ParticleTypes.END_ROD, at.add(Math.cos(a) * r, t.getBbHeight() / 2, Math.sin(a) * r), 1, 0);
            }
            t.setDeltaMovement(Vec3.ZERO);
            t.teleportTo(at.x, at.y, at.z);
            if (age < 60) return true;
            hurt(p, level, t, 40);
            return false;
        });
        return true;
    }

    /**
     * Changes the weight of what is looked at, or of the caster when nothing is. On oneself it lasts as long as
     * 25 mana a second can be paid; Murak allows floating, the Vita spells make falls hurt and El Vita smashes.
     */
    private static boolean gravity(ServerPlayer p, Spell spell, double weight, double fall, int ticks) {
        LivingEntity looked = target(p, 24);
        LivingEntity t = looked == null ? p : looked;
        boolean self = t == p;
        ServerLevel level = (ServerLevel) p.level();
        modify(t, Attributes.GRAVITY, GRAVITY, weight, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modify(t, Attributes.FALL_DAMAGE_MULTIPLIER, FALL, fall, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        add(p, spell, new Lasting() {
            double height;

            @Override
            public boolean tick(int age) {
                if (!t.isAlive() || !p.isAlive()) return false;
                if (age % 10 == 0) particles(level, weight < 0 ? ParticleTypes.CLOUD : ParticleTypes.WITCH, t.position(), 3, 0.3);
                if (weight < 0) t.resetFallDistance();
                if (spell == Spell.EL_VITA) {
                    if (t.onGround()) {
                        if (height >= 5) smash(p, level, t, height);
                        height = 0;
                    } else height = Math.max(height, t.fallDistance);
                }
                if (self) return age % 20 != 0 || age == 0 || MagicService.pay(p, 25);
                return age < ticks;
            }

            @Override
            public void end() {
                modify(t, Attributes.GRAVITY, GRAVITY, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                modify(t, Attributes.FALL_DAMAGE_MULTIPLIER, FALL, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            }
        });
        return true;
    }

    private static void smash(ServerPlayer p, ServerLevel level, LivingEntity heavy, double height) {
        particles(level, ParticleTypes.EXPLOSION, heavy.position(), 4, 1.5);
        level.playSound(null, heavy.getX(), heavy.getY(), heavy.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8F, 0.7F);
        for (LivingEntity e : around(p, level, heavy.position(), 3.5)) {
            if (e == heavy) continue;
            hurt(p, level, e, (float) height);
            Vec3 away = e.position().subtract(heavy.position()).normalize().scale(0.7);
            e.push(away.x, 0.3, away.z);
            e.hurtMarked = true;
        }
        BlockPos feet = heavy.blockPosition().below();
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 0, 2)))
            if (pos.distSqr(feet) <= 6.25 && breakable(level, pos) && level.mayInteract(p, pos)) level.destroyBlock(pos.immutable(), false);
    }

    /** Al Shamak: the target stops existing for fifteen seconds. Bosses of the story are immune. */
    private static boolean banish(ServerPlayer p) {
        LivingEntity first = target(p, 7);
        if (first == null) return false;
        ServerLevel level = (ServerLevel) p.level();
        for (LivingEntity t : around(p, level, first.position(), 10)) {
            if (HELD.containsKey(t.getUUID())) continue;
            particles(level, ParticleTypes.PORTAL, t.position().add(0, 1, 0), 40, 0.5);
            HELD.put(t.getUUID(), new Held(t, true, 300));
            if (t instanceof Mob m) { m.setTarget(null); m.setNoAi(true); }
            t.setInvisible(true);
            t.setSilent(true);
        }
        return true;
    }

    /** Ol Shamak: a seal of 40 health around the target. */
    private static boolean seal(ServerPlayer p) {
        LivingEntity t = target(p, 24);
        if (t == null || HELD.containsKey(t.getUUID())) return false;
        HELD.put(t.getUUID(), new Held(t, false, 1200));
        Fx.send((ServerLevel) p.level(), Fx.SEAL, t.position(), t.getId(), Math.max(0.8, t.getBbWidth()), 1200);
        if (t instanceof Mob m) { m.setTarget(null); m.setNoAi(true); }
        return true;
    }

    /** To the looked-at spot, up to 64 blocks, paying 5 mana per block; a looked-at creature comes to the caster. */
    private static boolean teleport(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        LivingEntity t = target(p, 24);
        if (t != null && p.isShiftKeyDown()) {
            if (!MagicService.pay(p, (int) t.distanceTo(p) * 5)) return false;
            t.teleportTo(p.getX(), p.getY(), p.getZ());
            particles(level, ParticleTypes.PORTAL, p.position().add(0, 1, 0), 40, 0.5);
            return true;
        }
        Vec3 to = lookPoint(p, 64).subtract(p.getLookAngle().scale(0.6));
        AABB box = p.getBoundingBox().move(to.subtract(p.position()));
        if (!level.noCollision(p, box) || !MagicService.pay(p, (int) (to.distanceTo(p.position()) * 5))) return false;
        particles(level, ParticleTypes.PORTAL, p.position().add(0, 1, 0), 40, 0.5);
        p.teleportTo(to.x, to.y, to.z);
        p.resetFallDistance();
        particles(level, ParticleTypes.PORTAL, to.add(0, 1, 0), 40, 0.5);
        return true;
    }

    /** To exact coordinates. Refuses protected places, solid destinations and what the mana cannot reach. */
    static boolean travel(ServerPlayer p, Vec3 to) {
        ServerLevel level = (ServerLevel) p.level();
        if (com.mzcheckpoint.map.MapZones.contains((int) Math.floor(to.x), (int) Math.floor(to.z), 0)
                || com.mzcheckpoint.map.MapZones.contains(p.getBlockX(), p.getBlockZ(), 0)) return false;
        if (to.y < level.getMinY() || to.y > level.getMaxY() || to.distanceTo(p.position()) > 1000) return false;
        level.getChunk(BlockPos.containing(to));
        AABB box = p.getBoundingBox().move(to.subtract(p.position()));
        if (!level.noCollision(p, box) || !MagicService.pay(p, (int) (to.distanceTo(p.position()) * 5))) return false;
        particles(level, ParticleTypes.PORTAL, p.position().add(0, 1, 0), 40, 0.5);
        p.teleportTo(to.x, to.y, to.z);
        p.resetFallDistance();
        particles(level, ParticleTypes.PORTAL, to.add(0, 1, 0), 40, 0.5);
        return true;
    }

    /** E.M.M. (nothing hurts the caster) and E.M.T. (no magic around), kept up with 50 mana a second. */
    private static boolean ward(ServerPlayer p, Spell spell, ParticleOptions particle, double spread) {
        add(p, spell, age -> {
            if (!p.isAlive()) return false;
            if (age % 5 == 0) particles((ServerLevel) p.level(), particle, p.position().add(0, 1, 0), 12, spread);
            if (age % 20 == 0) Fx.send((ServerLevel) p.level(), Fx.WARD, p.position(), p.getId(), 0.9, 22);
            return age % 20 != 0 || age == 0 || MagicService.pay(p, 50);
        });
        return true;
    }

    // ------------------------------------------------------------------ Door Crossing

    /** The caster's private room: built in the empty pocket dimension, one per player. */
    private static void enter(ServerPlayer p) {
        ServerLevel pocket = p.level().getServer().getLevel(POCKET);
        if (pocket == null) return;
        int x = Math.floorMod(p.getUUID().hashCode(), 4096) * 64, y = 64;
        BlockPos base = new BlockPos(x, y, 0);
        if (pocket.getBlockState(base.offset(8, 0, 8)).isAir()) build(pocket, base);
        ORIGINS.put(p.getUUID(), new Origin(p.level().dimension(), p.position(), p.getYRot()));
        p.teleportTo(pocket, x + 8.5, y + 1, 3.5, Set.of(), 0.0F, 0.0F, true);
    }

    private static void build(ServerLevel l, BlockPos base) {
        for (int dx = 0; dx <= 16; dx++)
            for (int dy = 0; dy <= 7; dy++)
                for (int dz = 0; dz <= 16; dz++) {
                    boolean wall = dx == 0 || dx == 16 || dz == 0 || dz == 16;
                    BlockState s = dy == 0 ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                            : dy == 7 ? Blocks.SPRUCE_PLANKS.defaultBlockState()
                            : wall ? Blocks.BOOKSHELF.defaultBlockState() : null;
                    if (s != null) l.setBlock(base.offset(dx, dy, dz), s, 3);
                }
        for (int dx = 4; dx <= 12; dx += 4)
            for (int dz = 4; dz <= 12; dz += 4) l.setBlock(base.offset(dx, 7, dz), Blocks.GLOWSTONE.defaultBlockState(), 3);
        l.setBlock(base.offset(8, 1, 1), Blocks.DARK_OAK_DOOR.defaultBlockState(), 2);
        l.setBlock(base.offset(8, 2, 1), Blocks.DARK_OAK_DOOR.defaultBlockState()
                .setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
    }

    /** Through the door again: back where the traveller came from (or the world spawn after a restart). */
    private static void leave(ServerPlayer p) {
        com.mzcheckpoint.port.PortSounds.play(p, "door_crossing_exit");
        MinecraftServer server = p.level().getServer();
        Origin o = ORIGINS.remove(p.getUUID());
        ServerLevel to = o == null ? null : server.getLevel(o.dim());
        if (to != null) {
            p.teleportTo(to, o.at().x, o.at().y, o.at().z, Set.of(), o.yaw(), 0.0F, true);
            return;
        }
        BlockPos spawn = server.overworld().getLevelData().getRespawnData().pos();
        p.teleportTo(server.overworld(), spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, Set.of(), p.getYRot(), 0.0F, true);
    }
}
