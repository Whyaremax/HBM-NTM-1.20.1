package com.hbm_m.blockentity.bomb;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.lib.RefStrings;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/** Save-compatible Prototype type backed by the shared bomb state machine. */
public class NukePrototypeBlockEntity extends DataDrivenBombBlockEntity {

    public NukePrototypeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NUKE_PROTOTYPE_BE.get(), pos, state,
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "prototype"));
    }
}
