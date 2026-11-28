package com.hbm_m.block.bomb;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.blockentity.bomb.NukePrototypeBlockEntity;
import com.hbm_m.lib.RefStrings;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Published Prototype block ID retained as a thin compatibility wrapper around
 * the shared, data-driven bomb implementation.
 */
public final class NukePrototypeBlock extends DataDrivenBombBlock {
    public NukePrototypeBlock(Properties properties) {
        super(properties, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "prototype"));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NukePrototypeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(
                type, ModBlockEntities.NUKE_PROTOTYPE_BE.get(), DataDrivenBombBlockEntity::serverTick);
    }
}
