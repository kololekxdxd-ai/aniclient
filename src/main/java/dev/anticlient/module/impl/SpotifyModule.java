package dev.anticlient.module.impl;

import com.google.gson.JsonObject;
import dev.anticlient.module.HudModule;
import dev.anticlient.module.Setting;
import dev.anticlient.spotify.SpotifyService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public final class SpotifyModule extends HudModule {
    private final Setting.Bool window = add(new Setting.Bool("window", "Pokaż okienko", true));
    private final Setting.Bool sky = add(new Setting.Bool("sky", "Pokaż tekst piosenki", true));

    private final SpotifyService service;
    public final LyricsHud lyrics;
    private List<Setting> menu;

    private String lastTitle, lastArtist, lastStatus;
    private String shownTitle = "", shownArtist = "";
    private int windowWidth = 120;

    public SpotifyModule(SpotifyService service) {
        super("spotify", "Spotify", 0.75, 0.02);
        this.service = service;
        this.lyrics = new LyricsHud(this, service);
    }

    boolean showLyrics() { return sky.value; }

    @Override protected String prefix() { return "Okienko: "; }

    @Override
    public List<Setting> settings() {
        if (lyrics == null) return super.settings();
        lyrics.applyPreset();
        if (menu == null) {
            menu = new ArrayList<>(super.settings());
            menu.addAll(lyrics.menuSettings());
        }
        return menu;
    }

    @Override
    public JsonObject save() {
        JsonObject json = super.save();
        json.add("lyrics", lyrics.save());
        return json;
    }

    @Override
    public void load(JsonObject json) {
        super.load(json);
        if (json.has("lyrics")) lyrics.load(json.getAsJsonObject("lyrics"));
    }

    private void refresh(Minecraft mc) {
        SpotifyService.Track t = service.track();
        String title = t == null ? "Tytuł utworu" : t.title();
        String artist = t == null ? "Wykonawca" : t.artist();
        String status = t == null ? "" : service.status();
        if (title.equals(lastTitle) && artist.equals(lastArtist) && status.equals(lastStatus)) return;
        lastTitle = title;
        lastArtist = artist;
        lastStatus = status;

        String second = status.isEmpty() ? artist : artist + " - " + status;
        windowWidth = Math.clamp(Math.max(mc.font.width(title), mc.font.width(second)) + 12, 120, 200);
        shownTitle = mc.font.plainSubstrByWidth(title, windowWidth - 12);
        shownArtist = mc.font.plainSubstrByWidth(second, windowWidth - 12);
    }

    @Override
    public void render(GuiGraphics g, Minecraft mc, boolean preview) {
        if (preview || (window.value && service.track() != null)) super.render(g, mc, preview);
    }

    @Override
    protected int contentWidth(Minecraft mc) {
        refresh(mc);
        return windowWidth;
    }

    @Override protected int contentHeight(Minecraft mc) { return 34; }

    @Override
    protected void draw(GuiGraphics g, Minecraft mc, int color, boolean preview) {
        g.drawString(mc.font, shownTitle, 6, 5, color, true);
        g.drawString(mc.font, shownArtist, 6, 16, 0xFFB0B0C8, true);

        SpotifyService.Track t = service.track();
        double progress = t == null || t.durationMs() <= 0 ? 0.4 : (double) t.now() / t.durationMs();
        g.fill(6, 28, windowWidth - 6, 30, 0xFF44465F);
        g.fill(6, 28, 6 + (int) ((windowWidth - 12) * Math.clamp(progress, 0.0, 1.0)), 30, color);
    }
}