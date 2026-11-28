package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.fluid.ModFluids;
import java.util.function.BooleanSupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** One optional fixed-substance input and one extract-only output. */
public class RBMKFluidHandler implements IFluidHandler {
    private final FluidTank input, output;
    private final Runnable changed;
    private final BooleanSupplier readable, executable;

    public RBMKFluidHandler(FluidTank input, FluidTank output, Runnable changed) {
        this(input, output, changed, () -> true, () -> true);
    }

    /** Guards are evaluated on every operation, including retained references after capability invalidation. */
    public RBMKFluidHandler(FluidTank input, FluidTank output, Runnable changed,
                            BooleanSupplier readable, BooleanSupplier executable) {
        this.input = input;
        this.output = output;
        this.changed = changed;
        this.readable = readable;
        this.executable = executable;
    }
    private boolean usable() { return readable.getAsBoolean() && output.getPressure() == 0 && (input == null || input.getPressure() == 0); }
    private FluidTank tank(int i) { return input == null ? (i == 0 ? output : null) : (i == 0 ? input : i == 1 ? output : null); }
    @Override public int getTanks() { return input == null ? 1 : 2; }
    @Override public FluidStack getFluidInTank(int i) {
        FluidTank tank = tank(i);
        return !usable() || tank == null || tank.getFill() <= 0 ? FluidStack.EMPTY : new FluidStack(tank.getTankType(), tank.getFill());
    }
    @Override public int getTankCapacity(int i) { return tank(i) == null ? 0 : tank(i).getMaxFill(); }
    @Override public boolean isFluidValid(int i, FluidStack stack) {
        return usable() && input != null && i == 0 && !stack.isEmpty() && !stack.hasTag()
                && VanillaFluidEquivalence.sameSubstance(stack.getFluid(), input.getTankType());
    }
    @Override public int fill(FluidStack stack, FluidAction action) {
        if (stack.isEmpty() || !isFluidValid(0, stack) || action.execute() && !executable.getAsBoolean()) return 0;
        int amount = Math.max(0, Math.min(stack.getAmount(), input.getMaxFill() - input.getFill()));
        if (amount > 0 && action.execute()) { amount = input.fillMb(input.getTankType(), amount); changed.run(); }
        return amount;
    }
    @Override public FluidStack drain(FluidStack stack, FluidAction action) {
        if (stack.isEmpty() || stack.hasTag() || !VanillaFluidEquivalence.sameSubstance(stack.getFluid(), output.getTankType())) return FluidStack.EMPTY;
        return drain(stack.getAmount(), action);
    }
    @Override public FluidStack drain(int max, FluidAction action) {
        if (!usable() || action.execute() && !executable.getAsBoolean()) return FluidStack.EMPTY;
        int amount = Math.min(Math.max(0, max), output.getFill());
        if (amount == 0) return FluidStack.EMPTY;
        FluidStack result = new FluidStack(output.getTankType(), amount);
        if (action.execute()) { output.setFill(output.getFill() - amount); changed.run(); }
        return result;
    }

    /** Validate before touching FluidTank: its general legacy reader trusts saved capacity/type/pressure. */
    static boolean validSavedTank(CompoundTag tag, String prefix, int capacity, Fluid expected) {
        if (!tag.contains(prefix + "_amount"))
            return !tag.contains(prefix + "_max") && !tag.contains(prefix + "_type") && !tag.contains(prefix + "_p");
        if (!tag.contains(prefix + "_amount", Tag.TAG_INT) || !tag.contains(prefix + "_max", Tag.TAG_INT)
                || !tag.contains(prefix + "_type", Tag.TAG_STRING) || !tag.contains(prefix + "_p", Tag.TAG_SHORT)) return false;
        int amount = tag.getInt(prefix + "_amount");
        if (amount < 0 || amount > capacity || tag.getInt(prefix + "_max") != capacity || tag.getShort(prefix + "_p") != 0) return false;
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(prefix + "_type"));
        if (id == null || !BuiltInRegistries.FLUID.containsKey(id)) return false;
        Fluid fluid = BuiltInRegistries.FLUID.get(id);
        if (fluid == Fluids.EMPTY || fluid == ModFluids.NONE.getSource()) return amount == 0;
        return expected == null || VanillaFluidEquivalence.sameSubstance(fluid, expected);
    }

    static void restoreTank(FluidTank tank, CompoundTag tag, String prefix, int capacity, Fluid fallback) {
        tank.setFill(0); tank.changeTankSize(capacity); tank.withPressure(0);
        Fluid fluid = fallback;
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(prefix + "_type"));
        if (id != null && BuiltInRegistries.FLUID.containsKey(id)) {
            Fluid saved = BuiltInRegistries.FLUID.get(id);
            if (saved != Fluids.EMPTY && saved != ModFluids.NONE.getSource()) fluid = VanillaFluidEquivalence.forVanillaContainerFill(saved);
        }
        tank.setTankType(fluid);
        tank.fillMb(fluid, tag.getInt(prefix + "_amount"));
    }
}
