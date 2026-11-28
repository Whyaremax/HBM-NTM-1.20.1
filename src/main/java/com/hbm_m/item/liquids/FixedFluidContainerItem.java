package com.hbm_m.item.liquids;

import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A legacy fixed 1,000 mB shell. Transfers change item identity, not NBT or count. */
public final class FixedFluidContainerItem extends Item {
    public static final int VOLUME = 1_000;

    public enum Family {
        CELL, ACCELERATOR, MERCURY_BOTTLE;

        private Item empty() {
            return switch (this) {
                case CELL -> ModItems.CELL_EMPTY.get();
                case ACCELERATOR -> ModItems.PARTICLE_EMPTY.get();
                case MERCURY_BOTTLE -> Items.GLASS_BOTTLE;
            };
        }

        private @Nullable Item filled(Fluid fluid) {
            if (this == MERCURY_BOTTLE) return fluid == ModFluids.MERCURY.getSource() ? ModItems.BOTTLE_MERCURY.get() : null;
            if (this == CELL) {
                if (fluid == ModFluids.ASCHRAB.getSource()) return ModItems.CELL_ANTI_SCHRABIDIUM.get();
                return null;
            }
            if (fluid == ModFluids.HYDROGEN.getSource()) return ModItems.PARTICLE_HYDROGEN.get();
            if (fluid == ModFluids.AMAT.getSource()) return ModItems.PARTICLE_AMAT.get();
            if (fluid == ModFluids.ASCHRAB.getSource()) return ModItems.PARTICLE_ASCHRAB.get();
            return null;
        }
    }

    private final Family family;
    @Nullable private final Supplier<Fluid> fluid;

    public FixedFluidContainerItem(Family family, @Nullable Supplier<Fluid> fluid) {
        super(new Properties());
        this.family = family;
        this.fluid = fluid;
    }

    @Override public boolean hasCraftingRemainingItem(ItemStack stack) { return fluid != null; }
    @Override public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return fluid == null ? ItemStack.EMPTY : new ItemStack(family.empty());
    }

    @Override public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag tag) {
        return new ICapabilityProvider() {
            private final LazyOptional<IFluidHandlerItem> capability = LazyOptional.of(() -> new Transfer(stack));

            @Override public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction direction) {
                return cap == ForgeCapabilities.FLUID_HANDLER_ITEM ? capability.cast() : LazyOptional.empty();
            }
        };
    }

    private final class Transfer implements IFluidHandlerItem {
        private final ItemStack original;
        private ItemStack result;
        @Nullable private Fluid contents;

        private Transfer(ItemStack stack) {
            original = result = stack;
            contents = fluid == null ? null : fluid.get();
        }

        @Override public ItemStack getContainer() { return result; }
        @Override public int getTanks() { return 1; }
        @Override public int getTankCapacity(int tank) { return tank == 0 ? VOLUME : 0; }
        @Override public FluidStack getFluidInTank(int tank) {
            return tank == 0 && contents != null ? new FluidStack(contents, VOLUME) : FluidStack.EMPTY;
        }
        @Override public boolean isFluidValid(int tank, FluidStack input) {
            return tank == 0 && !input.isEmpty() && !input.hasTag() && family.filled(input.getFluid()) != null;
        }

        @Override public int fill(FluidStack input, FluidAction action) {
            if (original.getCount() != 1 || contents != null || input.getAmount() < VOLUME || !isFluidValid(0, input))
                return 0;
            if (action.execute()) {
                result = new ItemStack(family.filled(input.getFluid()));
                contents = input.getFluid();
            }
            return VOLUME;
        }

        @Override public FluidStack drain(FluidStack request, FluidAction action) {
            return request.isEmpty() || request.hasTag() || request.getFluid() != contents
                    ? FluidStack.EMPTY : drain(request.getAmount(), action);
        }

        @Override public FluidStack drain(int amount, FluidAction action) {
            if (original.getCount() != 1 || contents == null || amount < VOLUME) return FluidStack.EMPTY;
            FluidStack debit = new FluidStack(contents, VOLUME);
            if (action.execute()) {
                result = new ItemStack(family.empty());
                contents = null;
            }
            return debit;
        }
    }
}
