package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import dev.architectury.registry.menu.MenuRegistry;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

/** Original single-layer 3x3 heater, with fluid access at its four corners. */
public final class HeatExBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private final MultiblockStructureHelper helper;
    public HeatExBlock(Properties properties) {
        super(properties); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        helper = MultiblockStructureHelper.createFromLayersWithRoles(new String[][]{{"FOF", "OCO", "FOF"}},
                Map.<Character, Supplier<BlockState>>of(), () -> ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),
                Map.of('C', PartRole.CONTROLLER, 'O', PartRole.DEFAULT, 'F', PartRole.FLUID_CONNECTOR), null, null);
    }
    @Override public MultiblockStructureHelper getStructureHelper() { return helper; }
    @Override public PartRole getPartRole(BlockPos pos) { return helper.resolvePartRole(pos, this); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos core) {
        if (!super.canSurvive(state, level, core)) return false;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos pos = core.offset(x, 0, z);
            if (pos.equals(core)) continue;
            if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos)) return false;
            if (level.getBlockEntity(pos) instanceof com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity part && core.equals(part.getControllerPos())) continue;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }
    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(this) && !level.isClientSide) placeMultiblockStructure(level, pos, state);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!replacement.is(this) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof HeatExBlockEntity be) be.dropInventoryContents();
            helper.destroyStructure(level, pos, state.getValue(FACING));
        }
        super.onRemove(state, level, pos, replacement, moved);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HeatExBlockEntity be) {
            if (player.getItemInHand(hand).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
                FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection()); return InteractionResult.SUCCESS;
            }
            MenuRegistry.openExtendedMenu((ServerPlayer) player, be, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.block(); }
    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new HeatExBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.HEATEX_BE.get(), HeatExBlockEntity::tick);
    }
}
