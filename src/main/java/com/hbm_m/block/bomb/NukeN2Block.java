package com.hbm_m.block.bomb;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** Physical 2x2x7 envelope for the legacy N-squared mine model. */
public final class NukeN2Block extends DataDrivenBombBlock implements IMultiblockController {
    private final MultiblockStructureHelper structure = createStructure();

    public NukeN2Block(Properties properties) {
        super(properties, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "n2_mine"));
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(oldState.getBlock())) placeMultiblockStructure(level, pos, state);
        super.onPlace(state, level, pos, oldState, movedByPiston);
    }

    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return super.canSurvive(state, level, pos) && canSurviveMultiblockPlacement(state, level, pos);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            structure.destroyStructure(level, pos, state.getValue(FACING));
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return structure.generateShapeFromParts(state.getValue(FACING));
    }

    @Override
    public MultiblockStructureHelper getStructureHelper() {
        return structure;
    }

    @Override
    public PartRole getPartRole(BlockPos localOffset) {
        return structure.resolvePartRole(localOffset, this);
    }

    private static MultiblockStructureHelper createStructure() {
        String[][] layers = new String[7][];
        // Keep the controller as a non-physical anchor one row behind the
        // north-facing OBJ. The model's actual 2x2 footprint begins at +Z 1;
        // centring the envelope on the controller left half of it embedded in
        // the selection box even after the original Z-axis mirror was fixed.
        layers[0] = new String[] {" C", "AA", "AA"};
        for (int y = 1; y < layers.length; y++) layers[y] = new String[] {"  ", "AA", "AA"};
        Map<Character, PartRole> roles = Map.of('A', PartRole.DEFAULT, 'C', PartRole.CONTROLLER);
        Map<Character, VoxelShape> shapes = Map.of('A', Shapes.block(), 'C', Shapes.empty());
        return MultiblockStructureHelper.createFromLayersWithRoles(
                layers, Map.of(), () -> ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),
                roles, shapes, shapes);
    }
}
