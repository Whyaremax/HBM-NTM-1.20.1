package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.ExternalMachineBlockEntity;

import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.rbmk.RBMKFluidHandler;
import com.hbm_m.blockentity.machines.rbmk.RBMKInventory;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.ResearchReactorMenu;
import com.hbm_m.item.industrial.ResearchFuelPlateItem;
import com.hbm_m.recipe.RBMKIrradiationRecipe;
import com.hbm_m.recipe.index.ModRecipeIndex;
import com.hbm_m.radiation.ChunkRadiationManager;
import com.hbm_m.radiation.LocalRadiation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

/** Pool-cooled neutron reactor, intentionally not a free-standing electrical generator. */
public final class ResearchReactorBlockEntity extends ExternalMachineBlockEntity implements MenuProvider {
    public static final int FUEL_SLOTS = 12, INPUT = 12, OUTPUT = 13, SIZE = 14, MAX_HEAT = 50000;
    private static final int[][] NEIGHBORS = {{1,5},{0,6},{3,7},{2,4,8},{3,9},{0,6,10},{1,5,11},{2,8},{3,7,9},{4,8},{5,11},{6,10}};
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public final RBMKInventory inventory = new RBMKInventory(SIZE, stacks::get, stacks::set, this::accepts, this::inventoryChanged);
    public final FluidTank gas = new FluidTank(ModFluids.TRITIUM.getSource(), 64000);
    public int heat, waterCells, totalFlux;
    public double rodLevel, targetLevel, progress;
    private int[] slotFlux = new int[FUEL_SLOTS];
    private int coolantScanCountdown, syncCountdown, packetTicks;
    private String activeRecipe = "";
    private LazyOptional<IItemHandler> items = LazyOptional.of(() -> new InvWrapper(inventory) {
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < FUEL_SLOTS && !canUnloadFuel() ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
        }
        @Override public int getSlotLimit(int slot) { return slot < FUEL_SLOTS ? 1 : 64; }
    });
    private LazyOptional<IFluidHandler> fluids = LazyOptional.of(() -> new RBMKFluidHandler(null, gas, this::inventoryChanged));

    public ResearchReactorBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.RESEARCH_REACTOR_BE.get(), pos, state); }
    public boolean canUnloadFuel() { return rodLevel == 0 && targetLevel == 0 && heat < 1000; }
    public boolean accepts(int slot, ItemStack stack) {
        if (slot < FUEL_SLOTS) return canUnloadFuel() && stack.getItem() instanceof ResearchFuelPlateItem;
        return slot == INPUT && recipeFor(stack) != null;
    }
    public RBMKIrradiationRecipe recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        return ModRecipeIndex.of(level.getRecipeManager()).getAll(RBMKIrradiationRecipe.Type.INSTANCE)
                .stream().filter(r -> r.input().test(stack)).findFirst().orElse(null);
    }
    public void setTarget(double target) {
        if (!Double.isFinite(target)) return;
        targetLevel = Math.max(0, Math.min(1, target)); inventoryChanged();
    }
    private void inventoryChanged() { setChanged(); sync(); }
    private void sync() { if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }
    public static void tick(Level level, BlockPos pos, BlockState state, ResearchReactorBlockEntity be) {
        if (level.isClientSide || be.isRemoved()) return;
        // Older placeholder items could be stacked. Preserve those saved stacks
        // and require splitting them before operation, rather than deleting fuel.
        for (int i = 0; i < FUEL_SLOTS; i++) if (be.stacks.get(i).getCount() > 1) {
            be.rodLevel = 0; be.targetLevel = 0; break;
        }
        if (be.emergencySignal()) {
            be.rodLevel = 0; be.targetLevel = 0; // Emergency stop wins over GUI controls.
        } else be.rodLevel += Math.max(-0.04, Math.min(0.04, be.targetLevel - be.rodLevel));
        if (--be.coolantScanCountdown <= 0) { be.scanPool(); be.coolantScanCountdown = 20; }
        be.totalFlux = 0;
        int[] next = new int[FUEL_SLOTS];
        if (be.rodLevel > 0) for (int slot = 0; slot < FUEL_SLOTS; slot++) {
            ItemStack stack = be.stacks.get(slot);
            if (!(stack.getItem() instanceof ResearchFuelPlateItem fuel)) continue;
            int incoming = (int) Math.min(10000, Math.round(be.slotFlux[slot] * be.rodLevel));
            int emitted = (int) (fuel.response(incoming) * be.rodLevel);
            be.totalFlux += emitted;
            if (fuel.burn(stack, incoming, emitted)) be.stacks.set(slot, fuel.depleted());
            for (int neighbor : NEIGHBORS[slot]) next[neighbor] = Math.min(10000, next[neighbor] + emitted);
        }
        be.slotFlux = next; // Snapshot-based diffusion: no slot-order amplification.
        be.heat = Math.min(MAX_HEAT * 2, be.heat + be.totalFlux * 2);
        int cooling = be.waterCells == 0 ? 1 : Math.max(1, (int) (be.heat * 0.07 * be.waterCells / 12));
        be.heat = Math.max(0, be.heat - cooling);
        if (be.heat >= MAX_HEAT) { be.meltdown(); return; }
        be.irradiate();
        if (be.heat > 0 && --be.syncCountdown <= 0) {
            be.syncCountdown = 20;
            if (!be.shielded()) LocalRadiation.emit(level, pos, be.heat / (float) MAX_HEAT * 5, 25);
        }
        be.setChanged();
        if (++be.packetTicks >= 10) { be.packetTicks = 0; be.sync(); }
    }
    private void scanPool() {
        waterCells = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) for (int y = 0; y < 3; y++) {
            BlockPos p = worldPosition.relative(side).above(y);
            if (level.hasChunkAt(p) && VanillaFluidEquivalence.isWater(level.getFluidState(p).getType())) waterCells++;
        }
        for (BlockPos p : new BlockPos[]{worldPosition.below(), worldPosition.above(3)})
            if (level.hasChunkAt(p) && VanillaFluidEquivalence.isWater(level.getFluidState(p).getType())) waterCells++;
    }
    private boolean emergencySignal() {
        for (int y = 0; y < 3; y++) for (Direction side : Direction.values()) {
            BlockPos neighbor = worldPosition.above(y).relative(side);
            if (level.hasChunkAt(neighbor) && level.getSignal(neighbor, side) > 0) return true;
        }
        return false;
    }
    private boolean shielded() {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos p = worldPosition.relative(side).above();
            if (!level.hasChunkAt(p)) return false;
            var fluid = level.getFluidState(p);
            if (!(VanillaFluidEquivalence.isWater(fluid.getType()) && fluid.isSource())
                    && level.getBlockState(p).getBlock().getExplosionResistance() < 100) return false;
        }
        return true;
    }
    private void irradiate() {
        var recipe = recipeFor(stacks.get(INPUT));
        String recipeId = recipe == null ? "" : recipe.id().toString();
        if (!recipeId.equals(activeRecipe)) { activeRecipe = recipeId; progress = 0; }
        if (recipe == null || totalFlux == 0) return;
        var result = recipe.output(); var output = stacks.get(OUTPUT);
        if (!result.isEmpty() && !output.isEmpty() && (!ItemStack.isSameItemSameTags(result, output)
                || output.getCount() + result.getCount() > output.getMaxStackSize())) return;
        var fluid = recipe.fluid();
        if (!fluid.isEmpty() && ((gas.getFill() > 0 && gas.getTankType() != fluid.getFluid())
                || gas.getFill() + fluid.getAmount() > gas.getMaxFill())) return;
        progress = Math.min(recipe.neutronCost(), progress + totalFlux);
        if (progress < recipe.neutronCost()) return;
        stacks.get(INPUT).shrink(1);
        if (!result.isEmpty()) {
            if (output.isEmpty()) stacks.set(OUTPUT, result.copy()); else output.grow(result.getCount());
        }
        if (!fluid.isEmpty()) { gas.setTankType(fluid.getFluid()); gas.fillMb(fluid.getFluid(), fluid.getAmount()); }
        progress = 0;
    }
    private void meltdown() {
        inventory.clearContent(); gas.setFill(0); rodLevel = targetLevel = progress = 0;
        // A bounded local failure leaves cleanup-compatible contaminated wreckage.
        level.setBlock(worldPosition, ModBlocks.RBMK_DEBRIS_RADIATING.get().defaultBlockState(), 3);
        level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE,
                net.minecraft.sounds.SoundSource.BLOCKS, 4, 0.7f);
        ChunkRadiationManager.incrementRad(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 50);
    }
    @Override public Component getDisplayName() { return Component.translatable("block.hbm_m.reactor_small"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new ResearchReactorMenu(id, inv, this); }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability, Direction side) {
        if (isRemoved()) return LazyOptional.empty();
        if (capability == ForgeCapabilities.ITEM_HANDLER) return items.cast();
        if (capability == ForgeCapabilities.FLUID_HANDLER) return fluids.cast();
        return super.getMachineCapability(capability, side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); items.invalidate(); fluids.invalidate(); }
    @Override public void reviveCaps() {
        super.reviveCaps();
        items = LazyOptional.of(() -> new InvWrapper(inventory) {
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot < FUEL_SLOTS && !canUnloadFuel() ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
            }
            @Override public int getSlotLimit(int slot) { return slot < FUEL_SLOTS ? 1 : 64; }
        });
        fluids = LazyOptional.of(() -> new RBMKFluidHandler(null, gas, this::inventoryChanged));
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag); tag.putInt("research_version", 1); ContainerHelper.saveAllItems(tag, stacks);
        tag.putInt("heat", heat); tag.putInt("water", waterCells); tag.putDouble("rod_level", rodLevel);
        tag.putDouble("target_level", targetLevel); tag.putInt("total_flux", totalFlux); tag.putIntArray("slot_flux", slotFlux);
        tag.putDouble("progress", progress); tag.putString("active_recipe", activeRecipe); gas.writeToNBT(tag, "gas");
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag); stacks.clear(); ContainerHelper.loadAllItems(tag, stacks);
        heat = Math.max(0, Math.min(MAX_HEAT * 2, tag.getInt("heat"))); waterCells = Math.max(0, Math.min(14, tag.getInt("water")));
        rodLevel = unit(tag.getDouble("rod_level")); targetLevel = unit(tag.getDouble("target_level"));
        totalFlux = Math.max(0, tag.getInt("total_flux")); int[] savedFlux = tag.getIntArray("slot_flux");
        slotFlux = new int[FUEL_SLOTS]; for (int i = 0; i < Math.min(FUEL_SLOTS, savedFlux.length); i++) slotFlux[i] = Math.max(0, Math.min(10000, savedFlux[i]));
        progress = Double.isFinite(tag.getDouble("progress")) ? Math.max(0, tag.getDouble("progress")) : 0;
        activeRecipe = tag.getString("active_recipe"); gas.readFromNBT(tag, "gas"); coolantScanCountdown = 0;
    }
    private static double unit(double value) { return Double.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0; }
    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition.offset(-1, -1, -1), worldPosition.offset(2, 5, 2)); }
}
