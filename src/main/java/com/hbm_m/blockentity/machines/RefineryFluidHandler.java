package com.hbm_m.blockentity.machines;

//? if forge {
import org.jetbrains.annotations.NotNull;

import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.inventory.fluid.tank.FluidTank;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * Forge fluid capability bridge for Refinery.
 * Tank 0 = input, tanks 1..4 = outputs.
 */
public class RefineryFluidHandler implements IFluidHandler {

    private final MachineRefineryBlockEntity blockEntity;
    private final long generation;

    public RefineryFluidHandler(MachineRefineryBlockEntity blockEntity,long generation) {
        this.blockEntity = blockEntity;
        this.generation=generation;
    }
    private boolean live(){return blockEntity.isCapabilityViewLive(generation);}

    @Override
    public int getTanks() {
        return 5;
    }

    @Override
    public @NotNull FluidStack getFluidInTank(int tank) {
        if(!live()||tank<0||tank>=5)return FluidStack.EMPTY;
        FluidTank target = blockEntity.getTank(tank);
        if (target == null || target.getFill() <= 0) {
            return FluidStack.EMPTY;
        }
        return new FluidStack(target.getStoredFluid(), target.getFill());
    }

    @Override
    public int getTankCapacity(int tank) {
        return live()&&tank>=0&&tank<5?blockEntity.getTank(tank).getMaxFill():0;
    }

    @Override
    public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
        if (!live()||stack.isEmpty()||stack.hasTag()) return false;
        if (tank != MachineRefineryBlockEntity.TANK_INPUT) return false;
        return blockEntity.getTank(tank).getPressure()==0&&blockEntity.canAcceptInputFluid(stack.getFluid());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (!live()||resource.isEmpty()||resource.hasTag() || !blockEntity.canAcceptInputFluid(resource.getFluid())) {
            return 0;
        }

        FluidTank input = blockEntity.getTank(MachineRefineryBlockEntity.TANK_INPUT);
        if(input.getPressure()!=0||!input.isEmpty()&&!VanillaFluidEquivalence.sameSubstance(input.getStoredFluid(),resource.getFluid()))return 0;
        int maxInsert = Math.min(resource.getAmount(), input.getMaxFill() - input.getFill());
        if (maxInsert <= 0) return 0;

        if (action == FluidAction.SIMULATE) {
            return maxInsert;
        }

        return input.fillMb(resource.getFluid(), maxInsert);
    }

    @Override
    public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
        if (!live()||resource.isEmpty()||resource.hasTag()) return FluidStack.EMPTY;

        for (int tankIndex = 1; tankIndex <= 4; tankIndex++) {
            FluidTank out = blockEntity.getTank(tankIndex);
            if(out.getPressure()!=0)continue;
            if (out.getFill() <= 0) continue;
            if (!VanillaFluidEquivalence.sameSubstance(out.getTankType(), resource.getFluid())) continue;

            int planned = Math.min(resource.getAmount(), out.getFill());
            if (planned <= 0) return FluidStack.EMPTY;

            int drained = action == FluidAction.EXECUTE ? out.drainMb(planned) : planned;
            return drained > 0 ? new FluidStack(out.getTankType(), drained) : FluidStack.EMPTY;
        }

        return FluidStack.EMPTY;
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
        if (!live()||maxDrain <= 0) return FluidStack.EMPTY;

        for (int tankIndex = 1; tankIndex <= 4; tankIndex++) {
            FluidTank out = blockEntity.getTank(tankIndex);
            if(out.getPressure()!=0)continue;
            if (out.getFill() <= 0) continue;

            int planned = Math.min(maxDrain, out.getFill());
            int drained = action == FluidAction.EXECUTE ? out.drainMb(planned) : planned;
            if (drained > 0) {
                return new FluidStack(out.getTankType(), drained);
            }
        }

        return FluidStack.EMPTY;
    }
}
//?}
