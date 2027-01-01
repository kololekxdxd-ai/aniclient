package dev.anticlient.gui;

import dev.anticlient.AntiClient;
import dev.anticlient.module.HudModule;
import dev.anticlient.module.Module;
import dev.anticlient.module.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

public final class ClickGuiScreen extends Screen {
    private static final int W = 512, H = 325, SIDE = 128;
    private static final int GRID_X = 146, GRID_Y = 70, GRID_BOTTOM = 312;
    private static final int CARD_W = 112, CARD_H = 48, GAP = 8, ROW = 28, PICKER_ROW = 128;
    private static final int BG = 0xFA0E0F22, SIDEBAR = 0xFF141530, CARD = 0xFF1A1C36, CARD_ON = 0xFF292B69,
            BORDER = 0xFF2A2C4C, BORDER_ON = 0xFF4A45B0, ACCENT = 0xFF7C5CFF, BLUE = 0xFF4D7CFF,
            TEXT = 0xFFEDEBFF, MUTED = 0xFF9293B5;
    private static final int[] PRESETS = {0xFFFFFF, 0xB4A0FF, 0x7C5CFF, 0x4D7CFF, 0x40E0FF,
            0x50E080, 0xFFE050, 0xFF9A40, 0xFF5060, 0xFF70D0};
    private static final String[] TABS = {"Wszystkie", "HUD", "Mechaniki"};
    private static final String[] GEAR = {
            "...###...", ".#.###.#.", "..#####..", "###...###", "###...###",
            "###...###", "..#####..", ".#.###.#.", "...###..."};

    private enum Drag { NONE, SLIDER, SHADE, HUE }

    private Module selected; // null = siatka modułów
    private Drag drag = Drag.NONE;
    private Setting.Slider slider;
    private Setting.Color expanded; // otwarty wybór koloru
    private float[] hsb = new float[3];
    private int pickerY;
    private Setting.Key listening;
    private int tab, scroll;
    private float k = 1, ox, oy;

    public ClickGuiScreen() { super(Component.literal("AntiClient")); }

    @Override
    protected void init() {
        k = (float) Math.min(2.0 / minecraft.getWindow().getGuiScale(),
                Math.min((width - 8) / (double) W, (height - 8) / (double) H));
        ox = (width - W * k) / 2;
        oy = (height - H * k) / 2;
        scroll = 0;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x80000012);
    }

    private List<Module> visible() {
        return AntiClient.modules().all().stream()
                .filter(m -> m != AntiClient.modules().client)
                .filter(m -> tab == 0 || (tab == 1) == (m instanceof HudModule))
                .toList();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        double mx = (mouseX - ox) / k, my = (mouseY - oy) / k;
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(k, k);

        round(g, 0, 0, W, H, 16, BG);
        round(g, 4, 4, SIDE - 4, H - 8, 13, SIDEBAR);
        drawSidebar(g, mx, my);

        String title = selected == null ? "Moduły" : selected.name();
        big(g, title, 148, 15, 1.4f, TEXT);
        g.drawString(font, selected == null ? "Konfiguracja modułów klienta" : "Ustawienia", 148, 31, MUTED, false);

        if (selected == null) drawGrid(g, mx, my);
        else drawSettings(g, mx, my);

        g.pose().popMatrix();
    }

    private void drawSidebar(GuiGraphics g, double mx, double my) {
        for (int i = 0; i < 18; i++) {
            g.fill(28 - i, 18 + i, 30 - i, 19 + i, TEXT);
            g.fill(28 + i, 18 + i, 30 + i, 19 + i, TEXT);
        }
        g.fill(11, 36, 47, 38, ACCENT);
        big(g, "ANTI", 54, 18, 1.3f, TEXT);
        big(g, "CLIENT", 54, 30, 1.3f, BLUE);

        button(g, 14, 60, 104, 22, "Moduły", selected == null, mx, my);
        button(g, 14, 265, 104, 18, "Ustawienia", selected == AntiClient.modules().client, mx, my);
        button(g, 14, 289, 104, 18, "Edytuj HUD", false, mx, my);
    }

    private void drawGrid(GuiGraphics g, double mx, double my) {
        int tx = 250;
        for (int i = 0; i < TABS.length; i++) {
            int tw = font.width(TABS[i]) + 14;
            button(g, tx, 47, tw, 16, TABS[i], tab == i, mx, my);
            tx += tw + 4;
        }

        g.enableScissor(GRID_X, GRID_Y, GRID_X + 3 * CARD_W + 2 * GAP, GRID_BOTTOM);
        List<Module> list = visible();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = GRID_X + (i % 3) * (CARD_W + GAP);
            int y = GRID_Y + (i / 3) * (CARD_H + GAP) - scroll;
            boolean hover = inside(mx, my, x, y, CARD_W, CARD_H);

            round(g, x, y, CARD_W, CARD_H, 10, hover ? ACCENT : m.enabled() ? BORDER_ON : BORDER);
            round(g, x + 1, y + 1, CARD_W - 2, CARD_H - 2, 9, m.enabled() ? CARD_ON : CARD);
            round(g, x + 8, y + 10, 28, 28, 8, 0x30FFFFFF);
            g.renderItem(icon(m), x + 14, y + 16);
            g.drawString(font, m.name(), x + CARD_W - 8 - font.width(m.name()), y + 11,
                    m.enabled() ? TEXT : MUTED, false);
            gear(g, x + CARD_W - 18, y + 28, inside(mx, my, x + CARD_W - 22, y + 24, 18, 18) ? TEXT : MUTED);
        }
        g.disableScissor();
    }

    private void drawSettings(GuiGraphics g, double mx, double my) {
        button(g, 440, 16, 58, 18, "< Wróć", false, mx, my);
        g.enableScissor(GRID_X, GRID_Y, 498, GRID_BOTTOM);
        int y = GRID_Y - scroll;
        for (Setting s : selected.settings()) {
            round(g, GRID_X, y, 352, rowHeight(s) - 4, 8, CARD);
            g.drawString(font, s.label, GRID_X + 10, y + 8, TEXT, false);

            if (s instanceof Setting.Bool b) {
                round(g, 464, y + 6, 24, 12, 6, b.value ? ACCENT : 0xFF44465F);
                round(g, b.value ? 477 : 465, y + 7, 10, 10, 5, TEXT);
            } else if (s instanceof Setting.Key key) {
                String name = listening == key ? "naciśnij..." : key.keyName();
                int bw = font.width(name) + 14;
                button(g, 490 - bw, y + 4, bw, 16, name, listening == key, mx, my);
            } else if (s instanceof Setting.Choice c) {
                int bw = font.width(c.name()) + 14;
                button(g, 490 - bw, y + 4, bw, 16, c.name(), false, mx, my);
            } else if (s instanceof Setting.Color c) {
                round(g, 465, y + 5, 24, 14, 5, TEXT);
                round(g, 466, y + 6, 22, 12, 4, 0xFF000000 | c.value);
                if (expanded == c) drawPicker(g, c, y);
            } else if (s instanceof Setting.Slider sl) {
                int fill = (int) ((sl.get() - sl.min) / (sl.max - sl.min) * 120);
                round(g, 330, y + 10, 120, 4, 2, 0xFF44465F);
                g.fill(330, y + 10, 330 + fill, y + 14, ACCENT);
                round(g, 326 + fill, y + 8, 8, 8, 4, TEXT);
                String value = String.format(Locale.ROOT, sl.step < 1 ? "%.2f" : "%.0f", sl.get());
                g.drawString(font, value, 490 - font.width(value), y + 8, MUTED, false);
            }
            y += rowHeight(s);
        }
        g.disableScissor();
    }

    private void drawPicker(GuiGraphics g, Setting.Color c, int y) {
        // gotowe kolory
        for (int i = 0; i < PRESETS.length; i++) {
            int x = 156 + i * 20;
            if (c.value == PRESETS[i]) round(g, x - 2, y + 24, 18, 18, 6, TEXT);
            round(g, x, y + 26, 14, 14, 5, 0xFF000000 | PRESETS[i]);
        }
        // kwadrat: w prawo nasycenie, w dół ciemniej
        for (int i = 0; i < 100; i++) {
            int top = 0xFF000000 | java.awt.Color.HSBtoRGB(hsb[0], i / 99f, 1);
            g.fillGradient(156 + i * 2, y + 48, 158 + i * 2, y + 104, top, 0xFF000000);
        }
        // pasek barw
        for (int i = 0; i < 100; i++) {
            g.fill(156 + i * 2, y + 110, 158 + i * 2, y + 118,
                    0xFF000000 | java.awt.Color.HSBtoRGB(i / 99f, 1, 1));
        }
        int px = 156 + Math.round(hsb[1] * 199), py = y + 48 + Math.round((1 - hsb[2]) * 55);
        round(g, px - 3, py - 3, 7, 7, 3, TEXT);
        round(g, px - 2, py - 2, 5, 5, 2, 0xFF000000 | c.value);
        int hx = 156 + Math.round(hsb[0] * 199);
        g.fill(hx - 1, y + 108, hx + 2, y + 120, TEXT);

        round(g, 372, y + 48, 116, 56, 8, 0xFF000000 | c.value);
        g.drawString(font, String.format("#%06X", c.value), 408, y + 110, MUTED, false);
    }

    private int rowHeight(Setting s) {
        return s == expanded ? PICKER_ROW : ROW;
    }

    private int maxScroll() {
        int content = selected == null
                ? (visible().size() + 2) / 3 * (CARD_H + GAP)
                : selected.settings().stream().mapToInt(this::rowHeight).sum();
        return Math.max(0, content - (GRID_BOTTOM - GRID_Y));
    }

    private ItemStack icon(Module m) {
        return new ItemStack(switch (m.id()) {
            case "fps" -> Items.CLOCK;
            case "armor" -> Items.DIAMOND_CHESTPLATE;
            case "zoom" -> Items.SPYGLASS;
            case "fullbright" -> Items.TORCH;
            case "hitbox" -> Items.TARGET;
            case "shulker" -> Items.SHULKER_BOX;
            default -> Items.COMPARATOR;
        });
    }

    private void gear(GuiGraphics g, int x, int y, int color) {
        for (int row = 0; row < GEAR.length; row++) {
            for (int col = 0; col < GEAR[row].length(); col++) {
                if (GEAR[row].charAt(col) == '#') g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

    private void big(GuiGraphics g, String text, int x, int y, float size, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size, size);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popMatrix();
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String text, boolean active, double mx, double my) {
        round(g, x, y, w, h, 6, active ? CARD_ON : inside(mx, my, x, y, w, h) ? BORDER : CARD);
        g.drawString(font, text, x + (w - font.width(text)) / 2, y + (h - 8) / 2, active ? TEXT : MUTED, false);
    }

    private static void round(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - d * d));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void open(Module module) {
        selected = module;
        scroll = 0;
        listening = null;
        expanded = null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = (event.x() - ox) / k, my = (event.y() - oy) / k;
        if (event.button() != 0) return false;
        listening = null;

        if (inside(mx, my, 14, 60, 104, 22)) { open(null); return true; }
        if (inside(mx, my, 14, 265, 104, 18)) { open(AntiClient.modules().client); return true; }
        if (inside(mx, my, 14, 289, 104, 18)) { minecraft.setScreen(new HudEditorScreen()); return true; }

        if (selected == null) {
            int tx = 250;
            for (int i = 0; i < TABS.length; i++) {
                int tw = font.width(TABS[i]) + 14;
                if (inside(mx, my, tx, 47, tw, 16)) {
                    tab = i;
                    scroll = 0;
                    return true;
                }
                tx += tw + 4;
            }
            if (my < GRID_Y || my >= GRID_BOTTOM) return false;
            List<Module> list = visible();
            for (int i = 0; i < list.size(); i++) {
                int x = GRID_X + (i % 3) * (CARD_W + GAP);
                int y = GRID_Y + (i / 3) * (CARD_H + GAP) - scroll;
                if (!inside(mx, my, x, y, CARD_W, CARD_H)) continue;
                if (inside(mx, my, x + CARD_W - 22, y + 24, 18, 18)) open(list.get(i));
                else list.get(i).toggle();
                return true;
            }
            return false;
        }

        if (inside(mx, my, 440, 16, 58, 18)) { open(null); return true; }
        if (!inside(mx, my, GRID_X, GRID_Y, 352, GRID_BOTTOM - GRID_Y)) return false;

        int y = GRID_Y - scroll;
        for (Setting s : selected.settings()) {
            if (my >= y && my < y + rowHeight(s) - 4) {
                clickSetting(s, mx, my, y);
                return true;
            }
            y += rowHeight(s);
        }
        return false;
    }

    private void clickSetting(Setting s, double mx, double my, int y) {
        if (s instanceof Setting.Bool b) b.value = !b.value;
        else if (s instanceof Setting.Key key) listening = key;
        else if (s instanceof Setting.Choice c) c.next();
        else if (s instanceof Setting.Color c) clickColor(c, mx, my, y);
        else if (s instanceof Setting.Slider sl && mx >= 322 && mx <= 458) {
            slider = sl;
            drag = Drag.SLIDER;
            update(mx, my);
        }
    }

    private void clickColor(Setting.Color c, double mx, double my, int y) {
        if (my < y + 24) {
            if (expanded == c) {
                expanded = null;
            } else {
                expanded = c;
                java.awt.Color.RGBtoHSB(c.value >> 16 & 255, c.value >> 8 & 255, c.value & 255, hsb);
                // przewiń, żeby cały wybór koloru był widoczny
                int overflow = y + PICKER_ROW - GRID_BOTTOM;
                if (overflow > 0) scroll += Math.min(overflow, y - GRID_Y);
            }
            scroll = Math.clamp(scroll, 0, maxScroll());
            return;
        }
        if (expanded != c) return;
        for (int i = 0; i < PRESETS.length; i++) {
            if (inside(mx, my, 156 + i * 20, y + 26, 14, 14)) {
                c.value = PRESETS[i];
                java.awt.Color.RGBtoHSB(c.value >> 16 & 255, c.value >> 8 & 255, c.value & 255, hsb);
                return;
            }
        }
        pickerY = y;
        if (inside(mx, my, 156, y + 48, 200, 56)) drag = Drag.SHADE;
        else if (inside(mx, my, 156, y + 108, 200, 12)) drag = Drag.HUE;
        update(mx, my);
    }

    private void update(double mx, double my) {
        if (drag == Drag.SLIDER) {
            double t = Math.clamp((mx - 330) / 120.0, 0.0, 1.0);
            slider.set(slider.min + t * (slider.max - slider.min));
        } else if (drag == Drag.SHADE || drag == Drag.HUE) {
            float t = (float) Math.clamp((mx - 156) / 199.0, 0.0, 1.0);
            if (drag == Drag.HUE) {
                hsb[0] = t;
            } else {
                hsb[1] = t;
                hsb[2] = 1 - (float) Math.clamp((my - pickerY - 48) / 55.0, 0.0, 1.0);
            }
            expanded.value = java.awt.Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF;
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (drag == Drag.NONE) return false;
        update((event.x() - ox) / k, (event.y() - oy) / k);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        drag = Drag.NONE;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (drag == Drag.NONE) scroll = Math.clamp(scroll - (int) (scrollY * 20), 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        Setting.Key menuKey = AntiClient.modules().client.openKey;
        if (listening != null) {
            if (!event.isEscape()) listening.code = event.key();
            else if (listening != menuKey) listening.code = -1;
            listening = null;
            return true;
        }
        if (event.isEscape() && selected != null) {
            open(null);
            return true;
        }
        if (event.key() == menuKey.code) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override public void removed() { AntiClient.config().save(); }
    @Override public boolean isPauseScreen() { return false; }
}