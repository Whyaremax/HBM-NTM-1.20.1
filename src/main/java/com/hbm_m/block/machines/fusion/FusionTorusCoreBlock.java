package com.hbm_m.block.machines.fusion;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.blockentity.machines.fusion.MachineFusionTorusBlockEntity;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.fusion.FusionTorusAssembly;
import com.hbm_m.blockentity.machines.fusion.FusionTorusCoreBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

public final class FusionTorusCoreBlock extends BaseEntityBlock {
    public FusionTorusCoreBlock(Properties properties){super(properties);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new FusionTorusCoreBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.STRUCT_TORUS_CORE_BE.get(),FusionTorusCoreBlockEntity::tick);}
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server && FusionTorusAssembly.assemble(server, pos)
                && level.getBlockEntity(pos) instanceof MachineFusionTorusBlockEntity reactor) {
            Milestones.rememberOperatorIfAbsent(reactor, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){var item=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof FusionTorusCoreBlockEntity be&&!be.getRetainedState().isEmpty()){var data=new net.minecraft.nbt.CompoundTag();data.put("RetainedFusion",FusionTorusAssembly.portableRetainedState(be.getRetainedState()));item.getOrCreateTag().put("BlockEntityTag",data);}return List.of(item);}
}
