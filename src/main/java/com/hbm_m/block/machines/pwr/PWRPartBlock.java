package com.hbm_m.block.machines.pwr;

import com.hbm_m.blockentity.machines.pwr.PWRPartBlockEntity;
import dev.architectury.registry.menu.MenuRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

/** The vessel retains its material blocks and therefore needs no destructive proxy conversion. */
public final class PWRPartBlock extends BaseEntityBlock {
    public enum Kind {
        CASING, REFLECTOR, PORT, FUEL, CONTROL, CHANNEL, HEATEX, HEATSINK, SOURCE, INTERNAL;
        public boolean boundary() { return this == CASING || this == REFLECTOR || this == PORT; }
        public boolean interior() { return !boundary() && this != INTERNAL; }
    }
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    private final Kind kind;
    public PWRPartBlock(Properties properties, Kind kind) {
        super(properties); this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
    }
    public Kind kind() { return kind; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PWRPartBlockEntity(pos, state); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis()); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(AXIS); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public PushReaction getPistonPushReaction(BlockState state) { return PushReaction.BLOCK; }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof PWRPartBlockEntity part)
            part.onBroken();
        super.onRemove(state, level, pos, next, moving);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PWRPartBlockEntity part)) return InteractionResult.PASS;
        if (kind == Kind.PORT && net.minecraftforge.fluids.FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection()))
            return InteractionResult.sidedSuccess(level.isClientSide);
        var controller = part.getController();
        if (controller == null) return InteractionResult.PASS;
        if (!level.isClientSide && player.distanceToSqr(controller.getBlockPos().getCenter()) <= 64)
            MenuRegistry.openExtendedMenu((ServerPlayer) player, controller, buffer -> buffer.writeBlockPos(controller.getBlockPos()));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
