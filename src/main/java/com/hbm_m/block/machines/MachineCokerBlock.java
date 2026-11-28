package com.hbm_m.block.machines;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineCokerBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.interfaces.IItemFluidIdentifier;
import com.hbm_m.interfaces.ILookOverlay;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

/** Original307-cell coker. Four corner proxies each expose two of the eight fluid faces. */
public final class MachineCokerBlock extends BaseEntityBlock implements IMultiblockController,ILookOverlay {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    public record Connection(BlockPos offset,Direction side){}
    private static final List<Connection> CONNECTIONS=List.of(new Connection(new BlockPos(1,0,1),Direction.EAST),new Connection(new BlockPos(1,0,-1),Direction.EAST),new Connection(new BlockPos(-1,0,1),Direction.WEST),new Connection(new BlockPos(-1,0,-1),Direction.WEST),new Connection(new BlockPos(1,0,1),Direction.SOUTH),new Connection(new BlockPos(-1,0,1),Direction.SOUTH),new Connection(new BlockPos(1,0,-1),Direction.NORTH),new Connection(new BlockPos(-1,0,-1),Direction.NORTH));
    private final MultiblockStructureHelper structure;
    public static List<Connection> sourceConnections(){return CONNECTIONS;}public static Direction rotateSide(Direction side,Direction facing){return MachineCrackingTowerBlock.rotateSide(side,facing);}
    public MachineCokerBlock(Properties properties){
        super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));var symbols=new HashMap<BlockPos,Character>();
        for(int y=0;y<=22;y++)for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)symbols.put(new BlockPos(x,y,z),'O');
        for(int y=1;y<=6;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)symbols.put(new BlockPos(x,y,z),'O');
        for(int x:new int[]{-2,2})for(int z:new int[]{-2,2})symbols.put(new BlockPos(x,0,z),'O');for(var point:CONNECTIONS)symbols.put(point.offset(),'B');symbols.put(BlockPos.ZERO,'C');
        Supplier<BlockState> phantom=()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState();var cells=new HashMap<BlockPos,Supplier<BlockState>>();for(var pos:symbols.keySet())if(!pos.equals(BlockPos.ZERO))cells.put(pos,phantom);
        structure=new MultiblockStructureHelper(cells,phantom,Map.of('O',PartRole.DEFAULT,'B',PartRole.FLUID_CONNECTOR,'C',PartRole.CONTROLLER),symbols,BlockPos.ZERO){
            @Override public synchronized void placeStructure(Level level,BlockPos core,Direction face,IMultiblockController owner){super.placeStructure(level,core,face,owner);configurePortSides(level,core,face);}
            @Override public boolean attemptAutoRepair(Level level,BlockPos core,BlockState state,IMultiblockController owner){boolean repaired=super.attemptAutoRepair(level,core,state,owner);configurePortSides(level,core,state.getValue(FACING));return repaired;}
        }.withPlacementOffset(1);
    }
    public void configurePortSides(Level level,BlockPos core,Direction facing){for(var local:CONNECTIONS.stream().map(Connection::offset).distinct().toList()){var at=structure.getRotatedPos(core,local,facing);var sides=CONNECTIONS.stream().filter(point->point.offset().equals(local)).map(point->rotateSide(point.side(),facing)).collect(java.util.stream.Collectors.toUnmodifiableSet());if(level.hasChunkAt(at)&&level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&core.equals(part.getControllerPos())&&!sides.equals(part.getAllowedFluidSides()))part.setAllowedFluidSides(sides);}}
    @Override public int getOffset(){return 1;}@Override public MultiblockStructureHelper getStructureHelper(){return structure;}@Override public PartRole getPartRole(BlockPos local){return structure.resolvePartRole(local,this);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}@Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos core){if(!super.canSurvive(state,level,core))return false;for(var local:structure.getStructureMap().keySet()){var at=structure.getRotatedPos(core,local,state.getValue(FACING));if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;if(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&core.equals(part.getControllerPos()))continue;if(!level.getBlockState(at).canBeReplaced())return false;}return true;}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState previous,boolean moving){super.onPlace(state,level,pos,previous,moving);if(!level.isClientSide&&!state.is(previous.getBlock())&&canSurvive(state,level,pos)){placeMultiblockStructure(level,pos,state);if(level.getBlockEntity(pos) instanceof MachineCokerBlockEntity be)be.refreshStructure();}}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(!level.isClientSide&&!state.is(next.getBlock())){if(level.getBlockEntity(pos) instanceof MachineCokerBlockEntity be)be.dropInventoryContents();structure.destroyStructure(level,pos,state.getValue(FACING));}super.onRemove(state,level,pos,next,moving);}
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){var result=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineCokerBlockEntity be)result.getOrCreateTag().put("BlockEntityTag",be.portableState());return List.of(result);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){if(player.isShiftKeyDown())return InteractionResult.PASS;if(player.getItemInHand(hand).getItem() instanceof IItemFluidIdentifier identifier){if(level.isClientSide)return InteractionResult.SUCCESS;if(!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof MachineCokerBlockEntity be)||!be.canPlayerAccess(player)||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,hit.getDirection(),player.getItemInHand(hand)))return InteractionResult.FAIL;var selected=identifier.getType(level,pos,player.getItemInHand(hand));return selected!=null&&be.setSelectedFluid(selected)?InteractionResult.CONSUME:InteractionResult.FAIL;}if(!level.isClientSide&&player instanceof ServerPlayer server&&level.getBlockEntity(pos) instanceof MachineCokerBlockEntity be&&be.canPlayerAccess(player))NetworkHooks.openScreen(server,be,pos);return InteractionResult.sidedSuccess(level.isClientSide);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}@Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return Shapes.empty();}@Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return structure.generateShapeFromParts(state.getValue(FACING));}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineCokerBlockEntity(pos,state);}@Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.COKER_BE.get(),MachineCokerBlockEntity::tick);}
    @Override public void printHook(net.minecraft.client.gui.GuiGraphics graphics,Level level,BlockPos pos){com.hbm_m.client.overlay.CokerLookOverlay.render(graphics,level,pos);}
}
