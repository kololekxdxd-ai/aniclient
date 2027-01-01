package dev.anticlient.module.impl;

import dev.anticlient.module.HudModule;
import dev.anticlient.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class FpsModule extends HudModule {
    private final Setting.Bool shadow = add(new Setting.Bool("shadow", "Cień tekstu", true));

    public FpsModule() { super("fps", "FPS Counter", 0.01, 0.02); }

    private String text(Minecraft mc) { return mc.getFps() + " FPS"; }

    @Override protected int contentWidth(Minecraft mc) { return mc.font.width(text(mc)) + 8; }
    @Override protected int contentHeight(Minecraft mc) { return 16; }

    @Override
    protected void draw(GuiGraphics g, Minecraft mc, int color, boolean preview) {
        g.drawString(mc.font, text(mc), 4, 4, color, shadow.value);
    }
}