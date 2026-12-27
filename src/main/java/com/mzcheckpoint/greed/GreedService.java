package com.mzcheckpoint.greed;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.map.RezeroMap;
import com.mzcheckpoint.power.PowerService;
import com.mzcheckpoint.power.PowerState;
import com.mzcheckpoint.sin.Sins;
import java.util.*;
import java.util.function.Predicate;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Greed's authority: rolls one of its three forms, registers their abilities and joins Return by Death. */
public class GreedService implements ModInitializer {
    public static final String HEART = "greed.lions_heart", KING = "greed.little_king", PHASE = "greed.material_phase",
            FREEZE = "greed.object_freeze", MARK = "greed.cor_leonis", BASE_SHIFT = "greed.base_shift",
            SECOND_SHIFT = "greed.second_shift", BOOK = "greed.book", OVERLOAD = "greed.mental_overload",
            DANGER = "greed.vision_of_danger", LIFE = "greed.vision_of_life";
    private static final String[][] KITS = {
            {HEART, KING, PHASE, FREEZE}, {MARK, BASE_SHIFT, SECOND_SHIFT}, {BOOK, OVERLOAD, DANGER, LIFE}};
    private static final String[] VARIANTS = {"lionsheart", "corleonis", "echidna"};
    private static AttachmentType<Integer> VARIANT;

    private record Memory(List<UUID> hearts, List<String> allies) {}

    @Override
    public void onInitialize() {
        VARIANT = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("mzcheckpoint", "greed_variant"),
                b -> b.persistent(Codec.INT).copyOnDeath());
        ability(HEART, 0, LionsHeart::toggle);
        ability(KING, 200, LionsHeart::littleKing);
        ability(PHASE, 100, LionsHeart::phase);
        ability(FREEZE, 100, LionsHeart::freeze);
        ability(MARK, 100, CorLeonis::mark);
        ability(BASE_SHIFT, 0, p -> CorLeonis.shift(p, CorLeonis.BASE));
        ability(SECOND_SHIFT, 0, p -> CorLeonis.shift(p, CorLeonis.SECOND));
        ability(BOOK, 100, Echidna::book);
        ability(OVERLOAD, 400, Echidna::overload);
        ability(DANGER, 300, p -> Echidna.vision(p, true));
        ability(LIFE, 300, p -> Echidna.vision(p, false));
        Sins.register("greed", p -> grant(p, -1), GreedService::isGreed);

        Rewind.PLAYER_STATE.register("greed", p -> new Memory(LionsHeart.hearts(p), List.copyOf(CorLeonis.ids(p))), (p, snap) -> {
            Memory m = (Memory) snap;
            LionsHeart.end(p, false);
            LionsHeart.setHearts(p, m.hearts());
            CorLeonis.setIds(p, m.allies());
            CorLeonis.stop(p);
            Echidna.stop(p);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
            Commands.literal("zerocodicia").requires(RezeroMap::admin)
                .then(Commands.argument("forma", StringArgumentType.word())
                    .suggests((c, b) -> { for (String v : VARIANTS) b.suggest(v); return b.buildFuture(); })
                    .executes(c -> {
                        int v = Arrays.asList(VARIANTS).indexOf(StringArgumentType.getString(c, "forma"));
                        if (v < 0) return 0;
                        grant(c.getSource().getPlayerOrException(), v);
                        return 1;
                    }))));
    }

    private static void ability(String id, int cooldown, Predicate<ServerPlayer> action) {
        PowerService.ABILITIES.register(id, cooldown, action);
    }

    public static boolean isGreed(ServerPlayer p) {
        for (String[] kit : KITS) for (String id : kit) if (PowerService.has(p, id)) return true;
        return false;
    }

    static boolean isEchidna(ServerPlayer p) { return PowerService.has(p, BOOK); }

    /** Gives one form ({@code -1}: the one this player was born with). */
    public static void grant(ServerPlayer p, int variant) {
        if (variant < 0) {
            Integer known = p.getAttached(VARIANT);
            variant = known != null ? known : GreedRules.variant(p.getRandom().nextInt(100));
        }
        p.setAttached(VARIANT, variant);
        PowerState s = PowerService.state(p);
        LionsHeart.end(p, false);
        CorLeonis.stop(p);
        Echidna.stop(p);
        for (String[] kit : KITS) for (String id : kit) s.revoke(id);
        int slot = 0;
        for (String id : KITS[variant]) {
            s.grant(id);
            while (slot < PowerState.SLOTS && !s.slot(slot).isEmpty()) slot++;
            if (slot < PowerState.SLOTS) s.assign(slot, id);
        }
        PowerService.sync(p);
    }

    static void cooldown(ServerPlayer p, String id, int ticks) {
        if (p.isCreative()) return;
        PowerService.state(p).setCooldown(id, ticks);
        PowerService.sync(p);
    }

    /** First living thing under the crosshair, not behind a wall. */
    static LivingEntity lookedAt(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        LivingEntity best = null;
        double bestDist = range * range;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1),
                e -> e != p && e.isAlive() && !e.isSpectator() && p.hasLineOfSight(e))) {
            Optional<Vec3> clip = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (clip.isEmpty() || clip.get().distanceToSqr(eye) >= bestDist) continue;
            best = e;
            bestDist = clip.get().distanceToSqr(eye);
        }
        return best;
    }
}
