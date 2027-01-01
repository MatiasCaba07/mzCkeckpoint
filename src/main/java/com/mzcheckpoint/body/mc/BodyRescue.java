package com.mzcheckpoint.body.mc;

import com.mzcheckpoint.body.BodyBalance;
import com.mzcheckpoint.body.BodyEvent;
import com.mzcheckpoint.body.BodyState;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Rescate y ejecución de un jugador derribado (First Aid, adaptado a Return by Death). Quien rescata se agacha junto al derribado con una venda, una curita,
 * un inyector de adrenalina (rescate de 8 s) o el desfibrilador (3 s, más vida y absorción) en la mano principal; quien ejecuta se agacha y le pega con una espada
 * o un hacha (5 s). La acción se interrumpe si el actor deja de agacharse, cambia de objeto, se aleja del alcance o el derribado cambia de estado.
 * Al terminar un rescate, el derribado vuelve en sí con efectos de despertar; al terminar una ejecución, muere de verdad (y Return by Death sigue como siempre).
 * UNVERIFIED APIs (1.21.11): UseEntityCallback / AttackEntityCallback signatures, ItemTags.SWORDS / AXES, ServerPlayer#isShiftKeyDown.
 */
final class BodyRescue {
    private BodyRescue() {}

    private enum Act { RESCUE, DEFIBRILLATE, EXECUTE }

    private static final class Channel {
        final UUID target; final Act act; final Item item; final int need; int ticks;
        Channel(UUID target, Act act, Item item, int need) { this.target = target; this.act = act; this.item = item; this.need = need; }
    }

    private static final Map<UUID, Channel> CHANNELS = new HashMap<>();

    static void init() {
        UseEntityCallback.EVENT.register((pl, w, hand, ent, hit) -> {
            if (w.isClientSide() || hand != InteractionHand.MAIN_HAND || !(pl instanceof ServerPlayer actor) || !(ent instanceof ServerPlayer target)) return InteractionResult.PASS;
            if (actor == target || !BodyService.isDowned(target) || BodyService.isDowned(actor) || !actor.isShiftKeyDown()) return InteractionResult.PASS;
            Item it = actor.getMainHandItem().getItem();
            Act act = null;
            if (it == BodyItems.DEFIBRILLATOR) act = Act.DEFIBRILLATE;
            else if (it == BodyItems.BANDAGE || it == BodyItems.PLASTER || it == BodyItems.ADRENALINE) act = Act.RESCUE;
            if (act == null) return InteractionResult.PASS;
            start(actor, target, act, it);
            return InteractionResult.SUCCESS;
        });
        AttackEntityCallback.EVENT.register((pl, w, hand, ent, hit) -> {
            if (w.isClientSide() || !(pl instanceof ServerPlayer actor) || !(ent instanceof ServerPlayer target)) return InteractionResult.PASS;
            if (actor == target || !BodyService.isDowned(target) || BodyService.isDowned(actor) || !actor.isShiftKeyDown()) return InteractionResult.PASS;
            ItemStack st = actor.getMainHandItem();
            if (!(st.is(ItemTags.SWORDS) || st.is(ItemTags.AXES))) return InteractionResult.PASS;
            Channel cur = CHANNELS.get(actor.getUUID());
            if (cur == null || !cur.target.equals(target.getUUID()) || cur.act != Act.EXECUTE) start(actor, target, Act.EXECUTE, st.getItem());
            return InteractionResult.FAIL;   // el golpe no hace daño: la ejecución se completa sola
        });
    }

    private static void start(ServerPlayer actor, ServerPlayer target, Act act, Item item) {
        BodyState s = BodyService.stateOf(target);
        if (s == null) return;
        BodyBalance b = s.balance();
        int need = act == Act.EXECUTE ? b.executionTicks() : act == Act.DEFIBRILLATE ? b.defibrillatorTicks() : b.rescueTicks();
        Channel cur = CHANNELS.get(actor.getUUID());
        if (cur != null && cur.target.equals(target.getUUID()) && cur.act == act) return;   // ya en marcha
        CHANNELS.put(actor.getUUID(), new Channel(target.getUUID(), act, item, need));
    }

    static void forget(ServerPlayer p) { CHANNELS.remove(p.getUUID()); }

    static void tick(MinecraftServer server) {
        if (CHANNELS.isEmpty()) return;
        for (var it = CHANNELS.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Channel c = e.getValue();
            ServerPlayer actor = server.getPlayerList().getPlayer(e.getKey());
            ServerPlayer target = server.getPlayerList().getPlayer(c.target);
            boolean ok = actor != null && target != null && actor.isAlive() && target.isAlive() && actor.isShiftKeyDown() && !BodyService.isDowned(actor)
                && BodyService.isDowned(target) && actor.getMainHandItem().getItem() == c.item && actor.level() == target.level();
            BodyState ts = target == null ? null : BodyService.stateOf(target);
            if (ok) ok = ts != null && actor.distanceTo(target) <= ts.balance().rescueRange() + 0.5;
            if (!ok) {
                if (actor != null) actor.displayClientMessage(Component.translatable("mzcheckpoint.derribo.cancelado"), true);
                it.remove();
                continue;
            }
            c.ticks++;
            if (c.ticks % 5 == 0 && c.ticks < c.need) {
                int pct = c.ticks * 100 / c.need;
                actor.displayClientMessage(Component.translatable(c.act == Act.EXECUTE ? "mzcheckpoint.derribo.ejecutando" : "mzcheckpoint.derribo.rescatando", pct), true);
            }
            if (c.ticks >= c.need) {
                it.remove();
                finish(actor, target, ts, c);
            }
        }
    }

    private static void finish(ServerPlayer actor, ServerPlayer target, BodyState ts, Channel c) {
        BodyBalance b = ts.balance();
        if (!ts.isDowned()) {   // inconsciente (Enhanced): no hay derribo propio
            if (c.act == Act.EXECUTE) { BodyService.killByBlood(target); return; }
            BodyTrauma.wake(target);
            if (c.act == Act.DEFIBRILLATE) { target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1, false, true, true)); actor.level().playSound(null, target, BodyEffects.DEFIBRILLATOR, SoundSource.PLAYERS, 1.0F, 1.0F); }
            if (!actor.getAbilities().instabuild) {
                ItemStack st = actor.getMainHandItem();
                if (st.isDamageableItem()) { int next = st.getDamageValue() + 1; if (next >= st.getMaxDamage()) st.shrink(1); else st.setDamageValue(next); } else st.shrink(1);
            }
            target.sendSystemMessage(Component.translatable("mzcheckpoint.derribo.rescatado"));
            actor.displayClientMessage(Component.translatable("mzcheckpoint.derribo.rescate_ok", target.getName()), true);
            BodyService.afterExternalChange(target, List.of());
            return;
        }
        if (c.act == Act.EXECUTE) {
            List<BodyEvent> ev = ts.finish(BodyEvent.Cause.EXECUTED);
            target.sendSystemMessage(Component.translatable("mzcheckpoint.derribo.ejecutado"));
            BodyService.afterExternalChange(target, ev);
            return;
        }
        boolean defib = c.act == Act.DEFIBRILLATE;
        if (!ts.rescue(defib ? b.defibrillatorHealFraction() : b.rescueHealFraction())) return;
        boolean fast = defib || c.item == BodyItems.ADRENALINE;
        int wake = (int) Math.round(b.rescueWakeSeconds() * 20 * (fast ? 0.4 : 1.0));
        if (wake > 0) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, wake, 0, false, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, wake, 2, false, false, false));
        }
        if (defib) target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1, false, true, true));
        if (defib) actor.level().playSound(null, target, BodyEffects.DEFIBRILLATOR, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (!actor.getAbilities().instabuild) {
            ItemStack st = actor.getMainHandItem();
            if (st.isDamageableItem()) {
                int next = st.getDamageValue() + 1;
                if (next >= st.getMaxDamage()) st.shrink(1); else st.setDamageValue(next);
            } else st.shrink(1);
        }
        target.sendSystemMessage(Component.translatable("mzcheckpoint.derribo.rescatado"));
        actor.displayClientMessage(Component.translatable("mzcheckpoint.derribo.rescate_ok", target.getName()), true);
        BodyService.afterExternalChange(target, List.of());
    }
}
