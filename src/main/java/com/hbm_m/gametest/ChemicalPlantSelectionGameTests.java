package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.MachineChemicalPlantMenu;
import com.hbm_m.network.SetChemPlantRecipeC2SPacket;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.index.ModRecipeIndex;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Before-first-tick selection and non-destructive retained-fluid/reload contracts. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ChemicalPlantSelectionGameTests {
    private static final BlockPos POS=new BlockPos(3,1,3);
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static ChemicalPlantRecipe recipe(String name,Fluid input,Fluid output){return new ChemicalPlantRecipe(id("gametest/chemical_selection_"+name),List.of(new ChemicalPlantRecipe.CountedIngredient(Ingredient.of(Items.IRON_INGOT),1)),List.of(new ChemicalPlantRecipe.FluidIngredient(BuiltInRegistries.FLUID.getKey(input),1000)),List.of(new ItemStack(Items.DIAMOND)),output==Fluids.EMPTY?List.of():List.of(dev.architectury.fluid.FluidStack.create(output,500)),20,1000,ItemStack.EMPTY,null,null);}
    private static ChemicalPlantRecipe a(){return recipe("a",Fluids.WATER,Fluids.LAVA);}
    private static ChemicalPlantRecipe b(){return recipe("b",ModFluids.NAPHTHA.getSource(),ModFluids.DIESEL.getSource());}
    private static void withPlant(GameTestHelper h,Consumer<MachineChemicalPlantBlockEntity> action){
        var manager=h.getLevel().getRecipeManager();var old=new ArrayList<Recipe<?>>(manager.getRecipes());
        try{var recipes=new ArrayList<>(old);recipes.add(a());recipes.add(b());manager.replaceRecipes(recipes);ModRecipeIndex.invalidateAll();h.setBlock(POS,ModBlocks.CHEMICAL_PLANT.get());var be=(MachineChemicalPlantBlockEntity)h.getBlockEntity(POS);be.onLoad();action.accept(be);}finally{manager.replaceRecipes(old);ModRecipeIndex.invalidateAll();}h.succeed();
    }
    private static void tick(MachineChemicalPlantBlockEntity be){MachineChemicalPlantBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void active(GameTestHelper h,MachineChemicalPlantBlockEntity be){h.assertTrue(be.trySetSelectedRecipe(a().getId()),"Cannot select fixture recipe");be.getInventory().setStackInSlot(4,new ItemStack(Items.IRON_INGOT));be.getInputTanks()[0].fillMb(Fluids.WATER,1000);be.setEnergyStored(20_000);for(int i=0;i<5;i++)tick(be);h.assertTrue(be.getProgress()==5&&be.getEnergyStored()==15_000,"Fixture did not establish paid work");}
    @GameTest(template="pwr_vessel",batch="chemical_selection") public static void freshUntickedSelectionConfiguresTheCompleteFluidBatchImmediately(GameTestHelper h){withPlant(h,be->{
        h.assertTrue(be.trySetSelectedRecipe(b().getId())&&be.getModule().peekRecipe(h.getLevel())!=null,"Fresh module did not bind its explicit world");
        var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var naphtha=new FluidStack(ModFluids.NAPHTHA.getSource(),24_000);
        h.assertTrue(fluid.fill(naphtha,FluidAction.SIMULATE)==24_000&&be.getInputTanks()[0].isEmpty()&&fluid.fill(naphtha,FluidAction.EXECUTE)==24_000&&be.getInputTanks()[0].getFill()==24_000&&be.getOutputTanks()[0].getTankType()==ModFluids.DIESEL.getSource(),"Unticked recipe selection cannot accept exactly its full24000mB input or changed material during simulation");
    });}
    @GameTest(template="pwr_vessel",batch="chemical_selection") public static void loadedUntickedSelectionAndPeekBindWorldBeforeAnyProcessingTick(GameTestHelper h){withPlant(h,be->{
        be.setSelectedRecipe(a().getId());var restored=new MachineChemicalPlantBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(be.saveWithFullMetadata());restored.onLoad();
        h.assertTrue(restored.getModule().peekRecipe(h.getLevel())!=null&&restored.trySetSelectedRecipe(b().getId()),"Loaded unticked module cannot resolve or retarget its selected definition");
        h.assertTrue(restored.transferFluid(ModFluids.NAPHTHA.getSource(),0,24_000)==0&&restored.getInputTanks()[0].getFill()==24_000&&restored.getInputTanks()[0].getStoredFluid()==ModFluids.NAPHTHA.getSource(),"Loaded selection did not configure native fluid input before first tick");
    });}
    @GameTest(template="pwr_vessel",batch="chemical_selection") public static void rejectedRetargetLeavesIdProgressPowerAndEveryRetainedTankUntouched(GameTestHelper h){withPlant(h,be->{
        active(h,be);be.getOutputTanks()[0].fillMb(Fluids.LAVA,50);be.getOutputTanks()[2].conform(ModFluids.KEROSENE.getSource());be.getOutputTanks()[2].fillMb(ModFluids.KEROSENE.getSource(),70);
        h.assertTrue(!be.trySetSelectedRecipe(b().getId()),"Incompatible/unused retained output did not reject retarget");be.setSelectedRecipe(b().getId());
        h.assertTrue(a().getId().equals(be.getSelectedRecipeId())&&be.getProgress()==5&&be.getEnergyStored()==15_000&&be.getInputTanks()[0].getFill()==1000&&be.getOutputTanks()[0].getFill()==50&&be.getOutputTanks()[2].getFill()==70&&be.getInventory().getStackInSlot(4).getCount()==1,"Rejected void or boolean API mutated paid work or retained resources");
    });}
    @GameTest(template="pwr_vessel",batch="chemical_selection") public static void clearPersistsPausedRecoveryAndExportsTheFinalRawInputWithoutAutoRestart(GameTestHelper h){withPlant(h,be->{
        active(h,be);h.assertTrue(be.trySetSelectedRecipe(null)&&be.isRecoveryPaused()&&be.getEnergyStored()==15_000,"Clear did not pause or refunded already-spent power");
        var restored=new MachineChemicalPlantBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(be.saveWithFullMetadata());restored.onLoad();
        var port=restored.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(restored.isRecoveryPaused()&&restored.getSelectedRecipeId()==null&&restored.getDemand(Fluids.WATER,0)==0&&port.drain(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE).getAmount()==1000&&restored.getInputTanks()[0].isEmpty(),"Clear/reload stranded or lost the final raw input batch");
        for(int i=0;i<10;i++)tick(restored);h.assertTrue(restored.isRecoveryPaused()&&restored.getSelectedRecipeId()==null&&restored.getEnergyStored()==15_000&&restored.getInventory().getStackInSlot(4).getCount()==1,"Explicit recovery automatically restarted or consumed inputs");
    });}
    @GameTest(template="pwr_vessel",batch="chemical_selection") public static void sameIdReloadRetainsUnusedOutputsAndRetriesConfigurationAfterRecovery(GameTestHelper h){withPlant(h,be->{
        active(h,be);be.getOutputTanks()[0].fillMb(Fluids.LAVA,500);
        var original=a();var replacement=new ChemicalPlantRecipe(original.getId(),original.getItemInputs(),List.of(new ChemicalPlantRecipe.FluidIngredient(id("naphtha"),1000)),original.getItemOutputs(),List.of(),40,1000,ItemStack.EMPTY,null,null);
        var manager=h.getLevel().getRecipeManager();var recipes=new ArrayList<Recipe<?>>(manager.getRecipes());recipes.removeIf(r->r.getId().equals(original.getId()));recipes.add(replacement);manager.replaceRecipes(recipes);ModRecipeIndex.invalidateAll();tick(be);
        h.assertTrue(original.getId().equals(be.getSelectedRecipeId())&&be.getProgress()==0&&be.getEnergyStored()==15_000&&be.getOutputTanks()[0].getFill()==500&&be.getInputTanks()[0].getFill()==1000,"Same-ID reload erased an unused output, retained old work or refunded/spent power while blocked");
        var port=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);for(var fluid:List.of(Fluids.WATER,ModFluids.NAPHTHA.getSource()))h.assertTrue(port.fill(new FluidStack(fluid,100),FluidAction.EXECUTE)==0&&be.getDemand(fluid,0)==0,"Reloaded blocked port accepts obsolete or incompatible fluid");
        be.getInputTanks()[0].drainMb(1000);tick(be);h.assertTrue(be.getOutputTanks()[0].getFill()==500,"Emptying the input unexpectedly destroyed the retained unused output");
        h.assertTrue(port.drain(new FluidStack(Fluids.LAVA,500),FluidAction.EXECUTE).getAmount()==500,"Unused output cannot be recovered");tick(be);
        h.assertTrue(be.getSelectedRecipeId().equals(original.getId())&&port.fill(new FluidStack(ModFluids.NAPHTHA.getSource(),1000),FluidAction.SIMULATE)==1000&&be.getInputTanks()[0].isEmpty()&&port.fill(new FluidStack(ModFluids.NAPHTHA.getSource(),1000),FluidAction.EXECUTE)==1000&&be.getInputTanks()[0].getStoredFluid()==ModFluids.NAPHTHA.getSource(),"Drained same-ID recipe did not retry configuration without reselection");
        for(int i=0;i<5;i++)tick(be);h.assertTrue(!be.getModule().needsSync&&be.getInputTanks()[0].getFill()==1000,"Unchanged blocked/idle configuration repeatedly reinstalled its definition");
    });}
    @GameTest(template="pwr_vessel",batch="chemical_selection") public static void rpcRequiresTheMatchingNearbyLiveMenuAndReportsBlockedSelections(GameTestHelper h){withPlant(h,be->{
        var player=CompatibilityGameTests.makeHeadlessPlayer(h,be.getBlockPos().above(3));try{
            h.assertTrue(!SetChemPlantRecipeC2SPacket.apply(player,be.getBlockPos(),a().getId()),"Recipe RPC worked without its live menu");
            player.containerMenu=new MachineChemicalPlantMenu(501,player.getInventory(),be,be.getMenuData());h.assertTrue(SetChemPlantRecipeC2SPacket.apply(player,be.getBlockPos(),a().getId()),"Authenticated nearby selection failed");be.getInputTanks()[0].fillMb(Fluids.WATER,1000);
            h.assertTrue(!SetChemPlantRecipeC2SPacket.apply(player,be.getBlockPos(),b().getId())&&a().getId().equals(be.getSelectedRecipeId())&&be.getInputTanks()[0].getFill()==1000,"Authenticated RPC accepted a destructive retarget");
            player.setPos(be.getBlockPos().getX()+100,be.getBlockPos().getY(),be.getBlockPos().getZ());h.assertTrue(!SetChemPlantRecipeC2SPacket.apply(player,be.getBlockPos(),null),"Distant menu changed recovery state");
        }finally{player.discard();}
    });}
    @GameTest(template="pwr_vessel",batch="chemical_selection") public static void blankAndEmptyPathSavedSelectionsNeverBecomePhantomRecipes(GameTestHelper h){withPlant(h,be->{
        for(String malformed:List.of("","minecraft:")){
            var tag=be.saveWithFullMetadata();tag.putBoolean("HasRecipe",true);tag.putString("SelectedRecipe",malformed);
            var restored=new MachineChemicalPlantBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(tag);
            h.assertTrue(restored.getSelectedRecipeId()==null&&restored.getModule().peekRecipe(h.getLevel())==null,"Malformed saved selection became a phantom recipe: "+malformed);
        }
    });}
    @GameTest(template="pwr_vessel",batch="chemical_selection") public static void sameSizeManagerReplacementCannotReinstallTheOldCachedSelectedRecipe(GameTestHelper h){withPlant(h,be->{
        active(h,be);
        h.assertTrue(be.getModule().isItemValidForSlot(4,new ItemStack(Items.IRON_INGOT)),"Could not prime the selected-recipe lookup cache");
        var original=a();var replacement=new ChemicalPlantRecipe(original.getId(),original.getItemInputs(),original.getFluidInputs(),List.of(new ItemStack(Items.EMERALD)),original.getFluidOutputs(),40,1000,ItemStack.EMPTY,null,null);
        var manager=h.getLevel().getRecipeManager();int count=manager.getRecipes().size();long generation=ModRecipeIndex.generation();
        var recipes=new ArrayList<Recipe<?>>(manager.getRecipes());recipes.removeIf(recipe->recipe.getId().equals(original.getId()));recipes.add(replacement);manager.replaceRecipes(recipes);
        // Deliberately omit ModRecipeIndex.invalidateAll(): real integrations
        // may replace same-ID recipes without the normal reload notification.
        h.assertTrue(manager.getRecipes().size()==count&&ModRecipeIndex.generation()==generation,"Fixture accidentally invalidated the same-size recipe index");
        tick(be);
        h.assertTrue(be.getModule().getCurrentRecipe()==replacement&&be.getProgress()==1&&be.getEnergyStored()==14_000&&be.getInputTanks()[0].getFill()==1000&&be.getInventory().getStackInSlot(7).isEmpty(),"Authoritative replacement reinstalled the old cached recipe, kept paid progress or refunded power");
        be.setEnergyStored(100_000);for(int i=0;i<39;i++)tick(be);
        h.assertTrue(be.getInventory().getStackInSlot(7).is(Items.EMERALD)&&be.getInventory().getStackInSlot(7).getCount()==1&&be.getInputTanks()[0].isEmpty()&&be.getOutputTanks()[0].getFill()==500&&be.getEnergyStored()==61_000&&ModRecipeIndex.generation()==generation,"Same-size unannounced reload crafted obsolete outputs or lost mass/energy");
    });}
}
