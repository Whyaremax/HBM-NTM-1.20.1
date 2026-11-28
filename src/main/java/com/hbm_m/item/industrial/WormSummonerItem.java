package com.hbm_m.item.industrial;

import com.hbm_m.entity.mob.BallsOTronPrime;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/** The original assembled one-use spawner. Consume it only after an actual server spawn. */
public final class WormSummonerItem extends Item {
    public WormSummonerItem() { super(new Properties().stacksTo(1)); }

    @Override public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        var clicked = context.getClickedPos();
        var side = context.getClickedFace();
        if (player == null || !player.getAbilities().mayBuild || !player.mayUseItemAt(clicked.relative(side), side,
                context.getItemInHand())) return InteractionResult.PASS;
        if (context.getLevel() instanceof ServerLevel server) {
            var at = Vec3.atBottomCenterOf(clicked.above()).add(side.getStepX() * 2, side.getStepY() * 2,
                    side.getStepZ() * 2);
            if (!BallsOTronPrime.summon(server, clicked.above(), at, context.getItemInHand(), Vec3.ZERO)) {
                player.displayClientMessage(Component.translatable("message.hbm_m.worm_summon_failed"), true);
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }
}
