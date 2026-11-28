package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.CombinationOvenRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Source CombinationRecipes71-75: five real grade pairs for each of six bedrock types. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CombinationVitriolGameTests {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static final BlockPos SOURCE=new BlockPos(10,1,8),OVEN=SOURCE.above();
    private static void tick(GameTestHelper h,MachineCombinationOvenBlockEntity be){MachineCombinationOvenBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest(template="solar_facility",batch="combination_vitriol")
    public static void allThirtyPublishedTypedBedrockRowsProduceVitriolForOriginalThermalWorkInsteadOfConsumingIt(GameTestHelper h){
        int count=0;String[][] grades={{"base","base_roasted"},{"primary","primary_roasted"},{"sulfuric_byproduct","sulfuric_roasted"},{"solvent_byproduct","solvent_roasted"},{"rad_byproduct","rad_roasted"}};
        for(String type:new String[]{"light","heavy","rare","actinide","nonmetal","crystal"})for(var pair:grades){
            var key=id("combination_oven/bedrock_"+pair[0]+"_to_"+pair[1]+"_"+type);var recipe=(CombinationOvenRecipe)h.getLevel().getRecipeManager().byKey(key).orElseThrow();
            var input=BuiltInRegistries.ITEM.get(id("bedrock_ore_"+pair[0]+"_"+type));var output=BuiltInRegistries.ITEM.get(id("bedrock_ore_"+pair[1]+"_"+type));
            h.assertTrue(input!=Items.AIR&&output!=Items.AIR&&recipe.getInput().getItems().length==1&&recipe.getInput().test(new ItemStack(input))&&recipe.getInputCount()==1
                    &&ItemStack.matches(recipe.getOutput(),new ItemStack(output))&&recipe.isPyrolysis()&&recipe.getHeatRequired()==20000&&recipe.getFluidId()==null&&recipe.getFluidAmount()==0
                    &&recipe.getFluidOutput()==ModFluids.VITRIOL.getSource()&&recipe.getFluidOutputAmount()==50,"Typed source roasting grade/type/invoice was altered or still consumes vitriol: "+key);count++;
        }
        h.assertTrue(count==30,"Source roasting omitted an actual type/grade pair");h.succeed();
    }

    @GameTest(template="solar_facility",batch="combination_vitriol",timeoutTicks=450)
    public static void actualHeatExchangerRoastsOneRealTypedBaseAndAtomicallyRetainsPaidWorkAndBothCoproductsAcrossReload(GameTestHelper h){
        h.setBlock(SOURCE,Blocks.AIR);h.setBlock(OVEN,Blocks.AIR);h.setBlock(OVEN,ModBlocks.COMBINATION_OVEN.get());var oven=(MachineCombinationOvenBlockEntity)h.getBlockEntity(OVEN);
        oven.getInventory().setStackInSlot(0,new ItemStack(ModItems.BEDROCK_ORE_BASE_LIGHT.get()));
        CombinationThermalTestDriver.after(h,250,()->{
        h.assertTrue(oven.getProgress()==0&&oven.getInventory().getStackInSlot(0).getCount()==1&&oven.getInventory().getStackInSlot(1).isEmpty()&&oven.getTank().isEmpty()
                &&!oven.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Typed bedrock roasting still has a free200tick or electrical bypass: "+CombinationThermalTestDriver.diagnostic(oven));
        h.setBlock(SOURCE,ModBlocks.HEATEX.get());var source=(HeatExBlockEntity)h.getBlockEntity(SOURCE);var sourceFluids=source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(sourceFluids.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),1000),IFluidHandler.FluidAction.EXECUTE)==1000,"Real source exchanger rejected finite hot coolant");
        HeatExBlockEntity.tick(h.getLevel(),source.getBlockPos(),source.getBlockState(),source);
        h.assertTrue(source.getHeatStored()==300000&&source.getTanks()[0].isEmpty()&&source.getTanks()[1].getFill()==1000,"Actual finite hot-coolant source did not preserve its cold-fluid/thermal invoice");
        var ledger=new CombinationThermalTestDriver.Ledger(h,()->oven,source,300000);
        oven.getTank().conform(ModFluids.VITRIOL.getSource());oven.getTank().fillNativeMb(ModFluids.VITRIOL.getSource(),0,24000);
        CombinationThermalTestDriver.after(h,5,()->{
        h.assertTrue(oven.getProgress()==0&&oven.getLastHeatConsumed()==0&&oven.getTank().getFill()==24000&&oven.getInventory().getStackInSlot(0).getCount()==1
                &&oven.getInventory().getStackInSlot(1).isEmpty(),"Full vitriol coproduct tank consumed source grade/work or released unpaired roasted material");
        var fluids=oven.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.VITRIOL.getSource(),1),IFluidHandler.FluidAction.EXECUTE)==0
                &&fluids.drain(new FluidStack(ModFluids.VITRIOL.getSource(),24000),IFluidHandler.FluidAction.EXECUTE).getAmount()==24000,"Actual source vitriol output incorrectly became input or could not be recovered");
        CombinationThermalTestDriver.after(h,5,()->{
        int checkpoint=oven.getProgress();h.assertTrue(checkpoint==ledger.paid()&&checkpoint>0&&checkpoint<20000,"Genuine partial thermal work was not accounted exactly");
        oven.getInventory().setStackInSlot(1,new ItemStack(Items.STONE,64));CombinationThermalTestDriver.after(h,3,()->{
        h.assertTrue(oven.getProgress()==checkpoint&&oven.getLastHeatConsumed()==0,"Solid output backpressure erased or charged retained thermal work");
        var saved=oven.saveWithoutMetadata();oven.load(saved);
        h.assertTrue(oven.getProgress()==checkpoint&&oven.getInventory().getStackInSlot(0).getCount()==1,"Actual thermal restart lost source identity or paid work");
        var items=oven.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(items.extractItem(1,64,false).getCount()==64,"Actual take-only output automation could not recover the QA solid obstruction");
        CombinationThermalTestDriver.when(h,()->!oven.getInventory().getStackInSlot(1).isEmpty(),()->{
        h.assertTrue(ledger.paid()==20000&&oven.getProgress()==0&&oven.getInventory().getStackInSlot(0).isEmpty()
                &&ItemStack.matches(items.extractItem(1,1,false),new ItemStack(ModItems.BEDROCK_ORE_BASE_ROASTED_LIGHT.get()))
                &&fluids.drain(new FluidStack(ModFluids.VITRIOL.getSource(),50),IFluidHandler.FluidAction.EXECUTE).getAmount()==50&&oven.getTank().isEmpty(),
                "Source20kTU roasting failed to conserve the exact typed grade and50vitriol coproduct");
        ledger.assertConserved();oven.load(oven.saveWithoutMetadata());CombinationThermalTestDriver.after(h,3,()->{
        h.assertTrue(oven.getInventory().getStackInSlot(1).isEmpty()&&oven.getTank().isEmpty()&&oven.getProgress()==0,"Completed roasting replayed without another source grade/thermal payment");h.succeed();
        });});});});});});
    }
}
