package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.network.NetworkHooks;

/** The original Albion footprints, oriented by the direction of particle travel. */
public final class ParticleAcceleratorBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public enum Kind {
        SOURCE("source", 4, 1_000_000), BEAMLINE("beamline", 1, 0), RF("rfc", 4, 1_000_000),
        QUADRUPOLE("quadrupole", 1, 2_500_000), DIPOLE("dipole", 1, 2_500_000), DETECTOR("detector", 4, 1_000_000);
        public final String path;
        public final int radius, capacity;
        Kind(String path, int radius, int capacity) { this.path = path; this.radius = radius; this.capacity = capacity; }
        public boolean cooled() { return this != BEAMLINE; }
    }

    private final Kind kind;
    private final MultiblockStructureHelper structure;
    private final Map<BlockPos, Direction> ports;

    public ParticleAcceleratorBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        Supplier<BlockState> shell = () -> ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState();
        Map<BlockPos, Supplier<BlockState>> cells = new LinkedHashMap<>();
        int width = kind == Kind.DETECTOR ? 2 : kind == Kind.BEAMLINE ? 0 : 1;
        for (int x = -width; x <= width; x++) for (int z = -kind.radius; z <= kind.radius; z++) {
            cells.put(new BlockPos(x, 0, z), shell);
        }
        // The full base cuboids are y=±1 (detector ±2) over each source width.
        // Beamline's three segments have no vertical shell.
        if (kind.cooled()) {
            int height = kind == Kind.DETECTOR ? 2 : 1;
            for (int y = -height; y <= height; y++) for (int x = -width; x <= width; x++)
                for (int z = -kind.radius; z <= kind.radius; z++) cells.put(new BlockPos(x, y, z), shell);
        }
        Map<BlockPos, Direction> taps = new LinkedHashMap<>();
        switch (kind) {
            case SOURCE -> {
                for (int z : new int[]{-2, 0, 2}) {
                    taps.put(new BlockPos(-1, 0, z), Direction.WEST);
                    taps.put(new BlockPos(1, 0, z), Direction.EAST);
                    taps.put(new BlockPos(0, -1, z), Direction.DOWN);
                }
                taps.put(new BlockPos(0, 0, 4), Direction.SOUTH);
            }
            case RF -> {
                for (int z : new int[]{-3, 0, 3}) {
                    taps.put(new BlockPos(0, -1, z), Direction.DOWN);
                    taps.put(new BlockPos(0, 1, z), Direction.UP);
                }
            }
            case QUADRUPOLE -> {
                taps.put(new BlockPos(-1, 0, 0), Direction.WEST);
                taps.put(new BlockPos(1, 0, 0), Direction.EAST);
                taps.put(new BlockPos(0, -1, 0), Direction.DOWN);
                taps.put(new BlockPos(0, 1, 0), Direction.UP);
            }
            case DIPOLE -> {
                for (var side : Direction.Plane.HORIZONTAL) {
                    taps.put(BlockPos.ZERO.relative(side).above(), Direction.UP);
                    taps.put(BlockPos.ZERO.relative(side).below(), Direction.DOWN);
                }
            }
            case DETECTOR -> {
                for (var side : Direction.Plane.HORIZONTAL)
                    taps.put(new BlockPos(0, 0, -4).relative(side), Direction.NORTH);
                taps.remove(new BlockPos(0, 0, -5));
                taps.remove(new BlockPos(0, 0, -3));
                for (int y = -1; y <= 1; y++) taps.put(new BlockPos(0, y, -4), Direction.NORTH);
            }
            default -> { }
        }
        ports = Map.copyOf(taps);
        structure = MultiblockStructureHelper.withPartIo(Map.copyOf(cells), shell, ports);
    }

    public Kind kind() { return kind; }
    public Map<BlockPos, Direction> ports() { return ports; }
    @Override public int getOffset() { return 0; }
    @Override public MultiblockStructureHelper getStructureHelper() { return structure; }
    @Override public PartRole getPartRole(BlockPos local) {
        return local.equals(BlockPos.ZERO) ? PartRole.CONTROLLER : ports.containsKey(local) ? PartRole.UNIVERSAL_CONNECTOR : PartRole.DEFAULT;
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }
    @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override public BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
    @Override public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) { return Shapes.empty(); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        for (var cell : structure.getStructureMap().keySet()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            var at = structure.getRotatedPos(pos, cell, state.getValue(FACING));
            if (level.isOutsideBuildHeight(at) || !level.hasChunkAt(at)) return false;
            if (level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part && pos.equals(part.getControllerPos())) continue;
            if (!level.getBlockState(at).canBeReplaced()) return false;
        }
        return true;
    }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState past, boolean moving) {
        super.onPlace(state, level, pos, past, moving);
        if (!level.isClientSide && !state.is(past.getBlock()) && canSurvive(state, level, pos)) placeMultiblockStructure(level, pos, state);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !state.is(next.getBlock())) {
            if (level.getBlockEntity(pos) instanceof ParticleAcceleratorBlockEntity be) be.dropInventoryContents();
            structure.destroyStructure(level, pos, state.getValue(FACING));
        }
        super.onRemove(state, level, pos, next, moving);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (kind == Kind.BEAMLINE) return InteractionResult.PASS;
        if (!level.isClientSide && player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof ParticleAcceleratorBlockEntity be)
            NetworkHooks.openScreen(server, be, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ParticleAcceleratorBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || !kind.cooled() ? null : createTickerHelper(type, ModBlockEntities.PARTICLE_ACCELERATOR.get(),
                ParticleAcceleratorBlockEntity::tick);
    }
}
