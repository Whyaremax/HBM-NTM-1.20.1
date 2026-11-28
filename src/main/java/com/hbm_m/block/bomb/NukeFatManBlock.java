package com.hbm_m.block.bomb;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.blockentity.bomb.NukeFatManBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Fat Man keeps its published multiblock placement contract and registry IDs,
 * while inventory validation, arming, fuse persistence, defusing, consumption,
 * and detonation all come from the shared bomb framework.
 */
public final class NukeFatManBlock extends DataDrivenBombBlock implements IMultiblockController {
    private final MultiblockStructureHelper structureHelper;

    public NukeFatManBlock(Properties properties) {
        super(properties, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "fat_man"));
        structureHelper = defineStructure();
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            placeMultiblockStructure(level, pos, state);
        }
        super.onPlace(state, level, pos, oldState, movedByPiston);
    }

    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return super.canSurvive(state, level, pos) && canSurviveMultiblockPlacement(state, level, pos);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            structureHelper.destroyStructure(level, pos, state.getValue(FACING));
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NukeFatManBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(
                type, ModBlockEntities.NUKE_FAT_MAN_BE.get(), DataDrivenBombBlockEntity::serverTick);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return structureHelper.generateShapeFromParts(state.getValue(FACING));
    }

    @Override
    public MultiblockStructureHelper getStructureHelper() {
        return structureHelper;
    }

    @Override
    public PartRole getPartRole(BlockPos localOffset) {
        return structureHelper.resolvePartRole(localOffset, this);
    }

    private static MultiblockStructureHelper defineStructure() {
        String[] layer0 = {"ACA", "AAA"};
        String[] layer1 = {"AAA", "AAA"};
        Map<Character, PartRole> roleMap = Map.of(
                'A', PartRole.DEFAULT,
                'C', PartRole.CONTROLLER);
        Map<Character, VoxelShape> shapeMap = Map.of(
                'A', Shapes.block(),
                'C', Shapes.block());
        return MultiblockStructureHelper.createFromLayersWithRoles(
                new String[][] {layer0, layer1},
                Map.of(),
                () -> ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),
                roleMap,
                shapeMap,
                shapeMap);
    }
}
