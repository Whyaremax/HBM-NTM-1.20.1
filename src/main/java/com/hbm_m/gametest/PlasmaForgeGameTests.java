package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.MachineFusionPlasmaForgeBlock;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.fusion.*;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.PlasmaForgeRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class PlasmaForgeGameTests {
    private static final BlockPos POS=new BlockPos(24,1,24);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    public static ResourceLocation recipe(String key){return ResourceLocation.fromNamespaceAndPath("hbm_m","plasma_forge/"+key);}
    public static MachineFusionPlasmaForgeBlockEntity build(GameTestHelper h,BlockPos at,Direction facing){h.setBlock(at,ModBlocks.PLASMA_FORGE.get().defaultBlockState().setValue(MachineFusionPlasmaForgeBlock.FACING,facing));var be=(MachineFusionPlasmaForgeBlockEntity)h.getBlockEntity(at);h.assertTrue(be.isFacilityReady(),"Original333-cell PlasmaForge failed assembly");return be;}
    public static void pulse(MachineFusionPlasmaForgeBlockEntity be,long plasma){long time=be.getLevel().getGameTime();if(be.claimFusionTick(time))be.beginFusionTick(time);be.receiveFusionPower(plasma,50,.75F,.25F,1);}
    private static void iron(GameTestHelper h,MachineFusionPlasmaForgeBlockEntity be,int energy){h.assertTrue(be.setSelectedRecipeId(recipe("weldiron")),"Source iron recipe absent");be.getInventory().setStackInSlot(3,new ItemStack(ModItems.PLATE_CAST_IRON.get(),6));h.assertTrue(be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(energy,false)==energy,"Forge rejected finite realFE payment");}
    private static void assertPoolPolicy(GameTestHelper h,MachineFusionPlasmaForgeBlockEntity be){
        var gerald=PlasmaForgeRecipes.get(recipe("gerald"));h.assertTrue(gerald!=null&&ResourceLocation.fromNamespaceAndPath("hbm_m","discover.gerald").equals(gerald.getBlueprintPool())&&!be.isRecipeAvailable(gerald),"Original Gerald discovery pool was removed or is bypassed without a folder");
        var folder=new ItemStack(ModItems.BLUEPRINT_FOLDER.get());com.hbm_m.item.industrial.ItemBlueprintFolder.writeBlueprintPool(folder,"hbm_m:wrong");be.getInventory().setStackInSlot(1,folder);h.assertTrue(!be.isRecipeAvailable(gerald),"Wrong discovery folder unlocked Gerald");
        com.hbm_m.item.industrial.ItemBlueprintFolder.writeBlueprintPool(folder,"hbm_m:discover.gerald");be.getInventory().setStackInSlot(1,folder);h.assertTrue(be.isRecipeAvailable(gerald),"Canonical HBM discovery pool was rejected");
        com.hbm_m.item.industrial.ItemBlueprintFolder.writeBlueprintPool(folder,"discover.gerald");be.getInventory().setStackInSlot(1,folder);h.assertTrue(be.isRecipeAvailable(gerald),"Historical bare HBM discovery pool did not migrate");
        var foreign=new com.hbm_m.recipe.PlasmaForgeRecipe(gerald.getId(),gerald.getItemInputs(),gerald.getFluidInput(),gerald.getOutput(),gerald.getDuration(),gerald.getPowerConsumption(),gerald.getIgnitionPlasma(),ResourceLocation.fromNamespaceAndPath("another_mod","discover.gerald"),null);
        h.assertTrue(!be.isRecipeAvailable(foreign),"Bare HBM compatibility alias unlocked a third-party discovery namespace");
        var fake=new ItemStack(Items.STICK);fake.getOrCreateTag().putString("blueprintPool","hbm_m:discover.gerald");be.getInventory().setStackInSlot(1,fake);h.assertTrue(!be.isRecipeAvailable(gerald),"An arbitrary tagged item impersonated a discovery folder");be.getInventory().setStackInSlot(1,ItemStack.EMPTY);
    }

    @GameTest(template="fusion_facility",batch="plasma_forge",timeoutTicks=130)
    public static void paidNinetyNineTicksPersistAndBackpressureKeepsResourcesUntilLastPaidEpoch(GameTestHelper h){
        var be=build(h,POS,Direction.NORTH);iron(h,be,10000);long[] last={Long.MIN_VALUE};int[] stage={0};
        h.onEachTick(()->{
            long time=h.getLevel().getGameTime();if(time==last[0])return;last[0]=time;
            if(stage[0]==0){pulse(be,1250000);if(be.getWorkUnits()!=99)return;h.assertTrue(be.getEnergyStored()==100&&be.getInventory().getStackInSlot(3).getCount()==6&&be.getInventory().getStackInSlot(15).isEmpty(),"Inputs consumed before whole-cycle completion");var tag=be.saveWithoutMetadata();be.load(tag);be.receiveFusionPower(1250000,50,1,1,1);h.assertTrue(be.getWorkUnits()==99&&be.getEnergyStored()==100&&be.drainPlasmaOutput()==null,"Saved pulse replayed paid work or forwarding");be.getInventory().setStackInSlot(15,new ItemStack(Items.DIRT,64));stage[0]=1;return;}
            if(stage[0]==1){pulse(be,1250000);h.assertTrue(be.getWorkUnits()==99&&be.getEnergyStored()==100&&be.getInventory().getStackInSlot(3).getCount()==6&&!be.isActive(),"Full output erased paid work or spent resources");be.getInventory().setStackInSlot(15,ItemStack.EMPTY);stage[0]=2;return;}
            pulse(be,1250000);h.assertTrue(be.getWorkUnits()==0&&be.getEnergyStored()==0&&be.getInventory().getStackInSlot(3).isEmpty()&&be.getInventory().getStackInSlot(15).is(ModItems.PLATE_WELDED_IRON.get())&&be.getInventory().getStackInSlot(15).getCount()==3,"Actual final100HE epoch failed normalized mass-conserving6cast→3weld cycle");h.succeed();
        });
    }

    @GameTest(template="fusion_facility",batch="plasma_forge",timeoutTicks=30)
    public static void boosterOnlyTicksOnActualWorkAndLocalPauseDoesNotDisableFreshPlasmaForwarding(GameTestHelper h){
        var be=build(h,POS,Direction.NORTH);iron(h,be,0);be.getInventory().setStackInSlot(2,new ItemStack(ModItems.NUGGET_AU198.get()));
        h.runAtTickTime(1,()->{pulse(be,1250000);var forwarded=be.drainPlasmaOutput();h.assertTrue(be.getBooster()==60&&be.getInventory().getStackInSlot(2).isEmpty()&&!be.isActive()&&be.getWorkUnits()==0&&forwarded!=null&&forwarded.plasma()==937500&&forwarded.neutronFlux()==50&&forwarded.red()==.75F&&be.drainPlasmaOutput()==null,"Idle source booster/attenuation/one-shot contract changed");be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(100,false);});
        h.runAtTickTime(2,()->{pulse(be,1250000);h.assertTrue(be.isActive()&&be.getWorkUnits()==4&&be.getEnergyStored()==0&&be.getBooster()==59,"Paid isotope did not produce4x work at unchanged100HE/t");be.setRecoveryPaused(true);});
        h.runAtTickTime(3,()->{pulse(be,1250000);var forwarded=be.drainPlasmaOutput();h.assertTrue(!be.isActive()&&be.getWorkUnits()==4&&be.getBooster()==59&&forwarded!=null&&forwarded.plasma()==937500,"Safe local recovery consumed booster/work or incorrectly disabled physical plasma forwarding");var capturedPower=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);var capturedNative=be.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER).orElseThrow(AssertionError::new);var future=be.saveWithoutMetadata();future.putInt("plasmaForgeVersion",99);be.load(future);h.assertTrue(!be.setRecoveryPaused(false)&&be.drainPlasmaOutput()==null,"Future schema unpaused or restored transient plasma");h.assertTrue(capturedPower.receiveEnergy(100,false)==0&&capturedNative.receiveEnergy(100,false)==0&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent()&&!be.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER).isPresent(),"Future-schema quarantine accepted fresh electricity through old or newly queried views");});
        h.runAtTickTime(4,()->{pulse(be,1250000);h.assertTrue(be.getWorkUnits()==4&&be.getEnergyStored()==0&&be.getBooster()==59&&be.drainPlasmaOutput()==null,"Future schema processed/forwarded quarantined state");h.succeed();});
    }

    @GameTest(template="fusion_facility",batch="plasma_forge")
    public static void fluidExpansionAndSafeRetargetNeverEraseRetainedMaterialOrAcceptForeignStatefulInputs(GameTestHelper h){
        var be=build(h,POS,Direction.NORTH);assertPoolPolicy(h,be);h.assertTrue(be.setSelectedRecipeId(recipe("weldosmiridium"))&&be.getInputTank().getCapacityMb()==64000,"Source32k batch did not expand input to two batches");var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(fluid.fill(new FluidStack(ModFluids.REFORMGAS.getSource(),32000),EXECUTE)==32000,"Expanded source tank rejected actual batch");var before=be.saveWithoutMetadata();h.assertTrue(!be.setSelectedRecipeId(recipe("weldiron"))&&before.equals(be.saveWithoutMetadata()),"Incompatible selection erased retained reformgas/selection/work");be.setRecoveryPaused(true);h.assertTrue(fluid.drain(new FluidStack(ModFluids.REFORMGAS.getSource(),32000),EXECUTE).getAmount()==32000,"Retained whole batch cannot be safely recovered");be.setRecoveryPaused(false);h.assertTrue(be.setSelectedRecipeId(recipe("weldiron")),"Empty recovered tank cannot switch to dry recipe");var tagged=new ItemStack(ModItems.PLATE_CAST_IRON.get(),6);tagged.getOrCreateTag().putInt("paidState",1);h.assertTrue(!be.getInventory().isItemValid(3,tagged),"Stateful foreign/charged material silently became ordinary recipe metal");
        var saved=be.saveWithoutMetadata();saved.putLong("energy",Long.MAX_VALUE);saved.putLong("capacity",Long.MAX_VALUE);saved.putInt("plasmaInput_amount",2100000);saved.putString("plasmaInput_type","minecraft:lava");saved.putInt("plasmaInput_max",Integer.MAX_VALUE);be.load(saved);h.assertTrue(be.isRecoveryPaused()&&be.getInputTank().getFill()==2100000&&be.getInputTank().getCapacityMb()==2000000&&be.getEnergyStored()==MachineFusionPlasmaForgeBlockEntity.MAX_ENERGY_CAPACITY,"Malformed capacity grew unbounded or retained material vanished");h.assertTrue(fluid.drain(new FluidStack(Fluids.LAVA,2100000),EXECUTE).getAmount()==2100000,"Preserved overfull unsupported material is unrecoverable");
        var corrupt=be.saveWithoutMetadata();corrupt.putInt("workUnits",99);corrupt.putString("paidFingerprint","x".repeat(16385));be.load(corrupt);h.assertTrue(be.getWorkUnits()==0&&be.saveWithoutMetadata().getString("paidFingerprint").length()<=16384,"Malformed oversized recipe identity retained counterfeit paid work");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="plasma_forge")
    public static void everyOrientationHasTenPhysicalPortsAndIndependentGenerationSafeAutomation(GameTestHelper h){
        int n=0;for(var facing:Direction.Plane.HORIZONTAL){var be=build(h,new BlockPos(12+(n%2)*25,1,12+(n/2)*25),facing);n++;iron(h,be,100);var block=(MachineFusionPlasmaForgeBlock)be.getBlockState().getBlock();h.assertTrue(block.getStructureHelper().getStructureMap().size()==332,"Original333-cell compound changed");int ports=0;for(var local:block.getStructureHelper().getStructureMap().keySet()){var at=block.getStructureHelper().getRotatedPos(be.getBlockPos(),local,facing);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);if(part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR)continue;ports++;var side=part.getAllowedEnergySides().iterator().next();var fe=part.getCapability(ForgeCapabilities.ENERGY,side).orElseThrow(AssertionError::new);var items=part.getCapability(ForgeCapabilities.ITEM_HANDLER,side).orElseThrow(AssertionError::new);var power=part.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER,side).orElseThrow(AssertionError::new);h.assertTrue(power.energyStorageIdentity()==be&&!part.getCapability(ForgeCapabilities.ENERGY,side.getOpposite()).isPresent()&&!part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent()&&!part.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).isPresent(),"Source physical receiver role/side/store identity changed");h.assertTrue(items.insertItem(0,new ItemStack(Items.STONE),false).getCount()==1&&items.extractItem(3,1,false).isEmpty(),"Automation accessed battery/blueprint or stole fresh input");part.invalidateCaps();part.reviveCaps();h.assertTrue(fe.receiveEnergy(1,false)==0&&power.receiveEnergy(1,false)==0&&items.insertItem(3,new ItemStack(ModItems.PLATE_CAST_IRON.get()),false).getCount()==1,"Captured raw port revived after invalidation");}var inlet=facing.getClockWise();h.assertTrue(ports==10&&be.getFusionPorts().contains(new FusionPort(be.getBlockPos().relative(inlet,5).above(2),inlet,FusionPort.Kind.PLASMA_INPUT))&&be.getFusionPorts().contains(new FusionPort(be.getBlockPos().relative(inlet,-5).above(2),inlet.getOpposite(),FusionPort.Kind.PLASMA_OUTPUT)),"Original left-input/right-output plasma topology changed");}
        h.succeed();
    }

    @GameTest(template="fusion_facility",batch="plasma_forge",timeoutTicks=130)
    public static void genuinePaidFusionRunsBoostedForgeAndAttenuatedPlasmaPowersActualMhd(GameTestHelper h){
        var core=FusionFacilityGameTests.CORE;var torus=FusionFacilityGameTests.buildTorus(h,core);var kly=FusionFacilityGameTests.buildKlystron(h,FusionFacilityGameTests.KLY,Direction.NORTH);FusionFacilityGameTests.cool(h,torus);var forge=build(h,core.east(13),Direction.SOUTH);iron(h,forge,2500);forge.getInventory().setStackInSlot(2,new ItemStack(ModItems.NUGGET_AU198.get()));var mhd=FusionMhdtGameTests.build(h,core.east(25),Direction.EAST);h.assertTrue(mhd.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1500),EXECUTE)==1500,"MHD rejected finite forward-plasma cooling");boolean[] started={false};long[] exported={0};
        h.runAfterDelay(37,()->{FusionFacilityGameTests.fuel(h,torus,"do");FusionFacilityGameTests.ignite(h,kly,250000,25000000,150000);started[0]=true;});
        h.onEachTick(()->{
            if (!started[0]) return;
            exported[0] += mhd.extractEnergy(20_000_000_000_000L, false);
            if (forge.getInventory().getStackInSlot(15).isEmpty()) return;
            started[0] = false;
            h.assertTrue(forge.getInventory().getStackInSlot(15).is(ModItems.PLATE_WELDED_IRON.get())&&forge.getInventory().getStackInSlot(15).getCount()==3&&forge.getInventory().getStackInSlot(3).isEmpty()&&forge.getEnergyStored()==0&&forge.getBooster()==35&&forge.getWorkUnits()==0,"Actual25 paid isotope epochs did not forge exact6cast→3weld/2500HE/25charges");h.assertTrue(torus.getEnergyStored()==7_400_000&&torus.getProcessTanks()[0].getFill()==3750&&kly.getEnergyStored()==18750000&&kly.getAirTank().getFill()==87500,"Forge invented ignition instead of paying25 real source epochs");h.assertTrue(forge.isConnected()&&mhd.isConnected()&&mhd.getPlasmaEnergySync()==937500&&exported[0]==25*15_000_000_000_000L&&mhd.getTanks()[0].getFill()==250&&mhd.getTanks()[1].getFill()==1250,"Physical75% forwarding failed actual downstream MHD energy/coolant conservation");
            torus.setRecoveryPaused(true);
            kly.setRecoveryPaused(true);
            forge.setRecoveryPaused(true);
            MainRegistry.LOGGER.info("HBM_FUSION_RELAY_POWER_PASS 25 ticks exported {} FE", exported[0]);
            h.succeed();
        });
    }

    @GameTest(template="fusion_facility",batch="plasma_forge",timeoutTicks=130)
    public static void twoRealForgesRelayWithinOneEpochAgainstEndpointOrderWithoutAdditionalIgnitionCost(GameTestHelper h){
        var core=new BlockPos(45,1,22);var torus=FusionFacilityGameTests.buildTorus(h,core);var kly=FusionFacilityGameTests.buildKlystron(h,core.north(12),Direction.NORTH);FusionFacilityGameTests.cool(h,torus);
        // Downstream is constructed first and sorts before upstream by world position.
        // A once-through BE tick loop cannot deliver the second forge's pulse in time.
        var second=build(h,core.west(24),Direction.NORTH);var first=build(h,core.west(13),Direction.NORTH);
        for(var forge:new MachineFusionPlasmaForgeBlockEntity[]{first,second}){iron(h,forge,2500);forge.getInventory().setStackInSlot(2,new ItemStack(ModItems.NUGGET_AU198.get()));}
        var mhd=FusionMhdtGameTests.build(h,core.west(36),Direction.WEST);h.assertTrue(mhd.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1500),EXECUTE)==1500,"Chain MHD rejected finite coldPFC");boolean[] started={false};long[] exported={0};
        h.runAfterDelay(37,()->{FusionFacilityGameTests.fuel(h,torus,"do");FusionFacilityGameTests.ignite(h,kly,250000,25000000,150000);started[0]=true;});
        h.onEachTick(()->{
            if(!started[0])return;
            exported[0] += mhd.extractEnergy(20_000_000_000_000L, false);
            if(second.getInventory().getStackInSlot(15).isEmpty())return;started[0]=false;
            for(var forge:new MachineFusionPlasmaForgeBlockEntity[]{first,second})h.assertTrue(forge.getInventory().getStackInSlot(15).is(ModItems.PLATE_WELDED_IRON.get())&&forge.getInventory().getStackInSlot(15).getCount()==3&&forge.getInventory().getStackInSlot(3).isEmpty()&&forge.getEnergyStored()==0&&forge.getBooster()==35&&forge.getWorkUnits()==0,"A two-forge chain repeated/skipped local paid work");
            h.assertTrue(first.getPlasmaEnergySync()==1250000&&second.getPlasmaEnergySync()==937500&&mhd.getPlasmaEnergySync()==703125&&exported[0]==25*11_250_000_000_000L&&mhd.getTanks()[1].getFill()==1250,"Two immediate75% relays lost/duplicated or delayed a source pulse");
            h.assertTrue(first.getLastFusionTick()==second.getLastFusionTick()&&second.getLastFusionTick()==mhd.getLastFusionTick()&&torus.getEnergyStored()==7_400_000&&kly.getEnergyStored()==18750000&&kly.getAirTank().getFill()==87500,"Endpoint iteration order added an epoch or invented additional source ignition");
            torus.setRecoveryPaused(true);kly.setRecoveryPaused(true);first.setRecoveryPaused(true);second.setRecoveryPaused(true);h.succeed();
        });
    }
}
