package dev.anticlient.mixin;

import dev.anticlient.AntiClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightTexture.class)
public class LightTextureMixin {
    @Redirect(method = "updateLightTexture", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object anticlient$fullbright(OptionInstance<?> option) {
        var module = AntiClient.modules().fullbright;
        if (module.enabled() && option == Minecraft.getInstance().options.gamma()) {
            return module.strength.get();
        }
        return option.get();
    }
}