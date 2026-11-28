package com.hbm_m.block.machines.fusion;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.fusion.FusionTorusAssembly;
import com.hbm_m.blockentity.machines.fusion.MachineFusionTorusBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/** Formed-only controller. Placing its admin item does not manufacture925 paid components. */
public final class MachineFusionTorusBlock extends BaseEntityBlock {
    public MachineFusionTorusBlock(Properties properties){super(properties);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineFusionTorusBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.TORUS_BE.get(),MachineFusionTorusBlockEntity::tick);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){if(!level.isClientSide&&player instanceof ServerPlayer server&&level.getBlockEntity(pos) instanceof MachineFusionTorusBlockEntity reactor)NetworkHooks.openScreen(server,reactor,pos);return InteractionResult.sidedSuccess(level.isClientSide);}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(level instanceof ServerLevel server&&!state.is(next.getBlock())&&!FusionTorusAssembly.isMutating()&&level.getBlockEntity(pos) instanceof MachineFusionTorusBlockEntity be)FusionTorusAssembly.dismantle(server,be,pos);super.onRemove(state,level,pos,next,moving);}
    @Override public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        var reactor = Milestones.fusionBlastTarget(level, pos, state);
        super.onBlockExploded(state, level, pos, explosion);
        Milestones.fusionBlownUpByExplosion(reactor, explosion);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){return List.of();}
}
