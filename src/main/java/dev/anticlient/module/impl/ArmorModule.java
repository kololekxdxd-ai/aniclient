package dev.anticlient.module.impl;

import dev.anticlient.module.HudModule;
import dev.anticlient.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArmorModule extends HudModule {
    private static final EquipmentSlot[] SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final Setting.Bool durability = add(new Setting.Bool("durability", "Pokaż wytrzymałość", true));

    public ArmorModule() { super("armor", "Armor Status", 0.01, 0.15); }

    @Override protected int contentWidth(Minecraft mc) { return durability.value ? 52 : 20; }
    @Override protected int contentHeight(Minecraft mc) { return 4 * 18; }

    @Override
    protected void draw(GuiGraphics g, Minecraft mc, int color, boolean preview) {
        if (mc.player == null) return;
        ItemStack[] stacks = new ItemStack[SLOTS.length];
        boolean empty = true;
        for (int i = 0; i < SLOTS.length; i++) {
            stacks[i] = mc.player.getItemBySlot(SLOTS[i]);
            empty &= stacks[i].isEmpty();
        }
        if (preview && empty) { // przykładowa zbroja tylko w edytorze
            stacks = new ItemStack[]{new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                    new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)};
        }
        for (int i = 0; i < stacks.length; i++) {
            ItemStack stack = stacks[i];
            if (stack.isEmpty()) continue;
            g.renderItem(stack, 2, i * 18 + 1);
            if (durability.value && stack.isDamageableItem()) {
                String left = String.valueOf(stack.getMaxDamage() - stack.getDamageValue());
                g.drawString(mc.font, left, 22, i * 18 + 5, color, true);
            }
        }
    }
}