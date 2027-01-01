package dev.anticlient.module.impl;

import dev.anticlient.module.Module;
import dev.anticlient.module.Setting;
import net.minecraft.client.Minecraft;

public final class ZoomModule extends Module {
    private final Setting.Key holdKey = add(new Setting.Key("holdKey", "Przytrzymaj, by przybliżyć", 67)); // C
    private final Setting.Slider factor = add(new Setting.Slider("factor", "Przybliżenie", 4, 1.5, 10, 0.5));
    private final Setting.Bool smooth = add(new Setting.Bool("smooth", "Płynne przejście", true));

    private float current = 1;
    private long lastNanos = System.nanoTime();

    public ZoomModule() { super("zoom", "Zoom", true, true); }

    public float divisor() {
        long now = System.nanoTime();
        float seconds = Math.min((now - lastNanos) / 1_000_000_000f, 0.1f);
        lastNanos = now;
        boolean active = enabled() && Minecraft.getInstance().screen == null && holdKey.isDown();
        float target = active ? (float) factor.get() : 1;
        current = smooth.value ? current + (target - current) * (1 - (float) Math.exp(-18 * seconds)) : target;
        return current;
    }
}