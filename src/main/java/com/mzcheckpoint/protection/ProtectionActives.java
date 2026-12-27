package com.mzcheckpoint.protection;

import static com.mzcheckpoint.protection.Protection.*;

import com.mzcheckpoint.power.PowerService;
import com.mzcheckpoint.power.PowerState;
import java.util.*;
import java.util.function.Predicate;
import net.fabricmc.api.ModInitializer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The protections that are used on purpose, as abilities. */
public class ProtectionActives implements ModInitializer {
    private record Skill(Protection of, String id) {}

    private static final List<Skill> SKILLS = new ArrayList<>();

    @Override
    public void onInitialize() {
        skill(TELEPATHY, "telepathy", 60, ProtectionActives::telepathy);
        skill(DEATH_GOD, "open_wound", 100, p -> on(p, 32, ProtectionPassives::open));
        skill(DEATH_GOD, "close_wound", 60, p -> on(p, 32, ProtectionPassives::close));
        skill(JUDGEMENT, "judge", 100, p -> on(p, 16, t -> judge(p, t)));
        skill(AIR_DASHING, "air_dash", 20, p -> dash(p, 1.2));
        skill(WIND_RUNNING, "wind_dash", 60, p -> dash(p, 2.0));
        skill(VEGETATION, "revitalize", 200, ProtectionActives::revitalize);
        skill(DRAFTS, "detect_exit", 100, ProtectionActives::exit);
        skill(WIND_READING, "questioning", 6000, p -> on(p, 12, t -> judge(p, t)));
        skill(USURPATION, "usurp", 36000, p -> on(p, 16, t -> usurp(p, t)));
        skill(TRAINING, "impart", 24000, p -> on(p, 16, t -> teach(p, t)));
        skill(INSTRUCTION, "tutoring", 24000, p -> on(p, 16, t -> teach(p, t)));
        skill(OD_LAGNA, "request_protection", 24000, ProtectionActives::request);
        skill(OD_LAGNA, "remove_protection", 6000, ProtectionActives::discard);
    }

    private static void skill(Protection of, String name, int cooldown, Predicate<ServerPlayer> action) {
        String id = "protection." + of.name().toLowerCase(Locale.ROOT) + "." + name;
        SKILLS.add(new Skill(of, id));
        PowerService.ABILITIES.register(id, cooldown, p -> Protections.has(p, of) && action.test(p));
    }

    static void give(ServerPlayer p, PowerState s, Protection of) {
        for (Skill k : SKILLS) {
            if (k.of != of || !s.grant(k.id)) continue;
            for (int i = 0; i < PowerState.SLOTS; i++)
                if (s.slot(i).isEmpty()) { s.assign(i, k.id); break; }
        }
    }

    static void take(PowerState s, Protection of) {
        for (Skill k : SKILLS) if (k.of == of) s.revoke(k.id);
    }

    private static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.mzcheckpoint.protection." + key, args).withStyle(ChatFormatting.GOLD), true);
    }

    /** Runs {@code action} on the living thing under the crosshair. */
    private static boolean on(ServerPlayer p, double range, Predicate<LivingEntity> action) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        LivingEntity best = null;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1),
                e -> e != p && e.isAlive() && !e.isSpectator() && p.hasLineOfSight(e))) {
            if (e.getBoundingBox().inflate(0.3).clip(eye, end).isPresent() && (best == null || e.distanceToSqr(p) < best.distanceToSqr(p))) best = e;
        }
        if (best == null) { say(p, "no_target"); return false; }
        return action.test(best);
    }

    /** Sends what the hand holds (the name of a renamed item) to every player, or a call for help. */
    private static boolean telepathy(ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        Component message = held.isEmpty() ? Component.translatable("message.mzcheckpoint.protection.telepathy_help",
                p.blockPosition().getX(), p.blockPosition().getY(), p.blockPosition().getZ()) : held.getHoverName();
        for (ServerPlayer other : p.level().getServer().getPlayerList().getPlayers())
            other.sendSystemMessage(Component.literal("[").append(p.getDisplayName()).append("] ").append(message).withStyle(ChatFormatting.AQUA));
        return true;
    }

    /** Reads what protections somebody carries. */
    private static boolean judge(ServerPlayer p, LivingEntity t) {
        List<Protection> found = new ArrayList<>();
        for (Protection pr : Protection.values()) if (Protections.has(t, pr)) found.add(pr);
        p.sendSystemMessage(Component.translatable("message.mzcheckpoint.protection.judge", t.getDisplayName(), found.size()).withStyle(ChatFormatting.GOLD));
        for (Protection pr : found)
            p.sendSystemMessage(Component.literal("  ").append(Component.translatable("protection.mzcheckpoint." + pr.name().toLowerCase(Locale.ROOT))));
        return true;
    }

    private static boolean dash(ServerPlayer p, double strength) {
        Vec3 v = p.getLookAngle().scale(strength);
        p.setDeltaMovement(v);
        p.hurtMarked = true;
        p.resetFallDistance();
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, true, false));
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.5, p.getZ(), 20, 0.3, 0.3, 0.3, 0.05);
        return true;
    }

    private static boolean revitalize(ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(6)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.BLOCK
                && BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), p.level(), hit.getBlockPos());
    }

    /** A trail toward open sky: straight up when nothing blocks it, otherwise toward the nearest open column. */
    private static boolean exit(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        BlockPos from = p.blockPosition(), best = null;
        for (int dx = -64; dx <= 64; dx += 4)
            for (int dz = -64; dz <= 64; dz += 4) {
                BlockPos c = from.offset(dx, 0, dz);
                if (!level.isLoaded(c) || level.getHeight(Heightmap.Types.MOTION_BLOCKING, c.getX(), c.getZ()) > from.getY() + 1) continue;
                if (best == null || c.distSqr(from) < best.distSqr(from)) best = c;
            }
        if (best == null) { say(p, "no_exit"); return false; }
        Vec3 start = p.getEyePosition(), end = Vec3.atCenterOf(best).add(0, 1, 0);
        int steps = (int) Math.max(4, start.distanceTo(end));
        for (int i = 1; i <= steps; i++) {
            Vec3 at = start.lerp(end, i / (double) steps);
            level.sendParticles(p, ParticleTypes.END_ROD, true, true, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0);
        }
        return true;
    }

    private static boolean usurp(ServerPlayer p, LivingEntity t) {
        if (!(t instanceof ServerPlayer other)) return false;
        List<Protection> pool = new ArrayList<>();
        for (Protection pr : Protection.values())
            if (pr != USURPATION && Protections.has(other, pr) && !Protections.has(p, pr)) pool.add(pr);
        if (pool.isEmpty()) { say(p, "nothing"); return false; }
        Protection taken = pool.get(p.getRandom().nextInt(pool.size()));
        Protections.revoke(other, taken);
        Protections.grant(p, taken);
        say(other, "usurped");
        return true;
    }

    /** A lesson: the student gathers experience and learns faster for a while. */
    private static boolean teach(ServerPlayer p, LivingEntity t) {
        if (!(t instanceof ServerPlayer student)) return false;
        student.giveExperiencePoints(100);
        student.addEffect(new MobEffectInstance(MobEffects.LUCK, 12000, 0));
        say(student, "taught", p.getDisplayName());
        say(p, "taught_done", student.getDisplayName());
        return true;
    }

    private static boolean request(ServerPlayer p) {
        if (p.getRandom().nextBoolean()) { say(p, "refused"); return true; }     // a refusal still spends the cooldown
        return Protections.roll(p) != null;
    }

    private static boolean discard(ServerPlayer p) {
        List<Protection> pool = new ArrayList<>();
        for (Protection pr : Protection.values()) if (pr != OD_LAGNA && Protections.has(p, pr)) pool.add(pr);
        if (pool.isEmpty()) { say(p, "nothing"); return false; }
        Protections.revoke(p, pool.get(pool.size() - 1));
        say(p, "discarded");
        return true;
    }
}
