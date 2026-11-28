package com.hbm_m.gametest;

import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import java.lang.ref.WeakReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTestHelper;

/** QA observation only. Never advances the world clock or injects process heat. */
final class CombinationThermalTestDriver {
    private CombinationThermalTestDriver(){}
    private static final WeakHashMap<GameTestHelper,WeakReference<Driver>> DRIVERS=new WeakHashMap<>();
    private record Task(long at,BooleanSupplier condition,Runnable action){}
    private static Driver driver(GameTestHelper h){var ref=DRIVERS.get(h);var existing=ref==null?null:ref.get();if(existing!=null)return existing;var fresh=new Driver(h);DRIVERS.put(h,new WeakReference<>(fresh));return fresh;}
    // Register the vanilla callback exactly once, during test setup. Vanilla
    // GameTestInfo iterates a mutable fastutil task map: registering onEachTick
    // from inside a running callback can rehash it before iterator.remove and
    // replay that callback. Nested stages only mutate our private queue.
    static void after(GameTestHelper h,long epochs,Runnable action){driver(h).tasks.add(new Task(h.getLevel().getGameTime()+epochs,()->true,action));}
    static void when(GameTestHelper h,BooleanSupplier condition,Runnable action){driver(h).tasks.add(new Task(Long.MIN_VALUE,condition,action));}
    static void observe(GameTestHelper h,Runnable observer){driver(h).observers.add(observer);}
    static String diagnostic(MachineCombinationOvenBlockEntity be){var level=be.getLevel();var below=be.getBlockPos().below();return "pos="+be.getBlockPos()+" removed="+be.isRemoved()+" live="+be.isLoaded()+" epoch="+be.getLastProcessEpoch()+" heat="+be.getHeat()+" work="+be.getProgress()+" input="+be.getInventory().getStackInSlot(0)+" output="+be.getInventory().getStackInSlot(1)+" fluid="+be.getTank().getFill()+" source="+(level==null?"no level":level.getBlockEntity(below))+" sourceBlock="+(level==null?"none":level.getBlockState(below));}
    private static final class Driver {
        final GameTestHelper h;final List<Task> tasks=new ArrayList<>();final List<Runnable> observers=new ArrayList<>();long last=Long.MIN_VALUE;
        Driver(GameTestHelper h){this.h=h;h.onEachTick(this::tick);}
        void tick(){long now=h.getLevel().getGameTime();if(now==last)return;last=now;
            try{for(var observer:List.copyOf(observers))observer.run();for(var task:List.copyOf(tasks))if(now>=task.at()&&task.condition().getAsBoolean()){tasks.remove(task);task.action().run();}}
            catch(AssertionError failure){var diagnostic=new net.minecraft.gametest.framework.GameTestAssertException("Thermal fixture assertion: "+failure.getMessage());diagnostic.initCause(failure);throw diagnostic;}
        }
    }
    static final class Ledger {
        private final GameTestHelper h;private final Supplier<MachineCombinationOvenBlockEntity> oven;private final HeatExBlockEntity source;private final long initial,started;
        private long seen=Long.MIN_VALUE,paid;
        Ledger(GameTestHelper h,Supplier<MachineCombinationOvenBlockEntity> oven,HeatExBlockEntity source,long initial){this.h=h;this.oven=oven;this.source=source;this.initial=initial;started=h.getLevel().getGameTime();observe(h,this::sample);}
        void sample(){var be=oven.get();long epoch=be.getLastProcessEpoch();if(epoch>=0&&epoch>seen){seen=epoch;paid+=be.getLastHeatConsumed();}}
        long paid(){sample();return paid;}
        void assertConserved(){sample();long loss=initial-source.getHeatStored()-oven.get().getHeat()-paid;long elapsed=Math.max(0,h.getLevel().getGameTime()-started)+2;
            // Real HeatEx loses0.1%/natural tick; an oven may also lose0.1%
            // when its source is colder. Account for these explicit residual
            // losses instead of pretending naturally ticking donors are lossless.
            h.assertTrue(loss>=0&&loss<=elapsed*((initial+999)/1000+100),"Finite actual thermal ledger created heat or exceeded bounded donor/oven losses: initial="+initial+" source="+source.getHeatStored()+" oven="+oven.get().getHeat()+" paid="+paid+" loss="+loss);
            h.assertTrue(source.getTanks()[0].isEmpty()&&source.getTanks()[1].getStoredFluid()==com.hbm_m.inventory.fluid.ModFluids.COOLANT.getSource(),"Thermal fixture lost its actual cold primary-loop coproduct");
        }
    }
}
