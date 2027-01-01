package dev.anticlient.input;

import dev.anticlient.AntiClient;
import dev.anticlient.gui.ClickGuiScreen;
import dev.anticlient.module.Module;
import dev.anticlient.module.ModuleManager;
import dev.anticlient.module.Setting;
import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Map;

public final class KeybindManager {
    private final ModuleManager modules;
    private final Map<Setting.Key, Boolean> wasDown = new HashMap<>();

    public KeybindManager(ModuleManager modules) { this.modules = modules; }

    public void tick(Minecraft mc) {
        boolean canAct = mc.screen == null && mc.player != null;
        for (Module m : modules.all()) {
            if (m.toggleKey != null && pressed(m.toggleKey) && canAct) {
                m.toggle();
                AntiClient.config().save();
            }
        }
        if (pressed(modules.client.openKey) && canAct) mc.setScreen(new ClickGuiScreen());
    }

    private boolean pressed(Setting.Key key) {
        boolean now = key.isDown();
        boolean before = Boolean.TRUE.equals(wasDown.put(key, now));
        return now && !before;
    }
}