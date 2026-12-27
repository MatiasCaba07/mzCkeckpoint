package com.mzcheckpoint.encyclopedia;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

/**
 * ZeroCheckpoint Encyclopedia, server side: the book item, the per-player discovery attachment, the payload and the admin command {@code /zeroenciclopedia}.
 * Obtained only by command for now (decided with the author). Discoveries are NOT touched by Return by Death (not registered in Rewind) and are copied on death.
 */
public final class Encyclopedia implements ModInitializer {
    public static final String MOD_ID = "mzcheckpoint";
    private static AttachmentType<EncyclopediaState> STATE;
    public static Item BOOK;

    public static EncyclopediaState state(ServerPlayer p) { return p.getAttachedOrCreate(STATE); }

    /** Item: right click opens the screen on the client (the server sends only THIS player's discoveries). */
    public static final class BookItem extends Item {
        public BookItem(Properties p) { super(p); }
        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) send(sp, true, "");
            return InteractionResult.SUCCESS;
        }
    }

    static void send(ServerPlayer p, boolean open, String unlocked) {
        if (open) for (String id : EncyclopediaGuides.unlocked()) state(p).add(id);   // el manual se puede leer desde el principio
        try { if (ServerPlayNetworking.canSend(p, EncyclopediaPayload.TYPE)) ServerPlayNetworking.send(p, new EncyclopediaPayload(open, unlocked, new java.util.ArrayList<>(state(p).all()))); }
        catch (RuntimeException e) { System.out.println("[mzcheckpoint] enciclopedia: no se pudo enviar: " + e); }
    }

    /** Discovers an entry for a player (idempotent). Returns true when it was new. Other systems call this from their own hooks (entity seen, item picked up, region entered...). */
    public static boolean discover(ServerPlayer p, String id) {
        if (!state(p).add(id)) return false;
        send(p, false, id);
        return true;
    }

    /** Hands out the book once per player (persistent marker; kept if they lose it, a new one is then only available by command). Used by the room that opens after the Garden. */
    public static void giveBookOnce(ServerPlayer p) {
        if (BOOK == null || !state(p).mark("libro_entregado")) return;
        ItemStack st = new ItemStack(BOOK);
        if (!p.getInventory().add(st)) p.drop(st, false);
        p.displayClientMessage(Component.literal("Encuentras la Enciclopedia de ZeroCheckpoint."), false);
    }

    @Override
    public void onInitialize() {
        STATE = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(MOD_ID, "encyclopedia"), b -> b.persistent(EncyclopediaState.CODEC).copyOnDeath().initializer(EncyclopediaState::new));
        PayloadTypeRegistry.playS2C().register(EncyclopediaPayload.TYPE, EncyclopediaPayload.CODEC);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MOD_ID, "encyclopedia"));
        BOOK = Registry.register(BuiltInRegistries.ITEM, key, new BookItem(new Item.Properties().setId(key).stacksTo(1).rarity(Rarity.EPIC)));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> e.accept(BOOK));
        EncyclopediaDiscovery.init();

        SuggestionProvider<net.minecraft.commands.CommandSourceStack> ids = (c, b) -> SharedSuggestionProvider.suggest(EncyclopediaCatalog.ids(), b);
        CommandRegistrationCallback.EVENT.register((d, r, e) -> d.register(Commands.literal("zeroenciclopedia").requires(s -> Commands.hasPermission(Commands.LEVEL_ADMINS).test(s))
            .then(Commands.literal("dar").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                if (!p.getInventory().add(new ItemStack(BOOK))) p.drop(new ItemStack(BOOK), false);
                ctx.getSource().sendSuccess(() -> Component.literal("Enciclopedia entregada."), false); return 1; }))
            .then(Commands.literal("desbloquear").then(Commands.argument("id", StringArgumentType.greedyString()).suggests(ids).executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException(); String id = StringArgumentType.getString(ctx, "id").trim();
                if (EncyclopediaCatalog.find(id) == null) { ctx.getSource().sendFailure(Component.literal("Entrada inexistente: " + id)); return 0; }
                boolean n = discover(p, id);
                ctx.getSource().sendSuccess(() -> Component.literal(n ? "Entrada desbloqueada: " + id : "Ya la tenía: " + id), false); return 1; })))
            .then(Commands.literal("desbloquear_todo").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException(); int n = 0;
                for (String id : EncyclopediaCatalog.ids()) if (state(p).add(id)) n++;
                send(p, false, ""); final int nn = n;
                ctx.getSource().sendSuccess(() -> Component.literal("Desbloqueadas " + nn + " entradas."), false); return 1; }))
            .then(Commands.literal("reiniciar").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException(); state(p).clear(); send(p, false, "");
                ctx.getSource().sendSuccess(() -> Component.literal("Descubrimientos borrados (solo los tuyos)."), false); return 1; }))));
    }
}
