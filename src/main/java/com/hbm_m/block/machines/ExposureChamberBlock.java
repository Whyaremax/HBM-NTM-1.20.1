package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.ExposureChamberBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

/** Original five-wide chamber, with its narrow beam enclosure running toward local north. */
public final class ExposureChamberBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty ACTIVE = BlockStateProperties.LIT;
    private final MultiblockStructureHelper structure;
    private final Map<BlockPos, Direction> ports;

    public ExposureChamberBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
        Supplier<BlockState> shell = () -> ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState();
        Map<BlockPos, Supplier<BlockState>> cells = new LinkedHashMap<>();
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 4; y++) for (int z = -2; z <= 2; z++)
            cells.put(new BlockPos(x, y, z), shell);
        for (int z = -8; z <= -3; z++) for (int y = 0; y <= 3; y++) cells.put(new BlockPos(0, y, z), shell);
        Map<BlockPos, Direction> taps = new LinkedHashMap<>();
        for (int x : new int[]{-1, 1}) {
            for (int z = -6; z <= -3; z++) cells.put(new BlockPos(x, 2, z), shell);
            for (int z = -8; z <= -7; z++) {
                for (int y = 0; y <= 3; y++) cells.put(new BlockPos(x, y, z), shell);
                taps.put(new BlockPos(x, 0, z), x < 0 ? Direction.WEST : Direction.EAST);
            }
        }
        taps.put(new BlockPos(0, 0, -8), Direction.NORTH);
        ports = Map.copyOf(taps);
        structure = MultiblockStructureHelper.withPartIo(Map.copyOf(cells), shell, ports);
    }

    @Override public int getOffset() { return 0; }
    @Override public MultiblockStructureHelper getStructureHelper() { return structure; }
    @Override public PartRole getPartRole(BlockPos local) {
        return local.equals(BlockPos.ZERO) ? PartRole.CONTROLLER : ports.containsKey(local) ? PartRole.UNIVERSAL_CONNECTOR : PartRole.DEFAULT;
    }

    public Direction portSide(BlockPos controller, Direction facing, BlockPos part) {
        for (var port : ports.entrySet()) {
            if (!structure.getRotatedPos(controller, port.getKey(), facing).equals(part)) continue;
            Direction side = port.getValue();
            for (Direction rotation = Direction.NORTH; rotation != facing; rotation = rotation.getClockWise()) side = side.getClockWise();
            return side;
        }
        return null;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, ACTIVE); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection()); }
    @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override public BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
    @Override public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) { return Shapes.empty(); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        for (BlockPos cell : structure.getStructureMap().keySet()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockPos at = structure.getRotatedPos(pos, cell, state.getValue(FACING));
            if (level.isOutsideBuildHeight(at) || !level.hasChunkAt(at)) return false;
            if (level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part && pos.equals(part.getControllerPos())) continue;
            if (!level.getBlockState(at).canBeReplaced()) return false;
        }
        return true;
    }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && !state.is(old.getBlock()) && canSurvive(state, level, pos)) placeMultiblockStructure(level, pos, state);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !state.is(next.getBlock())) {
            if (level.getBlockEntity(pos) instanceof ExposureChamberBlockEntity be) be.dropInventoryContents();
            structure.destroyStructure(level, pos, state.getValue(FACING));
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof ExposureChamberBlockEntity be)
            NetworkHooks.openScreen(server, be, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ExposureChamberBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.EXPOSURE_CHAMBER.get(), ExposureChamberBlockEntity::tick);
    }
}
