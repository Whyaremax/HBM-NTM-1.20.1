package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineOreSlopperBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockSideTuples;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.List;
import java.util.Map;
import java.util.EnumMap;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

/** Original3×7×4 footprint with eight outward base ports; no hidden local-controller ports. */
public final class MachineOreSlopperBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    private static final Map<Direction,VoxelShape> SOURCE_COLLISION=sourceCollision();
    private final MultiblockStructureHelper structure;
    private static Map<Direction,VoxelShape> sourceCollision(){
        var boxes=List.of(new AABB(-3.5,0,-1.5,3.5,1,1.5),new AABB(.5,1,-1.5,3.5,3.25,1.5),
                new AABB(-2.25,1,-1.5,.25,3.25,-.75),new AABB(-2.25,1,.75,.25,3.25,1.5),
                new AABB(-2.25,1,-1.5,-2,3.25,1.5),new AABB(0,1,-1.5,.25,3.25,1.5),
                new AABB(-2,1,-.75,0,2,.75),new AABB(-3.25,1,-1,-2.25,3,1));
        VoxelShape north=Shapes.empty();
        // Legacy collision uses X-long bounds; the source NORTH model is
        // Z-long. Translate its centered model frame into block-local space.
        for(var box:boxes)north=Shapes.joinUnoptimized(north,Shapes.box(box.minZ+.5,box.minY,box.minX+.5,box.maxZ+.5,box.maxY,box.maxX+.5),BooleanOp.OR);
        var result=new EnumMap<Direction,VoxelShape>(Direction.class);for(var facing:Direction.Plane.HORIZONTAL)result.put(facing,MultiblockStructureHelper.rotateShape(north,facing).optimize());return Map.copyOf(result);
    }
    public MachineOreSlopperBlock(Properties properties){
        super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
        var north=MultiblockSideTuples.energy(true,false,false,false,false,false);var south=MultiblockSideTuples.energy(false,true,false,false,false,false);
        var west=MultiblockSideTuples.energy(false,false,true,false,false,false);var east=MultiblockSideTuples.energy(false,false,false,true,false,false);
        structure=MultiblockStructureHelper.createFromLayersWithRolesAndSides(new String[][]{
                {"OAO","LOR","OOO","LCR","OOO","LOR","OBO"},
                {"OOO","OOO","OOO","OOO","OOO","OOO","OOO"},
                {"OOO","OOO","OOO","OOO","OOO","OOO","OOO"},
                {"OOO","OOO","OOO","OOO","OOO","OOO","OOO"}},Map.of(),()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),
                Map.of('C',PartRole.CONTROLLER,'O',PartRole.DEFAULT,'A',PartRole.UNIVERSAL_CONNECTOR,'B',PartRole.UNIVERSAL_CONNECTOR,'L',PartRole.UNIVERSAL_CONNECTOR,'R',PartRole.UNIVERSAL_CONNECTOR),null,
                Map.of('A',north,'B',south,'L',west,'R',east),Map.of('A',north.clone(),'B',south.clone(),'L',west.clone(),'R',east.clone()));
    }
    @Override public MultiblockStructureHelper getStructureHelper(){return structure;}@Override public int getOffset(){return 0;}@Override public PartRole getPartRole(BlockPos local){return structure.resolvePartRole(local,this);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){super.onPlace(state,level,pos,old,moving);if(!level.isClientSide&&!state.is(old.getBlock())&&canSurvive(state,level,pos)){placeMultiblockStructure(level,pos,state);if(level.getBlockEntity(pos) instanceof MachineOreSlopperBlockEntity be)be.refreshStructure();}}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){if(!super.canSurvive(state,level,pos))return false;for(var local:structure.getStructureMap().keySet()){var at=structure.getRotatedPos(pos,local,state.getValue(FACING));if(at.equals(pos))continue;if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;if(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&pos.equals(part.getControllerPos()))continue;if(!level.getBlockState(at).canBeReplaced())return false;}return true;}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(!level.isClientSide&&!state.is(next.getBlock())){if(level.getBlockEntity(pos) instanceof MachineOreSlopperBlockEntity be)be.dropInventoryContents();structure.destroyStructure(level,pos,state.getValue(FACING));}super.onRemove(state,level,pos,next,moving);}
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){var item=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineOreSlopperBlockEntity be)item.getOrCreateTag().put("BlockEntityTag",be.portableState());return List.of(item);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){if(player.isShiftKeyDown())return InteractionResult.PASS;if(!level.isClientSide&&player instanceof ServerPlayer server&&level.getBlockEntity(pos) instanceof MachineOreSlopperBlockEntity be)NetworkHooks.openScreen(server,be,pos);return InteractionResult.sidedSuccess(level.isClientSide);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}@Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return Shapes.empty();}
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return structure.generateShapeFromParts(state.getValue(FACING));}
    public VoxelShape getFacilityCollisionShape(BlockState state){return SOURCE_COLLISION.get(state.getValue(FACING));}
    @Override public VoxelShape getCollisionShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return getFacilityCollisionShape(state);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineOreSlopperBlockEntity(pos,state);}@Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.ORE_SLOPPER_BE.get(),MachineOreSlopperBlockEntity::tick);}
}
