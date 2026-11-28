package com.hbm_m.block.machines.rbmk;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.rbmk.RadioTorchBlockEntity;
import com.hbm_m.inventory.menu.RadioInstrumentMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A directional RTTY torch; its back contacts the measured block. */
public final class RadioTorchBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    private static final VoxelShape[] SHAPES = {box(6,6,6,10,16,10), box(6,0,6,10,10,10),
        box(6,6,6,10,10,16), box(6,6,0,10,10,10), box(6,6,6,16,10,10), box(0,6,6,10,10,10)};
    public enum Mode { READER, RECEIVER, SENDER }
    private final Mode mode;

    public RadioTorchBlock(Properties properties, Mode mode) {
        super(properties);
        this.mode = mode;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(POWER, 0));
    }

    public Mode mode() { return mode; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, POWER); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getClickedFace()); }
    @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override public BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPES[state.getValue(FACING).ordinal()]; }
    @Override public boolean isSignalSource(BlockState state) { return mode == Mode.RECEIVER; }
    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction face) { return mode == Mode.RECEIVER ? state.getValue(POWER) : 0; }
    @Override public int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return mode == Mode.RECEIVER && face == state.getValue(FACING) ? state.getValue(POWER) : 0;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new RadioTorchBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.RADIO_TORCH_BE.get(), RadioTorchBlockEntity::tick);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof RadioTorchBlockEntity entity)
            RadioInstrumentMenu.open(server, entity);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
