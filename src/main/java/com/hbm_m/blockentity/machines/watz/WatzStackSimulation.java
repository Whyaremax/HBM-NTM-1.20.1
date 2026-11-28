package com.hbm_m.blockentity.machines.watz;

import com.hbm_m.advancement.ReactorPowerCredit;

import com.hbm_m.api.fluids.IFluidConnectorMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.WatzPumpBlock;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.fluid.trait.FT_Heatable;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.hbm_m.item.industrial.WatzPellets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Bounded cached vertical topology; exactly one authoritative transaction per stack/world tick. */
@Mod.EventBusSubscriber(modid="hbm_m")
public final class WatzStackSimulation {
    private static final Map<ServerLevel,Map<BlockPos,Stack>> CACHE=new WeakHashMap<>();
    private static final List<BlockPos> CONNECTIONS=List.of(BlockPos.ZERO,new BlockPos(2,0,0),new BlockPos(-2,0,0),new BlockPos(0,0,2),new BlockPos(0,0,-2));
    private static final class Stack {
        final ServerLevel level;final List<MachineWatzPowerplantBlockEntity> segments;
        final List<BlockPos> chunks;
        final FluidTank[] physicalTanks;
        long processed=Long.MIN_VALUE,checked=Long.MIN_VALUE;boolean valid;
        Stack(ServerLevel level,List<MachineWatzPowerplantBlockEntity> segments){
            this.level=level;this.segments=List.copyOf(segments);
            physicalTanks=segments.stream().flatMap(segment->java.util.Arrays.stream(segment.getTanks())).toArray(FluidTank[]::new);
            chunks=WatzAssembly.positions(segments.get(0).getBlockPos()).stream().map(net.minecraft.world.level.ChunkPos::new).distinct()
                    .map(chunk->new BlockPos(chunk.x<<4,0,chunk.z<<4)).toList();
        }
        MachineWatzPowerplantBlockEntity top(){return segments.get(0);}
        MachineWatzPowerplantBlockEntity bottom(){return segments.get(segments.size()-1);}
        boolean ready(){
            for(var at:chunks)if(!level.hasChunkAt(at)){checked=Long.MIN_VALUE;return false;}
            for(var segment:segments)if(!segment.isLoaded()||segment.getFailureId()!=null)return false;
            long now=level.getGameTime();
            if(checked==Long.MIN_VALUE||now<checked||now-checked>=20){
                checked=now;valid=true;
                for(var segment:segments)if(level.getBlockEntity(segment.getBlockPos())!=segment||!WatzAssembly.formed(level,segment)){valid=false;break;}
            }
            return valid;
        }
    }
    private WatzStackSimulation(){}
    @SubscribeEvent public static void onLevelUnload(LevelEvent.Unload event){if(event.getLevel() instanceof ServerLevel level)CACHE.remove(level);}
    public static List<WatzAssembly.Cell> layout(){return WatzAssembly.layout();}
    public static List<BlockPos> componentOffsets(){return layout().stream().map(WatzAssembly.Cell::offset).toList();}
    public static boolean assemble(ServerLevel level,BlockPos core){return WatzAssembly.assemble(level,core);}
    public static void invalidate(ServerLevel level,BlockPos position){
        var cache=CACHE.get(level);if(cache==null)return;
        for(var probe:List.of(position,position.above(3),position.below(3))){var old=cache.get(probe);if(old!=null)for(var segment:old.segments)cache.remove(segment.getBlockPos(),old);}
    }
    private static Stack stack(MachineWatzPowerplantBlockEntity base){
        if(!(base.getLevel() instanceof ServerLevel level)||!base.isLoaded()||base.getFailureId()!=null||level.getBlockEntity(base.getBlockPos())!=base)return null;
        var cache=CACHE.computeIfAbsent(level,ignored->new HashMap<>());var existing=cache.get(base.getBlockPos());if(existing!=null)return existing;
        var members=discover(base);var result=new Stack(level,members);for(var segment:members)cache.put(segment.getBlockPos(),result);return result;
    }
    /** This vertical-only snapshot is also safe during onRemove, after the broken cell's new state was installed. */
    private static List<MachineWatzPowerplantBlockEntity> discover(MachineWatzPowerplantBlockEntity base){
        if(!(base.getLevel() instanceof ServerLevel level)||!level.hasChunkAt(base.getBlockPos()))return List.of(base);
        var top=base;int bound=(level.getMaxBuildHeight()-level.getMinBuildHeight())/3+1;
        for(int i=0;i<bound;i++){var pos=top.getBlockPos().above(3);if(level.isOutsideBuildHeight(pos)||!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof MachineWatzPowerplantBlockEntity above)||above.getFailureId()!=null)break;top=above;}
        var result=new ArrayList<MachineWatzPowerplantBlockEntity>();result.add(top);
        for(int i=0;i<bound;i++){var pos=result.get(result.size()-1).getBlockPos().below(3);if(level.isOutsideBuildHeight(pos)||!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof MachineWatzPowerplantBlockEntity below)||below.getFailureId()!=null)break;result.add(below);}
        // A removed controller remains the teardown transaction's explicit owner.
        if(!result.contains(base))result.add(base);return result;
    }
    public static List<MachineWatzPowerplantBlockEntity> segments(MachineWatzPowerplantBlockEntity base){return List.copyOf(discover(base));}
    public static boolean isFormed(MachineWatzPowerplantBlockEntity base){var stack=stack(base);return stack!=null&&stack.ready();}
    /** Physical views advertise incompatible retained substances honestly, never relabeled as the shared pool. */
    public static FluidTank[] portTanks(MachineWatzPowerplantBlockEntity base){var stack=stack(base);return stack!=null&&stack.ready()?stack.physicalTanks:FluidTank.EMPTY_ARRAY;}
    public static boolean canDismantle(MachineWatzPowerplantBlockEntity base){
        if(!(base.getLevel() instanceof ServerLevel level)||!base.isLoaded())return false;
        var cache=CACHE.get(level);var record=cache==null?null:cache.get(base.getBlockPos());var segments=record==null?discover(base):record.segments;
        if(record!=null){for(var at:record.chunks)if(!level.hasChunkAt(at))return false;}else if(!WatzAssembly.allLoaded(level,base.getBlockPos()))return false;
        for(var segment:segments)if(segment.getFailureId()!=null||segment.getHeat()>=MachineWatzPowerplantBlockEntity.SAFE_RECOVERY_HEAT)return false;
        return !pumpOn(level,segments.get(0));
    }
    public static boolean pumpOn(ServerLevel level,MachineWatzPowerplantBlockEntity top){
        var at=top.getBlockPos().above(3);if(level.isOutsideBuildHeight(at.above(2))||!level.hasChunkAt(at))return false;
        var lower=level.getBlockState(at);var upper=level.getBlockState(at.above());
        return lower.is(ModBlocks.WATZ_PUMP.get())&&!lower.getValue(WatzPumpBlock.UPPER)&&upper.is(ModBlocks.WATZ_PUMP.get())&&upper.getValue(WatzPumpBlock.UPPER)
                &&level.getBlockEntity(at) instanceof WatzPumpBlockEntity pump&&pump.isPowered();
    }
    private static FT_Heatable.HeatingStep coolantStep(){
        var trait=FluidType.getTrait(ModFluids.COOLANT.getSource(),FT_Heatable.class);var step=trait==null?null:trait.getFirstStep();
        return step==null||step.heatReq<=0||step.amountReq<=0||step.amountProduced<=0||step.typeProduced==null||step.typeProduced==Fluids.EMPTY?null:step;
    }
    private record Work(FluidTank[] tanks,FT_Heatable.HeatingStep step){}
    private static Work collect(Stack stack,boolean physical){
        var step=coolantStep();
        long[] amounts=new long[3],capacities=new long[3];Fluid[] types={ModFluids.COOLANT.getSource(),step==null?ModFluids.COOLANT_HOT.getSource():step.typeProduced,ModFluids.WATZ.getSource()};
        for(var segment:stack.segments)for(int i=0;i<3;i++){
            var tank=segment.getTanks()[i];if(!compatible(tank,types[i]))continue;
            amounts[i]+=tank.getFill();capacities[i]+=tank.getCapacityMb();
            if(amounts[i]>Integer.MAX_VALUE||capacities[i]>Integer.MAX_VALUE||tank.getCapacityMb()<0)return null;
        }
        var tanks=new FluidTank[3];for(int i=0;i<3;i++)tanks[i]=new FluidTank(types[i],(int)capacities[i]);
        tanks[0].fillMb(types[0], (int) amounts[0]);
        tanks[2].fillMb(types[2], (int) amounts[2]);
        for (var segment : stack.segments) {
            var hot = segment.getTanks()[1];
            if (compatible(hot, types[1]) && !hot.isEmpty()) {
                ReactorPowerCredit.fill(hot.reactorPowerCredit(), () -> tanks[1].fillMb(types[1], hot.getFill()));
            }
        }
        return new Work(tanks,step);
    }
    private static boolean compatible(FluidTank tank,Fluid type){return tank.getPressure()==0&&(tank.isEmpty()||VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(),type));}
    private static void distribute(Stack stack,Work work){
        for(int i=0;i<3;i++){
            int remaining=work.tanks()[i].getFill();var type=work.tanks()[i].getTankType();
            var credit = work.tanks()[i].reactorPowerCredit();
            for(int index=stack.segments.size()-1;index>=0;index--){
                var actual=stack.segments.get(index).getTanks()[i];int amount=Math.min(remaining,actual.getCapacityMb());remaining-=amount;
                if(!compatible(actual,type)){remaining+=amount;continue;}
                if(amount<actual.getFill())actual.drainMb(actual.getFill()-amount);
                if(amount>actual.getFill()){
                    if(actual.isEmpty()&&!VanillaFluidEquivalence.sameSubstance(actual.getTankType(),type))actual.conform(type);
                    int needed=amount-actual.getFill();
                    ReactorPowerCredit.fill(credit, () -> actual.fillMb(type, needed));
                    if(actual.getFill()!=amount)throw new IllegalStateException("WATZ validated shared fluid distribution rejected material");
                }
                if (i == 1 && credit == null) actual.clearReactorPowerCredit();
            }
            if(remaining!=0)throw new IllegalStateException("WATZ shared fluid distribution overflowed outside failure commit");
        }
        updateViews(stack,work);
    }
    private static void updateViews(Stack stack,Work work){
        if(work!=null){boolean recovery=canDismantle(stack.top());for(var segment:stack.segments){segment.updateSharedView(work.tanks());segment.setRecoveryAllowed(recovery);}}
    }
    public static long coldDemand(MachineWatzPowerplantBlockEntity source,Fluid fluid){
        var stack=stack(source);if(stack==null||stack.top()!=source||!stack.ready()||!VanillaFluidEquivalence.sameSubstance(fluid,ModFluids.COOLANT.getSource()))return 0;
        var work=collect(stack,true);return work==null?0:work.tanks()[0].getCapacityMb()-work.tanks()[0].getFill();
    }
    public static long fillCold(MachineWatzPowerplantBlockEntity source,Fluid fluid,long requested){
        if(requested<=0)return 0;var stack=stack(source);if(stack==null||coldDemand(source,fluid)<=0)return 0;
        var work=collect(stack,true);int amount=(int)Math.min(Math.min(Integer.MAX_VALUE,requested),work.tanks()[0].getCapacityMb()-work.tanks()[0].getFill());
        int accepted=work.tanks()[0].fillMb(fluid,amount);distribute(stack,work);return accepted;
    }
    public static long outputAvailable(MachineWatzPowerplantBlockEntity source,Fluid fluid){
        var stack=stack(source);if(stack==null||stack.bottom()!=source||!stack.ready())return 0;long amount=0;
        for(var segment:stack.segments)for(int i=1;i<3;i++){var tank=segment.getTanks()[i];if(tank.getPressure()==0&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))amount+=tank.getFill();}
        return amount;
    }
    public static void drainOutput(MachineWatzPowerplantBlockEntity source,Fluid fluid,long requested){
        if(requested<=0)return;var stack=stack(source);if(stack==null||outputAvailable(source,fluid)<=0)return;
        long remaining=Math.min(requested,outputAvailable(source,fluid));
        for(int index=stack.segments.size()-1;index>=0&&remaining>0;index--)for(int tankIndex=1;tankIndex<3&&remaining>0;tankIndex++){
            var tank=stack.segments.get(index).getTanks()[tankIndex];if(tank.getPressure()==0&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))remaining-=tank.drainMb((int)Math.min(Integer.MAX_VALUE,remaining));
        }
        updateViews(stack,collect(stack,false));
    }
    public static void tick(MachineWatzPowerplantBlockEntity caller){
        var stack=stack(caller);if(stack==null)return;long now=stack.level.getGameTime();if(stack.processed==now)return;stack.processed=now;
        if(!stack.ready()){for(var segment:stack.segments){segment.setSimulation(segment.getHeat(),segment.getLastBaseFlux(),segment.getLastReactionFlux(),false);segment.syncSimulation();}return;}
        var work=collect(stack,true);
        if(work==null){
            // Only malformed, administratively oversized saved capacities can
            // exceed the world-height-bounded default pool. Hold that state,
            // never truncate a buffer or crash a dedicated server on load.
            for(var segment:stack.segments){segment.setSimulation(segment.getHeat(),segment.getLastBaseFlux(),segment.getLastReactionFlux(),false);segment.syncSimulation();}return;
        }
        var shared=work.tanks();var step=work.step();
        // Shared coolant always sees residual heat from the previous reaction,
        // bottom first, exactly as the original vertical facility.
        var credit = ReactorPowerCredit.fromReactor(stack.top(), ReactorPowerCredit.Family.WATZ);
        if(step!=null)for(int index=stack.segments.size()-1;index>=0;index--){var segment=stack.segments.get(index);
            int cycles=Math.min((int)(segment.getHeat()*.2D/step.heatReq),Math.min(shared[0].getFill()/step.amountReq,(shared[1].getCapacityMb()-shared[1].getFill())/step.amountProduced));
            if(cycles>0){shared[0].drainMb(cycles*step.amountReq);ReactorPowerCredit.fill(credit, () -> shared[1].fillMb(step.typeProduced,cycles*step.amountProduced));segment.setSimulation(segment.getHeat()-cycles*step.heatReq,0,segment.getLastReactionFlux(),false);}
        }
        boolean running=pumpOn(stack.level,stack.top());long mud=shared[2].getFill();
        for(int index=0;index<stack.segments.size();index++){
            var segment=stack.segments.get(index);mud=saturatingAdd(mud,react(segment,running));
            if(index>0)gravity(stack.segments.get(index-1),segment);
            segment.setSimulation((int)(segment.getHeat()*.99D),segment.getLastBaseFlux(),segment.getLastReactionFlux(),running);
        }
        long overflow=Math.max(0,mud-shared[2].getCapacityMb());int retained=(int)Math.min(mud,shared[2].getCapacityMb());
        shared[2].drainMb(shared[2].getFill());shared[2].fillMb(ModFluids.WATZ.getSource(),retained);distribute(stack,work);
        if(overflow>0){
            stack.top().setPendingMud(overflow);WatzFailureService.queue(stack.level,stack.segments,"waste_overflow");stack.top().setPendingMud(0);
            // Legacy failure ejects only the top segment and its pump. Lower
            // installed fuel and fluids remain physical and become pump-off.
            return;
        }
        pumpNative(stack);
        for(var segment:stack.segments)segment.syncSimulation();
    }
    private static long react(MachineWatzPowerplantBlockEntity segment,boolean running){
        double base=0,added=0,heat=segment.getHeat();long mud=0;
        if(running){
            for(int slot=0;slot<24;slot++){var stack=segment.getInventory().getStackInSlot(slot);if(fresh(stack)&&WatzPelletItem.getYield(stack)>0)base+=((WatzPelletItem)stack.getItem()).definition().passive();}
            double input=base+segment.getLastReactionFlux();
            for(int slot=0;slot<24;slot++){var stack=segment.getInventory().getStackInSlot(slot);if(!fresh(stack))continue;var definition=((WatzPelletItem)stack.getItem()).definition();
                double burn=bounded(definition.burn(input,segment.getHeat()),WatzPelletItem.getYield(stack));
                if(burn>0){WatzPelletItem.setYield(stack,WatzPelletItem.getYield(stack)-burn);added+=burn;heat+=definition.heatEmission()*burn;mud=saturatingAdd(mud,Math.round(definition.mudContent()*burn));}
            }
            for(int slot=0;slot<24;slot++){var stack=segment.getInventory().getStackInSlot(slot);if(!fresh(stack))continue;var definition=((WatzPelletItem)stack.getItem()).definition();
                double absorb=bounded(definition.absorb(input),WatzPelletItem.getYield(stack));
                if(absorb>0){WatzPelletItem.setYield(stack,WatzPelletItem.getYield(stack)-absorb);heat+=absorb;mud=saturatingAdd(mud,Math.round(definition.mudContent()*absorb));}
            }
        }
        for(int slot=0;slot<24;slot++){var stack=segment.getInventory().getStackInSlot(slot);if(fresh(stack)&&WatzPelletItem.getYield(stack)<=0)segment.getInventory().setStackInSlot(slot,WatzPellets.stack(((WatzPelletItem)stack.getItem()).definition(),WatzPelletItem.State.DEPLETED,1));}
        segment.setSimulation((int)Math.min(Integer.MAX_VALUE,Math.max(0,heat)),base,added,running);return mud;
    }
    private static boolean fresh(ItemStack stack){return stack.getCount()==1&&stack.getItem() instanceof WatzPelletItem pellet&&pellet.state()==WatzPelletItem.State.FRESH;}
    private static double bounded(double amount,double remaining){return Double.isFinite(amount)&&amount>0?Math.min(amount,remaining):0;}
    private static long saturatingAdd(long a,long b){return b<=0?a:Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;}
    private static void gravity(MachineWatzPowerplantBlockEntity above,MachineWatzPowerplantBlockEntity below){
        for(int slot=0;slot<24;slot++){var top=above.getInventory().getStackInSlot(slot);var bottom=below.getInventory().getStackInSlot(slot);
            if(top.getCount()!=1||!(top.getItem() instanceof WatzPelletItem pellet))continue;
            if(bottom.isEmpty()){below.getInventory().setStackInSlot(slot,top.copy());above.getInventory().setStackInSlot(slot,ItemStack.EMPTY);}
            else if(fresh(bottom)&&pellet.state()==WatzPelletItem.State.DEPLETED){above.getInventory().setStackInSlot(slot,bottom.copy());below.getInventory().setStackInSlot(slot,top.copy());}
        }
    }
    private static void pumpNative(Stack stack){
        var top=stack.top();var bottom=stack.bottom();
        for(var offset:CONNECTIONS){
            var inlet=top.getBlockPos().offset(offset).above(3);
            if(stack.level.hasChunkAt(inlet)&&stack.level.getBlockEntity(inlet) instanceof IFluidConnectorMK2)top.trySubscribe(ModFluids.COOLANT.getSource(),stack.level,inlet,Direction.UP);
            var outlet=bottom.getBlockPos().offset(offset).below();
            if(stack.level.hasChunkAt(outlet)&&stack.level.getBlockEntity(outlet) instanceof IFluidConnectorMK2){
                var types=new java.util.LinkedHashSet<Fluid>();for(int i=0;i<stack.physicalTanks.length;i++)if(i%3!=0&&!stack.physicalTanks[i].isEmpty())types.add(stack.physicalTanks[i].getStoredFluid());
                for(var type:types)bottom.tryProvide(type,0,stack.level,outlet,Direction.DOWN);
            }
        }
    }
}
