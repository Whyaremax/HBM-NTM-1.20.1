package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.blockentity.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class RBMKControlManualBlockEntity extends RBMKControlBlockEntity {

    public boolean moderated = false;

    public RBMKControlManualBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RBMK_CONTROL_BE.get(), pos, state);
        moderated = state.getBlock() instanceof com.hbm_m.block.machines.rbmk.RBMKControlManualBlock block && block.moderated;
    }

    @Override
    public boolean isModerated() { return moderated; }

    @Override public String getRenderTexturePrefix() { return moderated ? "rbmk_control_mod" : "rbmk_control"; }

    public static void tick(Level level, BlockPos pos, BlockState state, RBMKControlManualBlockEntity be) {
        baseTick(level, pos, state, be);
        if (!level.isClientSide) {
            be.lastLevel = be.level;
            be.moveLevelToTarget(level);
        }
    }
}
