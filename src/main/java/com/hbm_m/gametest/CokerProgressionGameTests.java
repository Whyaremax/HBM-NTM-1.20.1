package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.blockentity.machines.MachineCokerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.CokerRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Earned coking coproducts close real downstream processing, not free audit seeds. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CokerProgressionGameTests {
    private static final BlockPos CORE=new BlockPos(12,2,12);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static void thermalLedger(GameTestHelper h,MachineCokerBlockEntity be,HeatExBlockEntity source,long started){
        long consumed=be.getConsumedHeat(),pulled=be.getPulledHeat(),lost=be.getLostHeat();
        long donorLoss=300000-source.getHeatStored()-pulled;
        // Inclusive world epochs cover a normal BE tick in the setup epoch too.
        // No manual donor ticks occur after the initial actual coolant conversion.
        long elapsed=Math.max(1,h.getLevel().getGameTime()-started+1);
        h.assertTrue(pulled==(long)be.getHeat()+consumed+lost&&consumed==20000L+be.getProgress()
                &&donorLoss>=0&&donorLoss<=300L*elapsed,"Actual finite thermal ledger lost/created heat: pulled="+pulled+", consumed="+consumed+", receiverLost="+lost+", receiverStored="+be.getHeat()+", donorLoss="+donorLoss+", epochs="+elapsed);
    }
    @GameTest(template="chimney_facility",batch="coker_progression")
    public static void originalCokerConstructionConsumesTwelveFourIngotWeldsAndSixteenOneIngotShells(GameTestHelper h){
        var recipe=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m","coker")).orElseThrow();
        h.assertTrue(recipe.getDuration()==200&&recipe.getPowerConsumption()==100&&recipe.getInputDisplaySlots().size()==5,"Original Coker producer ID/work/material-line count changed");
        var result=WatzProgressionGameTests.assemble(h,"coker",List.of(new ItemStack(ModItems.PLATE_WELDED_STEEL.get(),12),new ItemStack(ModItems.SHELL_STEEL.get(),16),
                new ItemStack(ModItems.PLATE_COPPER.get(),8),new ItemStack(ModItems.getIngot(ModIngots.RUBBER).get(),4),new ItemStack(ModItems.getIngot(ModIngots.NIOBIUM).get(),4)));
        h.assertTrue(result.is(ModBlocks.COKER.get().asItem())&&result.getCount()==1,"Actual source200tick/20kHE Coker assembly did not produce its working published item");
        var be=CokerGameTests.build(h,CORE,Direction.NORTH);
        h.assertTrue(be.isFacilityReady()&&be.getInventory().getSlots()==2&&be.getAllTanks()[0].getCapacityMb()==16000&&be.getAllTanks()[1].getCapacityMb()==8000,
                "Actually craftable Coker did not form its source two-slot/16kfeed/8kcoproduct facility");h.succeed();
    }
    @GameTest(template="chimney_facility",batch="coker_progression",timeoutTicks=220)
    public static void realFiniteHotCoolantAndNaphthaProduceOnePetroleumCokeAndEarnBothReformerAndFractionFeeds(GameTestHelper h){
        var be=CokerGameTests.build(h,CORE,Direction.NORTH);var row=CokerRecipes.resolve(ModFluids.NAPHTHA.getSource());
        h.assertTrue(row!=null&&row.dynamic()&&row.output().is(ModItems.PETROLEUM_COKE.get())&&row.output().getCount()==1
                &&row.byproduct()==ModFluids.NAPHTHA_COKER.getSource()&&row.byproductAmount()>=200,"Default source NAPHTHA coking did not bind its genuine petroleum-coke/naphtha-coker invoice");
        h.assertTrue(be.setSelectedFluid(row.input()),"Actual Coker rejected NAPHTHA selection");var cokerFluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(cokerFluids.fill(new FluidStack(row.input(),row.inputAmount()),EXECUTE)==row.inputAmount(),"Actual Coker rejected exact finite trait-derived feed");
        h.setBlock(CORE.below(),ModBlocks.HEATEX.get());var source=(HeatExBlockEntity)h.getBlockEntity(CORE.below());
        var thermal=source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(thermal.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),1000),EXECUTE)==1000,"Actual below-core thermal source rejected finite hot coolant");
        HeatExBlockEntity.tick(h.getLevel(),source.getBlockPos(),source.getBlockState(),source);
        h.assertTrue(source.getHeatStored()==300000&&source.getTanks()[0].isEmpty()&&source.getTanks()[1].getFill()==1000,"Actual exchanger failed the finite300kTU/1000coolant invoice");
        long started=h.getLevel().getGameTime();int[] retainedPaidWork={0};boolean[] downstream={false};long[] readyAt={0};
        var fraction=new MachineFractionTowerBlockEntity[1];var reformer=new com.hbm_m.blockentity.machines.MachineCatalyticReformerBlockEntity[1];var catalyst=new ItemStack[]{ItemStack.EMPTY};
        int fractionFeed=100,reformerFeed=(row.byproductAmount()/100-1)*100,residual=row.byproductAmount()%100;
        h.onEachTick(()->{
            if(!downstream[0]){
                if(be.getInventory().getStackInSlot(1).isEmpty())return;
                // Source subtracts20k from paid progress on completion and keeps
                // the final tick's overshoot. Count that work, never discard it.
                retainedPaidWork[0]=be.getProgress();
                thermalLedger(h,be,source,started);
                h.assertTrue(be.getAllTanks()[0].isEmpty()
                        &&be.getAllTanks()[1].getStoredFluid()==row.byproduct()&&be.getAllTanks()[1].getFill()==row.byproductAmount(),"Actual world-tick Coker lost source20kTU, feed or complete fluid coproduct");
                var coke=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(0,64,false);
                h.assertTrue(ItemStack.matches(coke,row.output()),"Real take-only Coker output lost earned petroleum coke");
                var at=new BlockPos(28,2,10);h.setBlock(at,ModBlocks.FRACTION_TOWER.get());fraction[0]=(MachineFractionTowerBlockEntity)h.getBlockEntity(at);
                h.assertTrue(fraction[0].setSelectedFluid(row.byproduct()),"Actual fractionation rejected earned naphtha-coker");
                var fractionFluids=fraction[0].getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
                var first=cokerFluids.drain(new FluidStack(row.byproduct(),fractionFeed),EXECUTE);
                h.assertTrue(first.getAmount()==fractionFeed&&fractionFluids.fill(first,EXECUTE)==fractionFeed,"Actual first earned naphtha-coker transfer lost material");
                var pc=new ItemStack(ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get());var co=new ItemStack(ModItems.getPowder(ModIngots.COBALT).get());var bi=new ItemStack(ModItems.getIngot(ModIngots.BISMUTH).get());
                catalyst[0]=WatzProgressionGameTests.craft(h,"crafting/catalytic_converter",List.of(pc,co,pc,pc,bi,pc,pc,co,pc));
                reformer[0]=ReformerGameTests.build(h,new BlockPos(28,2,24),Direction.NORTH);reformer[0].getInventory().setStackInSlot(10,catalyst[0].copy());
                h.assertTrue(reformer[0].setSelectedFluid(row.byproduct()),"Actual Reformer rejected earned naphtha-coker source fluid");
                var reformerFluids=reformer[0].getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var second=cokerFluids.drain(new FluidStack(row.byproduct(),reformerFeed),EXECUTE);
                h.assertTrue(second.getAmount()==reformerFeed&&reformerFluids.fill(second,EXECUTE)==reformerFeed,"Actual second earned naphtha-coker transfer lost material");
                var power=reformer[0].getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                for(int cycle=0;cycle<reformerFeed/100;cycle++)h.assertTrue(power.receiveEnergy(20000,false)==20000,"Actual downstream Reformer rejected exact source paid20kHE batch");
                downstream[0]=true;readyAt[0]=h.getLevel().getGameTime()+Math.max(15,reformerFeed/100+3);return;
            }
            if(h.getLevel().getGameTime()<readyAt[0])return;int cycles=reformerFeed/100;
            h.assertTrue(fraction[0].getInputTanks()[0].isEmpty()&&fraction[0].getOutputTanks()[0].getStoredFluid()==ModFluids.NAPHTHA_CRACK.getSource()&&fraction[0].getOutputTanks()[0].getFill()==75
                    &&fraction[0].getOutputTanks()[1].getStoredFluid()==ModFluids.LIGHTOIL_CRACK.getSource()&&fraction[0].getOutputTanks()[1].getFill()==25,"Real fractionation lost earned75crackednaphtha/25crackedlightoil");
            var tanks=reformer[0].getAllTanks();h.assertTrue(tanks[0].isEmpty()&&tanks[1].getStoredFluid()==ModFluids.REFORMATE.getSource()&&tanks[1].getFill()==cycles*50
                    &&tanks[2].getStoredFluid()==ModFluids.REFORMGAS.getSource()&&tanks[2].getFill()==cycles*10&&tanks[3].getStoredFluid()==ModFluids.HYDROGEN.getSource()&&tanks[3].getFill()==cycles*5
                    &&reformer[0].getEnergyStored()==0&&ItemStack.matches(reformer[0].getInventory().getStackInSlot(10),catalyst[0]),"Actual earned naphtha-coker reforming lost its three coproducts/catalyst/paid work");
            h.assertTrue(be.getAllTanks()[0].isEmpty()&&be.getAllTanks()[1].getFill()==residual&&be.getInventory().getStackInSlot(1).isEmpty()&&be.getProgress()==retainedPaidWork[0]
                    &&fractionFeed+reformerFeed+residual==row.byproductAmount(),"Earned Coker material was voided, duplicated or replayed during downstream recovery");thermalLedger(h,be,source,started);h.succeed();
        });
    }
}
