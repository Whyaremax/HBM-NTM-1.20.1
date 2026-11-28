package com.hbm_m.gametest;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.icf.*;
import com.hbm_m.blockentity.machines.icf.*;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.IcfPelletItem;
import com.hbm_m.recipe.IcfFuel;
import java.util.stream.Collectors;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.*;
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfVesselGameTests {
    public static final BlockPos POS=new BlockPos(24,1,24);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    public static MachineIcfBlockEntity build(GameTestHelper h,BlockPos at,Direction facing){var core=h.absolutePos(at);IcfVesselAssembly.mutate(()->{for(var cell:IcfVesselAssembly.layout())h.getLevel().setBlock(IcfVesselAssembly.position(core,cell.offset(),facing),cell.kind()==IcfVesselAssembly.Kind.CORE?ModBlocks.STRUCT_ICF_CORE.get().defaultBlockState().setValue(IcfStructuralCoreBlock.FACING,facing):IcfVesselAssembly.component(cell.kind()).defaultBlockState(),3);});h.assertTrue(IcfVesselAssembly.assemble(h.getLevel(),core),"Exact407 source components plus structural core did not form408-cell ICF");var vessel=(MachineIcfBlockEntity)h.getLevel().getBlockEntity(core);h.assertTrue(vessel.isFacilityReady(),"Formed source ICF failed physical ownership validation");return vessel;}
    public static void pulse(MachineIcfBlockEntity v,long paid,long capacity){long epoch=v.getLevel().getGameTime();v.beginIcfTick(epoch);v.receiveIcfLaser(paid,capacity,epoch);v.finishIcfTick(epoch);}
    private static ItemStack dt(){return IcfPelletItem.create(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM,false);}
    private static IFluidHandler fluid(MachineIcfBlockEntity v){return v.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);}

    @GameTest(template="fusion_facility",batch="icf_vessel")
    public static void actualSourceLayoutPortsAndAllFourOrientationsPreserveComponentOwnership(GameTestHelper h){
        h.assertTrue(IcfVesselAssembly.layout().size()==408&&IcfVesselAssembly.layout().stream().filter(c->c.kind()==IcfVesselAssembly.Kind.SCAFFOLD).count()==50&&IcfVesselAssembly.layout().stream().filter(c->c.kind()==IcfVesselAssembly.Kind.VESSEL_WELDED).count()==117&&IcfVesselAssembly.layout().stream().filter(c->c.kind()==IcfVesselAssembly.Kind.STRUCTURE_BOLTED).count()==240,"Original ICF material/geometry bill changed");int n=0;
        for(var facing:Direction.Plane.HORIZONTAL){var v=build(h,new BlockPos(12+(n%2)*28,1,12+(n/2)*28),facing);n++;int ports=0;
            for(var cell:IcfVesselAssembly.automationCells()){var at=IcfVesselAssembly.position(v.getBlockPos(),cell.offset(),facing);var side=IcfVesselAssembly.automationFaces(cell.offset(),facing).iterator().next();var be=h.getLevel().getBlockEntity(at);ports++;h.assertTrue(be.getCapability(ForgeCapabilities.FLUID_HANDLER,side).isPresent()&&be.getCapability(ForgeCapabilities.ITEM_HANDLER,side).isPresent()&&be.getCapability(ForgeCapabilities.ENERGY,side).isPresent()==(be==v)&&be.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR,side).isPresent()==(be==v),"ICF fluid/item ports or bottom-only electrical output changed");if(cell.kind()!=IcfVesselAssembly.Kind.CORE)h.assertTrue(((IcfComponentBlockEntity)be).getControllerPos().equals(v.getBlockPos())&&!be.getCapability(ForgeCapabilities.FLUID_HANDLER,side.getOpposite()).isPresent(),"Rotated source port ownership/side contract changed");}
            h.assertTrue(ports==6&&v.getFacing()==facing,"Original six ICF physical ports changed");
        }h.succeed();
    }

    @GameTest(template="fusion_facility",batch="icf_vessel")
    public static void aggregatedFreshLaserReactsOnceAndConservesSodiumHeatStellarAndPelletDepletion(GameTestHelper h){
        var v=build(h,POS,Direction.NORTH);v.getInventory().setStackInSlot(0,dt());var f=fluid(v);var before=v.saveWithoutMetadata();h.assertTrue(f.fill(new FluidStack(ModFluids.SODIUM.getSource(),10000),SIMULATE)==10000&&before.equals(v.saveWithoutMetadata()),"Simulated native coolant supply changed saved state");f.fill(new FluidStack(ModFluids.SODIUM.getSource(),10000),EXECUTE);
        long epoch=h.getLevel().getGameTime();v.beginIcfTick(epoch);v.receiveIcfLaser(10000000,20000000,epoch);v.beginIcfTick(epoch);v.receiveIcfLaser(10000000,20000000,epoch);v.finishIcfTick(epoch);
        h.assertTrue(v.getLaser()==20000000&&v.getMaxLaser()==40000000&&v.getHeatup()==37500000&&v.getHeat()==33466500&&v.getConsumption()==10000&&v.getOutput()==10000&&v.getTanks()[0].isEmpty()&&v.getTanks()[1].getFill()==10000&&v.getTanks()[2].getFill()==1&&IcfPelletItem.getDepletion(v.getInventory().getStackInSlot(5))==20000000,"Source reaction/cooling/stellar/passive transaction lost mass or paid work");
        var saved=v.saveWithoutMetadata();v.receiveIcfLaser(20000000,40000000,epoch);v.finishIcfTick(epoch);h.assertTrue(saved.equals(v.saveWithoutMetadata()),"ICF vessel replayed same-epoch laser/fuel/cooling");
        h.assertTrue(v.getGeneratedPower()==750_000_000_000L && v.getEnergyStored()==750_000_000_000L,"Cooled partial pulse did not scale output");
        v.load(saved);
        var fe = v.getCapability(ForgeCapabilities.ENERGY, Direction.DOWN).orElseThrow(AssertionError::new);
        h.assertTrue(v.getGeneratedPower()==0 && v.getEnergyStored()==750_000_000_000L
                && fe.extractEnergy(100, true)==100 && v.getEnergyStored()==750_000_000_000L,
                "Reload replayed output or simulated Forge extraction spent power");
        h.assertTrue(fe.extractEnergy(100, false)==100 && v.getEnergyStored()==749_999_999_900L,
                "Forge bridge did not pay from the native buffer");
        v.onChunkUnloaded();v.reviveCaps();v.onLoad();
        h.assertTrue(fe.extractEnergy(100, false)==0 && v.getEnergyStored()==749_999_999_900L,
                "An invalidated electrical port revived after unload");
        h.succeed();
    }

    @GameTest(template = "fusion_facility", batch = "icf_vessel")
    public static void dryFusionAndLaserHeatingDoNotGenerateElectricity(GameTestHelper h) {
        var vessel = build(h, POS, Direction.NORTH);
        vessel.getInventory().setStackInSlot(0, dt());
        pulse(vessel, 30_000_000, 30_000_000);
        h.assertTrue(vessel.getHeatup() == 56_250_000 && vessel.getEnergyStored() == 0,
                "Dry fusion generated electricity without cooling");
        vessel.getInventory().setStackInSlot(5, ItemStack.EMPTY);
        h.assertTrue(fluid(vessel).fill(new FluidStack(ModFluids.SODIUM.getSource(),10000), EXECUTE) == 10000,
                "Fixture could not supply sodium after a dry pulse");
        h.runAfterDelay(2, () -> {
            pulse(vessel, 30_000_000, 30_000_000);
            h.assertTrue(vessel.getTanks()[1].getFill() > 0 && vessel.getHeatup() == 0 && vessel.getEnergyStored() == 0,
                    "Optical or residual heat alone generated electricity");
            h.succeed();
        });
    }

    @GameTest(template="fusion_facility",batch="icf_vessel")
    public static void fullStellarAndIncompatibleHotOutputNeverVoidFuelOrCoolingAndRecoveryRetainsRealFluid(GameTestHelper h){
        var v=build(h,POS,Direction.NORTH);v.getInventory().setStackInSlot(0,dt());fluid(v).fill(new FluidStack(ModFluids.SODIUM.getSource(),10000),EXECUTE);v.getTanks()[1].conform(Fluids.LAVA);v.getTanks()[1].fillMb(Fluids.LAVA,100);v.getTanks()[2].fillMb(ModFluids.STELLAR_FLUX.getSource(),24000);pulse(v,20000000,40000000);
        h.assertTrue(v.getHeatup()==0&&v.getHeat()==4995000&&IcfPelletItem.getDepletion(v.getInventory().getStackInSlot(5))==0&&v.getTanks()[0].getFill()==10000&&v.getTanks()[1].getStoredFluid()==Fluids.LAVA&&v.getTanks()[1].getFill()==100&&v.getTanks()[2].getFill()==24000,"Full stellar or wrong hot buffer consumed fuel/voided product or falsely disabled physical laser heating");
        var saved=v.saveWithoutMetadata();h.assertTrue(!v.setSelectedFluid(ModFluids.LEAD.getSource())&&saved.equals(v.saveWithoutMetadata()),"Incompatible coolant retarget mutated retained fluids");v.setRecoveryPaused(true);h.assertTrue(fluid(v).drain(new FluidStack(Fluids.LAVA,100),EXECUTE).getAmount()==100&&fluid(v).drain(new FluidStack(ModFluids.STELLAR_FLUX.getSource(),24000),EXECUTE).getAmount()==24000,"Explicit recovery cannot empty real retained products");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="icf_vessel")
    public static void pulseNeverPersistsAndUnknownSchemasCannotImportEnergyOrConsumePellets(GameTestHelper h){
        var v=build(h,POS,Direction.NORTH);v.getInventory().setStackInSlot(0,dt());long epoch=h.getLevel().getGameTime();v.beginIcfTick(epoch);v.receiveIcfLaser(20000000,40000000,epoch);var tag=v.saveWithoutMetadata();tag.putLong("energy",Long.MAX_VALUE);tag.putLong("capacity",Long.MAX_VALUE);tag.putInt("icfVersion",99);v.load(tag);v.finishIcfTick(epoch);h.assertTrue(v.getHeat()==0&&v.getLaser()==0&&v.getMaxLaser()==0&&v.getEnergyStored()==0&&v.getMaxEnergyStored()==0&&!v.setRecoveryPaused(false)&&v.getInventory().getStackInSlot(0).getCount()==1&&v.getInventory().getStackInSlot(5).isEmpty()&&!v.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Unknown schema restored usable laser, electrical buffer or fuel burn");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="icf_vessel")
    public static void singlePelletAutomationAndCapabilityGenerationsPreserveLegacyOverstacks(GameTestHelper h){
        var v=build(h,POS,Direction.NORTH);var items=v.getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);var stack=dt().copyWithCount(64);h.assertTrue(items.insertItem(0,stack,true).getCount()==63&&v.getInventory().getStackInSlot(0).isEmpty()&&items.insertItem(0,stack,false).getCount()==63&&v.getInventory().getStackInSlot(0).getCount()==1,"Single-pellet port truncated/overinserted a source stack");var f=fluid(v);v.onChunkUnloaded();v.reviveCaps();v.onLoad();h.assertTrue(items.insertItem(1,dt(),false).getCount()==1&&f.fill(new FluidStack(ModFluids.SODIUM.getSource(),1),EXECUTE)==0,"Captured vessel views revived after unload");v.getInventory().setStackInSlot(5,dt().copyWithCount(64));pulse(v,20000000,40000000);h.assertTrue(v.getInventory().getStackInSlot(5).getCount()==64&&v.getHeatup()==0,"Legacy/admin overstack was truncated or reacted as one pellet");v.setRecoveryPaused(true);var recovery=v.getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);int recovered=0;for(int i=0;i<64;i++)recovered+=recovery.extractItem(5,64,false).getCount();h.assertTrue(recovered==64&&v.getInventory().getStackInSlot(5).isEmpty(),"Preserved malformed stack cannot be recovered without truncation");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="icf_vessel")
    public static void componentBreakReturnsOneMaterialAndFuelWhileCoreKeepsSingleOwnedHeatAndStellar(GameTestHelper h){
        var v=build(h,POS,Direction.NORTH);v.getInventory().setStackInSlot(0,dt());pulse(v,20000000,40000000);long heat=v.getHeat();var stale=fluid(v);var core=v.getBlockPos();var broken=core.offset(8,3,0);var bounds=new AABB(core).inflate(12);var baseline=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().map(ItemEntity::getUUID).collect(Collectors.toSet());h.getLevel().destroyBlock(broken,true);var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().filter(e->!baseline.contains(e.getUUID())).toList();
        try{h.assertTrue(h.getLevel().getBlockEntity(core) instanceof IcfCoreBlockEntity,"Physical component break did not restore structural core");var retained=((IcfCoreBlockEntity)h.getLevel().getBlockEntity(core)).getRetainedState();h.assertTrue(retained.getLong("heat")==heat&&retained.getInt("t2_amount")==1&&retained.getCompound("inventory").getList("Items",10).isEmpty(),"Core duplicated/lost heat, stellar or separately dropped pellets");h.assertTrue(drops.stream().filter(e->e.getItem().is(ModItems.ICF_PELLET.get())).mapToInt(e->e.getItem().getCount()).sum()==1&&drops.stream().filter(e->e.getItem().is(ModBlocks.ICF_COMPONENT_VESSEL_WELDED.get().asItem())).mapToInt(e->e.getItem().getCount()).sum()==1,"Physical dismantle duplicated/lost paid pellet or welded component");h.assertTrue(stale.drain(1,EXECUTE).isEmpty(),"Dismantled owner still exposed retained fluid through a stale raw view");h.succeed();}finally{for(var drop:drops)drop.discard();}
    }
}
