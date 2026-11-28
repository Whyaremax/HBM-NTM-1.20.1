package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockSideTuples;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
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
import net.minecraftforge.network.NetworkHooks;

/** Original3×5×2 body, one-block facade offset, three fluid ports and rear power connector. */
public final class MachineLargeTurbineBlock extends BaseEntityBlock implements IMultiblockController,com.hbm_m.interfaces.ILookOverlay {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    private final MultiblockStructureHelper structure;
    public MachineLargeTurbineBlock(Properties properties){
        super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
        structure=MultiblockStructureHelper.createFromLayersWithRolesAndSides(
                new String[][]{{"OFO","LCR","OOO","OOO","OEO"},{"OOO","OOO","OOO","OOO","OOO"}},Map.of(),
                ()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),
                Map.of('C',PartRole.CONTROLLER,'O',PartRole.DEFAULT,'F',PartRole.FLUID_CONNECTOR,'L',PartRole.FLUID_CONNECTOR,'R',PartRole.FLUID_CONNECTOR,'E',PartRole.ENERGY_CONNECTOR),null,
                Map.of('E',MultiblockSideTuples.energy(false,true,false,false,false,false)),
                Map.of('F',MultiblockSideTuples.fluid(true,false,false,false,false,false),'L',MultiblockSideTuples.fluid(false,false,true,false,false,false),'R',MultiblockSideTuples.fluid(false,false,false,true,false,false)));
    }
    @Override public int getOffset(){return 1;}
    @Override public MultiblockStructureHelper getStructureHelper(){return structure;}
    @Override public PartRole getPartRole(BlockPos local){return structure.resolvePartRole(local,this);}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){
        super.onPlace(state,level,pos,old,moving);
        if(!level.isClientSide&&!state.is(old.getBlock())){
            // Even administrative placement at a chunk boundary must not make
            // the structure helper load neighboring terrain or overwrite it.
            if(!canSurvive(state,level,pos))return;
            placeMultiblockStructure(level,pos,state);
            if(level.getBlockEntity(pos) instanceof MachineLargeTurbineBlockEntity be)be.refreshStructure();
        }
    }
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        if(!super.canSurvive(state,level,pos))return false;
        for(var local:structure.getStructureMap().keySet()){
            var at=structure.getRotatedPos(pos,local,state.getValue(FACING));if(at.equals(pos))continue;
            if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;
            if(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&pos.equals(part.getControllerPos()))continue;
            if(!level.getBlockState(at).canBeReplaced())return false;
        }
        return true;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!level.isClientSide&&!state.is(next.getBlock())){
            if(level.getBlockEntity(pos) instanceof MachineLargeTurbineBlockEntity be)be.dropInventoryContents();
            structure.destroyStructure(level,pos,state.getValue(FACING));
        }
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(player.isShiftKeyDown())return InteractionResult.PASS;
        if(!level.isClientSide&&player instanceof ServerPlayer serverPlayer&&level.getBlockEntity(pos) instanceof MachineLargeTurbineBlockEntity be)
            NetworkHooks.openScreen(serverPlayer,be,pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return structure.generateShapeFromParts(state.getValue(FACING));}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineLargeTurbineBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.LARGE_TURBINE_BE.get(),MachineLargeTurbineBlockEntity::tick);}
    @Override public void printHook(net.minecraft.client.gui.GuiGraphics graphics,Level level,BlockPos pos){com.hbm_m.client.overlay.SteamFacilityLookOverlay.render(graphics,level,pos);}
}
