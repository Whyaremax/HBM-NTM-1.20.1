package com.hbm_m.recipe;

import com.hbm_m.advancement.ReactorPowerCredit;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.fluid.trait.FT_Coolable;
import com.hbm_m.inventory.fluid.trait.FT_Coolable.CoolingType;
import java.util.HashSet;
import java.util.List;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** Trait-driven, whole-operation turbine transactions shared by all three turbine sizes. */
public final class SteamTurbineProcess {
    public record Definition(Fluid input,Fluid output,int inputAmount,int outputAmount,double energyPerOperation){
        public long energyForOperations(long operations){return operations<=0?0:saturatedFloor(operations*energyPerOperation);}
    }
    public record Result(int operations,int inputConsumed,int outputProduced,long energyGenerated){public static final Result NONE=new Result(0,0,0,0);}
    private SteamTurbineProcess(){}
    public static @Nullable Definition resolve(Fluid input,double machineEfficiency){
        if(input==null||input==Fluids.EMPTY||!Double.isFinite(machineEfficiency)||machineEfficiency<=0)return null;
        var trait=FluidType.getTrait(input,FT_Coolable.class);if(trait==null)return null;
        double efficiency=trait.getEfficiency(CoolingType.TURBINE)*machineEfficiency;
        double energy=trait.heatEnergy*efficiency;
        if(!Double.isFinite(efficiency)||efficiency<=0||!Double.isFinite(energy)||energy<=0||energy>=Long.MAX_VALUE||trait.amountReq<=0||trait.amountProduced<=0||trait.coolsTo==null||trait.coolsTo==Fluids.EMPTY)return null;
        return new Definition(input,trait.coolsTo,trait.amountReq,trait.amountProduced,energy);
    }
    public static List<Definition> all(){return java.util.stream.Stream.of(ModFluids.STEAM.getSource(),ModFluids.HOTSTEAM.getSource(),ModFluids.SUPERHOTSTEAM.getSource(),ModFluids.ULTRAHOTSTEAM.getSource()).map(fluid->resolve(fluid,1)).filter(java.util.Objects::nonNull).toList();}
    public static Result process(FluidTank input,FluidTank output,double consumptionFraction,double efficiency,long energyRoom){
        var rule=resolve(input.getTankType(),efficiency);if(rule==null||!Double.isFinite(consumptionFraction)||consumptionFraction<=0)return Result.NONE;
        int budget=(int)Math.min(input.getFill(),Math.ceil(input.getFill()*Math.min(1,consumptionFraction)));
        int operations=budget/rule.inputAmount();
        // Preserve20% bulk throughput, but a finite feed containing a complete
        // operation must not become permanently stranded below that fraction.
        if(input.getFill()>=rule.inputAmount())operations=Math.max(1,operations);
        return process(input,output,operations,efficiency,energyRoom);
    }
    public static Result process(FluidTank input,FluidTank output,int maxOperations,double efficiency,long energyRoom){
        if(input.isEmpty()||maxOperations<=0||energyRoom<=0)return Result.NONE;
        var rule=resolve(input.getStoredFluid(),efficiency);if(rule==null||input.getPressure()!=0||output.getPressure()!=0||!output.isEmpty()&&!VanillaFluidEquivalence.sameSubstance(output.getStoredFluid(),rule.output()))return Result.NONE;
        int operations=Math.min(maxOperations,Math.min(input.getFill()/rule.inputAmount(),Math.max(0,output.getCapacityMb()-output.getFill())/rule.outputAmount()));
        // Whole-operation output and energy budgets; never consume steam and
        // discard its energy merely because the downstream cable is blocked.
        int low=0,high=operations;
        while(low<high){int middle=low+(int)(((long)high-low+1)/2);long value=rule.energyForOperations(middle);if(value!=Long.MAX_VALUE&&value<=energyRoom)low=middle;else high=middle-1;}
        operations=low;long generated=rule.energyForOperations(operations);if(operations<=0||generated<=0)return Result.NONE;
        int consumed=operations*rule.inputAmount(),produced=operations*rule.outputAmount();
        if(output.isEmpty()&&!VanillaFluidEquivalence.sameSubstance(output.getTankType(),rule.output()))output.conform(rule.output());
        int filled=ReactorPowerCredit.fill(input.reactorPowerCredit(), () -> output.fillMb(rule.output(), produced));if(filled!=produced)throw new IllegalStateException("Validated turbine output rejected its complete operation");
        input.drainMb(consumed);return new Result(operations,consumed,produced,generated);
    }
    /** Conservative cascade liability for electric boilers, including whole-operation residuals. */
    public static long recoverableEnergy(Fluid input,int amount,double efficiency){
        if(amount<=0)return 0;if(input==null||input==Fluids.EMPTY||!Double.isFinite(efficiency)||efficiency<=0)return Long.MAX_VALUE;
        var visited=new HashSet<Fluid>();Fluid stage=input;long volume=amount,total=0;
        for(int depth=0;depth<16;depth++){
            if(!visited.add(stage))return Long.MAX_VALUE;
            var trait=FluidType.getTrait(stage,FT_Coolable.class);if(trait==null||trait.getEfficiency(CoolingType.TURBINE)==0)return total;
            var rule=resolve(stage,efficiency);if(rule==null)return Long.MAX_VALUE;
            long operations=volume/rule.inputAmount();if(operations<=0)return total;
            long generated=rule.energyForOperations(operations);if(generated==Long.MAX_VALUE||Long.MAX_VALUE-total<generated)return Long.MAX_VALUE;
            total+=generated;
            try{volume=Math.multiplyExact(operations,(long)rule.outputAmount());}catch(ArithmeticException overflow){return Long.MAX_VALUE;}
            stage=rule.output();
        }
        return Long.MAX_VALUE;
    }
    /** Conservative fungible heat liability: small batches may accumulate before turbine use. */
    public static double recoverableEnergyPerMb(Fluid input,double efficiency){
        if(input==null||input==Fluids.EMPTY||!Double.isFinite(efficiency)||efficiency<=0)return Double.POSITIVE_INFINITY;
        return recoverablePerMb(input,efficiency,new HashSet<>(),0);
    }
    private static double recoverablePerMb(Fluid fluid,double efficiency,HashSet<Fluid> visited,int depth){
        if(depth>=16||!visited.add(fluid))return Double.POSITIVE_INFINITY;
        var trait=FluidType.getTrait(fluid,FT_Coolable.class);if(trait==null||trait.getEfficiency(CoolingType.TURBINE)==0)return 0;
        var rule=resolve(fluid,efficiency);if(rule==null)return Double.POSITIVE_INFINITY;
        double downstream=recoverablePerMb(rule.output(),efficiency,visited,depth+1);
        double value=rule.energyPerOperation()/rule.inputAmount()+((double)rule.outputAmount()/rule.inputAmount())*downstream;
        return Double.isFinite(value)&&value>=0?value:Double.POSITIVE_INFINITY;
    }
    public static long saturatedFloor(double value){return !Double.isFinite(value)||value>=Long.MAX_VALUE?Long.MAX_VALUE:value<=0?0:(long)Math.floor(value);}
}
