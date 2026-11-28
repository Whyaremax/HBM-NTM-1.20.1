package com.hbm_m.block.machines;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.PressureOilFacilityBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.interfaces.ILookOverlay;
import com.hbm_m.interfaces.IItemFluidIdentifier;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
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

/** Only the source Vacuum/Hydro facilities share this physical3×3 tower contract. */
public abstract class PressureOilFacilityBlock extends BaseEntityBlock implements IMultiblockController,ILookOverlay {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    public record Port(BlockPos offset,Direction side){}
    private static final List<Port> PORTS=List.of(new Port(new BlockPos(1,0,1),Direction.EAST),new Port(new BlockPos(1,0,-1),Direction.EAST),new Port(new BlockPos(-1,0,1),Direction.WEST),new Port(new BlockPos(-1,0,-1),Direction.WEST),new Port(new BlockPos(1,0,1),Direction.SOUTH),new Port(new BlockPos(-1,0,1),Direction.SOUTH),new Port(new BlockPos(1,0,-1),Direction.NORTH),new Port(new BlockPos(-1,0,-1),Direction.NORTH));
    private final MultiblockStructureHelper structure;
    public static List<Port> sourcePorts(){return PORTS;}public static Direction rotateSide(Direction side,Direction face){return MachineCrackingTowerBlock.rotateSide(side,face);}
    protected PressureOilFacilityBlock(Properties properties,int height){
        super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));var symbols=new HashMap<BlockPos,Character>();for(int y=0;y<height;y++)for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)symbols.put(new BlockPos(x,y,z),'O');for(var point:PORTS)symbols.put(point.offset(),'B');symbols.put(BlockPos.ZERO,'C');Supplier<BlockState> phantom=()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState();var cells=new HashMap<BlockPos,Supplier<BlockState>>();for(var pos:symbols.keySet())if(!pos.equals(BlockPos.ZERO))cells.put(pos,phantom);
        structure=new MultiblockStructureHelper(cells,phantom,Map.of('C',PartRole.CONTROLLER,'O',PartRole.DEFAULT,'B',PartRole.UNIVERSAL_CONNECTOR),symbols,BlockPos.ZERO){
            @Override public synchronized void placeStructure(Level level,BlockPos core,Direction face,IMultiblockController owner){super.placeStructure(level,core,face,owner);configurePortSides(level,core,face);}
            @Override public boolean attemptAutoRepair(Level level,BlockPos core,BlockState state,IMultiblockController owner){boolean changed=super.attemptAutoRepair(level,core,state,owner);configurePortSides(level,core,state.getValue(FACING));return changed;}
        }.withPlacementOffset(1);
    }
    public void configurePortSides(Level level,BlockPos core,Direction face){for(var local:PORTS.stream().map(Port::offset).distinct().toList()){var at=structure.getRotatedPos(core,local,face);var sides=PORTS.stream().filter(point->point.offset().equals(local)).map(point->rotateSide(point.side(),face)).collect(java.util.stream.Collectors.toUnmodifiableSet());if(level.hasChunkAt(at)&&level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&core.equals(part.getControllerPos())){if(!sides.equals(part.getAllowedFluidSides()))part.setAllowedFluidSides(sides);if(!sides.equals(part.getAllowedEnergySides()))part.setAllowedEnergySides(sides);}}}
    @Override public int getOffset(){return 1;}@Override public MultiblockStructureHelper getStructureHelper(){return structure;}@Override public PartRole getPartRole(BlockPos local){return structure.resolvePartRole(local,this);}@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}@Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos core){if(!super.canSurvive(state,level,core))return false;for(var local:structure.getStructureMap().keySet()){var at=structure.getRotatedPos(core,local,state.getValue(FACING));if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;if(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&core.equals(part.getControllerPos()))continue;if(!level.getBlockState(at).canBeReplaced())return false;}return true;}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){super.onPlace(state,level,pos,old,moving);if(!level.isClientSide&&!state.is(old.getBlock())&&canSurvive(state,level,pos)){placeMultiblockStructure(level,pos,state);if(level.getBlockEntity(pos) instanceof PressureOilFacilityBlockEntity be)be.refreshStructure();}}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(!level.isClientSide&&!state.is(next.getBlock())){if(level.getBlockEntity(pos) instanceof PressureOilFacilityBlockEntity be)be.dropInventoryContents();structure.destroyStructure(level,pos,state.getValue(FACING));}super.onRemove(state,level,pos,next,moving);}
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){var result=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PressureOilFacilityBlockEntity be)result.getOrCreateTag().put("BlockEntityTag",be.portableState());return List.of(result);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){if(player.isShiftKeyDown())return InteractionResult.PASS;if(player.getItemInHand(hand).getItem() instanceof IItemFluidIdentifier identifier){if(level.isClientSide)return InteractionResult.SUCCESS;if(!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof PressureOilFacilityBlockEntity be)||!be.canPlayerAccess(player)||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,hit.getDirection(),player.getItemInHand(hand)))return InteractionResult.FAIL;var selected=identifier.getType(level,pos,player.getItemInHand(hand));return selected!=null&&be.setSelectedFluid(selected)?InteractionResult.CONSUME:InteractionResult.FAIL;}if(!level.isClientSide&&player instanceof ServerPlayer server&&level.getBlockEntity(pos) instanceof PressureOilFacilityBlockEntity be&&be.canPlayerAccess(player))NetworkHooks.openScreen(server,be,pos);return InteractionResult.sidedSuccess(level.isClientSide);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}@Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return Shapes.empty();}@Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return structure.generateShapeFromParts(state.getValue(FACING));}
    @Override public void printHook(net.minecraft.client.gui.GuiGraphics graphics,Level level,BlockPos pos){com.hbm_m.client.overlay.VacuumHydroLookOverlay.render(graphics,level,pos);}
}
