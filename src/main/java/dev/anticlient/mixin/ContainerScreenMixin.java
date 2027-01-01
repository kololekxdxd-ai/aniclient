package dev.anticlient.mixin;

import dev.anticlient.AntiClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public class ContainerScreenMixin {
    @Shadow protected Slot hoveredSlot;

    @Inject(method = "renderTooltip", at = @At("TAIL"))
    private void anticlient$shulker(GuiGraphics g, int x, int y, CallbackInfo ci) {
        if (hoveredSlot != null && hoveredSlot.hasItem()) {
            AntiClient.modules().shulker.render(g, hoveredSlot.getItem(), x, y);
        }
    }
}