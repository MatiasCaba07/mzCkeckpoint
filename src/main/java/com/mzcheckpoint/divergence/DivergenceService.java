package com.mzcheckpoint.divergence;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.Command;
import com.mzcheckpoint.memory.CycleRecord;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryBook.DecisionKind;
import com.mzcheckpoint.memory.MemoryBook.DecisionResult;
import com.mzcheckpoint.memory.MemoryKeys;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.memory.MemoryType;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;

/**
 * Stage 4 (server side): divergence points. What the player does decides the outcome of the cycle, and doing
 * something different from the previous cycle triggers the alternative outcome. Decisions live in the player's
 * MemoryBook (one per point per cycle). Independent of the checkpoint system: every entry point is guarded.
 */
public final class DivergenceService implements ModInitializer {

    private static final int ECHO_CHECK_TICKS = 20;
    private static final int ECHO_CUE_TICKS = 40;
    private static final int HINT_TICKS = 100;

    /** Cycle in which the villager hint was already shown, per player. */
    private final Map<UUID, Integer> villagerHinted = new HashMap<>();

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(s -> villagerHinted.clear());
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> villagerHinted.clear());
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> villagerHinted.remove(h.getPlayer().getUUID()));

        // villager_gift and wild_animal (nurture)
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            try {
                if (world instanceof ServerLevel && player instanceof ServerPlayer sp) {
                    InteractionResult r = onUseEntity(sp, entity, sp.getItemInHand(hand));
                    if (r != null) return r;
                }
            } catch (Throwable t) {
                System.out.println("[mzcheckpoint] divergencia: error: " + t);
            }
            return InteractionResult.PASS;
        });

        // wild_animal (hunt)
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            try {
                if (entity instanceof Animal && source.getEntity() instanceof ServerPlayer p) {
                    MemoryBook b = MemoryService.bookOf(p.getUUID());
                    if (b != null) decide(p, b, DivergenceRules.ANIMAL, DivergenceRules.HUNT);
                }
            } catch (Throwable t) {
                System.out.println("[mzcheckpoint] divergencia: error: " + t);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            try { onTick(server); } catch (Throwable t) { System.out.println("[mzcheckpoint] divergencia: error: " + t); }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zerodivergence").then(Commands.literal("status").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                MemoryBook b = MemoryService.bookOf(p.getUUID());
                if (b == null) return 0;
                StringBuilder sb = new StringBuilder("Divergencias: " + b.divergences() + " | Decisiones recientes:");
                int shown = 0;
                java.util.ArrayList<MemoryBook.Decision> all = new java.util.ArrayList<>(b.decisions());
                for (int i = all.size() - 1; i >= 0 && shown < 8; i--, shown++) {
                    MemoryBook.Decision d = all.get(i);
                    sb.append("\n  ciclo ").append(d.cycle).append(": ").append(d.point).append(" -> ").append(d.option).append(" (").append(d.kind).append(")");
                }
                if (shown == 0) sb.append(" ninguna");
                String msg = sb.toString();
                ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                return Command.SINGLE_SUCCESS;
            }))));
    }

    // ------------------------------------------------------------------ decisions from actions

    private InteractionResult onUseEntity(ServerPlayer p, net.minecraft.world.entity.Entity target, ItemStack held) {
        MemoryBook b = MemoryService.bookOf(p.getUUID());
        if (b == null || b.current() == null) return null;

        if (target.getType() == EntityType.VILLAGER && !b.decidedThisCycle(DivergenceRules.VILLAGER)) {
            if (held.has(DataComponents.FOOD)) {
                if (!p.isCreative()) held.shrink(1);   // the gift is really given
                decide(p, b, DivergenceRules.VILLAGER, DivergenceRules.KIND);
                return InteractionResult.SUCCESS;       // no trade window for this gesture
            }
            if (held.is(ItemTags.SWORDS) || held.is(ItemTags.AXES)) {
                decide(p, b, DivergenceRules.VILLAGER, DivergenceRules.THREAT);
                return InteractionResult.FAIL;
            }
        }
        if (target instanceof Animal animal && !b.decidedThisCycle(DivergenceRules.ANIMAL) && animal.isFood(held)) {
            decide(p, b, DivergenceRules.ANIMAL, DivergenceRules.NURTURE);   // vanilla feeding still happens
        }
        return null;
    }

    /** Called by MemoryService just BEFORE the cycle is closed by a death. */
    public static void beforeDeath(ServerPlayer p, MemoryBook b) {
        CycleRecord cur = b.current();
        CycleRecord prev = b.previousDeath();
        if (cur == null || prev == null || b.decidedThisCycle(DivergenceRules.ECHO)) return;
        if (System.currentTimeMillis() - cur.startMs < DivergenceRules.AVOID_MIN_LIFE_MS) return;
        if (!echoArmed(p, cur, prev)) return;
        b.decide(DivergenceRules.ECHO, DivergenceRules.AVOID, "Lo evitaste");   // silent: nothing happens
    }

    private static boolean echoArmed(ServerPlayer p, CycleRecord cur, CycleRecord prev) {
        String dim = MemoryKeys.cleanId(p.level().dimension().toString());
        return DivergenceRules.echoArmed(dim, cur.startX, cur.startZ, prev.endDim, prev.endX, prev.endZ);
    }

    private void decide(ServerPlayer p, MemoryBook b, String point, String option) {
        DivergenceRules.Option opt = DivergenceRules.option(point, option);
        if (opt == null) return;
        DecisionResult r = b.decide(point, option, opt.label());
        if (r == null) return;
        DivergenceRules.Outcome o = DivergenceRules.outcome(point, option, r.kind());
        ServerLevel lv = (ServerLevel) p.level();

        if (o.scentDelta() != 0) b.addScent(o.scentDelta());
        if (o.heroTicks() > 0) p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, o.heroTicks(), 0, false, true));
        if (o.glowTicks() > 0) {
            for (Monster m : lv.getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(24.0))) {
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, o.glowTicks(), 0, false, false));
            }
        }
        if (!o.message().isEmpty()) p.displayClientMessage(Component.literal(o.message()), true);

        if (r.kind() == DecisionKind.CHANGED) {
            lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 24, 0.5, 0.8, 0.5, 0.05);
        } else if (point.equals(DivergenceRules.VILLAGER)) {
            lv.sendParticles(option.equals(DivergenceRules.KIND) ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.ANGRY_VILLAGER,
                p.getX(), p.getY() + 1.5, p.getZ(), 8, 0.5, 0.5, 0.5, 0.0);
        }

        // knowing both fates of a point unlocks a secret memory (once)
        DivergenceRules.Point pt = DivergenceRules.point(point);
        if (pt != null) {
            boolean all = true;
            for (DivergenceRules.Option x : pt.options()) if (!b.hasFlag("path:" + point + ":" + x.id())) all = false;
            if (all && b.learn(MemoryType.EVENT, "secret:both:" + point, "Conoces ambos destinos: " + pt.label(),
                    "", 0, 0, 0, false)) {
                p.displayClientMessage(Component.literal("Has visto los dos destinos: " + pt.label() + "."), true);
            }
        }
        System.out.println("[mzcheckpoint] divergencia: " + point + " -> " + option + " (" + r.kind() + ")");
    }

    // ------------------------------------------------------------------ tick: death echo + villager hint

    private void onTick(MinecraftServer server) {
        int now = server.getTickCount();
        boolean check = now % ECHO_CHECK_TICKS == 0, cue = now % ECHO_CUE_TICKS == 0, hint = now % HINT_TICKS == 0;
        if (!check && !cue && !hint) return;

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            MemoryBook b = MemoryService.bookOf(p.getUUID());
            CycleRecord cur = b == null ? null : b.current();
            if (cur == null || p.getHealth() <= 0.0F || p.isSpectator()) continue;

            if (check || cue) {
                CycleRecord prev = b.previousDeath();
                if (prev != null && !b.decidedThisCycle(DivergenceRules.ECHO) && echoArmed(p, cur, prev)) {
                    if (check && DivergenceRules.echoReached(p.getX(), p.getY(), p.getZ(), prev.endX, prev.endY, prev.endZ)) {
                        decide(p, b, DivergenceRules.ECHO, DivergenceRules.FACE);
                    } else if (cue) {
                        double dx = p.getX() - prev.endX, dz = p.getZ() - prev.endZ;
                        if (dx * dx + dz * dz <= 48.0 * 48.0) {
                            // a faint column of souls where the last cycle ended: a cue, not a marker
                            ((ServerLevel) p.level()).sendParticles(ParticleTypes.SCULK_SOUL,
                                prev.endX + 0.5, prev.endY + 0.3, prev.endZ + 0.5, 4, 0.2, 0.6, 0.2, 0.01);
                        }
                    }
                }
            }

            if (hint && villagerHinted.getOrDefault(p.getUUID(), -1) != cur.id) {
                String last = b.previousOption(DivergenceRules.VILLAGER);
                if (last != null && !b.decidedThisCycle(DivergenceRules.VILLAGER)) {
                    ServerLevel lv = (ServerLevel) p.level();
                    boolean near = !lv.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(8.0),
                        m -> m.getType() == EntityType.VILLAGER).isEmpty();
                    if (near) {
                        villagerHinted.put(p.getUUID(), cur.id);
                        p.displayClientMessage(Component.literal(last.equals(DivergenceRules.KIND)
                            ? "Recuerdas que estos aldeanos te trataron bien."
                            : "Recuerdas el miedo en sus ojos."), true);
                    }
                }
            }
        }
    }
}
