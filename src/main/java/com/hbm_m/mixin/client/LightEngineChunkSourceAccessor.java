package com.hbm_m.mixin.client;

import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LightEngine.class)
public interface LightEngineChunkSourceAccessor {
    @Accessor("chunkSource") LightChunkGetter hbm_m$getChunkSource();
}
