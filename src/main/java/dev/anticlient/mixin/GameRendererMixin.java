package dev.anticlient.mixin;

import dev.anticlient.AntiClient;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void anticlient$zoom(Camera camera, float partialTick, boolean useFovSetting,
                                 CallbackInfoReturnable<Float> cir) {
        if (!useFovSetting) return; // nie przybliżaj ręki
        float divisor = AntiClient.modules().zoom.divisor();
        if (divisor > 1.001f) cir.setReturnValue(cir.getReturnValue() / divisor);
    }
}