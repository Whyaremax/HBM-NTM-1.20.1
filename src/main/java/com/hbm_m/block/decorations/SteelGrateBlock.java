package com.hbm_m.block.decorations;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ordinary source steel grate: one-eighth thick, with eight in-cell placement heights.
 * Source BlockGrate's protruding sneak-placement states and wide-grate variant are not exposed here.
 */
public final class SteelGrateBlock extends Block {
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 7);
    private static final VoxelShape[] SHAPES = new VoxelShape[8];
    static {
        for (int level = 0; level < SHAPES.length; level++)
            SHAPES[level] = Block.box(0, level * 2, 0, 16, level * 2 + 2, 16);
    }

    public SteelGrateBlock(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        int level = context.getClickedFace() == Direction.DOWN ? 7
                : context.getClickedFace() == Direction.UP ? 0
                : Mth.clamp((int) Math.floor((context.getClickLocation().y - context.getClickedPos().getY()) * 8), 0, 7);
        return defaultBlockState().setValue(LEVEL, level);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LEVEL)];
    }

    @Override public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
