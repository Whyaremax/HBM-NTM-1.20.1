package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineCompressorBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.CompressorRecipes;
import com.hbm_m.recipe.MoldCastingRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Genuine petroleum chemistry and paid native pressure stages, not a chemical cold-fluid shortcut. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CompressorProgressionGameTests {
    private static final BlockPos CHEMICAL=new BlockPos(12,1,5),FIRST=new BlockPos(20,1,5),SECOND=new BlockPos(30,1,5);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static MachineCompressorBlockEntity place(GameTestHelper h,BlockPos pos){
        h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.COMPRESSOR.get());
        var be=(MachineCompressorBlockEntity)h.getBlockEntity(pos);
        h.assertTrue(be.isFacilityReady(),"Actually placed standard compressor did not form its complete nine-high compound body at "+pos);
        return be;
    }
    private static void payCycle(GameTestHelper h,MachineCompressorBlockEntity be,CompressorRecipes.Entry recipe){
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(be.getCurrentRecipe()!=null&&be.getCurrentRecipe().equals(recipe)&&be.getEnergyStored()==0&&be.getProgress()==0,
                "Paid compressor did not select the genuine source pressure operation");
        for(int time=0;time<recipe.duration();time++){
            h.assertTrue(power.receiveEnergy(CompressorRecipes.POWER_PER_TICK,false)==CompressorRecipes.POWER_PER_TICK,"Compressor refused a real paid FE tick");
            MachineCompressorBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            if(time+1<recipe.duration())h.assertTrue(be.getOutputTanks()[0].isEmpty(),"Compressor produced its pressure batch before all source ticks were paid");
        }
        h.assertTrue(be.getEnergyStored()==0&&be.getProgress()==0&&be.getInputTanks()[0].isEmpty()
                &&be.getOutputTanks()[0].getFill()==recipe.outputAmount()&&be.getOutputPressure()==recipe.outputPressure(),
                "Paid compression lost material/pressure or charged the wrong energy: "+recipe.id()+" input="+be.getInputTanks()[0].getFill()+" output="+be.getOutputTanks()[0].getFill()+" pressure="+be.getOutputPressure()+" FE="+be.getEnergyStored());
    }

    @GameTest(template="solar_facility",batch="compressor_progression",timeoutTicks=400)
    public static void publishedCompressorConstructionPaysItsActualThirtyTwoSteelIngotBill(GameTestHelper h){
        var recipe=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("compressor")).orElseThrow();
        h.assertTrue(recipe.getDuration()==200&&recipe.getPowerConsumption()==100,"Published compressor lost original assembly duration/power");
        h.assertTrue(12*MoldCastingRecipes.getCost(ItemCastMold.MoldType.PLATE_CAST)
                +8*MoldCastingRecipes.getCost(ItemCastMold.MoldType.SHELL)==32_000,
                "Compressor steel form normalization no longer preserves the actual32-ingot source mass");
        // Original CASTPLATE=3ingots and SHELL=4; current cast=2ingots, shell=1.
        var built=WatzProgressionGameTests.assemble(h,"compressor",List.of(new ItemStack(ModItems.PLATE_CAST_STEEL.get(),12),
                new ItemStack(ModItems.PLATE_COPPER.get(),4),new ItemStack(ModItems.SHELL_STEEL.get(),8),
                new ItemStack(ModItems.MOTOR.get(),3),new ItemStack(ModItems.ANALOG_CIRCUIT.get())));
        h.assertTrue(built.is(ModBlocks.COMPRESSOR.get().asItem())&&built.getCount()==1,"The original paid compressor bill produced a registry-only substitute");
        place(h,FIRST);h.succeed();
    }

    @GameTest(template="solar_facility",batch="compressor_progression",timeoutTicks=400)
    public static void realPetroleumChemistryAndTwoPaidNativePressureStagesProduceColdFusionCoolant(GameTestHelper h){
        var recipe=(ChemicalPlantRecipe)h.getLevel().getRecipeManager().byKey(id("chemplant/chem_perfluoromethyl")).orElseThrow();
        h.assertTrue(recipe.getDuration()==20&&recipe.getPowerConsumption()==100,"Warm PFC source chemistry bill changed");
        h.setBlock(CHEMICAL,Blocks.AIR);h.setBlock(CHEMICAL,ModBlocks.CHEMICAL_PLANT.get());
        var chemical=(MachineChemicalPlantBlockEntity)h.getBlockEntity(CHEMICAL);chemical.setSelectedRecipe(recipe.getId());
        chemical.getInventory().setStackInSlot(4,new ItemStack(ModItems.FLUORITE.get()));
        var source=chemical.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var paid=chemical.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(source.fill(new FluidStack(ModFluids.PETROLEUM.getSource(),1000),EXECUTE)==1000
                &&source.fill(new FluidStack(ModFluids.UNSATURATEDS.getSource(),500),EXECUTE)==500,"Actual chemistry rejected its petroleum/unsaturated feedstocks");
        for(int time=0;time<20;time++){
            h.assertTrue(paid.receiveEnergy(100,false)==100,"Warm PFC chemistry refused its real paid tick");
            MachineChemicalPlantBlockEntity.tick(h.getLevel(),chemical.getBlockPos(),chemical.getBlockState(),chemical);
            if(time<19)h.assertTrue(chemical.getOutputTanks()[0].isEmpty(),"Warm PFC chemistry completed before its twenty paid ticks");
        }
        h.assertTrue(chemical.getEnergyStored()==0&&chemical.getInventory().getStackInSlot(4).isEmpty()
                &&java.util.Arrays.stream(chemical.getInputTanks()).allMatch(tank->tank.isEmpty()),"Warm PFC chemistry did not consume its exact solid/fluid/2000HE bill");
        var warm=source.drain(new FluidStack(ModFluids.PERFLUOROMETHYL.getSource(),1000),EXECUTE);
        h.assertTrue(warm.getFluid()==ModFluids.PERFLUOROMETHYL.getSource()&&warm.getAmount()==1000,"Real chemistry did not provide the entire warm coolant batch");
        var first=place(h,FIRST);var second=place(h,SECOND);
        h.assertTrue(first.setSelectedFluid(warm.getFluid())&&second.setSelectedFluid(warm.getFluid())&&second.setInputPressure(1),"Actual compressor pressure selection failed");
        var firstForge=first.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var secondForge=second.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(firstForge.fill(warm,EXECUTE)==1000&&secondForge.fill(warm,SIMULATE)==0,"Forge either lost ordinary coolant or laundered pressure0 into pressure1");
        payCycle(h,first,CompressorRecipes.resolve(warm.getFluid(),0));
        h.assertTrue(first.getFluidAvailable(warm.getFluid(),1)==1000&&first.getFluidAvailable(warm.getFluid(),0)==0
                &&firstForge.drain(1000,SIMULATE).isEmpty()&&firstForge.drain(warm,SIMULATE).isEmpty(),"Compressed coolant escaped as pressure0 through a Forge drain overload");
        h.assertTrue(second.transferFluid(warm.getFluid(),0,1000)==1000&&second.getInputTanks()[0].isEmpty(),"Wrong-pressure native transfer retagged ordinary coolant");
        long rejected=second.transferFluid(warm.getFluid(),1,1000);h.assertTrue(rejected==0,"Real native pressure1 receiver rejected produced compressed coolant");
        first.useUpFluid(warm.getFluid(),1,1000-rejected);
        h.assertTrue(first.getOutputTanks()[0].isEmpty()&&second.getInputTanks()[0].getFill()==1000&&second.getInputPressure()==1,"Native paid pressure transfer duplicated or lost material");
        payCycle(h,second,CompressorRecipes.resolve(warm.getFluid(),1));
        var cold=secondForge.drain(1000,EXECUTE);
        h.assertTrue(cold.getFluid()==ModFluids.PERFLUOROMETHYL_COLD.getSource()&&cold.getAmount()==1000
                &&second.getOutputTanks()[0].isEmpty()&&chemical.getOutputTanks()[0].isEmpty(),"Exactly252000paidHE did not produce exactly1000pressure0 cold-PFC from genuine source chemistry");
        h.succeed();
    }
}
