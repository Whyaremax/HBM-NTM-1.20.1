package com.hbm_m.block.machines.rbmk;

import com.hbm_m.blockentity.ExternalMachineBlockEntity;

import com.hbm_m.blockentity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/** Collision and interaction for the upper three metres of a column. No separate inventory. */
public class RBMKColumnPartBlock extends BaseEntityBlock {
    public static final IntegerProperty OFFSET = IntegerProperty.create("offset", 1, 3);
    public RBMKColumnPartBlock(Properties properties) { super(properties.noLootTable()); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(OFFSET); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Part(pos, state); }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos base = pos.below(state.getValue(OFFSET));
        BlockState controller = level.getBlockState(base);
        return controller.getBlock() instanceof RBMKColumnBlock
                ? controller.use(level, player, hand, new BlockHitResult(hit.getLocation(), hit.getDirection(), base, hit.isInside()))
                : InteractionResult.PASS;
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            BlockPos base = pos.below(state.getValue(OFFSET));
            if (level.getBlockState(base).getBlock() instanceof RBMKColumnBlock) level.destroyBlock(base, true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
    public static class Part extends ExternalMachineBlockEntity implements com.hbm_m.api.fluids.FluidStorageIdentity {
        public Part(BlockPos pos, BlockState state) { super(ModBlockEntities.RBMK_PART_BE.get(), pos, state); }
        @Override public Object fluidStorageIdentity() {
            if (!isRemoved() && level != null) {
                BlockPos at = worldPosition.below(getBlockState().getValue(OFFSET));
                if (level.hasChunkAt(at)
                        && level.getBlockEntity(at) instanceof com.hbm_m.blockentity.machines.rbmk.RBMKColumnBlockEntity base
                        && !base.isRemoved()) {
                    return base instanceof com.hbm_m.api.fluids.FluidStorageIdentity storage
                            ? storage.fluidStorageIdentity() : base;
                }
            }
            return this;
        }
        @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap, Direction side) {
            if (!isRemoved() && level != null) {
                BlockPos at = worldPosition.below(getBlockState().getValue(OFFSET));
                if (!level.hasChunkAt(at)) return LazyOptional.empty();
                BlockEntity base = level.getBlockEntity(at);
                if (base instanceof com.hbm_m.blockentity.machines.rbmk.RBMKColumnBlockEntity) return machineCapability(base, cap, side);
            }
            return super.getMachineCapability(cap, side);
        }
    }
}
