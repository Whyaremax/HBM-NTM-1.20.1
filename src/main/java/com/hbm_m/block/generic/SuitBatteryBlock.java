package com.hbm_m.block.generic;

import java.util.List;

import com.hbm_m.item.protection.SuitBatteryItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SuitBatteryBlock extends Block {
    private static final VoxelShape BODY = Block.box(6, 0, 6, 10, 6, 10);
    // The original terminal sticks slightly above the solid body.
    private static final VoxelShape OUTLINE = Block.box(6, 0, 6, 10, 7.3125, 10);

    public SuitBatteryBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BODY;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        return SuitBatteryItem.activate(level, player,
                () -> level.getBlockState(pos).is(this) && level.removeBlock(pos, false));
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        SuitBatteryItem.appendChargingTooltip(tooltip);
    }
}
