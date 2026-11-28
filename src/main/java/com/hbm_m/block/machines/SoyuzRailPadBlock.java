package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.decorations.SoyuzLauncherBlock;
import com.hbm_m.blockentity.machines.SoyuzLauncherBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/** The compound footprint and twelve I/O faces of the upstream rail-fed pad. */
public final class SoyuzRailPadBlock extends SoyuzLauncherBlock implements IMultiblockController {
    private static final Map<BlockPos, Direction> PORTS = ports();
    private final MultiblockStructureHelper structure;

    public SoyuzRailPadBlock(Properties properties) {
        super(properties);
        Supplier<BlockState> part = () -> ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState();
        var cells = new HashMap<BlockPos, Supplier<BlockState>>();
        // Each row is forward, height, side followed by the six bounds from the original fillSpace.
        for (int[] box : new int[][] {
                {0,0,0,2,0,2,2,2,2}, {0,0,0,3,0,2,1,1,2},
                {0,2,0,0,0,2,2,-2,10}, {0,2,0,0,0,10,-2,2,10},
                {0,0,0,3,-3,9,1,1,9}, {0,2,0,-1,2,2,2,-6,10},
                {0,2,0,-1,2,10,-6,2,2}, {0,2,0,-1,2,10,-6,-6,10},
                {2,0,0,0,0,0,0,-10,58}, {2,0,0,1,-1,0,0,-56,58},
                {-10,0,0,0,0,0,0,-10,58}, {-10,0,0,1,-1,0,0,-56,58},
                {0,0,0,2,0,2,1,7,-3}, {-7,0,0,2,0,2,1,7,-3},
                {-4,2,0,0,0,1,1,7,-3}, {-4,2,0,1,-1,5,5,7,-3},
                {-4,2,0,3,-2,4,4,7,-3}, {-4,2,0,6,-4,3,3,7,-3},
                {-4,2,0,51,-7,2,2,7,-3}, {0,0,5,7,0,-2,3,2,2}
        }) {
            addBox(cells, part, box);
        }
        cells.remove(BlockPos.ZERO);
        PORTS.keySet().forEach(pos -> cells.put(pos, part));
        structure = MultiblockStructureHelper.withPartIo(cells, part, PORTS);
    }

    private static void addBox(Map<BlockPos, Supplier<BlockState>> cells, Supplier<BlockState> part, int[] box) {
        for (int x = box[2] - box[8]; x <= box[2] + box[7]; x++) {
            for (int y = box[1] - box[4]; y <= box[1] + box[3]; y++) {
                for (int z = -box[0] - box[6]; z <= -box[0] + box[5]; z++) {
                    cells.put(new BlockPos(x, y, z), part);
                }
            }
        }
    }

    private static Map<BlockPos, Direction> ports() {
        var ports = new HashMap<BlockPos, Direction>();
        for (int x : new int[] {1, -1, -7, -9}) {
            ports.put(new BlockPos(x, 1, -2), Direction.NORTH);
            ports.put(new BlockPos(x, 1, 10), Direction.SOUTH);
        }
        for (int z : new int[] {-1, 1, 7, 9}) ports.put(new BlockPos(-10, 1, z), Direction.WEST);
        return Map.copyOf(ports);
    }

    @Override public MultiblockStructureHelper getStructureHelper() { return structure; }
    @Override public int getOffset() { return 0; }
    @Override public PartRole getPartRole(BlockPos local) {
        return PORTS.containsKey(local) ? PartRole.UNIVERSAL_CONNECTOR : PartRole.DEFAULT;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var bounds = structure.getLocalRenderBoundingBox(state.getValue(FACING)).move(pos);
        return bounds.minY >= level.getMinBuildHeight() && bounds.maxY <= level.getMaxBuildHeight()
                && level.getWorldBorder().isWithinBounds(bounds);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && !state.is(old.getBlock()) && canSurvive(state, level, pos)) {
            var face = state.getValue(FACING);
            for (BlockPos local : structure.getStructureMap().keySet()) {
                var at = structure.getRotatedPos(pos, local, face);
                if (!level.hasChunkAt(at) || !level.getBlockState(at).canBeReplaced()) return;
            }
            placeMultiblockStructure(level, pos, state);
            if (level.getBlockEntity(pos) instanceof SoyuzLauncherBlockEntity pad) pad.markRailPadBuilt();
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !state.is(next.getBlock())) {
            if (level.getBlockEntity(pos) instanceof SoyuzLauncherBlockEntity pad) pad.dropInventoryContents();
            structure.destroyStructure(level, pos, state.getValue(FACING));
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
