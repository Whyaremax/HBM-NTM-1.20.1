package com.hbm_m.block.generic;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.entity.mob.BallsOTronPrime;
import com.hbm_m.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The placeable legacy encounter block used by a Mechanist's Circle. */
public final class MechanistCircleBlock extends Block {
    public MechanistCircleBlock(Properties properties) { super(properties); }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        var key = player.getItemInHand(hand);
        if (!key.is(ModItems.MECH_KEY.get()) || !player.getAbilities().mayBuild
                || !player.mayUseItemAt(pos, hit.getDirection(), key)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            var at = new Vec3(pos.getX() + .5, Math.min(300, server.getMaxBuildHeight() - 5), pos.getZ() + .5);
            if (!BallsOTronPrime.summon(server, pos.above(), at, key, new Vec3(0, -.9, 0))) return InteractionResult.FAIL;
            server.setBlockAndUpdate(pos, ModBlocks.BRICK_JUNGLE_CRACKED.get().defaultBlockState());
            if (!player.getAbilities().instabuild) key.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
