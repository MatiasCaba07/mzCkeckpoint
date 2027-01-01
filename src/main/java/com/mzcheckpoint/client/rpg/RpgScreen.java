package com.mzcheckpoint.client.rpg;

import com.mzcheckpoint.rpg.RpgActionPayload;
import com.mzcheckpoint.rpg.RpgAttribute;
import com.mzcheckpoint.rpg.RpgProfile;
import com.mzcheckpoint.rpg.RpgSkill;
import com.mzcheckpoint.rpg.RpgStatePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Personaje: rango, atributos y habilidades. Se reconstruye cuando llega un estado nuevo. */
final class RpgScreen extends Screen {
    private static final int ROW = 22;
    private RpgStatePayload shown;

    RpgScreen() { super(Component.translatable("rpg.mzcheckpoint.screen")); }

    private static RpgProfile profile(RpgStatePayload s) {
        RpgProfile p = new RpgProfile();
        p.set(s.xp(), new int[] {s.vigor(), s.aguante(), s.fuerza()}, s.skills());
        return p;
    }

    @Override
    protected void init() {
        shown = RpgClient.state;
        if (shown == null) return;
        RpgProfile p = profile(shown);
        int w = Math.min(300, width - 20), x = (width - w) / 2, y = 44;
        for (RpgAttribute a : RpgAttribute.values()) {
            String key = "rpg.mzcheckpoint.attribute." + a.id;
            Button b = Button.builder(Component.translatable("rpg.mzcheckpoint.attribute_row",
                        Component.translatable(key), p.level(a), a.max),
                    btn -> RpgClient.send(RpgActionPayload.RAISE, a.ordinal(), 0, 0))
                .bounds(x, y, w, 20).tooltip(Tooltip.create(Component.translatable(key + ".desc"))).build();
            b.active = p.points() >= 1 && p.level(a) < a.max;
            addRenderableWidget(b);
            y += ROW;
        }
        y += 6;
        for (RpgSkill s : RpgSkill.values()) {
            String key = "rpg.mzcheckpoint.skill." + s.id;
            Component label = p.has(s)
                ? Component.translatable("rpg.mzcheckpoint.skill_known", Component.translatable(key))
                : Component.translatable("rpg.mzcheckpoint.skill_row", Component.translatable(key), s.cost);
            Button b = Button.builder(label, btn -> RpgClient.send(RpgActionPayload.LEARN, s.ordinal(), 0, 0))
                .bounds(x, y, w, 20).tooltip(Tooltip.create(Component.translatable(key + ".desc"))).build();
            b.active = !p.has(s) && p.points() >= s.cost;
            addRenderableWidget(b);
            y += ROW;
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), btn -> onClose())
            .bounds(width / 2 - 50, Math.min(height - 24, y + 4), 100, 20).build());
    }

    @Override
    public void tick() {
        RpgStatePayload s = RpgClient.state;
        // solo cambia la lista si cambió la progresión, no la resistencia
        if (s != null && shown != null && (s.xp() != shown.xp() || s.vigor() != shown.vigor() || s.aguante() != shown.aguante()
                || s.fuerza() != shown.fuerza() || s.skills() != shown.skills()))
            rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 14, 0xFFC9B6F2);
        if (shown == null) return;
        RpgProfile p = profile(shown);
        int next = p.rank() >= RpgProfile.MAX_RANK ? p.xp() : RpgProfile.xpForRank(p.rank() + 1);
        g.drawCenteredString(font, Component.translatable("rpg.mzcheckpoint.summary", p.rank(), p.xp(), next, p.points()),
            width / 2, 28, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
