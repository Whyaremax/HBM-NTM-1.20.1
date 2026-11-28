package com.hbm_m.sound;

import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Original PUREX uses the chemical-plant loop at three-quarter pitch. Client-only. */
@OnlyIn(Dist.CLIENT)
public final class PurexSoundInstance extends ChemicalPlantSoundInstance {
    public PurexSoundInstance(BlockPos pos) { super(pos); pitch = .75f; }
}
