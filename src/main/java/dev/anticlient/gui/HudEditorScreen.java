package dev.anticlient.gui;

import dev.anticlient.AntiClient;
import dev.anticlient.module.HudModule;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class HudEditorScreen extends Screen {
    private static final int HANDLE = 8;
    private HudModule active;
    private boolean resizing;
    private double grabX, grabY;

    public HudEditorScreen() { super(Component.literal("HUD Editor")); }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x60000018);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.drawCenteredString(font, "Przeciągnij, aby przesunąć. Ciągnij za róg, aby zmienić rozmiar.",
                width / 2, height / 2 - 10, 0xFFEDEBFF);
        g.drawCenteredString(font, "PPM: reset pozycji   ESC: zapis",
                width / 2, height / 2 + 4, 0xFF8F8FAE);

        for (HudModule m : AntiClient.modules().hud()) {
            if (!m.enabled()) continue;
            m.render(g, minecraft, true);
            HudModule.Box b = m.box(minecraft);
            int r = b.x() + b.width(), bt = b.y() + b.height();
            int color = 0xFF7C5CFF;
            g.fill(b.x(), b.y(), r, b.y() + 1, color);
            g.fill(b.x(), bt - 1, r, bt, color);
            g.fill(b.x(), b.y(), b.x() + 1, bt, color);
            g.fill(r - 1, b.y(), r, bt, color);
            g.fill(r - 4, bt - 4, r + 3, bt + 3, 0xFFFFFFFF);
            g.fill(r - 3, bt - 3, r + 2, bt + 2, 0xFF4D7CFF);
        }
    }

    private boolean onHandle(HudModule.Box b, double x, double y) {
        return Math.abs(x - (b.x() + b.width())) <= HANDLE / 2.0 + 1
                && Math.abs(y - (b.y() + b.height())) <= HANDLE / 2.0 + 1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (HudModule m : AntiClient.modules().hud().reversed()) {
            if (!m.enabled()) continue;
            HudModule.Box b = m.box(minecraft);
            boolean handle = onHandle(b, event.x(), event.y());
            if (!handle && !b.contains(event.x(), event.y())) continue;

            if (event.button() == 1) {
                m.resetPosition();
                return true;
            }
            if (event.button() != 0) return false;
            active = m;
            resizing = handle;
            grabX = handle ? b.x() + b.width() - event.x() : event.x() - b.x();
            grabY = handle ? b.y() + b.height() - event.y() : event.y() - b.y();
            m.drag(minecraft, b.x(), b.y());
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (active == null) return false;
        if (resizing) {
            HudModule.Box b = active.box(minecraft);
            active.resize(minecraft, event.x() + grabX - b.x(), event.y() + grabY - b.y());
        } else {
            active.drag(minecraft, event.x() - grabX, event.y() - grabY);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        active = null;
        return true;
    }

    @Override public void onClose() { minecraft.setScreen(new ClickGuiScreen()); }
    @Override public void removed() { AntiClient.config().save(); }
    @Override public boolean isPauseScreen() { return false; }
}