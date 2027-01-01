package dev.anticlient.module.impl;

import dev.anticlient.module.Module;
import dev.anticlient.module.Setting;

public final class FullbrightModule extends Module {
    public final Setting.Slider strength = add(new Setting.Slider("strength", "Siła jasności", 15, 1, 15, 0.5));

    public FullbrightModule() { super("fullbright", "Fullbright", false, true); }
}