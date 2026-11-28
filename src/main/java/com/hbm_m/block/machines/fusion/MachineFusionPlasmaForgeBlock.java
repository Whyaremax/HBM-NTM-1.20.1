package com.hbm_m.block.machines.fusion;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionPlasmaForgeBlockEntity;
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

/** Original nine compounds and ten real front/back automation ports. */
public final class MachineFusionPlasmaForgeBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    private static final int[][] BOXES={{-5,0,-2,5,2,2},{-4,3,0,4,4,0},{-4,0,-3,4,2,-2},{-4,0,2,4,2,3},{-3,0,-4,3,2,-3},{-3,0,3,3,2,4},{-2,0,-5,2,2,-4},{-2,0,4,2,2,5},{-5,2,-1,5,3,1}};
    private static final Map<Direction,VoxelShape> SHAPES=shapes();
    private final MultiblockStructureHelper structure;
    private static boolean occupied(int x,int y,int z){for(var b:BOXES)if(x>=b[0]&&x<=b[3]&&y>=b[1]&&y<=b[4]&&z>=b[2]&&z<=b[5])return true;return false;}
    private static Map<Direction,VoxelShape> shapes(){var north=Shapes.empty();for(var b:BOXES)north=Shapes.or(north,Shapes.box(b[0],b[1],b[2],b[3]+1,b[4]+1,b[5]+1));var all=new EnumMap<Direction,VoxelShape>(Direction.class);for(var facing:Direction.Plane.HORIZONTAL)all.put(facing,MultiblockStructureHelper.rotateShape(north,facing).optimize());return Map.copyOf(all);}
    public MachineFusionPlasmaForgeBlock(Properties properties){
        super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));String[][] layers=new String[5][11];int count=0;
        for(int y=0;y<5;y++)for(int z=-5;z<=5;z++){var row=new StringBuilder();for(int x=-5;x<=5;x++){char c=occupied(x,y,z)?'O':' ';if(c=='O'){count++;if(x==0&&y==0&&z==0)c='C';else if(y==0&&Math.abs(x)<=2&&z==-5)c='F';else if(y==0&&Math.abs(x)<=2&&z==5)c='B';}row.append(c);}layers[y][z+5]=row.toString();}
        if(count!=333)throw new IllegalStateException("Incorrect original333-cell PlasmaForge geometry");
        var front=MultiblockSideTuples.energy(true,false,false,false,false,false);var back=MultiblockSideTuples.energy(false,true,false,false,false,false);
        structure=MultiblockStructureHelper.createFromLayersWithRolesAndSides(layers,Map.of(),()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),Map.of('C',PartRole.CONTROLLER,'O',PartRole.DEFAULT,'F',PartRole.UNIVERSAL_CONNECTOR,'B',PartRole.UNIVERSAL_CONNECTOR),null,Map.of('F',front,'B',back),Map.of('F',front.clone(),'B',back.clone()));
    }
    @Override public int getOffset(){return 5;}@Override public MultiblockStructureHelper getStructureHelper(){return structure;}@Override public PartRole getPartRole(BlockPos local){return structure.resolvePartRole(local,this);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}@Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){if(!super.canSurvive(state,level,pos))return false;for(var local:structure.getStructureMap().keySet()){var at=structure.getRotatedPos(pos,local,state.getValue(FACING));if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;if(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&pos.equals(part.getControllerPos()))continue;if(!level.getBlockState(at).canBeReplaced())return false;}return true;}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){super.onPlace(state,level,pos,old,moving);if(!level.isClientSide&&!state.is(old.getBlock())&&canSurvive(state,level,pos)){placeMultiblockStructure(level,pos,state);if(level.getBlockEntity(pos) instanceof MachineFusionPlasmaForgeBlockEntity be)be.refreshStructure();}}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(!level.isClientSide&&!state.is(next.getBlock())){if(level.getBlockEntity(pos) instanceof MachineFusionPlasmaForgeBlockEntity be)be.dropInventoryContents();structure.destroyStructure(level,pos,state.getValue(FACING));}super.onRemove(state,level,pos,next,moving);}
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){var item=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineFusionPlasmaForgeBlockEntity be)item.getOrCreateTag().put("BlockEntityTag",be.portableState());return List.of(item);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){if(!level.isClientSide&&player instanceof ServerPlayer server&&level.getBlockEntity(pos) instanceof MachineFusionPlasmaForgeBlockEntity be)NetworkHooks.openScreen(server,be,pos);return InteractionResult.sidedSuccess(level.isClientSide);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}@Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return Shapes.empty();}@Override public VoxelShape getCustomMasterVoxelShape(BlockState state){return SHAPES.get(state.getValue(FACING));}@Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return getCustomMasterVoxelShape(state);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineFusionPlasmaForgeBlockEntity(pos,state);}@Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.PLASMA_FORGE_BE.get(),MachineFusionPlasmaForgeBlockEntity::tick);}
}
