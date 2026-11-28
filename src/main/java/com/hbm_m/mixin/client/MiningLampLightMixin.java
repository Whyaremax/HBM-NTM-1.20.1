package com.hbm_m.mixin.client;

import com.hbm_m.client.MiningLampLighting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockLightEngine.class)
public abstract class MiningLampLightMixin {
    @Inject(method = "getEmission", at = @At("RETURN"), cancellable = true)
    private void hbm_m$virtualMiningLight(long pos, BlockState state, CallbackInfoReturnable<Integer> callback) {
        if (!state.isAir()) return;
        // This mixin also exists in an integrated server JVM, but its engine's
        // chunk owner never matches the client light source.
        int emission = MiningLampLighting.emission(((LightEngineChunkSourceAccessor) this).hbm_m$getChunkSource(), pos);
        if (emission > callback.getReturnValueI()) callback.setReturnValue(emission);
    }
}
