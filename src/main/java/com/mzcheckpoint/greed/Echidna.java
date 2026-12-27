package com.mzcheckpoint.greed;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * The book of Greed's knowledge authority: Memories of the World. It only adds abilities to a player; Echidna
 * herself and her Garden stay as they are. Behaviour adapted from hahueuh 2.6.3 by NoiiLive, used with permission.
 */
public class Echidna implements ModInitializer {
    public static Item BOOK;
    private static final Set<UUID> DANGER = new HashSet<>(), LIFE = new HashSet<>();
    private static final Map<UUID, Integer> STRAIN = new HashMap<>();

    @Override
    public void onInitialize() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("mzcheckpoint", "memories_of_the_world"));
        BOOK = Registry.register(BuiltInRegistries.ITEM, key,
                new Item(new Item.Properties().setId(key).stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

        // vision of information: show the book to a creature
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!player.getItemInHand(hand).is(BOOK) || !(entity instanceof LivingEntity target)) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            if (!GreedService.isEchidna(p)) return InteractionResult.PASS;
            p.sendSystemMessage(Component.translatable("message.mzcheckpoint.greed.information", target.getDisplayName(),
                    String.format("%.1f/%.1f", target.getHealth(), target.getMaxHealth()), target.getArmorValue()).withStyle(ChatFormatting.LIGHT_PURPLE));
            for (MobEffectInstance e : target.getActiveEffects())
                p.sendSystemMessage(Component.literal(" - ").append(Component.translatable(e.getDescriptionId()))
                        .append(" " + (e.getAmplifier() + 1)).withStyle(ChatFormatting.GRAY));
            return InteractionResult.SUCCESS;
        });
        ServerTickEvents.END_SERVER_TICK.register(Echidna::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { DANGER.clear(); LIFE.clear(); STRAIN.clear(); });
    }

    private static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.mzcheckpoint.greed." + key, args).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static boolean holding(LivingEntity e) { return e.getMainHandItem().is(BOOK) || e.getOffhandItem().is(BOOK); }

    static boolean book(ServerPlayer p) {
        boolean removed = false;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (!p.getInventory().getItem(i).is(BOOK)) continue;
            p.getInventory().setItem(i, ItemStack.EMPTY);
            removed = true;
        }
        if (!removed && !p.getInventory().add(new ItemStack(BOOK))) return false;
        say(p, removed ? "book_gone" : "book_here");
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.6F);
        return true;
    }

    static boolean overload(ServerPlayer p) {
        if (!holding(p)) { say(p, "needs_book"); return false; }
        LivingEntity target = GreedService.lookedAt(p, 16);
        if (target == null) { say(p, "no_target"); return false; }
        if (target instanceof ServerPlayer other && (GreedService.isEchidna(other) || !p.canHarmPlayer(other))) return false;
        madness(target, 300);
        com.mzcheckpoint.port.PortSounds.play(p, "mental_overload");
        if (target instanceof Mob mob) mob.setTarget(null);
        say(p, "overload", target.getDisplayName());
        p.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 0.6F);
        return true;
    }

    private static void madness(LivingEntity target, int ticks) {
        target.addEffect(new MobEffectInstance(MobEffects.NAUSEA, ticks, 0));
        target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, ticks, 0));
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 2));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1));
    }

    static boolean vision(ServerPlayer p, boolean danger) {
        Set<UUID> set = danger ? DANGER : LIFE;
        if (!set.remove(p.getUUID())) {
            if (!holding(p)) { say(p, "needs_book"); return false; }
            set.add(p.getUUID());
            com.mzcheckpoint.port.PortSounds.play(p, danger ? "vision_of_danger" : "vision_of_life");
            say(p, danger ? "danger_on" : "life_on");
        } else say(p, "vision_off");
        return true;
    }

    static void stop(ServerPlayer p) {
        DANGER.remove(p.getUUID());
        LIFE.remove(p.getUUID());
    }

    /** Only the reader sees what the book reveals. */
    private static void reveal(ServerPlayer p, LivingEntity e, ParticleOptions particle) {
        ((ServerLevel) p.level()).sendParticles(p, particle, true, true,
                e.getX(), e.getY() + e.getBbHeight() + 0.4, e.getZ(), 3, 0.1, 0.15, 0.1, 0);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            boolean echidna = GreedService.isEchidna(p);
            // reading what was not meant for you wears the mind down
            if (holding(p) && !echidna && !p.isCreative()) {
                int carried = STRAIN.merge(p.getUUID(), 10, Integer::sum);
                if (carried >= 200) madness(p, carried >= 1800 ? 200 : 60);
            } else STRAIN.remove(p.getUUID());
            if (!holding(p)) continue;
            if (DANGER.contains(p.getUUID()))
                for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48), m -> m.isAlive() && m.getTarget() == p))
                    reveal(p, m, ParticleTypes.ANGRY_VILLAGER);
            if (LIFE.contains(p.getUUID()))
                for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(64), e -> e != p && e.isAlive()))
                    reveal(p, e, ParticleTypes.END_ROD);
        }
    }
}
