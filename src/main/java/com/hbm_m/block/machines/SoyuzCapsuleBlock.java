package com.hbm_m.block.machines;

import com.hbm_m.blockentity.machines.SoyuzCapsuleBlockEntity;
import dev.architectury.registry.menu.MenuRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Persistent, automatable cargo inventory placed by a returning Soyuz capsule. */
public final class SoyuzCapsuleBlock extends BaseEntityBlock {
    public SoyuzCapsuleBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SoyuzCapsuleBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof MenuProvider provider) {
            MenuRegistry.openExtendedMenu(serverPlayer, provider, buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())
                && level.getBlockEntity(pos) instanceof SoyuzCapsuleBlockEntity capsule) {
            SimpleContainer contents = new SimpleContainer(SoyuzCapsuleBlockEntity.SLOT_COUNT);
            for (int slot = 0; slot < SoyuzCapsuleBlockEntity.SLOT_COUNT; slot++) {
                contents.setItem(slot, capsule.getInventory().getStackInSlot(slot));
            }
            Containers.dropContents(level, pos, contents);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
