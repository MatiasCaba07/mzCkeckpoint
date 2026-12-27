package com.mzcheckpoint.greed;

import com.mzcheckpoint.magic.MagicService;
import com.mzcheckpoint.magic.Spell;
import com.mzcheckpoint.menu.MenuPackets;
import com.mzcheckpoint.menu.Menus;
import com.mzcheckpoint.power.PowerService;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * The rest of the Book of Wisdom: bound copies others can read, spells written down to be released later, and
 * efficient enchanting (choose the enchantment). Adapted from hahueuh 2.6.3 by NoiiLive, used with permission.
 */
public class Wisdom implements ModInitializer {
    public static Item COPY;
    private static final Map<UUID, Sight> SIGHTS = new HashMap<>();

    private static final class Sight { final boolean danger; int left = 600; Sight(boolean danger) { this.danger = danger; } }

    @Override
    public void onInitialize() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("mzcheckpoint", "wisdom_copy"));
        COPY = Registry.register(BuiltInRegistries.ITEM, key,
                new CopyItem(new Item.Properties().setId(key).stacksTo(1).rarity(Rarity.RARE)));
        Menus.register("wisdom", (p, tab) -> menu(p), (p, action, inputs) -> act(p, action));
        ServerTickEvents.END_SERVER_TICK.register(Wisdom::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> SIGHTS.clear());
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static final class CopyItem extends Item {
        CopyItem(Properties properties) { super(properties); }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer p) read(p, player.getItemInHand(hand));
            return InteractionResult.SUCCESS;
        }
    }

    private static String bound(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getStringOr("Bound", "");
    }

    private static void read(ServerPlayer p, ItemStack stack) {
        String bound = bound(stack);
        if (p.getCooldowns().isOnCooldown(stack)) return;
        if (bound.equals("danger") || bound.equals("life")) {
            SIGHTS.put(p.getUUID(), new Sight(bound.equals("danger")));
            say(p, bound.equals("danger") ? "Visión del peligro, 30 segundos." : "Visión de la vida, 30 segundos.");
        } else if (bound.equals("info")) {
            LivingEntity target = GreedService.lookedAt(p, 16);
            if (target == null) { say(p, "Mira a una criatura."); return; }
            p.sendSystemMessage(Component.translatable("message.mzcheckpoint.greed.information", target.getDisplayName(),
                    String.format("%.1f/%.1f", target.getHealth(), target.getMaxHealth()), target.getArmorValue())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (bound.startsWith("spell:")) {
            Spell spell = Spell.byName(bound.substring(6));
            if (spell == null || !MagicService.castStored(p, spell)) { say(p, "La página no responde."); return; }
            stack.shrink(1);
            return;
        } else {
            say(p, "Las páginas están en blanco.");
            return;
        }
        p.getCooldowns().addCooldown(stack, 1200);
    }

    private static boolean reader(ServerPlayer p) {
        return PowerService.has(p, GreedService.BOOK)
                && (p.getMainHandItem().is(Echidna.BOOK) || p.getOffhandItem().is(Echidna.BOOK));
    }

    /** The item being enchanted is whatever is in the hand that does not hold the book. */
    private static ItemStack other(ServerPlayer p) {
        return p.getMainHandItem().is(Echidna.BOOK) ? p.getOffhandItem() : p.getMainHandItem();
    }

    private static int slotOf(ServerPlayer p, Item item) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(item)) return i;
        return -1;
    }

    private static int count(ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(item)) n += p.getInventory().getItem(i).getCount();
        return n;
    }

    private static boolean tableNearby(ServerPlayer p) {
        for (var pos : net.minecraft.core.BlockPos.betweenClosed(p.blockPosition().offset(-6, -3, -6), p.blockPosition().offset(6, 3, 6)))
            if (p.level().getBlockState(pos).is(Blocks.ENCHANTING_TABLE)) return true;
        return false;
    }

    private static List<Holder.Reference<Enchantment>> options(ServerPlayer p, ItemStack item) {
        if (item.isEmpty()) return List.of();
        var present = EnchantmentHelper.getEnchantmentsForCrafting(item).keySet();
        return p.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .filter(e -> e.is(EnchantmentTags.IN_ENCHANTING_TABLE) && e.value().canEnchant(item)
                        && EnchantmentHelper.isEnchantmentCompatible(present, e))
                .toList();
    }

    private static int enchantLevel(ServerPlayer p, Enchantment e) {
        return Math.max(1, Math.min(e.getMaxLevel(), 1 + p.experienceLevel / 10));
    }

    private static MenuPackets.Page menu(ServerPlayer p) {
        if (!PowerService.has(p, GreedService.BOOK)) return null;
        List<MenuPackets.Row> rows = new ArrayList<>();
        if (!reader(p)) {
            rows.add(Menus.row("Sostén las Memorias del Mundo y pulsa Actualizar.", Menus.btn("Actualizar", "refresh")));
        } else {
            rows.add(Menus.row("Copia ligada (gasta 1 libro):", Menus.btn("Peligro", "copy:danger"),
                    Menus.btn("Vida", "copy:life"), Menus.btn("Información", "copy:info")));
            for (Spell s : Spell.values()) {
                if (s == Spell.AL_SHAMAK || s == Spell.DOOR_CROSSING || !PowerService.has(p, s.id())) continue;
                rows.add(Menus.row(Component.translatable("power.mzcheckpoint.ability." + s.id())
                        .append(" (1 libro y " + s.mana + " de maná)"), Menus.btn("Guardar", "copy:spell:" + s.name())));
            }
            ItemStack item = other(p);
            if (!tableNearby(p)) rows.add(Menus.row("Encantado eficiente: acércate a una mesa de encantamientos."));
            else if (options(p, item).isEmpty()) rows.add(Menus.row("Encantado eficiente: sostén el objeto en la otra mano."));
            else {
                rows.add(Menus.row("Encantado eficiente: cuesta 3 niveles y 3 de lapislázuli."));
                for (Holder.Reference<Enchantment> e : options(p, item))
                    rows.add(Menus.row(Enchantment.getFullname(e, enchantLevel(p, e.value())),
                            Menus.btn("Encantar", "ench:" + e.getRegisteredName())));
            }
        }
        return new MenuPackets.Page("wisdom", Component.literal("Libro de la Sabiduría"), List.of(), 0, rows, List.of());
    }

    private static void act(ServerPlayer p, String action) {
        if (!reader(p)) return;
        if (action.startsWith("copy:")) copy(p, action.substring(5));
        else if (action.startsWith("ench:") && tableNearby(p)) enchant(p, action.substring(5));
    }

    private static void copy(ServerPlayer p, String what) {
        Spell spell = what.startsWith("spell:") ? Spell.byName(what.substring(6)) : null;
        if (what.startsWith("spell:")) {
            if (spell == null || spell == Spell.AL_SHAMAK || spell == Spell.DOOR_CROSSING || !PowerService.has(p, spell.id())) return;
        } else if (!what.equals("danger") && !what.equals("life") && !what.equals("info")) return;
        int book = slotOf(p, Items.BOOK);
        if (book < 0 && !p.isCreative()) { say(p, "Te falta un libro."); return; }
        if (spell != null && !p.isCreative() && !PowerService.state(p).spend(PowerService.MANA, spell.mana)) {
            say(p, "No tienes maná suficiente.");
            return;
        }
        if (!p.isCreative()) p.getInventory().getItem(book).shrink(1);
        ItemStack stack = new ItemStack(COPY);
        CompoundTag tag = new CompoundTag();
        tag.putString("Bound", what);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        Component name = spell != null ? Component.translatable("power.mzcheckpoint.ability." + spell.id())
                : Component.literal(what.equals("danger") ? "Peligro" : what.equals("life") ? "Vida" : "Información");
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Copia: ").append(name));
        if (!p.getInventory().add(stack)) p.drop(stack, false);
        PowerService.sync(p);
        say(p, "La copia está lista.");
    }

    private static void enchant(ServerPlayer p, String id) {
        ItemStack item = other(p);
        if (item.is(Items.BOOK)) return;              // loose books are not enchanted this way
        for (Holder.Reference<Enchantment> e : options(p, item)) {
            if (!e.getRegisteredName().equals(id)) continue;
            if (!p.isCreative()) {
                if (p.experienceLevel < 3 || count(p, Items.LAPIS_LAZULI) < 3) { say(p, "Te faltan niveles o lapislázuli."); return; }
            }
            int level = enchantLevel(p, e.value());
            if (!p.isCreative()) {
                for (int need = 3; need > 0; need--) p.getInventory().getItem(slotOf(p, Items.LAPIS_LAZULI)).shrink(1);
                p.giveExperienceLevels(-3);
            }
            item.enchant(e, level);
            return;
        }
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;
        for (Iterator<Map.Entry<UUID, Sight>> it = SIGHTS.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
            Sight sight = entry.getValue();
            if (p == null || !p.isAlive() || (sight.left -= 10) <= 0) { it.remove(); continue; }
            var area = p.getBoundingBox().inflate(sight.danger ? 48 : 64);
            for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, area,
                    e -> e != p && e.isAlive() && (!sight.danger || e instanceof Mob m && m.getTarget() == p)))
                ((ServerLevel) p.level()).sendParticles(p, sight.danger ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.END_ROD,
                        true, true, e.getX(), e.getY() + e.getBbHeight() + 0.4, e.getZ(), 3, 0.1, 0.15, 0.1, 0);
        }
    }
}
