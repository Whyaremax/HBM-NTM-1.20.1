package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockSideTuples;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Original 5x5x5 PUREX envelope; only the base ring has automation connectors. */
public final class MachinePurexBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    private final MultiblockStructureHelper structure;
    public MachinePurexBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
        String[] base={"BBBBB","BOOOB","BOCOB","BOOOB","BBBBB"};
        String[] upper={"OOOOO","OOOOO","OOOOO","OOOOO","OOOOO"};
        var roles=Map.of('C',PartRole.CONTROLLER,'B',PartRole.UNIVERSAL_CONNECTOR,'O',PartRole.DEFAULT);
        var sides=Map.of('B',MultiblockSideTuples.energy(true,true,true,true,true,false),'C',MultiblockSideTuples.energy(true,true,true,true,true,false));
        var fluids=Map.of('B',MultiblockSideTuples.fluid(true,true,true,true,true,false),'C',MultiblockSideTuples.fluid(true,true,true,true,true,false));
        structure=MultiblockStructureHelper.createFromLayersWithRolesAndSides(new String[][]{base,upper,upper,upper,upper},Map.of(),()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),roles,null,sides,fluids);
    }
    @Override public MultiblockStructureHelper getStructureHelper(){return structure;}
    @Override public PartRole getPartRole(BlockPos local){return structure.resolvePartRole(local,this);}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){super.onPlace(state,level,pos,old,moving);if(!level.isClientSide&&!state.is(old.getBlock()))placeMultiblockStructure(level,pos,state);}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        if(!super.canSurvive(state,level,pos))return false;Direction facing=state.getValue(FACING),right=facing.getClockWise();
        for(var local:structure.getStructureMap().keySet()){
            if(local.equals(BlockPos.ZERO))continue;var part=pos.offset(right.getStepX()*local.getX()-facing.getStepX()*local.getZ(),local.getY(),right.getStepZ()*local.getX()-facing.getStepZ()*local.getZ());
            if(level.isOutsideBuildHeight(part)||!level.hasChunkAt(part))return false;
            if(level.getBlockEntity(part) instanceof UniversalMachinePartBlockEntity existing&&pos.equals(existing.getControllerPos()))continue;
            if(!level.getBlockState(part).canBeReplaced())return false;
        }return true;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(!level.isClientSide&&!state.is(next.getBlock())){if(level.getBlockEntity(pos) instanceof MachinePurexBlockEntity be)be.dropInventoryContents();structure.destroyStructure(level,pos,state.getValue(FACING));}super.onRemove(state,level,pos,next,moving);}
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return structure.generateShapeFromParts(state.getValue(FACING));}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachinePurexBlockEntity(pos,state);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(!level.isClientSide&&net.minecraftforge.fluids.FluidUtil.interactWithFluidHandler(player,hand,level,pos,hit.getDirection()))return InteractionResult.SUCCESS;
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof MachinePurexBlockEntity be)MenuRegistry.openExtendedMenu((ServerPlayer)player,be,buf->buf.writeBlockPos(pos));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.PUREX_BE.get(),MachinePurexBlockEntity::tick);}
}
