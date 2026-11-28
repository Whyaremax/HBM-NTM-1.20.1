package com.hbm_m.blockentity.machines;

import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Generation-guarded ordinary Forge water-input/steam-output port. */
public final class SolarBoilerFluidHandler implements IFluidHandler {
    private final MachineSolarBoilerBlockEntity owner;
    private final int generation;
    public SolarBoilerFluidHandler(MachineSolarBoilerBlockEntity owner){this(owner,owner.getFluidGeneration());}
    public SolarBoilerFluidHandler(MachineSolarBoilerBlockEntity owner,int generation){this.owner=owner;this.generation=generation;}
    private boolean live(){return owner.isPortLive(generation);}
    @Override public int getTanks(){return 2;}
    @Override public FluidStack getFluidInTank(int index){
        var tank=owner.getTank(index);
        return live()&&tank!=null&&!tank.isEmpty()?new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(tank.getStoredFluid()),tank.getFill()):FluidStack.EMPTY;
    }
    @Override public int getTankCapacity(int index){var tank=owner.getTank(index);return tank==null?0:tank.getMaxFill();}
    @Override public boolean isFluidValid(int index,FluidStack stack){return live()&&index==0&&!stack.isEmpty()&&VanillaFluidEquivalence.sameSubstance(stack.getFluid(),Fluids.WATER);}
    @Override public int fill(FluidStack stack,FluidAction action){
        if(!isFluidValid(0,stack))return 0;
        var tank=owner.getTank(0);if(!IFluidStandardReceiverMK2.receiverTankMatches(tank,stack.getFluid(),0))return 0;
        int amount=Math.min(stack.getAmount(),Math.max(0,tank.getMaxFill()-tank.getFill()));
        return action.execute()?tank.fillMb(stack.getFluid(),amount):amount;
    }
    @Override public FluidStack drain(FluidStack stack,FluidAction action){
        var tank=owner.getTank(1);
        return stack.isEmpty()||tank.isEmpty()||!VanillaFluidEquivalence.sameSubstance(stack.getFluid(),tank.getStoredFluid())?FluidStack.EMPTY:drain(stack.getAmount(),action);
    }
    @Override public FluidStack drain(int amount,FluidAction action){
        var tank=owner.getTank(1);if(!live()||amount<=0||tank.isEmpty()||tank.getPressure()!=0)return FluidStack.EMPTY;
        Fluid fluid=VanillaFluidEquivalence.forVanillaContainerFill(tank.getStoredFluid());
        int taken=Math.min(amount,tank.getFill());
        if(action.execute())tank.drainMb(taken);
        return new FluidStack(fluid,taken);
    }
}
