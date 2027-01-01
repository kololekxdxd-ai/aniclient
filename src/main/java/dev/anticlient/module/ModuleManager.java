package dev.anticlient.module;

import dev.anticlient.module.impl.*;
import dev.anticlient.spotify.SpotifyService;

import java.util.List;

public final class ModuleManager {
    public static final class ClientSettings extends Module {
        public final Setting.Key openKey = add(new Setting.Key("openKey", "Klawisz menu", 344));

        private ClientSettings() { super("client", "Klient", true, false); }
    }

    public final SpotifyService spotifyService = new SpotifyService();
    public final ClientSettings client = new ClientSettings();
    public final FpsModule fps = new FpsModule();
    public final ArmorModule armor = new ArmorModule();
    public final ZoomModule zoom = new ZoomModule();
    public final FullbrightModule fullbright = new FullbrightModule();
    public final HitboxModule hitbox = new HitboxModule();
    public final ShulkerModule shulker = new ShulkerModule();
    public final SpotifyModule spotify = new SpotifyModule(spotifyService);
    public final SkyModule sky = new SkyModule();

    public List<Module> all() {
        return List.of(fps, armor, zoom, fullbright, hitbox, shulker, spotify, sky, client);
    }

    public List<HudModule> hud() { return List.of(spotify.lyrics, fps, armor, spotify); }
}