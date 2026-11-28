package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.FusionAttachmentBlock;
import com.hbm_m.block.machines.fusion.MachineFusionBreederBlock;
import com.hbm_m.blockentity.machines.fusion.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.FusionBreederMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.network.FusionBreederControlC2SPacket;
import com.hbm_m.recipe.FusionBreederRecipes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FusionBreederGameTests {
    private static final BlockPos POS=new BlockPos(10,1,8);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    public static MachineFusionBreederBlockEntity place(GameTestHelper h,BlockPos pos,Direction facing){h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.BREEDER_FUSION.get().defaultBlockState().setValue(MachineFusionBreederBlock.FACING,facing));var be=(MachineFusionBreederBlockEntity)h.getBlockEntity(pos);h.assertTrue(be.isFacilityReady(),"Source60-cell breeder failed actual physical assembly");return be;}
    private static IFluidHandler fluid(MachineFusionBreederBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}
    /** Finite trusted-server neutron contract probe, not a survival/reactor simulation shortcut. */
    private static void pulse(GameTestHelper h,MachineFusionBreederBlockEntity be,double flux){long epoch=h.getLevel().getGameTime();if(be.claimFusionTick(epoch))be.beginFusionTick(epoch);be.receiveFusionPower(0,flux,1,.2F,.6F);}
    @GameTest(template="solar_facility",batch="fusion_breeder")
    public static void originalSixtyCellsAndFiveRotatedPhysicalItemFluidFacesNeverAdvertiseForgePower(GameTestHelper h){
        for(var facing:Direction.Plane.HORIZONTAL){var be=place(h,POS,facing);var block=(MachineFusionBreederBlock)be.getBlockState().getBlock();
            h.assertTrue(block.getStructureHelper().getStructureMap().size()==59&&be.getInventory().getSlots()==3&&be.getTanks()[0].getMaxFill()==16000&&be.getTanks()[1].getMaxFill()==16000
                    &&!be.receivesFusionPower()&&be.receivesFusionNeutrons()&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Breeder changed source body/buffers or became a plasma/FE consumer");
            var side=facing.getClockWise();for(int forward:new int[]{0,1})for(int sign:new int[]{-1,1}){var outward=sign==1?side:side.getOpposite();var part=h.getLevel().getBlockEntity(be.getBlockPos().relative(facing,forward).relative(outward));h.assertTrue(part!=null&&part.getCapability(ForgeCapabilities.FLUID_HANDLER,outward).isPresent()&&part.getCapability(ForgeCapabilities.ITEM_HANDLER,outward).isPresent()
                        &&!part.getCapability(ForgeCapabilities.FLUID_HANDLER,outward.getOpposite()).isPresent()&&!part.getCapability(ForgeCapabilities.ENERGY,outward).isPresent(),"Source breeder lateral port rotation/inventory/energy contract changed");}
            var top=h.getLevel().getBlockEntity(be.getBlockPos().relative(facing,2).above(2));h.assertTrue(top!=null&&top.getCapability(ForgeCapabilities.FLUID_HANDLER,facing).isPresent(),"Source breeder front-top port is absent");
        }h.succeed();
    }
    @GameTest(template="solar_facility",batch="fusion_breeder",timeoutTicks=100)
    public static void everyBoundOriginalSolidAndLiquidNeedsStrictlyMoreThanTenThousandAndCommitsOncePerEpoch(GameTestHelper h){
        var be=place(h,POS,Direction.NORTH);var rows=new ArrayList<Object>();for(var row:FusionBreederRecipes.solids())if(!FusionBreederRecipes.boundInputs(row).isEmpty())rows.add(row);rows.addAll(FusionBreederRecipes.liquids());
        h.assertTrue(FusionBreederRecipes.solids().size()==17&&FusionBreederRecipes.liquids().size()==3&&rows.size()>=19&&FusionBreederRecipes.unsupportedSourceRows().size()==3,"Bound source breeder catalog lost actual coal-tar rows or invented unavailable C4/sword forms");
        h.assertTrue(FusionBreederRecipes.solidFor(new ItemStack(net.minecraft.world.item.Items.BARRIER))==null,"A synthetic empty-tag barrier became real irradiation feedstock");
        int[] index={0},stage={0};long[] epoch={Long.MIN_VALUE};
        h.onEachTick(()->{long now=h.getLevel().getGameTime();if(epoch[0]==now)return;epoch[0]=now;var row=rows.get(index[0]);
            if(stage[0]==0){
                if(row instanceof FusionBreederRecipes.Solid solid)be.getInventory().setStackInSlot(1,FusionBreederRecipes.boundInputs(solid).get(0).copyWithCount(1));
                else{var liquid=(FusionBreederRecipes.Liquid)row;h.assertTrue(be.setSelectedFluid(liquid.input())&&fluid(be).fill(new FluidStack(liquid.input(),liquid.inputAmount()),EXECUTE)==liquid.inputAmount(),"Original breeder liquid selection/input failed");}
                pulse(h,be,10000);h.assertTrue(be.getProgress()==10000&&be.getTanks()[1].isEmpty()&&be.getInventory().getStackInSlot(2).isEmpty(),"Strict10000 boundary transaction failed: row="+row+", selectedSolid="+be.getCurrentSolid()+", selectedLiquid="+be.getCurrentLiquid()+", progress="+be.getProgress()+", input="+be.getInventory().getStackInSlot(1)+", output="+be.getInventory().getStackInSlot(2)+", gas="+be.getTanks()[1].getStoredFluid()+"/"+be.getTanks()[1].getFill());var saved=be.saveWithoutMetadata();be.receiveFusionPower(0,10000,1,1,1);h.assertTrue(saved.equals(be.saveWithoutMetadata()),"Duplicate neutron delivery reused the same server epoch");stage[0]=1;return;
            }
            pulse(h,be,.001);h.assertTrue(be.getProgress()==0,"Completed source breeding did not discard overshoot as the original does");
            if(row instanceof FusionBreederRecipes.Solid solid){h.assertTrue(be.getInventory().getStackInSlot(1).isEmpty()&&ItemStack.matches(be.getInventory().getStackInSlot(2),solid.itemOutput()),"Original solid breeding changed its exact input/output identity");be.getInventory().setStackInSlot(2,ItemStack.EMPTY);if(solid.fluidAmount()>0){var out=fluid(be).drain(new FluidStack(solid.fluidOutput(),solid.fluidAmount()),EXECUTE);h.assertTrue(out.getAmount()==solid.fluidAmount(),"Solid irradiation lost its original fluid coproduct");}}
            else{var liquid=(FusionBreederRecipes.Liquid)row;h.assertTrue(be.getTanks()[0].isEmpty()&&fluid(be).drain(new FluidStack(liquid.output(),liquid.outputAmount()),EXECUTE).getAmount()==liquid.outputAmount(),"Original fluid irradiation lost its exact1000→1000 batch");}
            stage[0]=0;if(++index[0]==rows.size()){h.succeed();}
        });
    }
    @GameTest(template="solar_facility",batch="fusion_breeder",timeoutTicks=60)
    public static void paidNeutronsSurviveBackpressureAndReloadButNotTransientReplayOrStaleCapabilityViews(GameTestHelper h){
        var holder=new MachineFusionBreederBlockEntity[]{place(h,POS,Direction.NORTH)};var be=holder[0];be.getInventory().setStackInSlot(1,new ItemStack(ModItems.LITHIUM.get()));pulse(h,be,2500.5);
        h.assertTrue(be.getProgress()==2500.5,"Finite neutron exposure was not actually accumulated");be.getTanks()[1].fillMb(ModFluids.TRITIUM.getSource(),16000);var saved=be.saveWithoutMetadata();
        var staleFluid=fluid(be);var staleItems=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);be.getInventory().setStackInSlot(1,ItemStack.EMPTY);holder[0]=place(h,POS,Direction.NORTH);holder[0].load(saved);be=holder[0];
        h.assertTrue(be.getProgress()==2500.5&&be.getNeutronEnergy()==0&&staleFluid.drain(16000,EXECUTE).isEmpty()&&staleItems.insertItem(1,new ItemStack(ModItems.LITHIUM.get()),false).getCount()==1,"Reload lost paid work, banked a transient pulse or resurrected old raw ports");
        be.receiveFusionPower(0,1000000,1,1,1);h.assertTrue(be.getProgress()==2500.5&&be.getTanks()[1].getFill()==16000,"Saved epoch replay advanced blocked paid work");
        long before=h.getLevel().getGameTime();int[] stage={0};h.onEachTick(()->{if(h.getLevel().getGameTime()<=before)return;var current=holder[0];
            if(stage[0]==0){pulse(h,current,1000000);h.assertTrue(current.getProgress()==2500.5&&current.getTanks()[1].getFill()==16000,"Output backpressure erased work or accepted overflowing tritium");h.assertTrue(fluid(current).drain(new FluidStack(ModFluids.TRITIUM.getSource(),16000),EXECUTE).getAmount()==16000,"Actual output recovery failed");stage[0]=1;return;}
            pulse(h,current,7500);h.assertTrue(current.getProgress()==0&&current.getTanks()[1].getFill()==1000&&current.getInventory().getStackInSlot(1).isEmpty(),"Backpressure recovery did not finish exactly one real lithium→1000tritium cycle");
            var old=fluid(current);current.invalidateCaps();current.reviveCaps();h.assertTrue(old.drain(1000,EXECUTE).isEmpty()&&fluid(current).drain(1000,EXECUTE).getAmount()==1000,"Revivable breeder fluid capabilities leaked through an old raw view");
            var future=current.saveWithoutMetadata();future.putInt("fusionBreederVersion",2);future.putDouble("progress",Double.NaN);future.putLong("energy",Long.MAX_VALUE);future.putLong("capacity",Long.MAX_VALUE);current.load(future);
            h.assertTrue(current.isRecoveryPaused()&&!current.setRecoveryPaused(false)&&current.getEnergyStored()==0&&!current.getCapability(ForgeCapabilities.ENERGY).isPresent()&&current.getProgress()==0,"Future/corrupt neutron state became usable energy or valid paid work");h.succeed();
        });
    }
    @GameTest(template="solar_facility",batch="fusion_breeder")
    public static void originalMenuKeepsExactDoubleNeutronWordsAndRecoveryButtonRequiresTheLiveNearbyMenu(GameTestHelper h){
        var be=place(h,POS,Direction.NORTH);be.getInventory().setStackInSlot(1,new ItemStack(ModItems.LITHIUM.get()));pulse(h,be,.125);var player=CompatibilityGameTests.makeHeadlessPlayer(h,be.getBlockPos().above(2));
        try{h.assertTrue(!FusionBreederControlC2SPacket.apply(player,be.getBlockPos(),true),"Closed breeder menu accepted recovery packets");var menu=new FusionBreederMenu(74,player.getInventory(),be);player.containerMenu=menu;
            h.assertTrue(menu.slots.size()==39&&menu.getProgress()==.125&&menu.getNeutronEnergy()==.125&&menu.getCapacity()==10000,"Source breeder slots or lossless double telemetry changed");
            h.assertTrue(FusionBreederControlC2SPacket.apply(player,be.getBlockPos(),true)&&be.isRecoveryPaused()&&!FusionBreederControlC2SPacket.apply(player,be.getBlockPos().east(),false),"Authenticated recovery toggle failed or accepted the wrong target");
            h.getLevel().removeBlock(be.getBlockPos(),false);h.assertTrue(!menu.stillValid(player)&&!FusionBreederControlC2SPacket.apply(player,be.getBlockPos(),false),"Removed breeder retained a writable stale GUI");
        }finally{player.discard();}h.succeed();
    }
    @GameTest(template="fusion_facility",batch="fusion_breeder",timeoutTicks=320)
    public static void realPaidFusionNeutronsBreedLithiumWithoutSplittingBoilerPlasmaAndBootstrapDtFuel(GameTestHelper h){
        var core=FusionFacilityGameTests.CORE;var torus=FusionFacilityGameTests.buildTorus(h,core);var kly=FusionFacilityGameTests.buildKlystron(h,FusionFacilityGameTests.KLY,Direction.NORTH);FusionFacilityGameTests.cool(h,torus);
        var breeder=place(h,core.west(10),Direction.WEST);breeder.getInventory().setStackInSlot(1,new ItemStack(ModItems.LITHIUM.get()));
        h.setBlock(core.east(12),ModBlocks.BOILER_FUSION.get().defaultBlockState().setValue(FusionAttachmentBlock.FACING,Direction.EAST));var boiler=(MachineFusionBoilerBlockEntity)h.getBlockEntity(core.east(12));
        h.assertTrue(boiler.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,32000),EXECUTE)==32000,"Actual boiler refused secondary-loop water");
        boolean[] started={false};long[] epoch={Long.MIN_VALUE};int[] paid={0},stage={0};
        h.runAfterDelay(37,()->{FusionFacilityGameTests.fuel(h,torus,"do");FusionFacilityGameTests.ignite(h,kly,250000,13000000,80000);started[0]=true;});
        h.onEachTick(()->{if(!started[0]||torus.getLastFusionTick()==epoch[0])return;epoch[0]=torus.getLastFusionTick();if(!torus.isActive())return;
            if(stage[0]==1){h.assertTrue(torus.getCurrentRecipe().id().equals(FusionFacilityGameTests.phase("dt"))&&torus.getProcessTanks()[1].getFill()<1000&&torus.getPlasmaEnergy()>0,"Actually bred tritium could not ignite the real DT phase");torus.setRecoveryPaused(true);kly.setOutputTarget(0);h.succeed();return;}
            paid[0]++;h.assertTrue(torus.getNeutronFlux()==50&&boiler.getPlasmaEnergySync()==1250000,"Passive breeder split away source boiler plasma or did not observe actual source neutrons");
            if (paid[0] == 100) {
                var solenoid = torus.getCapability(ForgeCapabilities.ENERGY, Direction.DOWN).orElseThrow(AssertionError::new);
                h.assertTrue(solenoid.receiveEnergy(2_000_000, false) == 2_000_000, "Torus rejected its running supply");
            }
            if(paid[0]==200)h.assertTrue(breeder.getProgress()==10000&&breeder.getTanks()[1].isEmpty()&&breeder.getInventory().getStackInSlot(1).getCount()==1,"Actual200×50source neutrons did not preserve the strict greater-than threshold");
            if(paid[0]==201){
                torus.setRecoveryPaused(true);h.assertTrue(breeder.getProgress()==0&&breeder.getInventory().getStackInSlot(1).isEmpty()&&breeder.getTanks()[1].getFill()==1000,"Actual201st paid source epoch failed lithium→1000tritium");var tritium=fluid(breeder).drain(1000,EXECUTE);
                var fluids=torus.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);int oxygen=fluids.drain(new FluidStack(ModFluids.OXYGEN.getSource(),4000),EXECUTE).getAmount();boolean selected=torus.setSelectedRecipeId(FusionFacilityGameTests.phase("dt"));
                h.assertTrue(torus.setRecoveryPaused(false),"Validated source torus could not leave recovery before filling new fuel");int accepted=fluids.fill(tritium,EXECUTE);
                h.assertTrue(oxygen==1990&&selected&&tritium.getFluid()==ModFluids.TRITIUM.getSource()&&tritium.getAmount()==1000&&accepted==1000,"Actual bred tritium transfer failed: oxygen="+oxygen+", selection="+selected+", tritium="+tritium+", accepted="+accepted);
                h.assertTrue(kly.setOutputTarget(750000),"Real DT ignition target rejected");FusionFacilityGameTests.klyPower(kly).receiveEnergy(75000000,false);FusionFacilityGameTests.klyAir(kly).fill(new FluidStack(ModFluids.AIR.getSource(),150000),EXECUTE);torus.setRecoveryPaused(false);stage[0]=1;return;
            }
            h.assertTrue(FusionFacilityGameTests.klyPower(kly).receiveEnergy(250000,false)==250000&&FusionFacilityGameTests.klyAir(kly).fill(new FluidStack(ModFluids.AIR.getSource(),2500),EXECUTE)==2500,"Finite real source ignition replenishment failed");
        });
    }
}
