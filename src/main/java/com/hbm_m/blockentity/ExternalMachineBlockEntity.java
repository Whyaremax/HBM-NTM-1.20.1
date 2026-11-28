package com.hbm_m.blockentity;

import com.hbm_m.advancement.IndustryAdvancements;
import com.hbm_m.lib.RefStrings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

//? if forge {
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.NotNull;
//?}

/** Observes real transfers at the physical machine face while leaving its native HBM API intact. */
public abstract class ExternalMachineBlockEntity extends BlockEntity {
    protected ExternalMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static boolean isExternal(BlockEntity entity) {
        return !RefStrings.MODID.equals(BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock()).getNamespace());
    }

    private @Nullable BlockEntity externalPeer(Direction side) {
        if (!(level instanceof ServerLevel server) || isRemoved()) return null;
        BlockPos neighbor = worldPosition.relative(side);
        if (!server.hasChunkAt(neighbor)) return null;
        var peer = server.getBlockEntity(neighbor);
        return peer != null && isExternal(peer) ? peer : null;
    }

    //? if forge {
    private record Port(Capability<?> capability, Direction side) {}
    private record View(LazyOptional<?> original, LazyOptional<?> observed) {}
    private Map<Port, View> externalViews;

    protected <T> LazyOptional<T> getMachineCapability(Capability<T> cap, @Nullable Direction side) {
        return super.getCapability(cap, side);
    }

    /** Delegated ports observe transfers at the outside face, once. */
    public static <T> LazyOptional<T> machineCapability(BlockEntity machine, Capability<T> cap, @Nullable Direction side) {
        if (machine instanceof ExternalMachineBlockEntity tracked) return tracked.getMachineCapability(cap, side);
        return machine.getCapability(cap, side);
    }

    @Override
    public final @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        var original = getMachineCapability(cap, side);
        if (side == null || !(cap == ForgeCapabilities.ENERGY || cap == ForgeCapabilities.FLUID_HANDLER
                || cap == ForgeCapabilities.ITEM_HANDLER) || externalPeer(side) == null || !original.isPresent()) return original;
        if (externalViews == null) externalViews = new HashMap<>();
        var port = new Port(cap, side);
        var previous = externalViews.get(port);
        if (previous != null && previous.original() == original) return previous.observed().cast();

        Runnable transferred = () -> externalTransfer(side);
        LazyOptional<?> observed;
        if (cap == ForgeCapabilities.ENERGY) {
            LazyOptional<IEnergyStorage> energy = original.cast();
            observed = LazyOptional.of(() -> new ObservedEnergy(energy.orElseThrow(IllegalStateException::new), transferred));
        } else if (cap == ForgeCapabilities.FLUID_HANDLER) {
            LazyOptional<IFluidHandler> fluids = original.cast();
            observed = LazyOptional.of(() -> new ObservedFluid(fluids.orElseThrow(IllegalStateException::new), transferred));
        } else {
            LazyOptional<IItemHandler> items = original.cast();
            observed = LazyOptional.of(() -> observeItems(items.orElseThrow(IllegalStateException::new), transferred));
        }
        var view = new View(original, observed);
        externalViews.put(port, view);
        original.addListener(invalidated -> {
            externalViews.remove(port, view);
            observed.invalidate();
        });
        return observed.cast();
    }

    protected final void externalTransfer(Direction side) {
        var peer = externalPeer(side);
        if (peer != null) IndustryAdvancements.externalTransfer(this, peer);
    }

    private record ObservedEnergy(IEnergyStorage delegate, Runnable transferred) implements IEnergyStorage {
        @Override public int receiveEnergy(int amount, boolean simulate) {
            int accepted = delegate.receiveEnergy(amount, simulate);
            if (!simulate && accepted > 0) transferred.run();
            return accepted;
        }
        @Override public int extractEnergy(int amount, boolean simulate) {
            int extracted = delegate.extractEnergy(amount, simulate);
            if (!simulate && extracted > 0) transferred.run();
            return extracted;
        }
        @Override public int getEnergyStored() { return delegate.getEnergyStored(); }
        @Override public int getMaxEnergyStored() { return delegate.getMaxEnergyStored(); }
        @Override public boolean canExtract() { return delegate.canExtract(); }
        @Override public boolean canReceive() { return delegate.canReceive(); }
    }

    private record ObservedFluid(IFluidHandler delegate, Runnable transferred) implements IFluidHandler {
        @Override public int getTanks() { return delegate.getTanks(); }
        @Override public @NotNull FluidStack getFluidInTank(int tank) { return delegate.getFluidInTank(tank); }
        @Override public int getTankCapacity(int tank) { return delegate.getTankCapacity(tank); }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) { return delegate.isFluidValid(tank, stack); }
        @Override public int fill(FluidStack stack, FluidAction action) {
            int filled = delegate.fill(stack, action);
            if (action.execute() && filled > 0) transferred.run();
            return filled;
        }
        @Override public @NotNull FluidStack drain(FluidStack stack, FluidAction action) {
            var drained = delegate.drain(stack, action);
            if (action.execute() && !drained.isEmpty()) transferred.run();
            return drained;
        }
        @Override public @NotNull FluidStack drain(int amount, FluidAction action) {
            var drained = delegate.drain(amount, action);
            if (action.execute() && !drained.isEmpty()) transferred.run();
            return drained;
        }
    }

    private static IItemHandler observeItems(IItemHandler delegate, Runnable transferred) {
        if (delegate instanceof IItemHandlerModifiable modifiable) return new ObservedModifiableItems(modifiable, transferred);
        return new ObservedItems(delegate, transferred);
    }

    private static class ObservedItems implements IItemHandler {
        private final IItemHandler delegate;
        private final Runnable transferred;

        ObservedItems(IItemHandler delegate, Runnable transferred) {
            this.delegate = delegate;
            this.transferred = transferred;
        }

        @Override public int getSlots() { return delegate.getSlots(); }
        @Override public @NotNull ItemStack getStackInSlot(int slot) { return delegate.getStackInSlot(slot); }
        @Override public int getSlotLimit(int slot) { return delegate.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) { return delegate.isItemValid(slot, stack); }
        @Override public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            int before = stack.getCount();
            var remainder = delegate.insertItem(slot, stack, simulate);
            if (!simulate && remainder.getCount() < before) transferred.run();
            return remainder;
        }
        @Override public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            var extracted = delegate.extractItem(slot, amount, simulate);
            if (!simulate && !extracted.isEmpty()) transferred.run();
            return extracted;
        }
    }

    private static final class ObservedModifiableItems extends ObservedItems implements IItemHandlerModifiable {
        private final IItemHandlerModifiable delegate;

        ObservedModifiableItems(IItemHandlerModifiable delegate, Runnable transferred) {
            super(delegate, transferred);
            this.delegate = delegate;
        }

        @Override public void setStackInSlot(int slot, @NotNull ItemStack stack) { delegate.setStackInSlot(slot, stack); }
    }
    //?}
}
