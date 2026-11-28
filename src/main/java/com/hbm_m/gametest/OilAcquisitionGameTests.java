package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolidifierBlockEntity;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.CombinationOvenRecipe;
import com.hbm_m.recipe.MoldCastingRecipes;
import com.hbm_m.recipe.SolidificationRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Source-acquired oil, exact thermal/streamed electrical invoices and all atomic coproducts. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class OilAcquisitionGameTests {
    private static final BlockPos SOURCE=new BlockPos(8,1,8),OVEN=SOURCE.above(),PLANT=new BlockPos(8,1,8),SOLIDIFIER=new BlockPos(26,1,8);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static void tick(MachineCombinationOvenBlockEntity be){MachineCombinationOvenBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void tick(MachineChemicalPlantBlockEntity be){MachineChemicalPlantBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    /** Actual vanilla dispatcher/assemble plus consumption of the passed finite stocks. */
    private static ItemStack craft(GameTestHelper h,String path,List<ItemStack> cells){
        var grid=new TransientCraftingContainer(new AbstractContainerMenu(null,-1){
            @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
            @Override public boolean stillValid(Player player){return true;}
        },3,3);
        for(int i=0;i<cells.size();i++)if(!cells.get(i).isEmpty())grid.setItem(i,cells.get(i).copyWithCount(1));
        var recipe=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(id(path)).orElseThrow();
        h.assertTrue(recipe.matches(grid,h.getLevel()),"Actual source crafting bill rejected: "+path);
        var actual=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
        if(path.equals("crafting/deco_steel_scaffold"))h.assertTrue(h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(candidate->candidate.matches(grid,h.getLevel())).count()==1,"Competing seven-steel scaffold producers remain registered");
        var result=actual.assemble(grid,h.getLevel().registryAccess());
        h.assertTrue(ItemStack.matches(result,recipe.assemble(grid,h.getLevel().registryAccess())),"Conflicting crafting producer shadowed source recipe: "+path);
        h.assertTrue(actual.getRemainingItems(grid).stream().allMatch(ItemStack::isEmpty),"Fixture omitted a genuine crafting container remainder: "+path);
        for(var stock:cells)if(!stock.isEmpty())stock.shrink(1);
        return result;
    }
    private static MachineCombinationOvenBlockEntity oven(GameTestHelper h,ItemStack input){
        h.setBlock(OVEN,Blocks.AIR);h.setBlock(SOURCE,Blocks.AIR);h.setBlock(OVEN,ModBlocks.COMBINATION_OVEN.get());
        var be=(MachineCombinationOvenBlockEntity)h.getBlockEntity(OVEN);be.getInventory().setStackInSlot(0,input.copy());return be;
    }
    private static HeatExBlockEntity heat(GameTestHelper h){
        h.setBlock(SOURCE,ModBlocks.HEATEX.get());var be=(HeatExBlockEntity)h.getBlockEntity(SOURCE);
        var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),1000),EXECUTE)==1000,"HeatEx refused finite primary-loop hot coolant");
        HeatExBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.getHeatStored()==300000&&be.getTanks()[0].isEmpty()&&be.getTanks()[1].getFill()==1000,"Actual coolant heating lost finite source thermal/coolant invoice");return be;
    }
    private static ItemStack solidify(GameTestHelper h,FluidStack stock){
        var row=SolidificationRecipes.resolve(stock.getFluid());h.assertTrue(row!=null&&stock.getAmount()>=row.inputAmount(),"Earned oil cannot supply a genuine Solidifier batch");
        h.setBlock(SOLIDIFIER,Blocks.AIR);h.setBlock(SOLIDIFIER,ModBlocks.SOLIDIFIER.get());var be=(MachineSolidifierBlockEntity)h.getBlockEntity(SOLIDIFIER);
        h.assertTrue(be.isFacilityReady()&&be.setSelectedFluid(row.input()),"Actual36-cell Solidifier rejected earned oil");
        var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(stock.getFluid(),row.inputAmount()),EXECUTE)==row.inputAmount(),"Real Solidifier rejected exact earned oil");stock.shrink(row.inputAmount());
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int t=0;t<100;t++){h.assertTrue(power.receiveEnergy(250,false)==250,"Solidifier rejected finite250HE");MachineSolidifierBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            if(t<99)h.assertTrue(be.getInventory().getStackInSlot(0).isEmpty(),"Earned oil solidified before all100paid ticks");}
        var output=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(0,64,false);
        h.assertTrue(ItemStack.matches(output,row.output())&&be.getTank().isEmpty()&&be.getEnergyStored()==0,"Oil solidification lost actual material/25kHE");return output;
    }

    @GameTest(template="fusion_facility",batch="oil_acquisition")
    public static void actualCanonicalScaffoldsAndMassNormalizedShellsBuildTheOriginalCrackingTower(GameTestHelper h){
        var steel=new ItemStack(ModItems.getIngot(ModIngots.STEEL).get(),14);var cells=List.of(steel,steel,steel,ItemStack.EMPTY,steel,ItemStack.EMPTY,steel,steel,steel);
        var scaffolds=craft(h,"crafting/deco_steel_scaffold",cells);var second=craft(h,"crafting/deco_steel_scaffold",cells);scaffolds.grow(second.getCount());second.setCount(0);
        h.assertTrue(steel.isEmpty()&&scaffolds.is(ModBlocks.STEEL_SCAFFOLD.get().asItem())&&scaffolds.getCount()==16,"Original7steel→8canonical scaffold batch lost material or used decorative identity");
        h.assertTrue(ModBlocks.STEEL_SCAFFOLD.get()!=ModBlocks.DECO_STEEL_SCAFFOLD.get()
                &&BuiltInRegistries.BLOCK.getKey(ModBlocks.STEEL_SCAFFOLD.get()).equals(id("steel_scaffold"))
                &&BuiltInRegistries.BLOCK.getKey(ModBlocks.DECO_STEEL_SCAFFOLD.get()).equals(id("deco_steel_scaffold")),"Scaffold compatibility remapped or deleted one published world-block identity");
        var decorative=craft(h,"oil_acquisition/decorative_scaffold",List.of(scaffolds));
        h.assertTrue(scaffolds.getCount()==15&&decorative.is(ModBlocks.DECO_STEEL_SCAFFOLD.get().asItem())&&decorative.getCount()==1,"Canonical-to-decorative conversion changed mass");
        var recovered=craft(h,"oil_acquisition/steel_scaffold",List.of(decorative));
        h.assertTrue(decorative.isEmpty()&&recovered.is(ModBlocks.STEEL_SCAFFOLD.get().asItem())&&recovered.getCount()==1,"Existing decorative stock cannot recover canonical scaffolds losslessly");
        scaffolds.grow(recovered.getCount());recovered.setCount(0);
        h.assertTrue(scaffolds.getCount()==16,"Canonical/decorative roundtrip gained or lost a source scaffold");
        h.assertTrue(MoldCastingRecipes.getCost(ItemCastMold.MoldType.SHELL)==1000&&ItemStack.matches(MoldCastingRecipes.getOutput(ItemCastMold.MoldType.SHELL,MaterialType.STEEL),new ItemStack(ModItems.SHELL_STEEL.get())),
                "Source shell adaptation no longer corresponds to the actual one-ingot mold");
        var recipe=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("crackingtower")).orElseThrow();
        h.assertTrue(recipe.getDuration()==200&&recipe.getPowerConsumption()==100&&recipe.getInputDisplaySlots().get(1).count()==24,"Published crackingtower source invoice/id changed");
        var tower=WatzProgressionGameTests.assemble(h,"crackingtower",List.of(scaffolds,new ItemStack(ModItems.SHELL_STEEL.get(),24),new ItemStack(ModItems.getIngot(ModIngots.DESH).get(),12),new ItemStack(ModItems.getIngot(ModIngots.NIOBIUM).get(),4)));
        h.assertTrue(tower.is(ModBlocks.CRACKING_TOWER.get().asItem())&&tower.getCount()==1,"Actual paid200t20kHE construction failed");
        var be=CrackerGameTests.build(h,new BlockPos(12,1,12),Direction.NORTH);
        h.assertTrue(be.isFacilityReady()&&be.getAllTanks().length==5,"Actually craftable source tower did not form its working five-tank facility");h.succeed();
    }

    @GameTest(template="solar_facility",batch="oil_acquisition",timeoutTicks=250)
    public static void fourRealLogsPayEightyThousandThermalUnitsAndTheirEarnedWoodOilActuallyMakesWoodTar(GameTestHelper h){
        var row=(CombinationOvenRecipe)h.getLevel().getRecipeManager().byKey(id("combination_oven/log_pyrolysis")).orElseThrow();
        h.assertTrue(row.isPyrolysis()&&row.getHeatRequired()==20000&&row.getInputCount()==1&&row.getFluidAmount()==0&&row.getOutput().is(Items.CHARCOAL)
                &&row.getFluidOutput()==ModFluids.WOODOIL.getSource()&&row.getFluidOutputAmount()==250,"Original log pyrolysis invoice/coproduct changed");
        var be=oven(h,new ItemStack(Items.SPRUCE_LOG,4));CombinationThermalTestDriver.after(h,10,()->{
        h.assertTrue(be.getProgress()==0&&be.getInventory().getStackInSlot(0).getCount()==4&&be.getInventory().getStackInSlot(1).isEmpty()&&be.getTank().isEmpty(),"Cold oven manufactured wood oil/charcoal: "+CombinationThermalTestDriver.diagnostic(be));
        var source=heat(h);var ledger=new CombinationThermalTestDriver.Ledger(h,()->be,source,300000);var completed=new int[]{0};
        CombinationThermalTestDriver.observe(h,()->{int now=be.getInventory().getStackInSlot(1).getCount();if(now!=completed[0]){h.assertTrue(now==completed[0]+1&&ledger.paid()==now*20000&&be.getTank().getFill()==now*250&&be.getInventory().getStackInSlot(0).getCount()==4-now,"Thermal log pyrolysis split a coproduct or skipped source20kTU");completed[0]=now;}});
        CombinationThermalTestDriver.when(h,()->completed[0]==4,()->{
        h.assertTrue(ledger.paid()==80000&&be.getEnergyStored()==0
                &&be.getInventory().getStackInSlot(1).is(Items.CHARCOAL),"Actual4logs did not conserve4charcoal/1000woodOil/80kTU");
        ledger.assertConserved();
        var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var snapshot=be.saveWithoutMetadata();
        h.assertTrue(fluids.drain(new FluidStack(ModFluids.WOODOIL.getSource(),1000),SIMULATE).getAmount()==1000&&snapshot.equals(be.saveWithoutMetadata()),"Wood oil drain simulation mutated earned stock");
        var earned=fluids.drain(new FluidStack(ModFluids.WOODOIL.getSource(),1000),EXECUTE);var tar=solidify(h,earned);
        h.assertTrue(tar.is(ModItems.WOOD_TAR.get())&&tar.getCount()==1&&earned.isEmpty()&&be.getTank().isEmpty(),"Four real logs did not close the authentic Wood Tar source chain");h.succeed();
        });});
    }

    @GameTest(template="solar_facility",batch="oil_acquisition",timeoutTicks=200)
    public static void saplingAndLogTagSubstitutionsKeepBothThermalCoproductsAndNeverAttachHazardsToForeignLogs(GameTestHelper h){
        var log=(CombinationOvenRecipe)h.getLevel().getRecipeManager().byKey(id("combination_oven/log_pyrolysis")).orElseThrow();
        for(var candidate:log.getInput().getItems())h.assertTrue(candidate.is(ItemTags.LOGS),"Source log recipe acquired arbitrary non-log items");
        var be=oven(h,new ItemStack(Items.BIRCH_SAPLING));var source=heat(h);var ledger=new CombinationThermalTestDriver.Ledger(h,()->be,source,300000);
        be.getTank().conform(ModFluids.WOODOIL.getSource());be.getTank().fillNativeMb(ModFluids.WOODOIL.getSource(),0,24000);
        CombinationThermalTestDriver.after(h,5,()->{
        h.assertTrue(be.getProgress()==0&&be.getInventory().getStackInSlot(1).isEmpty()&&be.getInventory().getStackInSlot(0).getCount()==1&&be.getTank().getFill()==24000,
                "Full wood-oil output consumed a sapling or released unpaired ash");
        var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.drain(new FluidStack(ModFluids.WOODOIL.getSource(),24000),EXECUTE).getAmount()==24000,"Explicit test obstruction could not be recovered without voiding");
        be.getInventory().setStackInSlot(1,new ItemStack(Items.STONE,64));CombinationThermalTestDriver.after(h,5,()->{
        h.assertTrue(be.getProgress()==0&&be.getTank().isEmpty()&&be.getInventory().getStackInSlot(0).getCount()==1,"Blocked ash output released wood oil");
        be.getInventory().setStackInSlot(1,ItemStack.EMPTY);
        CombinationThermalTestDriver.when(h,()->!be.getInventory().getStackInSlot(1).isEmpty(),()->{
        h.assertTrue(ledger.paid()==20000&&be.getInventory().getStackInSlot(0).isEmpty()&&ItemStack.matches(be.getInventory().getStackInSlot(1),new ItemStack(ModItems.WOOD_ASH_POWDER.get()))
                &&be.getTank().getStoredFluid()==ModFluids.WOODOIL.getSource()&&be.getTank().getFill()==50,"Actual sapling failed source ash+50woodOil/20kTU bill");ledger.assertConserved();
        var foreign=BuiltInRegistries.ITEM.getTag(ItemTags.LOGS).stream().flatMap(set->set.stream()).map(holder->new ItemStack(holder.value()))
                .filter(stack->{String ns=BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();return !ns.equals("minecraft")&&!ns.equals("hbm_m");}).toList();
        for(var stack:foreign){
            h.assertTrue(log.matchesInput(stack),"Actual third-party log tag member rejected by original material interchangeability");
            for(var hazard:List.of(HazardRegistry.RADIATION,HazardRegistry.HOT,HazardRegistry.HYDROACTIVE,HazardRegistry.BLINDING,HazardRegistry.DIGAMMA,HazardRegistry.EXPLOSIVE))
                h.assertTrue(HazardSystem.getHazardLevelFromStack(stack,hazard)==0,"Recipe log tag leaked HBM hazards to a foreign namespace");
        }
        if(!foreign.isEmpty()){
            var other=oven(h,foreign.get(0));var otherSource=heat(h);var otherLedger=new CombinationThermalTestDriver.Ledger(h,()->other,otherSource,300000);
            CombinationThermalTestDriver.when(h,()->!other.getInventory().getStackInSlot(1).isEmpty(),()->{h.assertTrue(otherLedger.paid()==20000&&other.getInventory().getStackInSlot(1).is(Items.CHARCOAL)&&other.getTank().getFill()==250,"Actual bound third-party log failed the same source thermal coproduct bill");otherLedger.assertConserved();h.succeed();});
        }else h.succeed();
        });});});
    }

    private static ItemStack acquireShard(GameTestHelper h){
        // Finite already-obtainable advanced stock; this is the actual published
        // crafting chain, not a claim that this fixture mines/synthesizes Euphemium.
        var book=EnchantedBookItem.createForEnchantment(new EnchantmentInstance(Enchantments.SHARPNESS,1));
        var magic=craft(h,"crafting/magic_powder",List.of(book));
        var desh=new ItemStack(ModItems.getPowder(ModIngots.DESH).get());var redstone=new ItemStack(Items.REDSTONE);var glowstone=new ItemStack(Items.GLOWSTONE_DUST);
        var spark=craft(h,"crafting/spark_mix_powder",List.of(desh,redstone,glowstone));
        var euphemium=new ItemStack(ModItems.getIngot(ModIngots.EUPHEMIUM).get());var nuggets=craft(h,"crafting/nugget_euphemium",List.of(euphemium));
        var powder=craft(h,"crafting/balefire_powder",List.of(spark,magic,nuggets));var more=craft(h,"crafting/balefire_powder",List.of(spark,magic,nuggets));powder.grow(more.getCount());more.setCount(0);
        h.assertTrue(powder.is(ModItems.POWDER_BALEFIRE.get())&&powder.getCount()==4&&spark.getCount()==2&&magic.getCount()==2&&nuggets.getCount()==7
                &&book.isEmpty()&&desh.isEmpty()&&redstone.isEmpty()&&glowstone.isEmpty()&&euphemium.isEmpty(),"Published finite Balefire powder chain duplicated or omitted ordinary source ingredients");
        var shard=craft(h,"crafting/egg_balefire_shard",List.of(powder,powder,ItemStack.EMPTY,powder,powder));
        h.assertTrue(shard.is(ModItems.EGG_BALEFIRE_SHARD.get())&&shard.getCount()==1&&powder.isEmpty(),"Four earned powders did not form exactly one genuine source Balefire shard");return shard;
    }
    @GameTest(template="solar_facility",batch="oil_acquisition")
    public static void realCraftedShardAndStreamedMillionHeProduceBothBalefireCoproductsThenActualBalefireSolidFuel(GameTestHelper h){
        var shard=acquireShard(h);var recipe=(ChemicalPlantRecipe)h.getLevel().getRecipeManager().byKey(id("chemplant/chem_balefire")).orElseThrow();
        h.assertTrue(recipe.getDuration()==100&&recipe.getPowerConsumption()==10000&&recipe.getItemInputs().size()==1&&recipe.getItemInputs().get(0).count()==1
                &&recipe.getItemInputs().get(0).ingredient().test(shard)&&recipe.getFluidInputs().size()==1&&recipe.getFluidInputs().get(0).amount()==6000
                &&recipe.getFluidInputs().get(0).fluidId().equals(id("kerosene"))&&recipe.getItemOutputs().size()==1&&ItemStack.matches(recipe.getItemOutputs().get(0),new ItemStack(ModItems.POWDER_BALEFIRE.get()))
                &&recipe.getFluidOutputs().size()==1&&recipe.getFluidOutputs().get(0).getAmount()==8000&&recipe.getFluidOutputs().get(0).getFluid()==ModFluids.BALEFIRE.getSource(),"Original source Balefire chemical bill/coproduct identity changed");
        h.setBlock(PLANT,Blocks.AIR);h.setBlock(PLANT,ModBlocks.CHEMICAL_PLANT.get());var be=(MachineChemicalPlantBlockEntity)h.getBlockEntity(PLANT);be.setSelectedRecipe(recipe.getId());be.getInventory().setStackInSlot(4,shard);
        var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.KEROSENE.getSource(),5999),EXECUTE)==5999&&power.receiveEnergy(10000,false)==10000,"Actual source chemical inputs rejected");
        for(int t=0;t<5;t++)tick(be);
        h.assertTrue(be.getProgress()==0&&be.getEnergyStored()==10000&&be.getInventory().getStackInSlot(4).getCount()==1&&be.getInputTanks()[0].getFill()==5999,"One-mB-short source oil batch charged work or consumed the shard");
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.KEROSENE.getSource(),1),EXECUTE)==1,"Final genuine kerosene mB rejected");
        for(int slot=7;slot<=9;slot++)be.getInventory().setStackInSlot(slot,new ItemStack(Items.STONE,64));for(int t=0;t<3;t++)tick(be);
        h.assertTrue(be.getProgress()==0&&be.getEnergyStored()==10000&&be.getOutputTanks()[0].isEmpty()&&be.getInputTanks()[0].getFill()==6000,"Blocked powder released Balefire fluid or charged work");
        for(int slot=7;slot<=9;slot++)be.getInventory().setStackInSlot(slot,ItemStack.EMPTY);
        be.getOutputTanks()[0].fillNativeMb(ModFluids.BALEFIRE.getSource(),0,24000);for(int t=0;t<3;t++)tick(be);
        h.assertTrue(be.getProgress()==0&&be.getEnergyStored()==10000&&be.getInventory().getStackInSlot(7).isEmpty()&&be.getInventory().getStackInSlot(4).getCount()==1,"Blocked Balefire released its powder coproduct or consumed source ingredients");
        h.assertTrue(fluids.drain(new FluidStack(ModFluids.BALEFIRE.getSource(),24000),EXECUTE).getAmount()==24000,"Explicit full-output obstruction could not be recovered");
        long paid=10000;
        for(int t=0;t<100;t++){
            if(t>0){h.assertTrue(power.receiveEnergy(10000,false)==10000,"Real streamed Balefire power rejected");paid+=10000;}
            h.assertTrue(be.getEnergyStored()==10000,"Fixture silently prepaid a large whole-craft buffer");tick(be);
            if(t<99)h.assertTrue(be.getInventory().getStackInSlot(7).isEmpty()&&be.getOutputTanks()[0].isEmpty()&&be.getInventory().getStackInSlot(4).getCount()==1&&be.getInputTanks()[0].getFill()==6000,
                    "Source Balefire released a partial/unpaid coproduct or prematurely consumed inputs");
        }
        h.assertTrue(paid==1000000&&be.getEnergyStored()==0&&be.getProgress()==0&&be.getInventory().getStackInSlot(4).isEmpty()&&be.getInputTanks()[0].isEmpty()
                &&ItemStack.matches(be.getInventory().getStackInSlot(7),new ItemStack(ModItems.POWDER_BALEFIRE.get()))&&be.getOutputTanks()[0].getFill()==8000,
                "Actual streamed million-HE recipe did not conserve both earned Balefire coproducts");
        var output=fluids.drain(new FluidStack(ModFluids.BALEFIRE.getSource(),8000),EXECUTE);int initial=output.getAmount();
        h.assertTrue(initial==8000&&output.getFluid()==ModFluids.BALEFIRE.getSource(),"Actual source Balefire output extraction lost material before solidification");var row=SolidificationRecipes.resolve(output.getFluid());
        var fuel=solidify(h,output);
        h.assertTrue(fuel.is(ModItems.SOLID_FUEL_BF.get())&&fuel.getCount()==1&&initial==8000&&output.getAmount()==8000-row.inputAmount(),"Earned source Balefire could not supply its actual trait-valued special Solidifier fuel");
        for(int t=0;t<3;t++)tick(be);h.assertTrue(be.getEnergyStored()==0&&be.getInventory().getStackInSlot(7).getCount()==1&&be.getOutputTanks()[0].isEmpty(),"Completed Balefire recipe replayed without input/power");h.succeed();
    }
}
