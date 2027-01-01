package dev.anticlient;

import dev.anticlient.config.ConfigManager;
import dev.anticlient.gui.HudEditorScreen;
import dev.anticlient.input.KeybindManager;
import dev.anticlient.module.HudModule;
import dev.anticlient.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class AntiClient implements ClientModInitializer {
    private static ModuleManager modules;
    private static ConfigManager config;

    public static ModuleManager modules() {
        return modules;
    }

    public static ConfigManager config() {
        return config;
    }

    @Override
    public void onInitializeClient() {
        modules = new ModuleManager();
        config = new ConfigManager(modules);
        config.load();

        KeybindManager keys = new KeybindManager(modules);
        ClientTickEvents.END_CLIENT_TICK.register(keys::tick);
        ClientTickEvents.END_CLIENT_TICK.register(mc ->
                modules.spotifyService.tick(modules.spotify.enabled()));

        WorldRenderEvents.AFTER_ENTITIES.register(context ->
                modules.spotify.lyrics.renderWorld(context));

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("anticlient", "hud"),
                (g, delta) -> {
                    Minecraft mc = Minecraft.getInstance();

                    if (mc.player == null || mc.options.hideGui
                            || mc.getDebugOverlay().showDebugScreen()
                            || mc.screen instanceof HudEditorScreen) {
                        return;
                    }

                    for (HudModule module : modules.hud()) {
                        if (module.enabled()) {
                            module.render(g, mc, false);
                        }
                    }
                }
        );
    }
}