package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.WatzComponentBlock;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzAssembly;
import com.hbm_m.blockentity.machines.watz.WatzComponentBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzCoreBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzIncidentSavedData;
import com.hbm_m.blockentity.machines.watz.WatzStackSimulation;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.WatzFuelDefinition;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.hbm_m.item.industrial.WatzPellets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real component assemblies, real pump/redstone and original independent segment fuel physics. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class WatzReactorGameTests {
    private static final BlockPos CORE=new BlockPos(12,1,12);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    public static MachineWatzPowerplantBlockEntity buildVessel(ServerLevel level,BlockPos core){
        // A retained QA world may contain a hot earlier fixture. Vanilla's
        // structure clearer or this builder replacing it must not become a
        // new gameplay unsafe-dismantle incident shadowing the test's fresh
        // assembly. This cancellation/reset is test-only and exact-core scoped.
        var journal=WatzIncidentSavedData.getIfPresent(level);var prior=journal==null?null:journal.forController(core);
        if(prior!=null){journal.cancel(prior);ExplosionService.get(level.getServer()).cancel(prior);}
        WatzAssembly.mutate(()->{
            if(level.getBlockState(core.above(3)).is(ModBlocks.WATZ_PUMP.get())){
                level.setBlock(core.above(3),Blocks.AIR.defaultBlockState(),3);
                if(level.getBlockState(core.above(5)).is(Blocks.REDSTONE_BLOCK))level.setBlock(core.above(5),Blocks.AIR.defaultBlockState(),3);
            }
            for(var cell:WatzAssembly.layout())level.setBlock(core.offset(cell.offset()),Blocks.AIR.defaultBlockState(),3);
        });
        for(var cell:WatzAssembly.layout()){
            var state=WatzAssembly.component(cell.kind()).defaultBlockState();if(cell.kind()==WatzAssembly.Kind.END)state=state.setValue(WatzComponentBlock.BOLTED,true);
            level.setBlock(core.offset(cell.offset()),state,3);
        }
        if(!WatzStackSimulation.assemble(level,core)||!(level.getBlockEntity(core) instanceof MachineWatzPowerplantBlockEntity be))throw new AssertionError("Original111-cell WATZ fixture did not assemble at "+core+"; pending="+(journal!=null&&journal.hasPendingController(core)));
        return be;
    }
    private static MachineWatzPowerplantBlockEntity build(GameTestHelper h,BlockPos pos){return buildVessel(h.getLevel(),h.absolutePos(pos));}
    private static ItemStack fresh(WatzFuelDefinition kind,double remaining){var stack=WatzPellets.stack(kind,WatzPelletItem.State.FRESH,1);WatzPelletItem.setYield(stack,remaining);return stack;}
    private static void powered(GameTestHelper h,BlockPos top){h.setBlock(top.above(3),ModBlocks.WATZ_PUMP.get());h.setBlock(top.above(5),Blocks.REDSTONE_BLOCK);}
    private static void off(GameTestHelper h,BlockPos top){h.setBlock(top.above(5),Blocks.AIR);}
    private static void tick(MachineWatzPowerplantBlockEntity be){MachineWatzPowerplantBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static boolean spent(ItemStack stack,WatzFuelDefinition type){return stack.getCount()==1&&stack.getItem() instanceof WatzPelletItem pellet&&pellet.state()==WatzPelletItem.State.DEPLETED&&pellet.definition()==type;}

    @GameTest(template="solar_facility",batch="watz_reactor")
    public static void originalComponentBillAndBoltedShellAreRequiredInsteadOfAnEmptyWholeController(GameTestHelper h){
        long elements=WatzAssembly.layout().stream().filter(cell->cell.kind()==WatzAssembly.Kind.ELEMENT).count();
        long coolers=WatzAssembly.layout().stream().filter(cell->cell.kind()==WatzAssembly.Kind.COOLER).count();
        long ends=WatzAssembly.layout().stream().filter(cell->cell.kind()==WatzAssembly.Kind.END).count();
        h.assertTrue(WatzAssembly.layout().size()==111&&elements==36&&coolers==26&&ends==48,"Original rounded7x7x3 material bill changed");
        var core=h.absolutePos(CORE);
        for(var cell:WatzAssembly.layout())h.getLevel().setBlock(core.offset(cell.offset()),WatzAssembly.component(cell.kind()).defaultBlockState(),3);
        h.assertTrue(!WatzStackSimulation.assemble(h.getLevel(),core)&&h.getLevel().getBlockEntity(core) instanceof WatzCoreBlockEntity,"Unbolted casing was accepted as a complete vessel");
        var adminPos=new BlockPos(30,1,8);h.setBlock(adminPos,ModBlocks.WATZ_POWERPLANT.get());var admin=(MachineWatzPowerplantBlockEntity)h.getBlockEntity(adminPos);
        admin.getInventory().setStackInSlot(0,fresh(WatzFuelDefinition.SCHRABIDIUM,100));tick(admin);
        h.assertTrue(!admin.isAssembled()&&!admin.isOn()&&admin.getHeat()==0&&!WatzStackSimulation.isFormed(admin)
                &&WatzPelletItem.getYield(admin.getInventory().getStackInSlot(0))==100&&!admin.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Published empty admin block fabricated a free working reactor");h.succeed();
    }

    @GameTest(template="solar_facility",batch="watz_reactor")
    public static void finalBurnAndAbsorberWorkAreClampedToRemainingYieldAndRequireThePhysicalPump(GameTestHelper h){
        var be=build(h,CORE);be.getInventory().setStackInSlot(0,fresh(WatzFuelDefinition.SCHRABIDIUM,1));be.getInventory().setStackInSlot(1,fresh(WatzFuelDefinition.BORON,3));
        powered(h,CORE);tick(be);
        h.assertTrue(be.isOn()&&be.getHeat()==22&&be.getFlux()==2001&&be.getTanks()[2].isEmpty()
                &&spent(be.getInventory().getStackInSlot(0),WatzFuelDefinition.SCHRABIDIUM)&&spent(be.getInventory().getStackInSlot(1),WatzFuelDefinition.BORON),"Last-tick burn/absorption exceeded actual1+3remaining yield");
        h.assertTrue(!be.getCapability(ForgeCapabilities.ENERGY).isPresent()&&!be.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR).isPresent(),"Thermal WATZ gained invented direct electrical conversion");
        off(h,CORE);h.assertTrue(be.safeRecovery(),"Cold reactor with its real pump off cannot be recovered");h.succeed();
    }

    @GameTest(template="solar_facility",batch="watz_reactor")
    public static void coolingIsBottomFirstFluxIsIndependentAndBothTickOrdersConsumeTheStackOnlyOnce(GameTestHelper h){
        var lower=build(h,CORE);var upper=build(h,CORE.above(3));powered(h,CORE.above(3));
        upper.setSimulation(3000,0,0,false);lower.setSimulation(3000,0,0,false);
        upper.getInventory().setStackInSlot(0,fresh(WatzFuelDefinition.SCHRABIDIUM,1));lower.getInventory().setStackInSlot(1,fresh(WatzFuelDefinition.MEU,500_000_000));
        h.assertTrue(upper.transferFluid(ModFluids.COOLANT.getSource(),0,1)==0,"Actual stack top rejected its finite coolant");
        tick(lower);
        h.assertTrue(lower.getHeat()==2673&&upper.getHeat()==2989&&lower.getFlux()==0&&upper.getFlux()==2001
                &&lower.getTanks()[1].getFill()==1&&upper.getTanks()[1].isEmpty()
                &&upper.getSharedTanks()[1].getFill()==1&&upper.getSharedTanks()[1].getCapacityMb()==128_000
                &&spent(lower.getInventory().getStackInSlot(0),WatzFuelDefinition.SCHRABIDIUM)&&upper.getInventory().getStackInSlot(0).isEmpty()
                &&WatzPelletItem.getYield(lower.getInventory().getStackInSlot(1))==500_000_000,"Stack reaction order leaked flux, lost gravity products or cooled the top first");
        var topSaved=upper.saveWithoutMetadata();var bottomSaved=lower.saveWithoutMetadata();tick(upper);tick(lower);
        h.assertTrue(topSaved.equals(upper.saveWithoutMetadata())&&bottomSaved.equals(lower.saveWithoutMetadata()),"Placement/ticker order ran a shared stack twice in one actual game tick");
        off(h,CORE.above(3));h.succeed();
    }

    @GameTest(template="solar_facility",batch="watz_reactor")
    public static void incompatibleRetainedFluidsAndFullHotOutputBlockCoolingNotFissionOrRecovery(GameTestHelper h){
        var first=build(h,CORE);first.getTanks()[0].conform(Fluids.LAVA);first.getTanks()[0].fillMb(Fluids.LAVA,10);first.getTanks()[1].conform(Fluids.WATER);first.getTanks()[1].fillMb(Fluids.WATER,20);
        first.getInventory().setStackInSlot(0,fresh(WatzFuelDefinition.SCHRABIDIUM,200));powered(h,CORE);tick(first);
        h.assertTrue(first.isOn()&&first.getHeat()==3960&&first.getTanks()[0].getStoredFluid()==Fluids.LAVA&&first.getTanks()[0].getFill()==10
                &&first.getTanks()[1].getStoredFluid()==Fluids.WATER&&first.getTanks()[1].getFill()==20&&first.getTanks()[2].getFill()==1
                &&spent(first.getInventory().getStackInSlot(0),WatzFuelDefinition.SCHRABIDIUM),"Wrong coolant/hot fluid created a false SCRAM or was relabeled/voided");
        var output=first.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);
        var recovered=output.drain(new FluidStack(Fluids.WATER,20),EXECUTE);
        h.assertTrue(recovered.getFluid()==Fluids.WATER&&recovered.getAmount()==20&&first.getTanks()[1].isEmpty(),"Actual retained incompatible hot fluid is not recoverable");
        var other=new BlockPos(29,1,12);var second=build(h,other);second.getTanks()[0].fillMb(ModFluids.COOLANT.getSource(),10);second.getTanks()[1].fillMb(ModFluids.COOLANT_HOT.getSource(),64_000);
        second.setSimulation(30_000,0,0,false);second.getInventory().setStackInSlot(0,fresh(WatzFuelDefinition.SCHRABIDIUM,200));powered(h,other);tick(second);
        double burn=Math.min(200,WatzFuelDefinition.SCHRABIDIUM.burn(2000,30_000));int expectedHeat=(int)(((int)(30_000+20*burn))*.99D);
        h.assertTrue(second.getHeat()==expectedHeat&&second.getHeat()>29_700&&second.getTanks()[0].getFill()==10&&second.getTanks()[1].getFill()==64_000
                &&second.getTanks()[2].getFill()==Math.round(burn*WatzFuelDefinition.SCHRABIDIUM.mudContent())
                &&WatzPelletItem.getYield(second.getInventory().getStackInSlot(0))==200-burn&&second.getFlux()==2000+burn,
                "Full hot output paused fuel reaction or lost fluid: heat="+second.getHeat()+", expected="+expectedHeat+", remaining="+WatzPelletItem.getYield(second.getInventory().getStackInSlot(0)));
        off(h,CORE);off(h,other);h.succeed();
    }

    @GameTest(template="solar_facility",batch="watz_reactor")
    public static void lockMasksAreCopiedSingleItemInsertionIsExactAndStaleRootAndPartViewsStayDead(GameTestHelper h){
        var be=build(h,CORE);var pellet=fresh(WatzFuelDefinition.MEU,500_000_000);be.getInventory().setStackInSlot(0,pellet);be.setLocked(true);
        WatzPelletItem.setYield(pellet,10);var copied=be.getLock(0);WatzPelletItem.setYield(copied,2);
        h.assertTrue(WatzPelletItem.getYield(be.getLock(0))==500_000_000,"Lock mask aliased live pellet tags or a returned query");
        be.getInventory().setStackInSlot(0,ItemStack.EMPTY);var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var many=WatzPellets.stack(WatzFuelDefinition.MEU,WatzPelletItem.State.FRESH,64);var before=be.saveWithoutMetadata();
        h.assertTrue(items.insertItem(0,many,true).getCount()==63&&before.equals(be.saveWithoutMetadata())&&items.insertItem(0,many,false).getCount()==63
                &&be.getInventory().getStackInSlot(0).getCount()==1&&items.extractItem(0,1,false).isEmpty()
                &&items.insertItem(1,fresh(WatzFuelDefinition.HES,10),false).getCount()==1,"One-item/matching-kind automation contract or simulation conservation failed");
        var part=(WatzComponentBlockEntity)h.getLevel().getBlockEntity(be.getBlockPos().above(2));
        var partFluid=part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);
        var partItems=part.getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.UP).orElseThrow(AssertionError::new);
        h.assertTrue(!part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).isPresent()&&!part.getCapability(ForgeCapabilities.ENERGY,Direction.UP).isPresent(),"Original top component gained illicit faces/power");
        be.invalidateCaps();be.reviveCaps();
        h.assertTrue(items.insertItem(0,many,false).getCount()==64&&partFluid.fill(new FluidStack(ModFluids.COOLANT.getSource(),1),EXECUTE)==0
                &&partItems.insertItem(0,many,false).getCount()==64,"Stale component capability delegated into a revived controller generation");
        var current=part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);
        h.assertTrue(current.fill(new FluidStack(ModFluids.COOLANT.getSource(),1),EXECUTE)==1&&be.getTanks()[0].getFill()==1,"Fresh top component lost its real coolant port");h.succeed();
    }

    @GameTest(template="solar_facility",batch="watz_reactor")
    public static void independentSnapshotsPreserveFuelLocksHeatFluxAndAllThreeFluidIdentities(GameTestHelper h){
        var be=build(h,CORE);var fuel=fresh(WatzFuelDefinition.SCHRABIDIUM,123);be.getInventory().setStackInSlot(0,fuel);be.setLocked(true);
        be.getTanks()[0].fillMb(ModFluids.COOLANT.getSource(),42);be.getTanks()[1].fillMb(ModFluids.COOLANT_HOT.getSource(),7);be.getTanks()[2].fillMb(ModFluids.WATZ.getSource(),3);
        be.setSimulation(123_456,1000.25,1234.5,true);var saved=be.saveWithoutMetadata();var independent=saved.copy();
        WatzPelletItem.setYield(fuel,0);for(var tank:be.getTanks())tank.drainMb(tank.getFill());
        h.assertTrue(saved.equals(independent),"Save snapshot retained live fuel/lock/fluid aliases");
        var restored=new MachineWatzPowerplantBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(saved);
        h.assertTrue(restored.getHeat()==123_456&&restored.getFlux()==2234.75&&restored.isLocked()&&restored.isOn()
                &&WatzPelletItem.getYield(restored.getInventory().getStackInSlot(0))==123&&WatzPelletItem.getYield(restored.getLock(0))==123
                &&restored.getTanks()[0].getFill()==42&&restored.getTanks()[1].getFill()==7&&restored.getTanks()[2].getFill()==3,"Independent reload lost real segment state");
        tick(restored);h.assertTrue(restored.getHeat()==123_456&&WatzPelletItem.getYield(restored.getInventory().getStackInSlot(0))==123,"A detached NBT clone injected a second authoritative stack tick");h.succeed();
    }

    @GameTest(template="solar_facility",batch="watz_reactor")
    public static void actualSurvivalBoltingAndColdDismantlingRefundPaidMaterialsOnceAndKeepPortableCoreFluids(GameTestHelper h){
        var level=h.getLevel();var core=h.absolutePos(CORE);
        for(var cell:WatzAssembly.layout())level.setBlock(core.offset(cell.offset()),WatzAssembly.component(cell.kind()).defaultBlockState(),3);
        var player=CompatibilityGameTests.makeHeadlessPlayer(h,core.above(5));
        try{
            player.setGameMode(GameType.SURVIVAL);player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.BOLTGUN.get()));
            for(int slot=9;slot<12;slot++)player.getInventory().setItem(slot,new ItemStack(ModItems.BOLT_DURA.get(),64));
            for(var cell:WatzAssembly.layout())if(cell.kind()==WatzAssembly.Kind.END){var at=core.offset(cell.offset());var hit=new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false);
                h.assertTrue(level.getBlockState(at).use(level,player,InteractionHand.MAIN_HAND,hit).consumesAction(),"Actual boltgun/casing interaction did not consume its original four DURA bolts");}
            int retainedBolts=0;for(int slot=0;slot<player.getInventory().getContainerSize();slot++)if(player.getInventory().getItem(slot).is(ModItems.BOLT_DURA.get()))retainedBolts+=player.getInventory().getItem(slot).getCount();
            h.assertTrue(retainedBolts==0&&WatzStackSimulation.assemble(level,core),"Assembly did not require all192 real paid bolts");
            var be=(MachineWatzPowerplantBlockEntity)level.getBlockEntity(core);be.getInventory().setStackInSlot(0,fresh(WatzFuelDefinition.HES,42));be.setLocked(true);
            h.assertTrue(be.transferFluid(ModFluids.COOLANT.getSource(),0,123)==0&&be.safeRecovery(),"Cold source fixture rejected actual retained coolant");
            var broken=core.offset(3,0,0);level.destroyBlock(broken,true);
            h.assertTrue(level.getBlockEntity(core) instanceof WatzCoreBlockEntity&&((WatzCoreBlockEntity)level.getBlockEntity(core)).getRetainedState().getInt("t0_amount")==123,"Cold dismantling erased retained fluid instead of returning a detached core");
            var drops=level.getEntitiesOfClass(ItemEntity.class,new AABB(core).inflate(8));
            h.assertTrue(count(drops,new ItemStack(ModItems.BOLT_DURA.get()))==192&&count(drops,new ItemStack(ModBlocks.WATZ_END.get()))==1
                    &&count(drops,fresh(WatzFuelDefinition.HES,42))==1,"Dismantling duplicated/lost paid bolts, broken component or installed fuel");
            level.destroyBlock(core,true);var all=level.getEntitiesOfClass(ItemEntity.class,new AABB(core).inflate(8));
            var portable=all.stream().map(ItemEntity::getItem).filter(stack->stack.is(ModBlocks.STRUCT_WATZ_CORE.get().asItem())).findFirst().orElseThrow();
            h.assertTrue(portable.hasTag()&&portable.getTag().getCompound("BlockEntityTag").getCompound("RetainedWatz").getInt("t0_amount")==123
                    &&count(all,new ItemStack(ModItems.BOLT_DURA.get()))==192&&count(all,fresh(WatzFuelDefinition.HES,42))==1,"Detached-core pickup lost fluid or repeated prior fuel/bolt refunds");
        }finally{player.discard();}h.succeed();
    }
    private static int count(List<ItemEntity> entities,ItemStack expected){return entities.stream().map(ItemEntity::getItem).filter(stack->stack.is(expected.getItem())).mapToInt(ItemStack::getCount).sum();}

    @GameTest(template="solar_facility",batch="watz_reactor")
    public static void unownedAndUnloadedAssemblyChecksNeverForceTerrain(GameTestHelper h){
        var distant=new BlockPos(23_000_000,200,-23_000_000);var level=h.getLevel();h.assertTrue(!level.hasChunkAt(distant),"No-force fixture unexpectedly loaded");
        var detached=new MachineWatzPowerplantBlockEntity(distant,ModBlocks.WATZ_POWERPLANT.get().defaultBlockState());detached.setLevel(level);
        h.assertTrue(!WatzStackSimulation.assemble(level,distant)&&!WatzStackSimulation.isFormed(detached)
                &&detached.getDemand(ModFluids.COOLANT.getSource(),0)==0&&!level.hasChunkAt(distant),"Bounded component/stack lookup forced unloaded chunks");h.succeed();
    }

    @GameTest(template="solar_facility",batch="watz_reactor")
    public static void sharedWasteOverflowCommitsOnlyTheTopFailureAndPreservesTheLowerReactor(GameTestHelper h){
        var lower=build(h,CORE);var upper=build(h,CORE.above(3));
        upper.getInventory().setStackInSlot(0,fresh(WatzFuelDefinition.SCHRABIDIUM,200));lower.getInventory().setStackInSlot(7,fresh(WatzFuelDefinition.MEU,99));
        upper.getTanks()[2].fillMb(ModFluids.WATZ.getSource(),64_000);lower.getTanks()[2].fillMb(ModFluids.WATZ.getSource(),64_000);powered(h,CORE.above(3));
        tick(lower);var id=upper.getFailureId();var journal=WatzIncidentSavedData.get(h.getLevel());
        try{
            h.assertTrue(id!=null&&journal.isPending(id)&&lower.getFailureId()==null
                    &&lower.getTanks()[2].getFill()==64_000&&WatzPelletItem.getYield(lower.getInventory().getStackInSlot(7))==99
                    &&spent(lower.getInventory().getStackInSlot(0),WatzFuelDefinition.SCHRABIDIUM)
                    &&!WatzStackSimulation.pumpOn(h.getLevel(),lower),"Overflow paused/voided waste or consumed every lower segment instead of ejecting only the original top head");
            h.assertTrue(upper.getAutomationItems().extractItem(0,1,false).isEmpty()&&!upper.safeRecovery(),"Pending failure still exposes refund/fuel extraction");
        }finally{if(id!=null)journal.cancel(id);off(h,CORE.above(3));}h.succeed();
    }

    @GameTest(template="solar_facility",batch="watz_reactor")
    public static void incompatibleMudCapacityCannotBecomeAFreeScramOrDiscardGeneratedWaste(GameTestHelper h){
        var be=build(h,CORE);be.getTanks()[2].conform(Fluids.WATER);be.getTanks()[2].fillMb(Fluids.WATER,20);
        be.getInventory().setStackInSlot(0,fresh(WatzFuelDefinition.SCHRABIDIUM,200));powered(h,CORE);tick(be);var id=be.getFailureId();
        try{
            h.assertTrue(id!=null&&be.getHeat()==3960&&be.getTanks()[2].getStoredFluid()==Fluids.WATER&&be.getTanks()[2].getFill()==20
                    &&spent(be.getInventory().getStackInSlot(0),WatzFuelDefinition.SCHRABIDIUM),"Incompatible retained mud silently paused fission or discarded/retyped the new waste");
        }finally{if(id!=null)WatzIncidentSavedData.get(h.getLevel()).cancel(id);off(h,CORE);}h.succeed();
    }

    @GameTest(template="solar_facility",batch="watz_reactor",timeoutTicks=100)
    public static void actualServerTickersDriveTwoPhysicalSegmentsAndRedstoneShutdownWithoutDirectElectricity(GameTestHelper h){
        var lower=build(h,CORE);var upper=build(h,CORE.above(3));
        for(var be:List.of(lower,upper))for(int slot=0;slot<4;slot++)be.getInventory().setStackInSlot(slot,fresh(WatzFuelDefinition.HES,500_000_000));
        h.assertTrue(upper.transferFluid(ModFluids.COOLANT.getSource(),0,100_000)==0,"Real top port cannot fill pooled coolant");powered(h,CORE.above(3));
        h.runAfterDelay(15,()->{
            h.assertTrue(upper.isOn()&&lower.isOn()&&upper.getHeat()>0&&lower.getHeat()>0
                    &&upper.getTanks()[0].getFill()+lower.getTanks()[0].getFill()+upper.getTanks()[1].getFill()+lower.getTanks()[1].getFill()==100_000
                    &&upper.getTanks()[1].getFill()+lower.getTanks()[1].getFill()>0,"Actual registered tickers did not run the shared cooled thermal facility");
            double before=0;for(var be:List.of(lower,upper))for(int slot=0;slot<4;slot++)before+=WatzPelletItem.getYield(be.getInventory().getStackInSlot(slot));
            final double remaining=before;off(h,CORE.above(3));
            h.runAfterDelay(2,()->{
                double after=0;for(var be:List.of(lower,upper))for(int slot=0;slot<4;slot++)after+=WatzPelletItem.getYield(be.getInventory().getStackInSlot(slot));
                h.assertTrue(!upper.isOn()&&!lower.isOn()&&after==remaining&&upper.getFlux()==0&&lower.getFlux()==0
                        &&!upper.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Real pump redstone-off failed to shut down fission or reactor fabricated FE");h.succeed();
            });
        });
    }
}
