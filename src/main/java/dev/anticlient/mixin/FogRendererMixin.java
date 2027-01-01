package dev.anticlient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.anticlient.AntiClient;
import dev.anticlient.module.impl.SkyModule;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @ModifyReturnValue(method = "computeFogColor", at = @At("RETURN"))
    private Vector4f anticlient$horizon(Vector4f original) {
        SkyModule sky = AntiClient.modules().sky;
        if (!sky.active()) return original;
        int c = sky.horizonColor();
        return new Vector4f(
                ((c >> 16) & 255) / 255f,
                ((c >> 8) & 255) / 255f,
                (c & 255) / 255f,
                original.w);
    }
}