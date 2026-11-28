package com.hbm_m.block.generic;

import com.hbm_m.armormod.item.GoldenWireCutterItem;
import com.hbm_m.blockentity.PedestalBlockEntity;
import com.hbm_m.handler.CreeperDisarm;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class PedestalBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 4, 16),
            box(2, 4, 2, 14, 12, 14), box(0, 12, 0, 16, 16, 16));

    public PedestalBlock(Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PedestalBlockEntity(pos, state);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() || player.isSpectator()
                || !(level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        boolean inserting = !held.isEmpty();
        if (inserting == pedestal.hasItem()) return InteractionResult.PASS;
        if (!level.isClientSide) player.setItemInHand(hand, pedestal.replaceItem(held));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !state.is(next.getBlock())
                && level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal && pedestal.hasItem()) {
            popResource(level, pos, pedestal.replaceItem(ItemStack.EMPTY));
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal && pedestal.hasWireCutter()) {
            CreeperDisarm.pulse(level, new AABB(pos).inflate(GoldenWireCutterItem.PEDESTAL_RANGE), null);
            pedestal.scheduleWireCutter(level);
        }
    }
}
