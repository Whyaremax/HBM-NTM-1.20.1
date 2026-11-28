package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachinePoweredCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.ILookOverlay;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockSideTuples;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Original seven-wide, three-deep condenser and its six combined lateral ports. */
public final class MachinePoweredCondenserBlock extends BaseEntityBlock implements IMultiblockController, ILookOverlay {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private final MultiblockStructureHelper structure;

    public MachinePoweredCondenserBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        var roles = Map.of('C', PartRole.CONTROLLER, 'O', PartRole.DEFAULT,
                'N', PartRole.UNIVERSAL_CONNECTOR, 'S', PartRole.UNIVERSAL_CONNECTOR,
                'W', PartRole.UNIVERSAL_CONNECTOR, 'E', PartRole.UNIVERSAL_CONNECTOR);
        var sides = Map.of('N', MultiblockSideTuples.energy(true,false,false,false,false,false),
                'S', MultiblockSideTuples.energy(false,true,false,false,false,false),
                'W', MultiblockSideTuples.energy(false,false,true,false,false,false),
                'E', MultiblockSideTuples.energy(false,false,false,true,false,false));
        structure = MultiblockStructureHelper.createFromLayersWithRolesAndSides(new String[][]{
                {"OOOOOOO", "OOOCOOO", "OOOOOOO"},
                {"OONONOO", "WOOOOOE", "OOSOSOO"},
                {"OOOOOOO", "OOOOOOO", "OOOOOOO"}
        }, Map.of(), () -> ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(), roles, null, sides, sides);
    }
    @Override public MultiblockStructureHelper getStructureHelper() { return structure; }
    @Override public PartRole getPartRole(BlockPos local) { return structure.resolvePartRole(local, this); }
    @Override public int getOffset() { return 0; }
    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && !state.is(old.getBlock())) {
            placeMultiblockStructure(level, pos, state);
            if (level.getBlockEntity(pos) instanceof MachinePoweredCondenserBlockEntity be) be.refreshStructure();
        }
    }
    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!super.canSurvive(state, level, pos)) return false;
        Direction facing = state.getValue(FACING);
        for (var local : structure.getStructureMap().keySet()) {
            var at = structure.getRotatedPos(pos, local, facing);
            if (at.equals(pos)) continue;
            if (level.isOutsideBuildHeight(at) || !level.hasChunkAt(at)) return false;
            if (level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part && pos.equals(part.getControllerPos())) continue;
            if (!level.getBlockState(at).canBeReplaced()) return false;
        }
        return true;
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !state.is(next.getBlock())) structure.destroyStructure(level, pos, state.getValue(FACING));
        super.onRemove(state, level, pos, next, moving);
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return structure.generateShapeFromParts(state.getValue(FACING)); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MachinePoweredCondenserBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.POWERED_CONDENSER_BE.get(), MachineSteamCondenserBlockEntity::tick);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public void printHook(net.minecraft.client.gui.GuiGraphics graphics, Level level, BlockPos pos) {
        com.hbm_m.client.overlay.SteamFacilityLookOverlay.render(graphics, level, pos);
    }
}
