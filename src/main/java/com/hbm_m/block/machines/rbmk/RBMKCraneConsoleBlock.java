package com.hbm_m.block.machines.rbmk;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.rbmk.RBMKColumnBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.item.rbmk.RBMKToolItem;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class RBMKCraneConsoleBlock extends RBMKColumnBlock implements IMultiblockController {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private final MultiblockStructureHelper structure;

    public RBMKCraneConsoleBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        structure = MultiblockStructureHelper.createFromLayersWithRoles(
                new String[][]{{" OO", " CO", " OO"}, {"   ", " OO", "   "}},
                Map.of(), () -> ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),
                Map.of('O', PartRole.DEFAULT, 'C', PartRole.CONTROLLER), null, null);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public MultiblockStructureHelper getStructureHelper() { return structure; }
    @Override public PartRole getPartRole(BlockPos localOffset) { return structure.resolvePartRole(localOffset, this); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }
    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSurviveMultiblockPlacement(state, level, pos);
    }
    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && !old.is(this)) placeMultiblockStructure(level, pos, state);
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer,
                                     net.minecraft.world.item.ItemStack stack) {
        // This is a console with horizontal proxies, not a four-metre reactor column.
        // Old vertical proxies remain compatible and are removed by the superclass on break.
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !next.is(this)) structure.destroyStructure(level, pos, state.getValue(FACING));
        super.onRemove(state, level, pos, next, moving);
    }
    @Override protected void onColumnRemoved(RBMKColumnBlockEntity col, Level level, BlockPos pos) {
        if (!level.isClientSide && col instanceof RBMKCraneConsoleBlockEntity crane) Block.popResource(level, pos, crane.releaseCargo());
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof RBMKCraneConsoleBlockEntity crane)) return InteractionResult.PASS;
        var held = player.getItemInHand(hand);
        if (held.getItem() instanceof RBMKToolItem) {
            var center = RBMKToolItem.readCenter(held, level);
            boolean linked = center != null && crane.link(center);
            player.displayClientMessage(Component.translatable(linked ? "gui.hbm_m.rbmk_crane.linked" : "gui.hbm_m.rbmk_crane.link_failed"), true);
            return InteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer serverPlayer)
            MenuRegistry.openExtendedMenu(serverPlayer, crane, buf -> buf.writeBlockPos(pos));
        return InteractionResult.CONSUME;
    }

    @Nullable @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RBMKCraneConsoleBlockEntity(pos, state);
    }

    @Nullable @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.RBMK_CRANE_CONSOLE_BE.get(), RBMKCraneConsoleBlockEntity::tick);
    }
}
