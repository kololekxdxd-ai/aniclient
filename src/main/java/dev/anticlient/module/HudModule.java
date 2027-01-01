package dev.anticlient.module;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public abstract class HudModule extends Module {
    public record Box(int x, int y, int width, int height, float scale) {
        public boolean contains(double mx, double my) {
            return mx >= x && mx < x + width && my >= y && my < y + height;
        }
    }

    private final double defaultX, defaultY;
    protected final Setting.Slider posX, posY; // ułamek ekranu

    public final Setting.Slider scale = add(new Setting.Slider("scale", prefix() + "Skala", 1, 0.5, 4, 0.05));
    private final Setting.Color textColor = add(new Setting.Color("color", prefix() + "kolor", 0xB4A0FF));
    private final Setting.Slider opacity = add(new Setting.Slider("opacity", prefix() + "krycie tekstu", 1, 0.1, 1, 0.05));
    private final Setting.Slider background = add(new Setting.Slider("background", prefix() + "krycie tła", 0.5, 0, 1, 0.05));

    protected HudModule(String id, String name, double x, double y) {
        super(id, name, true, true);
        defaultX = x;
        defaultY = y;
        posX = new Setting.Slider("x", prefix() + "pozycja X", x, 0, 1, 0.001);
        posY = new Setting.Slider("y", prefix() + "pozycja Y", y, 0, 1, 0.001);
    }

    protected String prefix() { return ""; }
    protected double anchorX() { return 0; }

    protected abstract int contentWidth(Minecraft mc);
    protected abstract int contentHeight(Minecraft mc);
    protected abstract void draw(GuiGraphics g, Minecraft mc, int color, boolean preview);

    public Box box(Minecraft mc) {
        float s = (float) (scale.get() * 2.0 / mc.getWindow().getGuiScale());
        int w = (int) Math.ceil(contentWidth(mc) * s);
        int h = (int) Math.ceil(contentHeight(mc) * s);
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        int x = (int) Math.clamp(Math.round(posX.get() * screenW - anchorX() * w), 0, Math.max(0, screenW - w));
        int y = (int) Math.clamp(Math.round(posY.get() * screenH), 0, Math.max(0, screenH - h));
        return new Box(x, y, w, h, s);
    }

    public void resize(Minecraft mc, double w, double h) {
        double s = (w + h) / (contentWidth(mc) + contentHeight(mc));
        scale.set(s * mc.getWindow().getGuiScale() / 2.0);
    }

    // przeciąganie: podajemy lewy górny róg w pikselach GUI
    public void drag(Minecraft mc, double left, double top) {
        Box b = box(mc);
        moveTo((left + anchorX() * b.width()) / mc.getWindow().getGuiScaledWidth(),
                top / mc.getWindow().getGuiScaledHeight());
    }

    public void render(GuiGraphics g, Minecraft mc, boolean preview) {
        Box box = box(mc);
        int bgAlpha = (int) Math.round(background.get() * 255);
        int textAlpha = (int) Math.round(opacity.get() * 255);
        int color = textAlpha << 24 | textColor.value;

        g.pose().pushMatrix();
        g.pose().translate(box.x(), box.y());
        g.pose().scale(box.scale(), box.scale());
        g.fill(0, 0, contentWidth(mc), contentHeight(mc), bgAlpha << 24 | 0x12121C);
        draw(g, mc, color, preview);
        g.pose().popMatrix();
    }

    public void moveTo(double x, double y) {
        posX.set(x);
        posY.set(y);
    }

    public void resetPosition() { moveTo(defaultX, defaultY); }

    @Override
    public JsonObject save() {
        JsonObject json = super.save();
        json.addProperty("x", posX.get());
        json.addProperty("y", posY.get());
        return json;
    }

    @Override
    public void load(JsonObject json) {
        super.load(json);
        if (json.has("x") && json.has("y")) moveTo(json.get("x").getAsDouble(), json.get("y").getAsDouble());
    }
}