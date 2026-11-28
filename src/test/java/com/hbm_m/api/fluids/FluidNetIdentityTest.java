package com.hbm_m.api.fluids;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import net.minecraft.world.level.material.Fluid;
import org.junit.jupiter.api.Test;

/** Real allocator, independent of registries/worlds. Aliases share the actual mutable underlying store. */
final class FluidNetIdentityTest {
    private static final class Store {
        final long capacity;final boolean oneBuffer;
        final long[] output=new long[6],input=new long[6],used=new long[6];
        Store(long amount,long capacity){this(amount,capacity,false);}
        Store(long amount,long capacity,boolean oneBuffer){output[0]=amount;this.capacity=capacity;this.oneBuffer=oneBuffer;}
        long demand(int p){return capacity-(oneBuffer?output[p]:input[p]);}
    }
    private static final class View implements IFluidProviderMK2,IFluidReceiverMK2 {
        final Store backing;long providerSpeed=1000000000,receiverSpeed=1000000000,commitLimit=Long.MAX_VALUE;ConnectionPriority priority=ConnectionPriority.NORMAL;
        View(Store backing){this.backing=backing;}
        @Override public Object fluidStorageIdentity(){return backing;}
        @Override public FluidTank[] getAllTanks(){return new FluidTank[0];}
        @Override public boolean isLoaded(){return true;}
        @Override public long getFluidAvailable(Fluid fluid,int p){return backing.output[p];}
        @Override public long getProviderSpeed(Fluid fluid,int p){return providerSpeed;}
        @Override public long getReceiverSpeed(Fluid fluid,int p){return receiverSpeed;}
        @Override public long getDemand(Fluid fluid,int p){return backing.demand(p);}
        @Override public ConnectionPriority getFluidPriority(){return priority;}
        @Override public void useUpFluid(Fluid fluid,int p,long amount){if(amount<0||amount>backing.output[p])throw new AssertionError("Allocator debited more than actual source stock");backing.output[p]-=amount;backing.used[p]+=amount;}
        @Override public long transferFluid(Fluid fluid,int p,long amount){long accepted=Math.max(0,Math.min(commitLimit,Math.min(amount,backing.demand(p))));if(backing.oneBuffer)backing.output[p]+=accepted;else backing.input[p]+=accepted;return amount-accepted;}
    }
    private static FluidNet net(){return new FluidNet(null);}
    @Test void oneMachineNeverPumpsItsOutputIntoItsOwnInput(){
        var storage=new Store(24000,24000);var endpoint=new View(storage);var net=net();
        try{net.addProvider(endpoint);net.addReceiver(endpoint);net.update();assertEquals(24000,storage.output[0]);assertEquals(0,storage.input[0]);assertEquals(0,net.fluidTracker);}finally{net.destroy();}
    }
    @Test void distinctViewsOfTheSameMachineCannotEvadeSelfExclusion(){
        var storage=new Store(1000,2000);var net=net();
        try{net.addProvider(new View(storage));net.addReceiver(new View(storage));net.update();assertEquals(1000,storage.output[0]);assertEquals(0,storage.input[0]);assertEquals(0,net.fluidTracker);}finally{net.destroy();}
    }
    @Test void twoDistinctDualTransceiversStillExchangeAllTheirGenuineOutput(){
        var a=new Store(700,2000);var b=new Store(1100,2000);var av=new View(a);var bv=new View(b);var net=net();
        try{net.addProvider(av);net.addReceiver(av);net.addProvider(bv);net.addReceiver(bv);net.update();assertEquals(0,a.output[0]);assertEquals(0,b.output[0]);assertEquals(1100,a.input[0]);assertEquals(700,b.input[0]);assertEquals(1800,net.fluidTracker);}finally{net.destroy();}
    }
    @Test void duplicateProviderAliasesNeverAdvertiseOneHundredAsTwoHundredToAnotherMachine(){
        var a=new Store(100,1000);var b=new Store(0,1000);var net=net();
        try{net.addProvider(new View(a));net.addProvider(new View(a));net.addReceiver(new View(b));net.update();assertEquals(0,a.output[0]);assertEquals(100,a.used[0]);assertEquals(100,b.input[0]);assertEquals(100,net.fluidTracker);}finally{net.destroy();}
    }
    @Test void duplicateReceiverAliasesShareOneActualRateBudget(){
        var a=new Store(500,1000);var b=new Store(0,1000);var first=new View(b);var second=new View(b);first.receiverSpeed=second.receiverSpeed=100;var net=net();
        try{net.addProvider(new View(a));net.addReceiver(first);net.addReceiver(second);net.update();assertEquals(400,a.output[0]);assertEquals(100,b.input[0]);assertEquals(100,net.fluidTracker);}finally{net.destroy();}
    }
    @Test void aliasesCannotReExportNewlyReceivedLiquidBeyondTheirSharedInitialStock(){
        var a=new Store(100,400,true);var b=new Store(100,400,true);var first=new View(a);var second=new View(a);var other=new View(b);var net=net();
        try{net.addProvider(first);net.addProvider(second);net.addReceiver(first);net.addProvider(other);net.addReceiver(other);net.update();assertEquals(100,a.output[0]);assertEquals(100,b.output[0]);assertEquals(100,a.used[0]);assertEquals(100,b.used[0]);assertEquals(200,net.fluidTracker);}finally{net.destroy();}
    }
    @Test void overlapStillHonorsHighPriorityAndPerTickProviderReceiverRates(){
        var a=new Store(1000,2000);var high=new Store(0,2000);var low=new Store(0,2000);var source=new View(a);source.providerSpeed=600;var h=new View(high);h.receiverSpeed=300;h.priority=ConnectionPriority.HIGHEST;var l=new View(low);l.priority=ConnectionPriority.LOWEST;var net=net();
        try{net.addProvider(source);net.addReceiver(source);net.addReceiver(h);net.addReceiver(l);net.update();assertEquals(300,high.input[0]);assertEquals(300,low.input[0]);assertEquals(0,a.input[0]);assertEquals(400,a.output[0]);assertEquals(600,net.fluidTracker);}finally{net.destroy();}
    }
    @Test void refusingReceiverCannotDebitSourcesAndDistinctReceiverStillAcceptsAvailableStock(){
        var a=new Store(1000,2000);var refused=new Store(0,2000);var accepted=new Store(0,2000);var source=new View(a);source.providerSpeed=600;var reject=new View(refused);reject.commitLimit=0;reject.priority=ConnectionPriority.HIGHEST;var sink=new View(accepted);sink.priority=ConnectionPriority.LOWEST;var net=net();
        try{net.addProvider(source);net.addReceiver(source);net.addReceiver(reject);net.addReceiver(sink);net.update();assertEquals(0,refused.input[0]);assertEquals(600,accepted.input[0]);assertEquals(400,a.output[0]);assertEquals(600,net.fluidTracker);}finally{net.destroy();}
    }
}

