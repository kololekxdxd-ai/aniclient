package dev.anticlient.module.impl;

import dev.anticlient.module.Module;
import dev.anticlient.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public final class ShulkerModule extends Module {
    private final Setting.Bool needShift = add(new Setting.Bool("needShift", "Tylko z Shiftem", false));
    private final Setting.Choice side = add(new Setting.Choice("side", "Strona podglądu", 0,
            "Lewo", "Prawo", "Góra", "Dół"));
    private final Setting.Slider size = add(new Setting.Slider("size", "Rozmiar podglądu", 1, 0.5, 2, 0.05));

    public ShulkerModule() { super("shulker", "Shulkery", true, true); }

    public void render(GuiGraphics g, ItemStack stack, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        if (!enabled() || (needShift.value && !mc.hasShiftDown())) return;
        if (!(stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock)) return;

        NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);

        float s = (float) size.get();
        int w = (int) (170 * s), h = (int) (74 * s);
        int x = mouseX - w / 2;
        int y = mouseY - h / 2;
        switch (side.index) {
            case 0 -> x = mouseX - w - 8 >= 2 ? mouseX - w - 8 : mouseX + 12;
            case 1 -> x = mouseX + 12 + w <= g.guiWidth() - 2 ? mouseX + 12 : mouseX - w - 8;
            case 2 -> y = mouseY - h - 16 >= 2 ? mouseY - h - 16 : mouseY + 16;
            default -> y = mouseY + 16 + h <= g.guiHeight() - 2 ? mouseY + 16 : mouseY - h - 16;
        }
        x = Math.clamp(x, 2, Math.max(2, g.guiWidth() - w - 2));
        y = Math.clamp(y, 2, Math.max(2, g.guiHeight() - h - 2));

        g.nextStratum();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
        g.fill(0, 0, 170, 74, 0xF0141530);
        g.fill(0, 0, 170, 2, 0xFF7C5CFF);
        g.drawString(mc.font, mc.font.plainSubstrByWidth(stack.getHoverName().getString(), 160),
                5, 6, 0xFFEDEBFF, false);
        for (int i = 0; i < 27; i++) {
            int sx = 4 + (i % 9) * 18, sy = 18 + (i / 9) * 18;
            g.fill(sx, sy, sx + 17, sy + 17, 0xFF25274A);
            g.renderItem(items.get(i), sx, sy);
            g.renderItemDecorations(mc.font, items.get(i), sx, sy);
        }
        g.pose().popMatrix();
    }
}