package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineCompressorBlockEntity;
import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.blockentity.machines.MachineRefineryBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.recipe.CompressorRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Earned ordinary feed → paid pressure → actual source facilities → useful downstream fractions. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class OilTreatmentProgressionGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static IFluidHandler fluids(net.minecraft.world.level.block.entity.BlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}
    private static void transfer(GameTestHelper h,IFluidHandler from,IFluidHandler to,Fluid fluid,int amount){
        var batch=from.drain(new FluidStack(fluid,amount),SIMULATE);
        h.assertTrue(batch.getFluid()==fluid&&batch.getAmount()==amount&&to.fill(batch,SIMULATE)==amount,"Earned fluid batch cannot cross real output/input ports: "+fluid+" amount="+amount);
        batch=from.drain(new FluidStack(fluid,amount),EXECUTE);
        h.assertTrue(batch.getFluid()==fluid&&batch.getAmount()==amount&&to.fill(batch,EXECUTE)==amount,"Actual earned fluid transfer lost a coproduct: "+fluid+" amount="+amount);
    }
    private static MachineChemicalPlantBlockEntity crude(GameTestHelper h){
        // Finite ordinary coal dust/water and already-obtainable pressure-zero
        // hydrogen are inputs. No finished oilDS/vacuum fraction or compressed
        // hydrogen is seeded; the separate initial H2 producer is not claimed.
        var at=new BlockPos(5,1,5);h.setBlock(at,ModBlocks.CHEMICAL_PLANT.get());var chemical=(MachineChemicalPlantBlockEntity)h.getBlockEntity(at);
        chemical.setSelectedRecipe(id("progression/coal_liquefaction"));chemical.getInventory().setStackInSlot(4,new ItemStack(ModItems.getPowders(ModPowders.COAL).get(),8));
        h.assertTrue(fluids(chemical).fill(new FluidStack(Fluids.WATER,1000),EXECUTE)==1000&&fluids(chemical).fill(new FluidStack(ModFluids.HYDROGEN.getSource(),500),EXECUTE)==500,"Actual published coal liquefaction rejected finite source feed");
        var power=chemical.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int t=0;t<600;t++){
            h.assertTrue(power.receiveEnergy(1000,false)==1000,"Actual coal liquefaction rejected paid1000HE");
            MachineChemicalPlantBlockEntity.tick(h.getLevel(),chemical.getBlockPos(),chemical.getBlockState(),chemical);
            if(t<599)h.assertTrue(chemical.getOutputTanks()[0].isEmpty(),"Crude feed was created before its600paid ticks");
        }
        h.assertTrue(chemical.getEnergyStored()==0&&chemical.getInventory().getStackInSlot(4).isEmpty()
                &&java.util.Arrays.stream(chemical.getInputTanks()).allMatch(tank->tank.isEmpty())&&chemical.getOutputTanks()[0].getStoredFluid()==ModFluids.CRUDE_OIL.getSource()
                &&chemical.getOutputTanks()[0].getFill()==1000,"Actual600kHE coal chemistry lost its coal8/water1000/H2500→crude1000 bill");return chemical;
    }
    private static MachineCompressorBlockEntity compressor(GameTestHelper h,BlockPos at,Fluid feed,int pressure){
        h.setBlock(at,ModBlocks.COMPRESSOR.get());var be=(MachineCompressorBlockEntity)h.getBlockEntity(at);
        h.assertTrue(be.isFacilityReady()&&be.setSelectedFluid(feed)&&be.setInputPressure(pressure),"Actual compound Compressor failed safe pressure-stage selection");return be;
    }
    private static void compress(GameTestHelper h,MachineCompressorBlockEntity be,Fluid fluid,int pressure){
        var row=CompressorRecipes.resolve(fluid,pressure);h.assertTrue(row!=null&&row.generic()&&row.inputAmount()==1000&&row.outputAmount()==1000&&row.duration()==100,"Source generic pressure stage was replaced by an arbitrary fluid conversion");
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int t=0;t<100;t++){
            h.assertTrue(power.receiveEnergy(2500,false)==2500,"Paid native pressure stage rejected its genuine2500HE tick");
            MachineCompressorBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            if(t<99)h.assertTrue(be.getOutputTanks()[0].isEmpty(),"Compressed source feed was created before its250kHE invoice");
        }
        h.assertTrue(be.getInputTanks()[0].isEmpty()&&be.getOutputTanks()[0].getFill()==1000&&be.getOutputPressure()==pressure+1&&be.getEnergyStored()==0
                &&fluids(be).drain(1000,SIMULATE).isEmpty()&&be.getFluidAvailable(fluid,pressure)==0&&be.getFluidAvailable(fluid,pressure+1)==1000,
                "Actual pressure stage lost fluid/paid HE or exposed compressed material as Forge pressure-zero fluid");
    }
    private static ItemStack catalyst(GameTestHelper h){
        var pc=new ItemStack(ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get());var co=new ItemStack(ModItems.getPowder(ModIngots.COBALT).get());var bi=new ItemStack(ModItems.getIngot(ModIngots.BISMUTH).get());
        return WatzProgressionGameTests.craft(h,"crafting/catalytic_converter",List.of(pc,co,pc,pc,bi,pc,pc,co,pc));
    }
    @GameTest(template="fusion_facility",batch="oil_treatment_progression",timeoutTicks=130)
    public static void realCrudeChemistryAndTwoPaidPressureStagesRunVacuumThenEarnHeavyVacuumAndHeatingFractions(GameTestHelper h){
        var source=crude(h);var first=compressor(h,new BlockPos(18,1,7),ModFluids.CRUDE_OIL.getSource(),0);
        transfer(h,fluids(source),fluids(first),ModFluids.CRUDE_OIL.getSource(),1000);compress(h,first,ModFluids.CRUDE_OIL.getSource(),0);
        var second=compressor(h,new BlockPos(30,1,7),ModFluids.CRUDE_OIL.getSource(),1);
        h.assertTrue(second.transferFluid(ModFluids.CRUDE_OIL.getSource(),0,1000)==1000&&second.transferFluid(ModFluids.CRUDE_OIL.getSource(),1,1000)==0,"Second actual pressure stage laundered ordinary oil or refused earned pressure-one feed");
        first.useUpFluid(ModFluids.CRUDE_OIL.getSource(),1,1000);compress(h,second,ModFluids.CRUDE_OIL.getSource(),1);
        var vacuum=PressureOilGameTests.vacuum(h,new BlockPos(44,1,12),Direction.NORTH);
        h.assertTrue(vacuum.setSelectedFluid(ModFluids.CRUDE_OIL.getSource())&&fluids(vacuum).fill(new FluidStack(ModFluids.CRUDE_OIL.getSource(),1000),SIMULATE)==0
                &&vacuum.transferFluid(ModFluids.CRUDE_OIL.getSource(),1,1000)==1000&&vacuum.transferFluid(ModFluids.CRUDE_OIL.getSource(),2,1000)==0,"Real Vacuum did not require the two actually paid native pressure stages");
        second.useUpFluid(ModFluids.CRUDE_OIL.getSource(),2,1000);
        h.assertTrue(vacuum.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(100000,false)==100000,"Actual ten-batch Vacuum invoice rejected");
        h.runAfterDelay(13,()->{
            h.assertTrue(vacuum.getCompletedBatches()==10&&vacuum.getEnergyStored()==0&&vacuum.getAllTanks()[0].isEmpty()&&vacuum.getAllTanks()[1].getFill()==400
                    &&vacuum.getAllTanks()[2].getFill()==250&&vacuum.getAllTanks()[3].getFill()==200&&vacuum.getAllTanks()[4].getFill()==150,
                    "Actual finite1.2MHE chemistry/compression/Vacuum route lost one of its four40/25/20/15 coproducts");
            var at=new BlockPos(44,1,30);h.setBlock(at,ModBlocks.FRACTION_TOWER.get());var fraction=(MachineFractionTowerBlockEntity)h.getBlockEntity(at);
            h.assertTrue(fraction.setSelectedFluid(ModFluids.HEAVYOIL_VACUUM.getSource()),"Real Fraction Tower rejected genuine Vacuum heavy oil");
            transfer(h,fluids(vacuum),fluids(fraction),ModFluids.HEAVYOIL_VACUUM.getSource(),400);
            h.runAfterDelay(45,()->{
                h.assertTrue(fraction.getInputTanks()[0].isEmpty()&&fraction.getOutputTanks()[0].getStoredFluid()==ModFluids.SMEAR.getSource()&&fraction.getOutputTanks()[0].getFill()==160
                        &&fraction.getOutputTanks()[1].getStoredFluid()==ModFluids.HEATINGOIL_VACUUM.getSource()&&fraction.getOutputTanks()[1].getFill()==240
                        &&vacuum.getAllTanks()[1].isEmpty()&&vacuum.getCompletedBatches()==10&&first.getOutputTanks()[0].isEmpty()&&second.getOutputTanks()[0].isEmpty()&&source.getOutputTanks()[0].isEmpty(),
                        "Real earned Vacuum feed did not close the source heavyvac→smear/heatingvac Fraction route without replay");h.succeed();
            });
        });
    }

    @GameTest(template="fusion_facility",batch="oil_treatment_progression",timeoutTicks=130)
    public static void realPressureOneHydrogenAndCraftedReusableConverterDesulfurizeEarnedOilForRefineryAndUsefulDieselReform(GameTestHelper h){
        var source=crude(h);var hydrogen=compressor(h,new BlockPos(20,1,7),ModFluids.HYDROGEN.getSource(),0);
        h.assertTrue(fluids(hydrogen).fill(new FluidStack(ModFluids.HYDROGEN.getSource(),1000),EXECUTE)==1000,"Actual Compressor rejected finite ordinary hydrogen");compress(h,hydrogen,ModFluids.HYDROGEN.getSource(),0);
        var hydro=PressureOilGameTests.hydro(h,new BlockPos(40,1,12),Direction.NORTH);var converter=catalyst(h);var expected=converter.copy();hydro.getInventory().setStackInSlot(10,converter);
        h.assertTrue(hydro.setSelectedFluid(ModFluids.CRUDE_OIL.getSource()),"Hydro source crude selection rejected");transfer(h,fluids(source),fluids(hydro),ModFluids.CRUDE_OIL.getSource(),1000);
        h.assertTrue(fluids(hydro).fill(new FluidStack(ModFluids.HYDROGEN.getSource(),50),EXECUTE)==0&&hydro.transferFluid(ModFluids.HYDROGEN.getSource(),0,50)==50
                &&hydro.transferFluid(ModFluids.HYDROGEN.getSource(),1,50)==0,"Hydro laundered uncompressed H2 or rejected actual paid pressure-one H2");
        hydrogen.useUpFluid(ModFluids.HYDROGEN.getSource(),1,50);
        h.assertTrue(hydro.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(200000,false)==200000,"Actual ten-batch Hydro invoice rejected");
        h.runAfterDelay(24,()->{
            h.assertTrue(hydro.getCompletedBatches()==10&&hydro.getAllTanks()[0].isEmpty()&&hydro.getAllTanks()[1].isEmpty()&&hydro.getAllTanks()[2].getStoredFluid()==ModFluids.OIL_DS.getSource()
                    &&hydro.getAllTanks()[2].getFill()==900&&hydro.getAllTanks()[3].getStoredFluid()==ModFluids.SOURGAS.getSource()&&hydro.getAllTanks()[3].getFill()==150
                    &&hydro.getEnergyStored()==0&&ItemStack.matches(hydro.getInventory().getStackInSlot(10),expected)&&hydrogen.getOutputTanks()[0].getFill()==950,
                    "Actual paid Hydro route lost source oilDS/sourgas/reusable converter or retained compressed H2");
            var refineryPos=new BlockPos(22,1,30);h.setBlock(refineryPos,ModBlocks.REFINERY.get());var refinery=(MachineRefineryBlockEntity)h.getBlockEntity(refineryPos);
            transfer(h,fluids(hydro),fluids(refinery),ModFluids.OIL_DS.getSource(),900);var power=refinery.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for(int t=0;t<9;t++){h.assertTrue(power.receiveEnergy(5,false)==5,"Actual DS refinery rejected paid source invoice");MachineRefineryBlockEntity.tick(h.getLevel(),refineryPos,refinery.getBlockState(),refinery);}
            h.assertTrue(refinery.getTanks()[0].isEmpty()&&refinery.getTanks()[1].getFill()==270&&refinery.getTanks()[2].getFill()==315&&refinery.getTanks()[3].getFill()==180&&refinery.getTanks()[4].getFill()==135
                    &&refinery.getEnergyStored()==0&&refinery.getSulfurProgress()==9&&refinery.getInventory().getStackInSlot(11).isEmpty(),"Genuine nine-batch DS refinery invoice lost fractions or invented the not-yet-earned tenth-batch paraffin");
            var at=new BlockPos(40,1,35);h.setBlock(at,ModBlocks.FRACTION_TOWER.get());var fraction=(MachineFractionTowerBlockEntity)h.getBlockEntity(at);
            h.assertTrue(fraction.setSelectedFluid(ModFluids.NAPHTHA_DS.getSource()),"Fraction Tower rejected source-earned desulfurized naphtha");transfer(h,fluids(refinery),fluids(fraction),ModFluids.NAPHTHA_DS.getSource(),300);
            h.runAfterDelay(35,()->{
                h.assertTrue(fraction.getInputTanks()[0].isEmpty()&&fraction.getOutputTanks()[0].getStoredFluid()==ModFluids.XYLENE.getSource()&&fraction.getOutputTanks()[0].getFill()==180
                        &&fraction.getOutputTanks()[1].getStoredFluid()==ModFluids.DIESEL_REFORM.getSource()&&fraction.getOutputTanks()[1].getFill()==120&&refinery.getTanks()[2].getFill()==15
                        &&hydro.getCompletedBatches()==10&&hydro.getAllTanks()[2].isEmpty()&&hydro.getAllTanks()[3].getFill()==150&&hydrogen.getOutputTanks()[0].getFill()==950,
                        "Source-paid1,050,045HE oil/H2 compression/Hydro/Refinery chain lost useful DS fractions or replayed");h.succeed();
            });
        });
    }
}
