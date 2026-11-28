package com.hbm_m.block.machines;

import com.hbm_m.blockentity.machines.watz.WatzPumpBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzAssembly;
import com.hbm_m.blockentity.machines.watz.WatzFailureService;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;

public final class WatzPumpBlock extends BaseEntityBlock {
    public static final BooleanProperty UPPER=BooleanProperty.create("upper");
    public WatzPumpBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(UPPER,false));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(UPPER);}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        if(state.getValue(UPPER))return level.hasChunkAt(pos.below())&&level.getBlockState(pos.below()).is(this)&&!level.getBlockState(pos.below()).getValue(UPPER);
        return !level.isOutsideBuildHeight(pos.above())&&level.hasChunkAt(pos.above())&&(level.getBlockState(pos.above()).canBeReplaced()||level.getBlockState(pos.above()).is(this)&&level.getBlockState(pos.above()).getValue(UPPER));
    }
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){
        super.onPlace(state,level,pos,old,moving);
        if(!level.isClientSide&&!state.is(old.getBlock())&&!state.getValue(UPPER)&&canSurvive(state,level,pos))level.setBlock(pos.above(),defaultBlockState().setValue(UPPER,true),3);
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!level.isClientSide&&!state.is(next.getBlock())){
            var other=state.getValue(UPPER)?pos.below():pos.above();
            if(level.hasChunkAt(other)&&level.getBlockState(other).is(this)&&level.getBlockState(other).getValue(UPPER)!=state.getValue(UPPER)){
                var lower=state.getValue(UPPER)?pos.below():pos;
                boolean claimed=level instanceof ServerLevel server&&WatzFailureService.hasPendingController(server,lower.below(3));
                if(state.getValue(UPPER)&&!WatzAssembly.isMutating()&&!claimed)level.destroyBlock(other,true);else level.setBlock(other,Blocks.AIR.defaultBlockState(),3);
            }
        }
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){
        if(state.getValue(UPPER))return List.of();
        var position=params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN);
        if(position!=null&&WatzFailureService.hasPendingController(params.getLevel(),BlockPos.containing(position).below(3)))return List.of();
        return List.of(new ItemStack(this));
    }
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return state.getValue(UPPER)?null:new WatzPumpBlockEntity(pos,state);}
}
