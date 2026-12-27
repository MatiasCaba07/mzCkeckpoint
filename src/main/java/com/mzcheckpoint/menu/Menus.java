package com.mzcheckpoint.menu;

import java.util.*;
import java.util.function.BiFunction;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Registry of server-driven menus. Every click is validated by the menu that receives it. */
public class Menus implements ModInitializer {
    public interface Handler { void act(ServerPlayer p, String action, List<String> inputs); }

    private record Menu(BiFunction<ServerPlayer, Integer, MenuPackets.Page> page, Handler handler) { }

    private static final Map<String, Menu> MENUS = new HashMap<>();

    public static void register(String id, BiFunction<ServerPlayer, Integer, MenuPackets.Page> page, Handler handler) {
        MENUS.put(id, new Menu(page, handler));
    }

    public static MenuPackets.Row row(Component text, MenuPackets.Btn... buttons) { return new MenuPackets.Row(text, List.of(buttons)); }
    public static MenuPackets.Row row(String text, MenuPackets.Btn... buttons) { return row(Component.literal(text), buttons); }
    public static MenuPackets.Btn btn(String label, String action) { return new MenuPackets.Btn(Component.literal(label), action); }

    public static void open(ServerPlayer p, String id, int tab) {
        Menu m = MENUS.get(id);
        if (m == null || !ServerPlayNetworking.canSend(p, MenuPackets.Page.TYPE)) return;
        MenuPackets.Page page = m.page().apply(p, tab);
        if (page != null) ServerPlayNetworking.send(p, page);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(MenuPackets.Page.TYPE, MenuPackets.Page.CODEC);
        PayloadTypeRegistry.playC2S().register(MenuPackets.Action.TYPE, MenuPackets.Action.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(MenuPackets.Action.TYPE, (a, context) -> context.server().execute(() -> {
            ServerPlayer p = context.player();
            Menu m = MENUS.get(a.menu());
            if (m == null || !p.isAlive() || p.isSpectator()) return;
            if (a.action().startsWith("go:")) { open(p, a.action().substring(3), 0); return; }
            if (!a.action().equals("open")) m.handler().act(p, a.action(), a.inputs());
            open(p, a.menu(), a.tab());
        }));
    }
}
