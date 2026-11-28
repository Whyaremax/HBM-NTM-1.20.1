package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineSolderingStationBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.recipes.SolderingRecipes;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.fekal_electric.ModBatteryItem;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** First JVM:300 explicit work calls. Second JVM:300 genuine ticking-chunk world epochs, never driver work calls. */
final class SoldererRestartFixture {
    private static final BlockPos CORE=new BlockPos(-3200,200,8),MARKER=CORE.east(6);
    private static final long INITIAL_ENERGY=80_000_000,RESIDUAL_ENERGY=5_000_000,NEW_ENERGY=70_000_000;
    private static final int WORK=300,COST=250_000;
    private static boolean prepared,recovering,verified,ownsTicket,wasForced;
    private static int stage,actualWorldTicks,warmupTicks,preWorkWarmupTicks;
    private static long seen=Long.MIN_VALUE,addedEnergy;

    private static void load(ServerLevel level){
        for(int x:new int[]{-2,0,2})for(int z:new int[]{-2,0,2})level.getChunkAt(CORE.offset(x,0,z));
        level.getChunkAt(MARKER);
    }
    private static MachineSolderingStationBlockEntity machine(ServerLevel level){
        if(!(level.getBlockEntity(CORE) instanceof MachineSolderingStationBlockEntity be))
            throw new AssertionError("Actual persisted solderer restart controller is missing");
        return be;
    }
    private static BarrelBlockEntity marker(ServerLevel level){
        if(!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity be))
            throw new AssertionError("Actual persisted solderer restart ledger barrel is missing");
        return be;
    }
    private static long stored(MachineSolderingStationBlockEntity be){
        return be.getEnergyStored()+ModBatteryItem.getEnergy(be.getItemHandler().getStackInSlot(MachineSolderingStationBlockEntity.SLOT_BAT));
    }
    private static SolderingRecipes.SolderingRecipe recipe(){
        var recipe=SolderingRecipes.recipes.stream().filter(r->r.output.is(ModItems.QUANTUM_COMPUTER.get())).findFirst().orElseThrow();
        if(recipe.duration!=600||recipe.consumption!=COST||recipe.fluid==null||recipe.fluid.amount()!=6_000
                ||recipe.fluid.type().getFluid()!=ModFluids.PERFLUOROMETHYL_COLD.getSource())
            throw new AssertionError("Restart quantum soldering no longer has the original600t/150MHE/6000coldPFC bill");
        return recipe;
    }
    private static void assertInputs(MachineSolderingStationBlockEntity be,CompoundTag ledger){
        for(int i=0;i<6;i++)if(!ItemStack.matches(be.getItemHandler().getStackInSlot(i),ItemStack.of(ledger.getCompound("input"+i))))
            throw new AssertionError("Actual two-JVM solderer lost or changed source input slot"+i);
    }
    static void prepare(ServerLevel level){
        if(prepared)return;
        load(level);level.removeBlock(CORE,false);
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)level.setBlock(CORE.offset(x,0,z),Blocks.AIR.defaultBlockState(),3);
        level.setBlock(CORE,ModBlocks.SOLDERING_STATION.get().defaultBlockState(),3);
        level.setBlock(MARKER,Blocks.BARREL.defaultBlockState(),3);
        var be=machine(level);var source=recipe();var groups=java.util.List.of(source.toppings,source.pcb,source.solder);int[] starts={0,3,5};
        var ledger=new CompoundTag();
        for(int g=0;g<groups.size();g++){int slot=starts[g];for(var line:groups.get(g)){
            var material=java.util.Arrays.stream(line.ingredient().getItems()).filter(s->!s.isEmpty()&&!s.is(Items.BARRIER)).findFirst().orElseThrow();
            be.getItemHandler().setStackInSlot(slot++,material.copyWithCount(line.count()));
        }}
        for(int i=0;i<6;i++)ledger.put("input"+i,be.getItemHandler().getStackInSlot(i).save(new CompoundTag()));
        var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        if(fluid.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),6_000),IFluidHandler.FluidAction.EXECUTE)!=6_000)
            throw new AssertionError("Restart solderer rejected its actual finite source coldPFC");
        var battery=new ItemStack(ModItems.BATTERY_SPARK.get());
        var charging=battery.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        long remaining=INITIAL_ENERGY;
        while(remaining>0){int accepted=charging.receiveEnergy((int)remaining,false);
            if(accepted<=0)throw new AssertionError("Real finite Spark battery cannot accept restart80MHE payment");remaining-=accepted;}
        be.getItemHandler().setStackInSlot(MachineSolderingStationBlockEntity.SLOT_BAT,battery);
        // Deliberate synchronous work setup AFTER the other asynchronous source fixtures are ready.
        // This is not claimed as300 first-JVM world epochs and must not prolong their preparation.
        for(int tick=0;tick<WORK;tick++){
            long before=stored(be);MachineSolderingStationBlockEntity.tick(level,CORE,be.getBlockState(),be);
            if(before-stored(be)!=COST)throw new AssertionError("Manual restart checkpoint did not pay250kHE per real machine work call");
        }
        if(be.getProgress()!=WORK||stored(be)!=RESIDUAL_ENERGY||!be.getItemHandler().getStackInSlot(6).isEmpty()
                ||be.tank.getFill()!=6_000)throw new AssertionError("Actual300paid restart work calls failed75MHE invoice or retained source coolant");
        assertInputs(be,ledger);
        be.getItemHandler().setStackInSlot(6,new ItemStack(Items.STONE));
        ledger.putInt("version",1);ledger.putInt("manualWorkCalls",WORK);ledger.putLong("initialEnergy",INITIAL_ENERGY);
        ledger.putLong("retainedEnergy",RESIDUAL_ENERGY);ledger.putLong("requiredNewEnergy",NEW_ENERGY);
        var paper=new ItemStack(Items.PAPER);paper.setTag(ledger);marker(level).setItem(0,paper);
        marker(level).setChanged();be.setChanged();prepared=true;
    }
    static void recover(ServerLevel level){
        if(recovering)return;
        load(level);recipe();var be=machine(level);var paper=marker(level).getItem(0);
        if(!paper.is(Items.PAPER)||!paper.hasTag()||paper.getTag().getInt("version")!=1)
            throw new AssertionError("Actual solderer restart disk ledger is absent or unsupported");
        var ledger=paper.getTag();
        if(ledger.getInt("manualWorkCalls")!=WORK||ledger.getLong("initialEnergy")!=INITIAL_ENERGY
                ||ledger.getLong("retainedEnergy")!=RESIDUAL_ENERGY||ledger.getLong("requiredNewEnergy")!=NEW_ENERGY
                ||be.getProgress()!=WORK||be.getMaxProgress()!=600||stored(be)!=RESIDUAL_ENERGY
                ||be.tank.getStoredFluid()!=ModFluids.PERFLUOROMETHYL_COLD.getSource()||be.tank.getFill()!=6_000
                ||!be.getItemHandler().getStackInSlot(6).is(Items.STONE)||be.getItemHandler().getStackInSlot(6).getCount()!=1)
            throw new AssertionError("Actual two-JVM solderer changed partial paid work,80MHE invoice, stone backpressure or6000coldPFC");
        assertInputs(be,ledger);
        // Test-only vanilla force-load: ordinary BEs outside player/spawn range would otherwise
        // require manual driver calls. Keep exactly this QA core chunk ticking, then restore its
        // pre-existing forced state. Production machines acquire no tickets from this fixture.
        long chunk=ChunkPos.asLong(CORE.getX()>>4,CORE.getZ()>>4);
        wasForced=level.getForcedChunks().contains(chunk);
        if(!wasForced){level.setChunkForced(CORE.getX()>>4,CORE.getZ()>>4,true);ownsTicket=true;}
        recovering=true;seen=level.getGameTime();
        LifecycleEvent.SERVER_STOPPING.register(server->{if(server==level.getServer())release(level);});
        TickEvent.SERVER_POST.register(server->{if(server==level.getServer()&&!verified){
            try{verifyWorldTick(level);}catch(RuntimeException|Error failure){release(level);throw failure;}
        }});
    }
    private static void release(ServerLevel level){
        if(ownsTicket){level.setChunkForced(CORE.getX()>>4,CORE.getZ()>>4,false);ownsTicket=false;}
    }
    private static void verifyWorldTick(ServerLevel level){
        long now=level.getGameTime();if(now==seen)return;long previous=seen;seen=now;var be=machine(level);
        if(actualWorldTicks>0&&now!=previous+1)throw new AssertionError("Restart solderer skipped a world epoch after paid work began");
        if(stage==0){
            if(be.getProgress()!=WORK||stored(be)!=RESIDUAL_ENERGY||be.tank.getFill()!=6_000)
                throw new AssertionError("Blocked restored solderer replayed paid work while its ticking chunk warmed up");
            if(!level.getChunkAt(CORE).getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING)){
                if(++warmupTicks>30)throw new AssertionError("QA-only solderer chunk ticket never reached real block-ticking status");return;
            }
            var stone=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(6,1,false);
            if(!stone.is(Items.STONE)||stone.getCount()!=1||!marker(level).getItem(1).isEmpty())
                throw new AssertionError("Restart output backpressure stone could not be recovered without duplication");
            marker(level).setItem(1,stone);marker(level).setChanged();stage=1;return;
        }
        if(stage==2){
            assertCompleted(level,be);release(level);
            if(level.getForcedChunks().contains(ChunkPos.asLong(CORE.getX()>>4,CORE.getZ()>>4))!=wasForced)
                throw new AssertionError("QA-only solderer ticking ticket leaked or altered an existing forced-chunk setting");
            verified=true;
            MainRegistry.LOGGER.info("HBM_SOLDERER_RESTART_PASS twoJvms=true first300ManualWorkCalls=true second300ActualWorldTicks=true exactInitial80MHE=true retained5MHE=true new70MHE=true exact150MHE6000ColdPFC=true inputsAndStonePreserved=true exactOneQuantumComputer=true noReplay=true qaOnlyCoreChunkTicketReleased=true");
            return;
        }
        // BLOCK_TICKING can precede attachment of this restored BE's ticker. Permit
        // only a bounded, entirely unchanged pre-work state; never call its ticker
        // here or inject new energy to turn a stalled fixture into a passing one.
        if(actualWorldTicks==0&&be.getProgress()==WORK&&be.getItemHandler().getStackInSlot(6).isEmpty()){
            if(addedEnergy!=0||stored(be)!=RESIDUAL_ENERGY||be.tank.getStoredFluid()!=ModFluids.PERFLUOROMETHYL_COLD.getSource()
                    ||be.tank.getFill()!=6_000)throw new AssertionError("Unticked restart solderer changed its finite pre-work ledger");
            assertInputs(be,marker(level).getItem(0).getTag());
            if(++preWorkWarmupTicks>30)throw new AssertionError("Restored solderer never attached its actual BE ticker: status="
                    +level.getChunkAt(CORE).getFullStatus()+", removed="+be.isRemoved()+", recipe="+(be.getCurrentRecipe()!=null)
                    +", canProcess="+be.canProcess()+", progress="+be.getProgress()+", retained="+stored(be));
            return;
        }
        actualWorldTicks++;
        boolean completed=!be.getItemHandler().getStackInSlot(6).isEmpty();
        int expectedProgress=completed?0:WORK+actualWorldTicks;
        long consumed=(long)actualWorldTicks*COST;
        if(actualWorldTicks>WORK||be.getProgress()!=expectedProgress||stored(be)!=RESIDUAL_ENERGY+addedEnergy-consumed)
            throw new AssertionError("Actual solderer world tick lost/replayed work or finite energy: ticks="+actualWorldTicks+", progress="+be.getProgress()+", added="+addedEnergy+", retained="+stored(be));
        if(completed){
            if(actualWorldTicks!=WORK)throw new AssertionError("Restart quantum computer completed before300real remaining world ticks");
            assertCompleted(level,be);stage=2;return;
        }
        if(addedEnergy<NEW_ENERGY){
            int payment=(int)Math.min(COST,NEW_ENERGY-addedEnergy);
            var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            long before=stored(be);
            if(power.receiveEnergy(payment,true)!=payment||stored(be)!=before||power.receiveEnergy(payment,false)!=payment)
                throw new AssertionError("Actual external source250kHE/t sustainable restart payment failed or simulation mutated state");
            addedEnergy+=payment;
        }
    }
    private static void assertCompleted(ServerLevel level,MachineSolderingStationBlockEntity be){
        if(actualWorldTicks!=WORK||addedEnergy!=NEW_ENERGY||stored(be)!=0||be.getEnergyStored()!=0
                ||ModBatteryItem.getEnergy(be.getItemHandler().getStackInSlot(7))!=0||be.getProgress()!=0||!be.tank.isEmpty()
                ||!be.getItemHandler().getStackInSlot(6).is(ModItems.QUANTUM_COMPUTER.get())||be.getItemHandler().getStackInSlot(6).getCount()!=1
                ||!marker(level).getItem(1).is(Items.STONE)||marker(level).getItem(1).getCount()!=1)
            throw new AssertionError("Actual restarted solderer failed exactoneQuantumComputer/150MHE/6000coldPFC/noReplay/returnedstone ledger");
        for(int i=0;i<6;i++)if(!be.getItemHandler().getStackInSlot(i).isEmpty())throw new AssertionError("Completed restarted solderer duplicated source input"+i);
    }
    static boolean isVerified(){return verified;}
}
