package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.handler.rbmk.RBMKDials;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler.RBMKNeutronStream;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler.RBMKType;
import com.hbm_m.inventory.menu.RBMKOutgasserMenu;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.recipe.RBMKIrradiationRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

/** Restores legacy lithium -> tritium and neutron transmutation, not fuel de-poisoning. */
public class RBMKOutgasserBlockEntity extends RBMKColumnBlockEntity implements IRBMKFluxReceiver, IRBMKLoadable, MenuProvider {
    public static final int GAS_CAPACITY = 64_000;
    private boolean capsLive = true;
    private int fluidGeneration, itemGeneration;
    private CompoundTag quarantined;
    // Retain the old key for existing saves, even though this is now a material input.
    public ItemStack rodSlot = ItemStack.EMPTY, outputSlot = ItemStack.EMPTY;
    public double fluxBuffer = 0, progress = 0;
    private String activeRecipe = "";
    public final FluidTank gas = new FluidTank(ModFluids.TRITIUM.getSource(), GAS_CAPACITY);
    public final RBMKInventory inventory = new RBMKInventory(2, i -> quarantined == null ? (i == 0 ? rodSlot : outputSlot) : ItemStack.EMPTY,
            (i, s) -> { if (quarantined == null) { if (i == 0) rodSlot = s; else outputSlot = s; } },
            (i, s) -> quarantined == null && i == 0 && recipeFor(s) != null, this::setChanged);
    private LazyOptional<IItemHandler> items = makeItemView();
    private LazyOptional<IFluidHandler> fluids = makeFluidView();

    public RBMKOutgasserBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.RBMK_OUTGASSER_BE.get(), pos, state); }
    public RBMKIrradiationRecipe recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        return com.hbm_m.recipe.index.ModRecipeIndex.of(level.getRecipeManager()).getAll(RBMKIrradiationRecipe.Type.INSTANCE)
                .stream().filter(r -> r.input().test(stack)).findFirst().orElse(null);
    }
    public boolean canProcess() {
        if (!live() || quarantined != null || !validWorkState()) return false;
        RBMKIrradiationRecipe recipe = recipeFor(rodSlot);
        if (recipe == null) return false;
        ItemStack result = recipe.output();
        if (!result.isEmpty() && !outputSlot.isEmpty() && (!ItemStack.isSameItemSameTags(outputSlot, result)
                || outputSlot.getCount() + result.getCount() > outputSlot.getMaxStackSize())) return false;
        return recipe.fluid().isEmpty() || ((gas.getFill() == 0 || gas.getTankType() == recipe.fluid().getFluid())
                && gas.getFill() + recipe.fluid().getAmount() <= gas.getMaxFill());
    }
    public static void tick(Level level, BlockPos pos, BlockState state, RBMKOutgasserBlockEntity be) {
        if (level.isClientSide || !be.live() || be.quarantined != null || !be.validWorkState()) return;
        baseTick(level, pos, state, be);
        RBMKIrradiationRecipe recipe = be.recipeFor(be.rodSlot);
        String id = recipe == null ? "" : recipe.id().toString();
        if (!id.equals(be.activeRecipe)) { be.progress = 0; be.activeRecipe = id; be.setChanged(); }
        if (be.canProcess()) {
            be.progress += be.fluxBuffer;
            if (be.progress >= recipe.neutronCost()) {
                be.rodSlot.shrink(1);
                if (!recipe.output().isEmpty()) {
                    if (be.outputSlot.isEmpty()) be.outputSlot = recipe.output().copy();
                    else be.outputSlot.grow(recipe.output().getCount());
                }
                if (!recipe.fluid().isEmpty()) {
                    be.gas.setTankType(recipe.fluid().getFluid());
                    be.gas.fillMb(recipe.fluid().getFluid(), recipe.fluid().getAmount());
                }
                be.progress = 0;
            }
            be.setChanged();
        }
        be.fluxBuffer = 0;
    }
    @Override public void receiveFlux(RBMKNeutronStream stream) {
        if (canProcess() && com.hbm_m.handler.rbmk.RBMKNeutronHandler.validFlux(stream.fluxQuantity, stream.fluxRatio)) {
            double received = stream.fluxQuantity * (1 - stream.fluxRatio * 0.8) * RBMKDials.getOutgasserMod(level);
            if (Double.isFinite(received) && received >= 0 && Double.isFinite(fluxBuffer + received)) fluxBuffer += received;
        }
    }
    @Override public boolean canLoad(ItemStack s) { return quarantined == null && rodSlot.isEmpty() && recipeFor(s) != null; }
    @Override public void load(ItemStack s) { if (quarantined == null) { rodSlot = s.copy(); setChanged(); } }
    @Override public boolean canUnload() { return quarantined == null && !outputSlot.isEmpty(); }
    @Override public ItemStack provideNext() { return quarantined == null ? outputSlot : ItemStack.EMPTY; }
    @Override public void unload() { if (quarantined == null) { outputSlot = ItemStack.EMPTY; setChanged(); } }
    @Override public Component getDisplayName() { return Component.translatable("block.hbm_m.rbmk_outgasser"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) { return new RBMKOutgasserMenu(id, inv, this); }
    @Override public RBMKType getRBMKType() { return RBMKType.OUTGASSER; }
    @Override public ColumnType getConsoleType() { return ColumnType.OUTGASSER; }
    public boolean isStateQuarantined() { return quarantined != null; }
    private boolean validWorkState() { return Double.isFinite(progress) && progress >= 0 && Double.isFinite(fluxBuffer) && fluxBuffer >= 0; }
    private boolean live() {
        return capsLive && !isRemoved() && level != null && level.hasChunkAt(worldPosition)
                && level.getBlockEntity(worldPosition) == this;
    }
    private boolean canUseFluids() {
        return live() && quarantined == null && gas.getMaxFill() == GAS_CAPACITY && gas.getPressure() == 0;
    }
    private LazyOptional<IFluidHandler> makeFluidView() {
        int born = fluidGeneration;
        return LazyOptional.of(() -> new RBMKFluidHandler(null, gas, this::setChanged,
                () -> born == fluidGeneration && canUseFluids(), () -> level != null && !level.isClientSide));
    }
    private LazyOptional<IItemHandler> makeItemView() {
        int born = itemGeneration;
        return LazyOptional.of(() -> new InvWrapper(inventory) {
            private boolean valid() { return born == itemGeneration && live() && quarantined == null; }
            private boolean slot(int slot) { return slot >= 0 && slot < 2; }
            @Override public ItemStack getStackInSlot(int slot) { return valid() && slot(slot) ? super.getStackInSlot(slot).copy() : ItemStack.EMPTY; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return valid() && slot(slot) && super.isItemValid(slot, stack); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return valid() && slot(slot) && (simulate || !level.isClientSide) ? super.insertItem(slot, stack, simulate) : stack;
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return valid() && slot(slot) && (simulate || !level.isClientSide) ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
            @Override public void setStackInSlot(int slot, ItemStack stack) {
                if (valid() && slot(slot) && !level.isClientSide) super.setStackInSlot(slot, stack);
            }
        });
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) return canUseFluids() ? fluids.cast() : LazyOptional.empty();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return live() && quarantined == null ? items.cast() : LazyOptional.empty();
        return super.getMachineCapability(cap, side);
    }
    @Override public void invalidateCaps() { capsLive = false; fluidGeneration++; itemGeneration++; items.invalidate(); fluids.invalidate(); super.invalidateCaps(); }
    @Override public void reviveCaps() {
        super.reviveCaps();
        capsLive = true; fluidGeneration++; itemGeneration++;
        items = makeItemView(); fluids = makeFluidView();
    }
    @Override public void onChunkUnloaded() { invalidateCaps(); super.onChunkUnloaded(); }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (quarantined != null) { tag.merge(quarantined.copy()); return; }
        tag.putInt("rbmkOutgasserVersion", 1);
        tag.put("rodSlot", safeItemSave(rodSlot)); tag.put("outputSlot", safeItemSave(outputSlot));
        gas.writeToNBT(tag, "gas"); tag.putDouble("progress", progress); tag.putDouble("fluxBuffer", fluxBuffer);
        tag.putString("activeRecipe", activeRecipe);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        fluidGeneration++; fluids.invalidate(); fluids = makeFluidView();
        boolean wasQuarantined = quarantined != null;
        boolean valid = (!tag.contains("rbmkOutgasserVersion") || tag.contains("rbmkOutgasserVersion", Tag.TAG_INT) && tag.getInt("rbmkOutgasserVersion") == 1)
                && (!tag.contains("heat") || tag.contains("heat", Tag.TAG_DOUBLE)) && Double.isFinite(heat) && heat >= 0
                && (!tag.contains("progress") || tag.contains("progress", Tag.TAG_DOUBLE)) && Double.isFinite(tag.getDouble("progress")) && tag.getDouble("progress") >= 0
                && (!tag.contains("fluxBuffer") || tag.contains("fluxBuffer", Tag.TAG_DOUBLE)) && Double.isFinite(tag.getDouble("fluxBuffer")) && tag.getDouble("fluxBuffer") >= 0
                && RBMKFluidHandler.validSavedTank(tag, "gas", GAS_CAPACITY, null);
        quarantined = valid ? null : tag.copy();
        if (!valid || wasQuarantined) { itemGeneration++; items.invalidate(); items = makeItemView(); }
        if (!valid) {
            gas.setFill(0); heat = 20; progress = fluxBuffer = 0;
            if (level != null) com.hbm_m.handler.rbmk.NeutronNodeWorld.removeNode(level, worldPosition);
            return;
        }
        rodSlot = ItemStack.of(tag.getCompound("rodSlot")); outputSlot = ItemStack.of(tag.getCompound("outputSlot"));
        RBMKFluidHandler.restoreTank(gas, tag, "gas", GAS_CAPACITY, ModFluids.TRITIUM.getSource());
        heat = Math.max(20, heat); progress = Math.max(0, tag.getDouble("progress"));
        fluxBuffer = Math.max(0, tag.getDouble("fluxBuffer")); activeRecipe = tag.getString("activeRecipe");
    }
}
