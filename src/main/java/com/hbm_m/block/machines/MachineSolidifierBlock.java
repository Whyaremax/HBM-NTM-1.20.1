package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineSolidifierBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockSideTuples;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.EnumMap;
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
import net.minecraft.world.level.block.Block;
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

/** Source3x3x4 electric solidifier, with top/four middle ports and the controller's bottom inlet. */
public final class MachineSolidifierBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    private static final Map<Direction,VoxelShape> BODY=body();
    private final MultiblockStructureHelper structure;
    private static Map<Direction,VoxelShape> body(){var shape=Shapes.box(-1,0,-1,2,4,2);var map=new EnumMap<Direction,VoxelShape>(Direction.class);for(var face:Direction.Plane.HORIZONTAL)map.put(face,shape);return Map.copyOf(map);}
    public MachineSolidifierBlock(Properties properties){
        super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
        var n=MultiblockSideTuples.fluid(true,false,false,false,false,false);var s=MultiblockSideTuples.fluid(false,true,false,false,false,false);
        var w=MultiblockSideTuples.fluid(false,false,true,false,false,false);var e=MultiblockSideTuples.fluid(false,false,false,true,false,false);
        var up=MultiblockSideTuples.fluid(false,false,false,false,true,false);var down=MultiblockSideTuples.fluid(false,false,false,false,false,true);
        var sides=Map.of('N',n,'S',s,'W',w,'E',e,'U',up,'C',down);
        structure=MultiblockStructureHelper.createFromLayersWithRolesAndSides(new String[][]{
            {"OOO","OCO","OOO"},{"ONO","WOE","OSO"},{"OOO","OOO","OOO"},{"OOO","OUO","OOO"}},
            Map.of(),()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),Map.of('C',PartRole.CONTROLLER,'O',PartRole.DEFAULT,'N',PartRole.UNIVERSAL_CONNECTOR,'S',PartRole.UNIVERSAL_CONNECTOR,'W',PartRole.UNIVERSAL_CONNECTOR,'E',PartRole.UNIVERSAL_CONNECTOR,'U',PartRole.UNIVERSAL_CONNECTOR),null,sides,sides);
    }
    @Override public int getOffset(){return 1;}@Override public MultiblockStructureHelper getStructureHelper(){return structure;}@Override public PartRole getPartRole(BlockPos local){return structure.resolvePartRole(local,this);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}@Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){if(!super.canSurvive(state,level,pos))return false;for(var local:structure.getStructureMap().keySet()){var at=structure.getRotatedPos(pos,local,state.getValue(FACING));if(at.equals(pos))continue;if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;if(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&pos.equals(part.getControllerPos()))continue;if(!level.getBlockState(at).canBeReplaced())return false;}return true;}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState previous,boolean moving){super.onPlace(state,level,pos,previous,moving);if(!level.isClientSide&&!state.is(previous.getBlock())&&canSurvive(state,level,pos)){placeMultiblockStructure(level,pos,state);if(level.getBlockEntity(pos) instanceof MachineSolidifierBlockEntity be)be.refreshStructure();}}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(!level.isClientSide&&!state.is(next.getBlock())){if(level.getBlockEntity(pos) instanceof MachineSolidifierBlockEntity be)be.dropInventoryContents();structure.destroyStructure(level,pos,state.getValue(FACING));}super.onRemove(state,level,pos,next,moving);}
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){var result=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineSolidifierBlockEntity be)result.getOrCreateTag().put("BlockEntityTag",be.portableState());return List.of(result);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){if(player.isShiftKeyDown())return InteractionResult.PASS;if(!level.isClientSide&&player instanceof ServerPlayer server&&level.getBlockEntity(pos) instanceof MachineSolidifierBlockEntity be)NetworkHooks.openScreen(server,be,pos);return InteractionResult.sidedSuccess(level.isClientSide);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}@Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return Shapes.empty();}
    @Override public VoxelShape getCustomMasterVoxelShape(BlockState state){return BODY.get(state.getValue(FACING));}@Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return getCustomMasterVoxelShape(state);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineSolidifierBlockEntity(pos,state);}@Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.SOLIDIFIER_BE.get(),MachineSolidifierBlockEntity::tick);}
}


