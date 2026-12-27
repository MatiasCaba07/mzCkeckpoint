package com.mzcheckpoint.client.menu;

import com.mojang.blaze3d.platform.InputConstants;
import com.mzcheckpoint.client.power.PowerClient;
import com.mzcheckpoint.menu.MenuPackets;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** K opens the Book of Life; H hides or shows the ability HUD. Both can be rebound in Controls. */
public final class MenuClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mzcheckpoint", "menus"));
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mzcheckpoint.menu",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));
        KeyMapping hud = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mzcheckpoint.hud",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, category));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick())
                if (mc.player != null && ClientPlayNetworking.canSend(MenuPackets.Action.TYPE))
                    ClientPlayNetworking.send(new MenuPackets.Action("life", 0, "open", List.of()));
            while (hud.consumeClick()) PowerClient.hidden = !PowerClient.hidden;
        });
        ClientPlayNetworking.registerGlobalReceiver(MenuPackets.Page.TYPE, (page, context) -> context.client().execute(() -> {
            if (context.client().screen instanceof MenuScreen open && open.shows(page)) open.update(page);
            else context.client().setScreen(new MenuScreen(page));
        }));
    }
}
