package com.hbm_m.mixin.client;

import com.hbm_m.client.gui.JeiFluidShader;
import java.util.function.Supplier;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** JEI's Forge fluid tiles have atlas UVs, unlike users of a pack's custom GUI shader. */
@Pseudo
@Mixin(targets = "mezz.jei.library.render.FluidTankRenderer", remap = false)
public abstract class JeiNativeFluidShaderMixin {
    // JEI 15.20 uses drawTextureWithMasking; 15.59 uses drawTexture.
    @Redirect(method = {"drawTextureWithMasking", "drawTexture"},
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShader(Ljava/util/function/Supplier;)V"),
            require = 0)
    private static void hbm$bindFluidShader(Supplier<ShaderInstance> original) {
        JeiFluidShader.bind(original);
    }
}
