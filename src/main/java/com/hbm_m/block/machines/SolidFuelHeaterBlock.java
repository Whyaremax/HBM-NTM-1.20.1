package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.HeaterFireboxBlockEntity;
import com.hbm_m.blockentity.machines.HeatingOvenBlockEntity;
import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.ILookOverlay;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/** Original nine-cell combustion facilities; the inventory door follows actual viewers. */
public abstract class SolidFuelHeaterBlock extends BaseEntityBlock implements IMultiblockController, ILookOverlay {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final ThreadLocal<Boolean> DESTROYING = ThreadLocal.withInitial(() -> false);
    private final MultiblockStructureHelper structure;
    private final boolean oven;
    protected SolidFuelHeaterBlock(Properties properties, boolean oven) {
        super(properties); this.oven = oven;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        var symbols = new HashMap<BlockPos, Character>(); var cells = new HashMap<BlockPos, Supplier<BlockState>>();
        Supplier<BlockState> phantom = () -> ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            var local = new BlockPos(x, 0, z); symbols.put(local, local.equals(BlockPos.ZERO) ? 'C' : 'P');
            if (!local.equals(BlockPos.ZERO)) cells.put(local, phantom);
        }
        structure = new MultiblockStructureHelper(cells, phantom, Map.of('C', PartRole.CONTROLLER, 'P', PartRole.UNIVERSAL_CONNECTOR), symbols, BlockPos.ZERO) {
            @Override public boolean checkPlacement(Level level, BlockPos core, Direction facing, Player player) {
                if (level.isOutsideBuildHeight(core) || !level.hasChunkAt(core)) return false;
                for (var local : getStructureMap().keySet()) {
                    var at = getRotatedPos(core, local, facing);
                    if (level.isOutsideBuildHeight(at) || !level.hasChunkAt(at)) return false;
                    if (player != null && (!level.mayInteract(player, at) || !player.mayUseItemAt(at, Direction.UP, player.getMainHandItem()))) return false;
                }
                return canOccupy(level, core, facing, false) && (player == null || super.checkPlacement(level, core, facing, player));
            }
            @Override public synchronized void placeStructure(Level level, BlockPos core, Direction facing, IMultiblockController owner) {
                if (!canOccupy(level, core, facing, false)) return;
                super.placeStructure(level, core, facing, owner);
                if (level.getBlockEntity(core) instanceof SolidFuelHeaterBlockEntity be) be.onStructurePlaced();
            }
            @Override public boolean attemptAutoRepair(Level level, BlockPos core, BlockState state, IMultiblockController owner) { return false; }
            @Override public void destroyStructure(Level level, BlockPos core, Direction facing) {
                if (level.isClientSide || DESTROYING.get()) return; DESTROYING.set(true);
                try {
                    for (var local : getStructureMap().keySet()) {
                        var at = getRotatedPos(core, local, facing);
                        if (level.hasChunkAt(at) && level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part && core.equals(part.getControllerPos())) level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                    }
                } finally { DESTROYING.set(false); }
            }
        }.withPlacementOffset(1);
    }
    public boolean isHeatingOven() { return oven; }
    public boolean canOccupy(LevelReader level, BlockPos core, Direction facing, boolean rebuilding) {
        for (var local : structure.getStructureMap().keySet()) {
            var at = structure.getRotatedPos(core, local, facing);
            if (level.isOutsideBuildHeight(at) || !level.hasChunkAt(at)) return false;
            var entity = level.getBlockEntity(at);
            if (entity instanceof UniversalMachinePartBlockEntity part && core.equals(part.getControllerPos())) continue;
            if (entity != null || (rebuilding ? !level.getBlockState(at).isAir() : !level.getBlockState(at).canBeReplaced())) return false;
        }
        return true;
    }
    @Override public int getOffset() { return 1; }
    @Override public MultiblockStructureHelper getStructureHelper() { return structure; }
    @Override public PartRole getPartRole(BlockPos local) { return structure.resolvePartRole(local, this); }
    @Override public boolean shouldDestroyOnPartRemoved() { return !DESTROYING.get(); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos core) { return super.canSurvive(state,level,core) && canOccupy(level,core,state.getValue(FACING),false); }
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving) {
        super.onPlace(state,level,pos,old,moving);
        if (!level.isClientSide && !state.is(old.getBlock()) && canSurvive(state,level,pos)) placeMultiblockStructure(level,pos,state);
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if (!level.isClientSide && !state.is(next.getBlock())) structure.destroyStructure(level,pos,state.getValue(FACING));
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params) {
        var stack = new ItemStack(this);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof SolidFuelHeaterBlockEntity be) stack.getOrCreateTag().put("BlockEntityTag",be.portableState());
        return List.of(stack);
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SolidFuelHeaterBlockEntity be) || !be.canPlayerAccess(player) || !player.mayUseItemAt(pos,hit.getDirection(),player.getItemInHand(hand))) return InteractionResult.FAIL;
        if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            boolean rebuilt = be.tryRebuildFacility(player);
            player.displayClientMessage(Component.translatable(rebuilt ? "container.hbm_m.solid_fuel_heater.rebuilt" : "container.hbm_m.solid_fuel_heater.rebuild_blocked"),true);
            return rebuilt ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        if (!level.isClientSide && player instanceof ServerPlayer server) {
            if (be.isLegacyRecoveryMode()) player.displayClientMessage(Component.translatable("container.hbm_m.solid_fuel_heater.rebuild_hint"),true);
            NetworkHooks.openScreen(server,be,pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void printHook(net.minecraft.client.gui.GuiGraphics graphics,Level level,BlockPos pos) {
        try { Class.forName("com.hbm_m.client.overlay.SolidFuelHeaterLookOverlay").getMethod("render",net.minecraft.client.gui.GuiGraphics.class,Level.class,BlockPos.class).invoke(null,graphics,level,pos); }
        catch (ReflectiveOperationException ignored) { }
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos) { return Shapes.empty(); }
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context) {
        return level.getBlockEntity(pos) instanceof SolidFuelHeaterBlockEntity be && be.isLegacyRecoveryMode() ? Shapes.block() : structure.generateShapeFromParts(state.getValue(FACING));
    }
    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return oven ? new HeatingOvenBlockEntity(pos,state) : new HeaterFireboxBlockEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        return oven ? createTickerHelper(type,ModBlockEntities.HEATING_OVEN_BE.get(),SolidFuelHeaterBlockEntity::tick)
                : createTickerHelper(type,ModBlockEntities.FIREBOX_BE.get(),SolidFuelHeaterBlockEntity::tick);
    }
}
