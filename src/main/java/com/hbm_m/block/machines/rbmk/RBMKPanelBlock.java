package com.hbm_m.block.machines.rbmk;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.item.rbmk.RBMKToolItem;
import com.hbm_m.item.tools_and_armor.ScrewdriverItem;
import com.hbm_m.inventory.menu.RadioInstrumentMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** A 3/4-block deep control-room panel, not a four-block neutron/thermal column. */
public class RBMKPanelBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape NORTH = Block.box(0, 0, 4, 16, 16, 16);
    private static final VoxelShape EAST = Block.box(0, 0, 0, 12, 16, 16);
    private static final VoxelShape SOUTH = Block.box(0, 0, 0, 16, 16, 12);
    private static final VoxelShape WEST = Block.box(4, 0, 0, 16, 16, 16);

    public RBMKPanelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
    @Override public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.is(ModBlocks.RBMK_DISPLAY_BLANK.get()) ? null : new RBMKPanelBlockEntity(pos, state);
    }

    @Override public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.RBMK_PANEL_BE.get(), RBMKPanelBlockEntity::tick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (state.is(ModBlocks.RBMK_LEVER.get()) || state.is(ModBlocks.RBMK_KEYPAD.get())) {
            if (player.isSpectator() || !(level.getBlockEntity(pos) instanceof RBMKPanelBlockEntity panel))
                return InteractionResult.PASS;
            if (player.getItemInHand(hand).getItem() instanceof ScrewdriverItem) {
                if (player instanceof ServerPlayer server) RadioInstrumentMenu.open(server, panel);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            Direction front = state.getValue(FACING);
            if (player.isShiftKeyDown() || hit.getDirection() != front) return InteractionResult.PASS;
            var local = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
            boolean left = switch (front) {
                case NORTH -> local.x >= .5;
                case SOUTH -> local.x <= .5;
                case EAST -> local.z >= .5;
                case WEST -> local.z <= .5;
                default -> false;
            };
            int index = (left ? 0 : 1) + (state.is(ModBlocks.RBMK_KEYPAD.get()) && local.y < .5 ? 2 : 0);
            if (level.isClientSide) return InteractionResult.SUCCESS;
            return panel.operateRadioControl(index) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        if (!player.isSpectator() && level.getBlockEntity(pos) instanceof RBMKPanelBlockEntity panel
                && (panel.gauges() != null || panel.readouts() != null)) {
            if (player instanceof ServerPlayer server) RadioInstrumentMenu.open(server, panel);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!state.is(ModBlocks.RBMK_DISPLAY.get())) return InteractionResult.PASS;
        var stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof RBMKToolItem || stack.getItem() instanceof ScrewdriverItem))
            return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RBMKPanelBlockEntity panel) {
            if (stack.getItem() instanceof RBMKToolItem) {
                boolean linked = panel.link(RBMKToolItem.readCenter(stack, level));
                player.displayClientMessage(Component.translatable(linked ? "gui.hbm_m.rbmk_display.linked"
                        : "gui.hbm_m.rbmk_display.invalid_link"), true);
            } else panel.rotateMap();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
