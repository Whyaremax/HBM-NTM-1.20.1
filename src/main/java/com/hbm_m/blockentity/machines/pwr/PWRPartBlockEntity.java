package com.hbm_m.blockentity.machines.pwr;

import com.hbm_m.blockentity.ExternalMachineBlockEntity;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.block.machines.pwr.PWRPartBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

/** Passive ownership record. Only the controller simulates or polls networks. */
public final class PWRPartBlockEntity extends ExternalMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    private BlockPos controllerPos;
    private boolean capsActive = true;
    private int capabilityGeneration;
    private LazyOptional<IFluidHandler> fluids = LazyOptional.of(PortFluidHandler::new);
    private LazyOptional<IItemHandler> items = LazyOptional.of(PortItems::new);
    public PWRPartBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.PWR_PART_BE.get(), pos, state); }
    public BlockPos getControllerPos() { return controllerPos; }
    public void setControllerPos(BlockPos pos) {
        BlockPos next = pos == null ? null : pos.immutable();
        if (java.util.Objects.equals(controllerPos, next)) return;
        // A view captured for one vessel must never silently retarget another.
        invalidateCaps(); controllerPos = next; reviveCaps(); setChanged();
    }
    public PWRControllerBlockEntity getOwner() {
        if (!capsActive || isRemoved() || level == null || controllerPos == null
                || !level.hasChunkAt(worldPosition) || level.getBlockEntity(worldPosition) != this
                || !level.hasChunkAt(controllerPos)) return null;
        if (level.getBlockEntity(controllerPos) instanceof PWRControllerBlockEntity controller
                && !controller.isRemoved() && controller.containsPart(worldPosition)) return controller;
        return null;
    }
    public PWRControllerBlockEntity getController() { var owner = getOwner(); return owner != null && owner.isOperational() ? owner : null; }
    private PWRControllerBlockEntity port() {
        if (!(getBlockState().getBlock() instanceof PWRPartBlock block) || block.kind() != PWRPartBlock.Kind.PORT) return null;
        return getController();
    }
    public void onBroken() { var owner = getOwner(); if (owner != null) owner.invalidateStructure("Vessel component removed at " + worldPosition.toShortString()); }
    @Override public boolean canConnect(Fluid fluid, Direction side) { return port() != null && port().acceptsNetworkFluid(fluid); }
    @Override public boolean isLoaded() { return port() != null; }
    /** Every physical port is an alias of the vessel's one finite coolant store. */
    @Override public Object fluidStorageIdentity() { var owner = getOwner(); return owner == null ? this : owner; }
    @Override public FluidTank[] getAllTanks() { var p = port(); return p == null ? new FluidTank[0] : p.getTanks(); }
    @Override public FluidTank[] getReceivingTanks() { var p = port(); return p == null ? new FluidTank[0] : new FluidTank[]{p.getTanks()[0]}; }
    @Override public FluidTank[] getSendingTanks() {
        var p = port(); return p == null ? new FluidTank[0] : p.getDrainableTanks();
    }
    @Override public long transferFluid(Fluid fluid, int pressure, long amount) {
        long leftover = IFluidStandardTransceiverMK2.super.transferFluid(fluid, pressure, amount);
        if (leftover != amount) { var p = port(); if (p != null) p.inventoryChanged(); }
        return leftover;
    }
    @Override public void useUpFluid(Fluid fluid, int pressure, long amount) {
        IFluidStandardTransceiverMK2.super.useUpFluid(fluid, pressure, amount);
        var p = port(); if (p != null && amount > 0) p.inventoryChanged();
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability, Direction side) {
        if (port() == null) return super.getMachineCapability(capability, side);
        if (capability == ForgeCapabilities.FLUID_HANDLER) return fluids.cast();
        if (capability == ForgeCapabilities.ITEM_HANDLER) return items.cast();
        return super.getMachineCapability(capability, side);
    }
    @Override public void invalidateCaps() { capsActive = false; capabilityGeneration++; super.invalidateCaps(); fluids.invalidate(); items.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); capsActive = true; capabilityGeneration++; fluids = LazyOptional.of(PortFluidHandler::new); items = LazyOptional.of(PortItems::new); }
    @Override public void onChunkUnloaded() { invalidateCaps(); super.onChunkUnloaded(); }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); if (controllerPos != null) tag.putLong("pwr_controller", controllerPos.asLong()); }
    @Override public void load(CompoundTag tag) { super.load(tag); setControllerPos(tag.contains("pwr_controller") ? BlockPos.of(tag.getLong("pwr_controller")) : null); }
    @Override public CompoundTag getUpdateTag() {
        var tag = new CompoundTag();
        if (getOwner() != null) tag.putLong("pwr_controller", controllerPos.asLong());
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    private final class PortFluidHandler implements IFluidHandler {
        private final int generation = capabilityGeneration;
        private IFluidHandler delegate() { var p = generation == capabilityGeneration && capsActive ? port() : null; return p == null ? null : p.getFluidHandler(); }
        @Override public int getTanks() { return 2; }
        @Override public FluidStack getFluidInTank(int tank) { var d = delegate(); return d == null ? FluidStack.EMPTY : d.getFluidInTank(tank); }
        @Override public int getTankCapacity(int tank) { var d = delegate(); return d == null ? 0 : d.getTankCapacity(tank); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { var d = delegate(); return d != null && d.isFluidValid(tank, stack); }
        @Override public int fill(FluidStack stack, FluidAction action) { var d = delegate(); return d == null ? 0 : d.fill(stack, action); }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { var d = delegate(); return d == null ? FluidStack.EMPTY : d.drain(stack, action); }
        @Override public FluidStack drain(int amount, FluidAction action) { var d = delegate(); return d == null ? FluidStack.EMPTY : d.drain(amount, action); }
    }
    private final class PortItems implements IItemHandler {
        private final int generation = capabilityGeneration;
        private PWRControllerBlockEntity current() { return generation == capabilityGeneration && capsActive ? port() : null; }
        @Override public int getSlots() { return 3; }
        @Override public ItemStack getStackInSlot(int slot) { var p = current(); return p == null ? ItemStack.EMPTY : p.getItemHandler().getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { var p = current(); return p == null ? stack : p.getItemHandler().insertItem(slot, stack, simulate); }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { var p = current(); return p == null ? ItemStack.EMPTY : p.getItemHandler().extractItem(slot, amount, simulate); }
        @Override public int getSlotLimit(int slot) { var p = current(); return p == null ? 0 : p.getItemHandler().getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { var p = current(); return p != null && p.getItemHandler().isItemValid(slot, stack); }
    }
}
