package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineCrackingTowerBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.interfaces.ILookOverlay;
import com.hbm_m.interfaces.IItemFluidIdentifier;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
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

/** Exact absolute compound source cells. Individual layers must never be recentered. */
public final class MachineCrackingTowerBlock extends BaseEntityBlock implements IMultiblockController,ILookOverlay {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    public record Port(BlockPos offset,Direction side){}
    private static final List<Port> PORTS=List.of(
        new Port(new BlockPos(1,0,-3),Direction.NORTH),new Port(new BlockPos(-2,0,-3),Direction.NORTH),
        new Port(new BlockPos(1,0,3),Direction.SOUTH),new Port(new BlockPos(-2,0,3),Direction.SOUTH),
        new Port(new BlockPos(2,0,-2),Direction.EAST),new Port(new BlockPos(2,0,2),Direction.EAST),
        new Port(new BlockPos(-3,0,-2),Direction.WEST),new Port(new BlockPos(-3,0,2),Direction.WEST));
    private final MultiblockStructureHelper structure;
    public static List<Port> sourcePorts(){return PORTS;}
    public static Direction rotateSide(Direction side,Direction facing){return switch(facing){case SOUTH->side.getOpposite();case WEST->side.getCounterClockWise();case EAST->side.getClockWise();default->side;};}
    public MachineCrackingTowerBlock(Properties properties){
        super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
        var symbols=new HashMap<BlockPos,Character>();
        int[][] boxes={{0,0,3,3,2,3},{8,-1,3,-1,2,0},{13,0,0,3,2,1},{14,-13,-1,2,1,0},{3,-1,2,3,-1,3}};
        for(var d:boxes)for(int y=-d[1];y<=d[0];y++)for(int x=-d[5];x<=d[4];x++)for(int z=-d[3];z<=d[2];z++)symbols.put(new BlockPos(x,y,z),'O');
        for(var port:PORTS)symbols.put(port.offset(),'B');symbols.put(BlockPos.ZERO,'C');
        Supplier<BlockState> phantom=()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState();var cells=new HashMap<BlockPos,Supplier<BlockState>>();for(var pos:symbols.keySet())if(!pos.equals(BlockPos.ZERO))cells.put(pos,phantom);
        structure=new MultiblockStructureHelper(cells,phantom,Map.of('O',PartRole.DEFAULT,'B',PartRole.FLUID_CONNECTOR,'C',PartRole.CONTROLLER),symbols,BlockPos.ZERO){
            @Override public synchronized void placeStructure(Level level,BlockPos core,Direction face,IMultiblockController owner){super.placeStructure(level,core,face,owner);configurePortSides(level,core,face);}
            @Override public boolean attemptAutoRepair(Level level,BlockPos core,BlockState state,IMultiblockController owner){boolean repaired=super.attemptAutoRepair(level,core,state,owner);configurePortSides(level,core,state.getValue(FACING));return repaired;}
        }.withPlacementOffset(3);
    }
    public void configurePortSides(Level level,BlockPos core,Direction face){for(var port:PORTS){var at=structure.getRotatedPos(core,port.offset(),face);var expected=Set.of(rotateSide(port.side(),face));if(level.hasChunkAt(at)&&level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&core.equals(part.getControllerPos())&&!part.getAllowedFluidSides().equals(expected))part.setAllowedFluidSides(expected);}}
    @Override public int getOffset(){return 3;}@Override public MultiblockStructureHelper getStructureHelper(){return structure;}@Override public PartRole getPartRole(BlockPos local){return structure.resolvePartRole(local,this);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}@Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){if(!super.canSurvive(state,level,pos))return false;for(var local:structure.getStructureMap().keySet()){var at=structure.getRotatedPos(pos,local,state.getValue(FACING));if(level.isOutsideBuildHeight(at)||!level.hasChunkAt(at))return false;if(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&pos.equals(part.getControllerPos()))continue;if(!level.getBlockState(at).canBeReplaced())return false;}return true;}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){super.onPlace(state,level,pos,old,moving);if(!level.isClientSide&&!state.is(old.getBlock())&&canSurvive(state,level,pos)){placeMultiblockStructure(level,pos,state);if(level.getBlockEntity(pos) instanceof MachineCrackingTowerBlockEntity be)be.refreshStructure();}}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(!level.isClientSide&&!state.is(next.getBlock()))structure.destroyStructure(level,pos,state.getValue(FACING));super.onRemove(state,level,pos,next,moving);}
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){var stack=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineCrackingTowerBlockEntity be)stack.getOrCreateTag().put("BlockEntityTag",be.portableState());return List.of(stack);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(player.isShiftKeyDown())return InteractionResult.PASS;
        var held=player.getItemInHand(hand);
        if(held.getItem() instanceof IItemFluidIdentifier identifier){
            if(level.isClientSide)return InteractionResult.SUCCESS;
            if(!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof MachineCrackingTowerBlockEntity be)||!be.canPlayerAccess(player)||!level.mayInteract(player,pos)||!player.mayUseItemAt(pos,hit.getDirection(),held))return InteractionResult.FAIL;
            var selected=identifier.getType(level,pos,held);boolean accepted=selected!=null&&be.setSelectedFluid(selected);
            if(!accepted&&player instanceof ServerPlayer server&&server.connection!=null)player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.hbm_m.cracking_tower.selection_blocked"),true);
            return accepted?InteractionResult.CONSUME:InteractionResult.FAIL;
        }
        if(!level.isClientSide&&player instanceof ServerPlayer server&&level.getBlockEntity(pos) instanceof MachineCrackingTowerBlockEntity be)NetworkHooks.openScreen(server,be,pos);return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}@Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return Shapes.empty();}
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return structure.generateShapeFromParts(state.getValue(FACING));}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineCrackingTowerBlockEntity(pos,state);}@Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.CRACKING_TOWER_BE.get(),MachineCrackingTowerBlockEntity::tick);}
    @Override public void printHook(GuiGraphics graphics,Level level,BlockPos pos){com.hbm_m.client.overlay.CrackingTowerLookOverlay.render(graphics,level,pos);}
}
