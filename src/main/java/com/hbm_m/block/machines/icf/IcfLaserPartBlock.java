package com.hbm_m.block.machines.icf;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.icf.IcfLaserPartBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Hidden assembled proxy. Breaking one returns that actual source part, not an extra whole laser. */
public final class IcfLaserPartBlock extends BaseEntityBlock implements com.hbm_m.interfaces.ILookOverlay {
    public static final BooleanProperty PORT=BooleanProperty.create("port");
    public IcfLaserPartBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(PORT,false));}
    @Override public void printHook(net.minecraft.client.gui.GuiGraphics graphics,Level level,BlockPos pos){com.hbm_m.client.overlay.IcfLookOverlay.renderLaser(graphics,level,pos);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block,BlockState> builder){builder.add(PORT);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new IcfLaserPartBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.ICF_LASER_PART_BE.get(),IcfLaserPartBlockEntity::tick);}
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){
        if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof IcfLaserPartBlockEntity part&&part.originalKind()!=null)
            return List.of(new ItemStack(IcfLaserComponentBlock.block(part.originalKind())));
        return List.of();
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock())&&level.getBlockEntity(pos) instanceof IcfLaserPartBlockEntity part)part.memberRemoved();
        super.onRemove(state,level,pos,next,moving);
    }
}
