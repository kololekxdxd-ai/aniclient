package dev.anticlient.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.anticlient.AntiClient;
import dev.anticlient.module.impl.SkyModule;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void anticlient$sky(CallbackInfo ci, @Local(argsOnly = true) SkyRenderState state) {
        SkyModule sky = AntiClient.modules().sky;
        if (!sky.active()) return;
        state.skyColor = 0xFF000000 | sky.topColor();
        state.starBrightness = sky.starBrightness();
        state.sunriseAndSunsetColor = 0;
    }
}