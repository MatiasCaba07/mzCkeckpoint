package com.mzcheckpoint.spirit;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mzcheckpoint.Rewind;
import com.mzcheckpoint.magic.MagicService;
import com.mzcheckpoint.magic.Spell;
import com.mzcheckpoint.map.RezeroMap;
import com.mzcheckpoint.power.PowerService;
import com.mzcheckpoint.power.PowerState;
import com.mzcheckpoint.protection.Protection;
import com.mzcheckpoint.protection.Protections;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;

/**
 * Spirit pacts: commune, summon, temporary pact and arts. Puck and Beatrice are one per world and are given with
 * {@code /zeroespiritu contrato}. Adapted from hahueuh 2.6.3 by NoiiLive, used with the author's permission.
 */
public class SpiritService implements ModInitializer {
    public static EntityType<SpiritEntity> SPIRIT, PUCK, BEATRICE;
    private static final String COMMUNE = "spirit.commune", SUMMON = "spirit.summon", TEMPORARY = "spirit.temporary", ARTS = "spirit.arts";
    private static final int MAX_PACTS = 6;
    private static AttachmentType<List<String>> PACTS;
    private static AttachmentType<Map<String, String>> NAMED;
    private static final Map<UUID, List<SpiritEntity>> SUMMONED = new HashMap<>();

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }

    private static EntityType<SpiritEntity> entity(String name, float width, float height) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(name));
        EntityType<SpiritEntity> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.of(SpiritEntity::new, MobCategory.MISC).sized(width, height).clientTrackingRange(8).build(key));
        FabricDefaultAttributeRegistry.register(type, SpiritEntity.attributes());
        return type;
    }

    @Override
    public void onInitialize() {
        PACTS = AttachmentRegistry.create(id("spirit_pacts"), b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());
        NAMED = AttachmentRegistry.create(id("spirit_named"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING)));
        SPIRIT = entity("spirit", 0.3F, 0.3F);
        PUCK = entity("puck", 0.4F, 0.7F);
        BEATRICE = entity("beatrice", 0.5F, 1.2F);

        PowerService.ABILITIES.register(COMMUNE, 12000, SpiritService::commune);
        PowerService.ABILITIES.register(SUMMON, 40, SpiritService::summon);
        PowerService.ABILITIES.register(TEMPORARY, 6000, SpiritService::temporary);
        PowerService.ABILITIES.register(ARTS, 100, SpiritService::arts);

        Rewind.PLAYER_STATE.register("spirits", p -> List.copyOf(pacts(p)), (p, snap) -> {
            @SuppressWarnings("unchecked") List<String> list = (List<String>) snap;
            dismiss(p);
            p.setAttached(PACTS, list);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> SUMMONED.clear());
        com.mzcheckpoint.menu.Menus.register("spirits", (p, tab) -> menu(p), (p, action, inputs) -> act(p, action));
        command();
    }

    private static List<String> pacts(ServerPlayer p) { return p.getAttachedOrElse(PACTS, List.of()); }

    private static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.mzcheckpoint.spirit." + key, args).withStyle(ChatFormatting.AQUA), true);
    }

    private static Component name(Contract c) {
        if (c.named()) return Component.translatable("entity.mzcheckpoint." + c.kind());
        return Component.translatable("spirit.mzcheckpoint.rank." + c.kind())
                .append(" (").append(Component.translatable("spirit.mzcheckpoint.element." + c.element().name().toLowerCase(Locale.ROOT))).append(")");
    }

    /** Gives the four spirit abilities and a mana pool if the player had none. */
    public static void awaken(ServerPlayer p) {
        PowerState s = PowerService.state(p);
        if (s.max(PowerService.MANA) == 0) {
            s.setMax(PowerService.MANA, 2000);
            s.setMax(PowerService.OD, 200);
        }
        for (String a : new String[]{SUMMON, ARTS, COMMUNE, TEMPORARY}) {
            if (!s.grant(a)) continue;
            for (int i = 0; i < PowerState.SLOTS; i++)
                if (s.slot(i).isEmpty()) { s.assign(i, a); break; }
        }
        PowerService.sync(p);
    }

    private static boolean mana(ServerPlayer p, int cost) {
        if (p.isCreative() || PowerService.state(p).spend(PowerService.MANA, cost)) return true;
        say(p, "no_mana");
        return false;
    }

    private static Element element(ServerPlayer p) {
        // an affinity protection calls its own kind nine times out of ten
        Protection[] affinities = {Protection.AFFINITY_FIRE, Protection.AFFINITY_WATER, Protection.AFFINITY_WIND,
                Protection.AFFINITY_EARTH, Protection.AFFINITY_YIN, Protection.AFFINITY_YANG};
        for (int i = 0; i < affinities.length; i++)
            if (Protections.has(p, affinities[i]) && p.getRandom().nextInt(10) != 0) return Element.values()[i];
        return Element.values()[p.getRandom().nextInt(Element.values().length)];
    }

    private static boolean commune(ServerPlayer p) {
        if (pacts(p).size() >= MAX_PACTS) { say(p, "full"); return false; }
        if (!mana(p, 100)) return false;
        int roll = p.getRandom().nextInt(100);
        if (Protections.has(p, Protection.GATHERING_SPIRITS)) roll = Math.min(89, roll + 20);
        String rank = Contract.roll(roll);
        if (rank == null) { say(p, "silence"); return true; }
        Contract c = new Contract(rank, element(p), 0);
        List<String> list = new ArrayList<>(pacts(p));
        list.add(c.save());
        p.setAttached(PACTS, list);
        say(p, "pact", name(c));
        return true;
    }

    private static SpiritEntity spawn(ServerPlayer p, Contract c, int life) {
        ServerLevel level = (ServerLevel) p.level();
        EntityType<SpiritEntity> type = c.kind().equals(Contract.PUCK) ? PUCK : c.kind().equals(Contract.BEATRICE) ? BEATRICE : SPIRIT;
        SpiritEntity e = new SpiritEntity(type, level);
        e.bind(p, c, life);
        e.setPos(p.getX(), p.getY() + 1.5, p.getZ());
        level.addFreshEntity(e);
        SUMMONED.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(e);
        return e;
    }

    private static List<SpiritEntity> summoned(ServerPlayer p) {
        List<SpiritEntity> list = SUMMONED.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
        list.removeIf(Objects::isNull);
        list.removeIf(e -> e.isRemoved());
        return list;
    }

    private static void dismiss(ServerPlayer p) {
        for (SpiritEntity e : summoned(p)) e.discard();
        SUMMONED.remove(p.getUUID());
    }

    private static boolean summon(ServerPlayer p) {
        if (!summoned(p).isEmpty()) { dismiss(p); say(p, "dismissed"); return true; }
        if (pacts(p).isEmpty()) { say(p, "no_pact"); return false; }
        for (String s : pacts(p)) spawn(p, Contract.parse(s), -1);
        say(p, "summoned");
        return true;
    }

    private static boolean temporary(ServerPlayer p) {
        if (!mana(p, 150)) return false;
        for (int i = 1 + p.getRandom().nextInt(5); i > 0; i--)
            spawn(p, new Contract("lesser", element(p), 0), 3600);
        say(p, "temporary");
        return true;
    }

    private static com.mzcheckpoint.menu.MenuPackets.Page menu(ServerPlayer p) {
        List<com.mzcheckpoint.menu.MenuPackets.Row> rows = new ArrayList<>();
        rows.add(com.mzcheckpoint.menu.Menus.row("Invocados: " + summoned(p).size(),
                com.mzcheckpoint.menu.Menus.btn("Todos", "all"), com.mzcheckpoint.menu.Menus.btn("Retirar", "dismiss")));
        List<String> list = pacts(p);
        for (int i = 0; i < list.size(); i++) {
            Contract c = Contract.parse(list.get(i));
            rows.add(com.mzcheckpoint.menu.Menus.row(name(c).copy().append(" · práctica " + c.practice()),
                    com.mzcheckpoint.menu.Menus.btn("Invocar", "one:" + i), com.mzcheckpoint.menu.Menus.btn("Romper", "break:" + i)));
        }
        if (list.isEmpty()) rows.add(com.mzcheckpoint.menu.Menus.row("No tienes pactos. Usa la habilidad de Comunión."));
        return new com.mzcheckpoint.menu.MenuPackets.Page("spirits", Component.literal("Espíritus"), List.of(), 0, rows, List.of());
    }

    private static void act(ServerPlayer p, String action) {
        if (!PowerService.has(p, SUMMON)) return;
        if (action.equals("dismiss")) { dismiss(p); return; }
        List<String> list = new ArrayList<>(pacts(p));
        if (action.equals("all")) {
            dismiss(p);
            for (String s : list) spawn(p, Contract.parse(s), -1);
            return;
        }
        String[] a = action.split(":");
        int i = a.length == 2 ? Integer.parseInt(a[1]) : -1;
        if (i < 0 || i >= list.size()) return;
        Contract c = Contract.parse(list.get(i));
        if (a[0].equals("one")) {
            if (summoned(p).stream().noneMatch(e -> e.contract().equals(c))) spawn(p, c, -1);
        } else if (a[0].equals("break")) {
            dismiss(p);
            list.remove(i);
            p.setAttached(PACTS, list);
            if (c.named()) {
                var overworld = p.level().getServer().overworld();
                Map<String, String> m = overworld.getAttached(NAMED);
                if (m != null) {
                    m = new HashMap<>(m);
                    m.remove(c.kind(), p.getStringUUID());
                    overworld.setAttached(NAMED, m);
                }
            }
        }
    }

    /** Orders every summoned spirit to attack what is looked at. */
    private static boolean arts(ServerPlayer p) {
        if (summoned(p).isEmpty()) { say(p, "no_pact"); return false; }
        var eye = p.getEyePosition();
        var end = eye.add(p.getLookAngle().scale(24));
        LivingEntity foe = null;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(eye, end).inflate(1),
                e -> e != p && e.isAlive() && !(e instanceof SpiritEntity) && p.hasLineOfSight(e)))
            if (e.getBoundingBox().inflate(0.3).clip(eye, end).isPresent() && (foe == null || e.distanceToSqr(p) < foe.distanceToSqr(p))) foe = e;
        if (foe == null || !mana(p, 30)) return false;
        for (SpiritEntity e : summoned(p)) e.strike(p, foe);
        return true;
    }

    /** What the attribute adds to a blow, and the spirit's growth. */
    static void afterBlow(ServerPlayer p, LivingEntity foe, Contract c) {
        int ticks = 40 + c.rank() * 20;
        if (c.kind().equals(Contract.PUCK)) {
            foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 3));
            foe.setTicksFrozen(Math.min(300, foe.getTicksFrozen() + 80));
        } else {
            switch (c.element()) {
                case FIRE -> foe.igniteForSeconds(ticks / 20);
                case WATER -> { foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 1)); p.heal(1); }
                case WIND -> {
                    var away = foe.position().subtract(p.position()).normalize();
                    foe.push(away.x, 0.35, away.z);
                    foe.hurtMarked = true;
                }
                case EARTH -> foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 2));
                case YIN -> foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0));
                case YANG -> { foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0)); p.heal(2); }
            }
        }
        if (c.named() || c.kind().equals("great")) return;
        List<String> list = new ArrayList<>(pacts(p));
        int i = list.indexOf(c.save());
        if (i < 0) return;                  // temporary spirits do not grow
        Contract next = c.practised();
        list.set(i, next.save());
        p.setAttached(PACTS, list);
        for (SpiritEntity e : summoned(p))
            if (e.contract().equals(c)) { e.bind(p, next, -1); break; }
    }

    private static boolean named(ServerPlayer p, String kind) {
        MinecraftServer server = p.level().getServer();
        Map<String, String> m = server.overworld().getAttached(NAMED);
        m = m == null ? new HashMap<>() : new HashMap<>(m);
        String holder = m.get(kind);
        if (holder != null && !holder.equals(p.getStringUUID())) return false;
        m.put(kind, p.getStringUUID());
        server.overworld().setAttached(NAMED, m);
        List<String> list = new ArrayList<>(pacts(p));
        if (list.stream().noneMatch(s -> Contract.parse(s).kind().equals(kind)))
            list.add(new Contract(kind, kind.equals(Contract.PUCK) ? Element.FIRE : Element.YIN, 0).save());
        p.setAttached(PACTS, list);
        awaken(p);
        if (kind.equals(Contract.BEATRICE))
            for (Spell s : new Spell[]{Spell.DOOR_CROSSING, Spell.EMM, Spell.EMT}) MagicService.learn(p, s);
        return true;
    }

    private static void command() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(
            Commands.literal("zeroespiritu").requires(RezeroMap::admin)
                .then(Commands.literal("despertar").executes(c -> {
                    awaken(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("contrato").then(Commands.argument("nombre", StringArgumentType.word())
                    .suggests((c, b) -> { b.suggest(Contract.PUCK); b.suggest(Contract.BEATRICE); return b.buildFuture(); })
                    .executes(c -> {
                        String kind = StringArgumentType.getString(c, "nombre");
                        if (!kind.equals(Contract.PUCK) && !kind.equals(Contract.BEATRICE)) return 0;
                        return named(c.getSource().getPlayerOrException(), kind) ? 1 : 0;
                    })))
                .then(Commands.literal("romper").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    dismiss(p);
                    p.setAttached(PACTS, List.of());
                    Map<String, String> m = p.level().getServer().overworld().getAttached(NAMED);
                    if (m != null) {
                        m = new HashMap<>(m);
                        m.values().removeIf(p.getStringUUID()::equals);
                        p.level().getServer().overworld().setAttached(NAMED, m);
                    }
                    return 1;
                }))));
    }
}
