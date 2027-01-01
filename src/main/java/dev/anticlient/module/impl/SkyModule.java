package dev.anticlient.module.impl;

import dev.anticlient.module.Module;
import dev.anticlient.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;

public class SkyModule extends Module {
    private final Setting.Choice theme = new Setting.Choice("theme", "Motyw", 0,
            "Galaktyka", "Fiolet", "Zachód słońca", "Róż", "Ocean", "Własne");
    private final Setting.Color customTop = new Setting.Color("top", "Własne: góra nieba", 0x1B1440);
    private final Setting.Color customHorizon = new Setting.Color("horizon", "Własne: horyzont", 0x7A5CFF);
    private final Setting.Slider stars = new Setting.Slider("stars", "Własne: gwiazdy", 0.6, 0.0, 1.0, 0.05);

    public SkyModule() {
        super("sky", "Niebo", false, true);
        add(theme);
        add(customTop);
        add(customHorizon);
        add(stars);
    }

    public boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return enabled()
                && mc.level != null
                && mc.level.dimension() == Level.OVERWORLD
                && mc.gameRenderer.getMainCamera().getFluidInCamera() == FogType.NONE;
    }

    public int topColor() {
        return switch (theme.name()) {
            case "Galaktyka" -> 0x0B0824;
            case "Fiolet" -> 0x3A2378;
            case "Zachód słońca" -> 0x3B3A7A;
            case "Róż" -> 0x8A5FB0;
            case "Ocean" -> 0x0E3A66;
            default -> customTop.value;
        };
    }

    public int horizonColor() {
        return switch (theme.name()) {
            case "Galaktyka" -> 0x35246B;
            case "Fiolet" -> 0x9B72E8;
            case "Zachód słońca" -> 0xF08A5D;
            case "Róż" -> 0xF2A6C9;
            case "Ocean" -> 0x4FB6C9;
            default -> customHorizon.value;
        };
    }

    public float starBrightness() {
        return switch (theme.name()) {
            case "Galaktyka" -> 1.0f;
            case "Fiolet" -> 0.6f;
            case "Zachód słońca" -> 0.25f;
            case "Róż" -> 0.2f;
            case "Ocean" -> 0.35f;
            default -> (float) stars.get();
        };
    }
}