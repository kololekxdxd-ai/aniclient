package dev.anticlient.module.impl;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.anticlient.module.HudModule;
import dev.anticlient.module.Setting;
import dev.anticlient.spotify.SpotifyService;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;
import java.util.Set;

public final class LyricsHud extends HudModule {
    private static final int WIDTH = 420;

    private static final Style[] FONTS = {
            font("lyrics"),
            font("pacifico"),
            font("bebas"),
            font("caveat"),
            Style.EMPTY
    };

    private record Shaped(
            FormattedCharSequence full,
            int width,
            FormattedCharSequence[] words,
            int[] offsets
    ) {}

    private final SpotifyModule owner;
    private final SpotifyService service;

    private final Setting.Slider x = add(posX);
    private final Setting.Slider y = add(posY);

    private final Setting.Choice preset = add(new Setting.Choice(
            "preset", "Napis: preset", 0,
            "AntiClient", "Minimal", "Neon", "Ocean"
    ));

    private final Setting.Choice fontChoice = add(new Setting.Choice(
            "font", "Napis: czcionka", 0,
            "Poppins", "Pacifico", "Bebas Neue", "Caveat", "Minecraft"
    ));

    private final Setting.Slider fontSize = add(new Setting.Slider(
            "fontSize", "Napis: rozmiar liter", 1.6, 1, 3, 0.1
    ));

    private final Setting.Color mainColor = add(new Setting.Color(
            "text", "Napis: kolor główny", 0xF2F0FF
    ));

    private final Setting.Color activeColor = add(new Setting.Color(
            "active", "Napis: aktywne słowa", 0xB58AFF
    ));

    private final Setting.Color dimColor = add(new Setting.Color(
            "dim", "Napis: inne wersy", 0x777AAB
    ));

    private final Setting.Color accentColor = add(new Setting.Color(
            "accent", "Napis: akcent", 0x789BFF
    ));

    private final Setting.Slider alpha = add(new Setting.Slider(
            "alpha", "Napis: krycie", 1, 0.1, 1, 0.05
    ));

    private final Setting.Slider spacing = add(new Setting.Slider(
            "spacing", "Napis: odstępy", 25, 18, 45, 1
    ));

    private final Setting.Choice count = add(new Setting.Choice(
            "count", "Napis: liczba wersów", 1,
            "1", "3", "5"
    ));

    private final Setting.Slider speed = add(new Setting.Slider(
            "speed", "Napis: szybkość animacji", 1, 0.5, 3, 0.1
    ));

    private final Setting.Slider offset = add(new Setting.Slider(
            "offset", "Napis: synchron. (s)", 0, -5, 5, 0.1
    ));

    private final Setting.Slider worldDistance = add(new Setting.Slider(
            "worldDistance", "Świat: odległość", 14, 5, 30, 1
    ));

    private final Setting.Slider worldHeight = add(new Setting.Slider(
            "worldHeight", "Świat: wysokość", 2.0, -5, 8, 0.25
    ));

    private final Setting.Bool slide = add(new Setting.Bool(
            "slide", "Napis: przesuwanie", true
    ));

    private final Setting.Bool glow = add(new Setting.Bool(
            "glow", "Napis: poświata", true
    ));

    private final Setting.Slider glowPower = add(new Setting.Slider(
            "glowPower", "Napis: siła poświaty", 0.3, 0, 1, 0.05
    ));

    private final Setting.Bool shadow = add(new Setting.Bool(
            "shadow", "Napis: cień", true
    ));

    private final Setting.Bool ornament = add(new Setting.Bool(
            "ornament", "Napis: ozdobnik", false
    ));

    private final Setting.Bool words = add(new Setting.Bool(
            "words", "Napis: kolor słów", true
    ));

    private final Setting.Bool tint = add(new Setting.Bool(
            "tint", "Napis: cały wers fiolet", false
    ));

    private int appliedPreset;

    private List<SpotifyService.Lyric> cachedData;
    private Shaped[] cache = new Shaped[0];
    private int cachedFont = -1;

    // Kotwica jest ustalana dla utworu i resetowana przy zmianie świata.
    private List<SpotifyService.Lyric> worldData;
    private Vec3 worldAnchor;
    private Level lastLevel;
    private int worldIndex = -1;
    private int previousIndex = -1;
    private long lineChangedAt;

    LyricsHud(SpotifyModule owner, SpotifyService service) {
        super("lyrics", "Tekst piosenki", 0.5, 0.07);
        this.owner = owner;
        this.service = service;
    }

    private static Style font(String name) {
        return Style.EMPTY.withFont(
                new FontDescription.Resource(
                        Identifier.fromNamespaceAndPath("anticlient", name)
                )
        );
    }

    @Override
    protected String prefix() {
        return "Napis: ";
    }

    @Override
    protected double anchorX() {
        return 0.5;
    }

    @Override
    public boolean enabled() {
        return owner.enabled() && owner.showLyrics();
    }

    List<Setting> menuSettings() {
        Set<String> hidden = Set.of(
                "toggleKey", "color", "opacity", "background"
        );

        return settings().stream()
                .filter(setting -> !hidden.contains(setting.id))
                .toList();
    }

    void applyPreset() {
        if (preset.index == appliedPreset) return;

        appliedPreset = preset.index;

        switch (preset.index) {
            case 1 -> setStyle(
                    0xF5F3FF, 0xC9B8FF,
                    0x777AAB, 0x789BFF, 0.15
            );

            case 2 -> setStyle(
                    0xFFFFFF, 0xD060FF,
                    0x8A70D0, 0x7C5CFF, 0.45
            );

            case 3 -> setStyle(
                    0xF0FAFF, 0x60D8FF,
                    0x6A90B8, 0x4D7CFF, 0.25
            );

            default -> setStyle(
                    0xF2F0FF, 0xB58AFF,
                    0x777AAB, 0x789BFF, 0.3
            );
        }
    }

    private void setStyle(
            int main,
            int active,
            int dim,
            int accent,
            double power
    ) {
        mainColor.value = main;
        activeColor.value = active;
        dimColor.value = dim;
        accentColor.value = accent;

        glowPower.set(power);
        glow.value = power > 0;
        ornament.value = false;
    }

    @Override
    public void load(JsonObject json) {
        super.load(json);
        appliedPreset = preset.index;
    }

    @Override
    protected int contentWidth(Minecraft mc) {
        return WIDTH;
    }

    @Override
    protected int contentHeight(Minecraft mc) {
        return (int) spacing.get() * (count.index * 2 + 1);
    }

    @Override
    protected void draw(
            GuiGraphics g,
            Minecraft mc,
            int color,
            boolean preview
    ) {}

    // Podgląd 2D jest wyłączony; teksty są renderowane wyłącznie w świecie.
    @Override
    public void render(
            GuiGraphics g,
            Minecraft mc,
            boolean preview
    ) {}

    /**
     * Renderowanie właściwych tekstów w 3D.
     * Pozycja napisu jest zakotwiczona w świecie na początku utworu.
     */
    public void renderWorld(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();

        if (lastLevel != mc.level) {
            lastLevel = mc.level;
            resetWorld(now);
        }

        if (!enabled()
                || mc.player == null
                || mc.level == null
                || mc.screen != null) {
            return;
        }

        List<SpotifyService.Lyric> data = service.lyrics();
        SpotifyService.Track track = service.track();

        if (data.isEmpty() || track == null) {
            resetWorld(now);
            return;
        }

        MultiBufferSource consumers = context.consumers();

        if (consumers == null) return;

        long songTime = track.now()
                + Math.round(offset.get() * 1000.0);

        int current = -1;

        while (current + 1 < data.size()
                && data.get(current + 1).time() <= songTime) {
            current++;
        }

        if (current < 0) {
            worldIndex = -1;
            previousIndex = -1;
            return;
        }

        Camera camera = mc.gameRenderer.getMainCamera();

        if (camera == null || !camera.isInitialized()) return;

        // Nowy utwór: ustalamy nowe miejsce w świecie.
        if (data != worldData || worldAnchor == null) {
            worldData = data;
            worldIndex = current;
            previousIndex = current;
            lineChangedAt = now;

            Vector3f forward = new Vector3f(0, 0, -1)
                    .rotate(camera.rotation());

            Vec3 look = new Vec3(
                    forward.x(),
                    forward.y(),
                    forward.z()
            );

            worldAnchor = camera.position()
                    .add(look.scale(worldDistance.get()))
                    .add(0, worldHeight.get(), 0);

        } else if (current != worldIndex) {
            // Zachowujemy stary wers jako osobny element animacji wyjścia.
            previousIndex = worldIndex < 0 ? current : worldIndex;
            worldIndex = current;
            lineChangedAt = now;
        }

        float animationDuration = (float) (0.42 / speed.get());

        float progress = Math.clamp(
                (now - lineChangedAt)
                        / (animationDuration * 1_000_000_000f),
                0f,
                1f
        );

        float eased = progress * progress * (3f - 2f * progress);

        // Przesuwamy środek układu zamiast przeskakiwać co drugi wers.
        float center = slide.value && previousIndex >= 0
                ? previousIndex + (worldIndex - previousIndex) * eased
                : current;

        Vec3 cameraPos = camera.position();

        PoseStack pose = new PoseStack();
        pose.pushPose();

        pose.translate(
                worldAnchor.x - cameraPos.x,
                worldAnchor.y - cameraPos.y,
                worldAnchor.z - cameraPos.z
        );

        pose.mulPose(camera.rotation());

        // Billboard skierowany do kamery.
        float textScale = 0.025f * (float) fontSize.get();

        pose.scale(
                -textScale,
                -textScale,
                textScale
        );

        // Odstęp jest już w jednostkach lokalnych tekstu, nie w blokach.
        float lineSpacing = (float) spacing.get();
        int radius = count.index;
        int first = current - radius;
        int last = current + radius;

        // Stary wers musi być renderowany także przy jednym widocznym wersie.
        if (previousIndex >= 0 && previousIndex != current) {
            first = Math.min(first, previousIndex);
            last = Math.max(last, previousIndex);
        }

        for (int lineIndex = first; lineIndex <= last; lineIndex++) {
            if (lineIndex < 0 || lineIndex >= data.size()) {
                continue;
            }

            boolean isCurrent = lineIndex == current;
            boolean isPrevious = lineIndex == previousIndex && !isCurrent;

            if (!isPrevious
                    && (lineIndex < current - radius || lineIndex > current + radius)) {
                continue;
            }

            if (isPrevious && progress >= 1f) continue;

            SpotifyService.Lyric lyric = data.get(lineIndex);
            Shaped shaped = shape(mc, data, lineIndex);

            float lineY = (lineIndex - center) * lineSpacing;
            float opacity = (float) alpha.get()
                    * (isCurrent || isPrevious
                    ? 1f
                    : (radius == 1 ? 0.34f : 0.24f));

            if (isCurrent) {
                opacity *= eased;
            } else if (isPrevious) {
                opacity *= 1f - eased;
            }

            int color = isCurrent || isPrevious
                    ? (tint.value
                    ? activeColor.value
                    : mainColor.value)
                    : dimColor.value;

            long end = lineIndex + 1 < data.size()
                    ? data.get(lineIndex + 1).time()
                    : lyric.time() + 5000;

            drawWorldLine(
                    mc,
                    consumers,
                    pose,
                    shaped,
                    lyric,
                    lineY,
                    color,
                    opacity,
                    isCurrent,
                    songTime,
                    end
            );
        }

        pose.popPose();
    }

    private void resetWorld(long now) {
        worldData = null;
        worldAnchor = null;
        worldIndex = -1;
        previousIndex = -1;
        lineChangedAt = now;
    }

    private void drawWorldLine(
            Minecraft mc,
            MultiBufferSource consumers,
            PoseStack pose,
            Shaped line,
            SpotifyService.Lyric lyric,
            float y,
            int color,
            float opacity,
            boolean current,
            long time,
            long end
    ) {
        int left = -line.width() / 2;
        float a = Math.clamp(opacity, 0f, 1f);

        // Delikatna poświata.
        if (glow.value && current && glowPower.get() > 0) {
            float power = a * (float) glowPower.get();

            drawWorldText(
                    mc, consumers, pose,
                    line.full(), left - 1f, y,
                    withAlpha(accentColor.value, power * 0.18f)
            );

            drawWorldText(
                    mc, consumers, pose,
                    line.full(), left + 1f, y,
                    withAlpha(activeColor.value, power * 0.18f)
            );
        }

        // Cień.
        if (shadow.value) {
            drawWorldText(
                    mc, consumers, pose,
                    line.full(), left + 1f, y + 1f,
                    withAlpha(0x080818, a * 0.55f)
            );
        }

        // Kolorowanie słów tylko z timestampami.
        if (current
                && words.value
                && line.words().length > 0
                && lyric.words().size() == line.words().length) {

            for (int i = 0; i < line.words().length; i++) {
                long start = lyric.words().get(i).time();

                long stop = i + 1 < line.words().length
                        ? lyric.words().get(i + 1).time()
                        : end;

                float in = Math.clamp(
                        (time - start) / 140f,
                        0f,
                        1f
                );

                float out = Math.clamp(
                        (time - stop) / 180f,
                        0f,
                        1f
                );

                float active = in * (1f - out);

                int wordColor = mix(
                        mainColor.value,
                        activeColor.value,
                        active
                );

                drawWorldText(
                        mc,
                        consumers,
                        pose,
                        line.words()[i],
                        left + line.offsets()[i],
                        y,
                        withAlpha(
                                wordColor,
                                a * (0.78f + 0.22f * active)
                        )
                );
            }

        } else {
            drawWorldText(
                    mc,
                    consumers,
                    pose,
                    line.full(),
                    left,
                    y,
                    withAlpha(color, a)
            );
        }
    }

    private void drawWorldText(
            Minecraft mc,
            MultiBufferSource consumers,
            PoseStack pose,
            FormattedCharSequence text,
            float x,
            float y,
            int argb
    ) {
        if ((argb >>> 24) < 3) return;

        mc.font.drawInBatch(
                text,
                x,
                y,
                argb,
                false,
                pose.last().pose(),
                consumers,
                Font.DisplayMode.NORMAL,
                0,
                LightTexture.FULL_BRIGHT
        );
    }

    private Shaped shape(
            Minecraft mc,
            List<SpotifyService.Lyric> data,
            int index
    ) {
        if (data != cachedData || cachedFont != fontChoice.index) {
            cachedData = data;
            cachedFont = fontChoice.index;
            cache = new Shaped[data.size()];
        }

        if (cache[index] != null) {
            return cache[index];
        }

        SpotifyService.Lyric lyric = data.get(index);
        Style style = FONTS[fontChoice.index];

        FormattedCharSequence full = Component.literal(
                lyric.text().isEmpty() ? "♪" : lyric.text()
        ).withStyle(style).getVisualOrderText();

        FormattedCharSequence[] wordsArray =
                new FormattedCharSequence[lyric.words().size()];

        int[] offsets = new int[wordsArray.length];
        int width = 0;

        for (int i = 0; i < wordsArray.length; i++) {
            wordsArray[i] = Component.literal(
                    lyric.words().get(i).text()
            ).withStyle(style).getVisualOrderText();

            offsets[i] = width;
            width += mc.font.width(wordsArray[i]);
        }

        if (wordsArray.length == 0) {
            width = mc.font.width(full);
        }

        cache[index] = new Shaped(
                full,
                width,
                wordsArray,
                offsets
        );

        return cache[index];
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = Math.clamp(
                (int) (alpha * 255f),
                0,
                255
        );

        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private static int mix(int from, int to, float amount) {
        float t = Math.clamp(amount, 0f, 1f);

        int r = (int) (
                (from >> 16 & 255)
                        + ((to >> 16 & 255) - (from >> 16 & 255)) * t
        );

        int g = (int) (
                (from >> 8 & 255)
                        + ((to >> 8 & 255) - (from >> 8 & 255)) * t
        );

        int b = (int) (
                (from & 255)
                        + ((to & 255) - (from & 255)) * t
        );

        return r << 16 | g << 8 | b;
    }
}