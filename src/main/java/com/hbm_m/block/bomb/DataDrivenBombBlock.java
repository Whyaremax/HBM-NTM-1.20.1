package com.hbm_m.block.bomb;

import com.hbm_m.api.bomb.IBomb;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.inventory.menu.DataDrivenBombMenu;
import com.hbm_m.interfaces.IDetonatable;
import com.hbm_m.item.ModItems;
import dev.architectury.registry.menu.MenuRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Shared placeable-bomb block; weapon identity comes from its definition id. */
public class DataDrivenBombBlock extends BaseEntityBlock implements IBomb, IDetonatable {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    private final ResourceLocation definitionId;

    public DataDrivenBombBlock(Properties properties, ResourceLocation definitionId) {
        super(properties);
        this.definitionId = definitionId;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    public ResourceLocation definitionId() {
        return definitionId;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DataDrivenBombBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.DATA_DRIVEN_BOMB_BE.get(),
                DataDrivenBombBlockEntity::serverTick);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock()) && level.hasNeighborSignal(pos)) {
            arm(level, pos);
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                BlockPos neighborPos, boolean movedByPiston) {
        if (level.isClientSide || level.getBlockState(pos).getBlock() != this) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), 2);
            if (powered) arm(level, pos);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof DataDrivenBombBlockEntity bomb)) return InteractionResult.PASS;

        if (player.getItemInHand(hand).is(ModItems.DEFUSER.get())) {
            boolean disarmed = bomb.disarm();
            if (disarmed) {
                level.playSound(null, pos, com.hbm_m.sound.ModSounds.CLICK.get(), SoundSource.BLOCKS, 1F, 1F);
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.hbm_m.bomb_disarmed"), true);
            }
            return disarmed ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        if (!player.isCrouching() && player.getItemInHand(hand).is(ModItems.IGNITER.get())) {
            return arm(level, pos) ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer serverPlayer && bomb.activeSlotCount() > 0) {
            MenuRegistry.openExtendedMenu(serverPlayer, bomb, buffer -> DataDrivenBombMenu.writeOpenData(buffer, bomb));
        }
        return InteractionResult.CONSUME;
    }

    private boolean arm(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DataDrivenBombBlockEntity bomb && bomb.arm();
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        if (!(level.getBlockEntity(pos) instanceof DataDrivenBombBlockEntity bomb)) return BombReturnCode.UNDEFINED;
        if (!bomb.isReady()) return BombReturnCode.ERROR_MISSING_COMPONENT;
        return bomb.arm() ? BombReturnCode.TRIGGERED : BombReturnCode.UNDEFINED;
    }

    @Override
    public boolean onDetonate(Level level, BlockPos pos, BlockState state, @Nullable Player player) {
        return !level.isClientSide && level.getBlockEntity(pos) instanceof DataDrivenBombBlockEntity bomb
                && bomb.arm(player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof DataDrivenBombBlockEntity bomb) {
                bomb.releaseChunkTicket();
                if (!bomb.isEmpty()) Containers.dropContents(level, pos, bomb);
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
