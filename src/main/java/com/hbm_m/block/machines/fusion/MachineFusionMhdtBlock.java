package com.hbm_m.block.machines.fusion;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionMhdtBlockEntity;
import com.hbm_m.interfaces.ILookOverlay;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockSideTuples;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidUtil;

/** Literal original six overlapping compounds, not one opaque7x14x5 box. */
public final class MachineFusionMhdtBlock extends BaseEntityBlock implements IMultiblockController,ILookOverlay {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    private static final int[][] BOXES={{-2,0,-7,2,2,6},{-1,2,-2,1,3,6},{-1,2,-7,1,3,-6},{-2,2,-5,2,3,-3},{-1,3,-5,1,4,-3},{-3,0,-4,3,1,-3}};
    private static final Map<Direction,VoxelShape> SHAPES=shapes();
    private final MultiblockStructureHelper structure;
    private static boolean occupied(int x,int y,int z){for(var b:BOXES)if(x>=b[0]&&x<=b[3]&&y>=b[1]&&y<=b[4]&&z>=b[2]&&z<=b[5])return true;return false;}
    private static Map<Direction,VoxelShape> shapes(){VoxelShape north=Shapes.empty();for(var b:BOXES)north=Shapes.or(north,Shapes.box(b[0],b[1],b[2],b[3]+1,b[4]+1,b[5]+1));var shapes=new EnumMap<Direction,VoxelShape>(Direction.class);for(var face:Direction.Plane.HORIZONTAL)shapes.put(face,MultiblockStructureHelper.rotateShape(north,face).optimize());return Map.copyOf(shapes);}
    public MachineFusionMhdtBlock(Properties properties){
        super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));String[][] layers=new String[5][14];int count=0;
        for(int y=0;y<5;y++)for(int z=-7;z<=6;z++){var row=new StringBuilder();for(int x=-3;x<=3;x++){char c=occupied(x,y,z)?'O':' ';if(c=='O'){count++;if(x==0&&y==0&&z==0)c='C';else if(y==0&&z==-4&&x==-3)c='L';else if(y==0&&z==-4&&x==3)c='R';else if(x==0&&y==1&&z==-7)c='F';}row.append(c);}layers[y][z+7]=row.toString();}
        if(count!=275)throw new IllegalStateException("Incorrect original275cellMHDT geometry");var left=MultiblockSideTuples.energy(false,false,true,false,false,false);var right=MultiblockSideTuples.energy(false,false,false,true,false,false);var front=MultiblockSideTuples.energy(true,false,false,false,false,false);
        structure=MultiblockStructureHelper.createFromLayersWithRolesAndSides(layers,Map.of(),()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),Map.of('C',PartRole.CONTROLLER,'O',PartRole.DEFAULT,'L',PartRole.UNIVERSAL_CONNECTOR,'R',PartRole.UNIVERSAL_CONNECTOR,'F',PartRole.UNIVERSAL_CONNECTOR),null,Map.of('L',left,'R',right,'F',front),Map.of('L',left.clone(),'R',right.clone(),'F',front.clone()));
    }
    @Override public int getOffset(){return 7;}@Override public MultiblockStructureHelper getStructureHelper(){return structure;}@Override public PartRole getPartRole(BlockPos local){return structure.resolvePartRole(local,this);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}@Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){if(!super.canSurvive(state,level,pos))return false;for(var local:structure.getStructureMap().keySet()){var at=structure.getRotatedPos(pos,local,state.getValue(FACING));if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;if(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&pos.equals(part.getControllerPos()))continue;if(!level.getBlockState(at).canBeReplaced())return false;}return true;}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState previous,boolean moving){super.onPlace(state,level,pos,previous,moving);if(!level.isClientSide&&!state.is(previous.getBlock())&&canSurvive(state,level,pos)){placeMultiblockStructure(level,pos,state);if(level.getBlockEntity(pos) instanceof MachineFusionMhdtBlockEntity be)be.refreshStructure();}}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(!level.isClientSide&&!state.is(next.getBlock()))structure.destroyStructure(level,pos,state.getValue(FACING));super.onRemove(state,level,pos,next,moving);}
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){var item=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineFusionMhdtBlockEntity be)item.getOrCreateTag().put("BlockEntityTag",be.portableState());return List.of(item);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(player.isShiftKeyDown()&&player.getItemInHand(hand).isEmpty()){if(!level.isClientSide&&level.getBlockEntity(pos) instanceof MachineFusionMhdtBlockEntity be)be.setRecoveryPaused(!be.isRecoveryPaused());return InteractionResult.sidedSuccess(level.isClientSide);}
        if(player.getItemInHand(hand).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()||player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.BucketItem){if(!level.isClientSide){var port=hit.getBlockPos();if(!level.hasChunkAt(port)||!(level.getBlockEntity(port) instanceof UniversalMachinePartBlockEntity part)||!pos.equals(part.getControllerPos()))port=pos;FluidUtil.interactWithFluidHandler(player,hand,level,port,hit.getDirection());}return InteractionResult.sidedSuccess(level.isClientSide);}return InteractionResult.PASS;
    }
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}@Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return Shapes.empty();}@Override public VoxelShape getCustomMasterVoxelShape(BlockState state){return SHAPES.get(state.getValue(FACING));}@Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return getCustomMasterVoxelShape(state);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineFusionMhdtBlockEntity(pos,state);}@Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.MHDT_BE.get(),MachineFusionMhdtBlockEntity::tick);}
    @Override public void printHook(net.minecraft.client.gui.GuiGraphics graphics,Level level,BlockPos pos){com.hbm_m.client.overlay.FusionConversionLookOverlay.render(graphics,level,pos);}
}
