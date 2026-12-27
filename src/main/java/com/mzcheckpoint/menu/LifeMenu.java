package com.mzcheckpoint.menu;

import com.mzcheckpoint.magic.MagicService;
import com.mzcheckpoint.power.PowerService;
import com.mzcheckpoint.power.PowerState;
import com.mzcheckpoint.protection.Protection;
import com.mzcheckpoint.protection.Protections;
import com.mzcheckpoint.stats.Stats;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The Book of Life: abilities and slots, attributes, magic and divine protections, and the doors to the other menus. */
public class LifeMenu implements ModInitializer {
    private static Component ability(String id) { return Component.translatable("power.mzcheckpoint.ability." + id); }

    @Override
    public void onInitialize() {
        Menus.register("life", LifeMenu::page, (p, action, inputs) -> {
            String[] a = action.split(":");
            PowerState s = PowerService.state(p);
            if (a.length == 3 && a[0].equals("slot")) s.assign(Integer.parseInt(a[1]), a[2]);   // assign refuses what is not owned
            else if (a.length == 2 && a[0].equals("clear")) s.assign(Integer.parseInt(a[1]), "");
            else return;
            PowerService.sync(p);
        });
    }

    private static MenuPackets.Page page(ServerPlayer p, int tab) {
        PowerState s = PowerService.state(p);
        List<MenuPackets.Row> rows = new ArrayList<>();
        if (tab == 0) {
            for (int i = 0; i < PowerState.SLOTS; i++) {
                Component name = s.slot(i).isEmpty() ? Component.literal("(vacía)") : ability(s.slot(i));
                rows.add(Menus.row(Component.literal("Ranura " + (i + 1) + ": ").append(name), Menus.btn("Vaciar", "clear:" + i)));
            }
            List<MenuPackets.Btn> panels = new ArrayList<>();
            if (s.has("greed.cor_leonis")) panels.add(Menus.btn("Aliados", "go:allies"));
            if (s.has("spirit.summon")) panels.add(Menus.btn("Espíritus", "go:spirits"));
            if (s.has("magic.teleportation")) panels.add(Menus.btn("Teletransporte", "go:teleport"));
            if (s.has("greed.book")) panels.add(Menus.btn("Sabiduría", "go:wisdom"));
            if (!panels.isEmpty()) rows.add(new MenuPackets.Row(Component.literal("Paneles:"), panels));
            boolean any = false;
            for (String id : s.granted()) {
                if (!PowerService.ABILITIES.exists(id)) continue;
                any = true;
                rows.add(Menus.row(ability(id), Menus.btn("1", "slot:0:" + id), Menus.btn("2", "slot:1:" + id), Menus.btn("3", "slot:2:" + id)));
            }
            if (!any) rows.add(Menus.row("Todavía no tienes habilidades. El manual está en la Enciclopedia."));
        } else if (tab == 1) {
            for (Component line : Stats.summary(p)) rows.add(Menus.row(line));
        } else if (tab == 2) {
            for (String resource : new String[] {PowerService.MANA, PowerService.OD})
                rows.add(Menus.row(Component.translatable("power.mzcheckpoint.resource." + resource)
                        .append(": " + s.current(resource) + " / " + s.max(resource))));
            rows.add(Menus.row("Desgaste de la puerta: " + MagicService.strain(p) + " / 100"));
            for (String id : s.granted()) if (id.startsWith("magic.")) rows.add(Menus.row(ability(id)));
        } else {
            for (Protection pr : Protection.values())
                if (Protections.has(p, pr))
                    rows.add(Menus.row(Component.translatable("protection.mzcheckpoint." + pr.name().toLowerCase(Locale.ROOT))));
            if (rows.isEmpty()) rows.add(Menus.row("No tienes ninguna protección divina."));
        }
        List<Component> tabs = List.of(Component.literal("Habilidades"), Component.literal("Atributos"),
                Component.literal("Magia"), Component.literal("Protecciones"));
        return new MenuPackets.Page("life", Component.literal("Libro de la Vida"), tabs, tab, rows, List.of());
    }
}
