package com.hbm_m.block.machines.fusion;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionBreederBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockSideTuples;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

/** Original3-wide×5-long×4-high body with four side and one front-top inventory/fluid ports. */
public final class MachineFusionBreederBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    private final MultiblockStructureHelper structure;
    public MachineFusionBreederBlock(Properties properties){
        super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));var layers=new String[4][5];
        for(int y=0;y<4;y++)for(int z=0;z<5;z++){
            char[] row={'O','O','O'};if(y==0&&z==2)row[1]='C';if(y==0&&(z==1||z==2)){row[0]='L';row[2]='R';}if(y==2&&z==0)row[1]='F';layers[y][z]=new String(row);
        }
        var left=MultiblockSideTuples.fluid(false,false,true,false,false,false);var right=MultiblockSideTuples.fluid(false,false,false,true,false,false);var front=MultiblockSideTuples.fluid(true,false,false,false,false,false);
        structure=MultiblockStructureHelper.createFromLayersWithRolesAndSides(layers,Map.of(),()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),
                Map.of('C',PartRole.CONTROLLER,'O',PartRole.DEFAULT,'L',PartRole.UNIVERSAL_CONNECTOR,'R',PartRole.UNIVERSAL_CONNECTOR,'F',PartRole.UNIVERSAL_CONNECTOR),null,Map.of(),Map.of('L',left,'R',right,'F',front));
    }
    @Override public int getOffset(){return 2;}@Override public MultiblockStructureHelper getStructureHelper(){return structure;}@Override public PartRole getPartRole(BlockPos pos){return structure.resolvePartRole(pos,this);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        if(!super.canSurvive(state,level,pos))return false;
        for(var local:structure.getStructureMap().keySet()){var at=structure.getRotatedPos(pos,local,state.getValue(FACING));if(at.equals(pos))continue;
            if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;
            if(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&pos.equals(part.getControllerPos()))continue;
            if(!level.getBlockState(at).canBeReplaced())return false;
        }return true;
    }
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){super.onPlace(state,level,pos,old,moving);if(!level.isClientSide&&!state.is(old.getBlock())&&canSurvive(state,level,pos)){placeMultiblockStructure(level,pos,state);if(level.getBlockEntity(pos) instanceof MachineFusionBreederBlockEntity be)be.refreshStructure();}}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(!level.isClientSide&&!state.is(next.getBlock())){if(level.getBlockEntity(pos) instanceof MachineFusionBreederBlockEntity be)be.dropInventoryContents();structure.destroyStructure(level,pos,state.getValue(FACING));}super.onRemove(state,level,pos,next,moving);}
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){var stack=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineFusionBreederBlockEntity be)stack.getOrCreateTag().put("BlockEntityTag",be.portableState());return List.of(stack);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){if(!level.isClientSide&&player instanceof ServerPlayer server&&level.getBlockEntity(pos) instanceof MachineFusionBreederBlockEntity be)NetworkHooks.openScreen(server,be,pos);return InteractionResult.sidedSuccess(level.isClientSide);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}@Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return Shapes.empty();}
    @Override public VoxelShape getCustomMasterVoxelShape(BlockState state){return structure.generateShapeFromParts(state.getValue(FACING));}@Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return getCustomMasterVoxelShape(state);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineFusionBreederBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide?null:createTickerHelper(type,ModBlockEntities.FUSION_BREEDER_BE.get(),MachineFusionBreederBlockEntity::tick);}
}
