package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.blockentity.machines.MachineMixerBlockEntity;
import com.hbm_m.blockentity.machines.MachineRotaryFurnaceBlockEntity;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.MixerRecipes;
import com.hbm_m.recipe.RotaryFurnaceRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Genuine biological feeds and distinct petroleum-coke fuel, not coal aliases or chemistry bridges. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CokerUpstreamGameTests {
    private static final BlockPos MIXER=new BlockPos(4,1,5);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static MachineMixerBlockEntity mixer(GameTestHelper h,ItemStack stock){
        h.setBlock(MIXER,Blocks.AIR);h.setBlock(MIXER,ModBlocks.MIXER.get());var be=(MachineMixerBlockEntity)h.getBlockEntity(MIXER);be.getInventory().setStackInSlot(1,stock);return be;
    }
    private static void mix(GameTestHelper h,MachineMixerBlockEntity be,int ticks){
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int t=0;t<ticks;t++){h.assertTrue(power.receiveEnergy(50,false)==50,"Real source Mixer rejected exact50HE");MachineMixerBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    }
    private static void transfer(GameTestHelper h,IFluidHandler from,IFluidHandler to,net.minecraft.world.level.material.Fluid fluid,int amount){
        var offered=from.drain(new FluidStack(fluid,amount),IFluidHandler.FluidAction.SIMULATE);
        h.assertTrue(offered.getAmount()==amount&&offered.getFluid()==fluid&&to.fill(offered,IFluidHandler.FluidAction.SIMULATE)==amount,"Actual fluid ports cannot carry a complete earned coproduct batch");
        var actual=from.drain(new FluidStack(fluid,amount),EXECUTE);h.assertTrue(actual.getAmount()==amount&&actual.getFluid()==fluid&&to.fill(actual,EXECUTE)==amount,"Real earned fluid transfer lost material");
    }
    @GameTest(template="pwr_vessel",batch="coker_upstream")
    public static void allFourOriginalRawFishAndOnlyActualSunflowerUsePaidSolidOnlyMixerRows(GameTestHelper h){
        for(var item:List.of(Items.COD,Items.SALMON,Items.TROPICAL_FISH,Items.PUFFERFISH,Items.SUNFLOWER)){
            var be=mixer(h,new ItemStack(item));var row=be.getCurrentRecipe();boolean sunflower=item==Items.SUNFLOWER;
            h.assertTrue(row!=null&&row.solidCount()==1&&row.amountA()==0&&row.amountB()==0&&row.duration()==50&&row.energyPerTick()==50&&row.outputAmount()==100
                    &&row.output()==(sunflower?ModFluids.SUNFLOWEROIL.getSource():ModFluids.FISHOIL.getSource()),"Original rawfish/sunflower source50t/50HE/100mB bill changed");
            mix(h,be,49);h.assertTrue(be.getProgress()==49&&be.getTanks()[2].isEmpty()&&be.getInventory().getStackInSlot(1).getCount()==1,"Biological oil released before all source2500HE was paid");
            var paid=be.saveWithoutMetadata();be.load(paid);mix(h,be,1);
            h.assertTrue(be.getEnergyStored()==0&&be.getProgress()==0&&be.getInventory().getStackInSlot(1).isEmpty()&&be.getTanks()[0].isEmpty()&&be.getTanks()[1].isEmpty()
                    &&be.getTanks()[2].getStoredFluid()==row.output()&&be.getTanks()[2].getFill()==100,"Paid source fish/sunflower oil lost material, fluid or restart work");
        }
        for(var invalid:List.of(Items.COOKED_COD,Items.COOKED_SALMON,Items.ROSE_BUSH,Items.PEONY,Items.LILAC,Items.DANDELION))
            h.assertTrue(MixerRecipes.findRecipe(net.minecraft.world.level.material.Fluids.EMPTY,net.minecraft.world.level.material.Fluids.EMPTY,new ItemStack(invalid))==null,
                    "Source wildcard fish/double_plant0 was incorrectly expanded to cooked fish or unrelated flowers");h.succeed();
    }
    @GameTest(template="fusion_facility",batch="coker_upstream",timeoutTicks=180)
    public static void actualEggMixerFractionAndReformerPreserveTheRecoveredSolventAndAllEstradiolCoproducts(GameTestHelper h){
        // A finite500mB already-obtainable solvent batch is the input. This
        // test does not claim to operate its separate upstream chemical plant.
        var mixer=mixer(h,new ItemStack(Items.EGG));var fluids=mixer.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.RADIOSOLVENT.getSource(),500),EXECUTE)==500,"Actual source Mixer rejected finite radiosolvent");
        var row=mixer.getCurrentRecipe();h.assertTrue(row!=null&&row.output()==ModFluids.EGG.getSource()&&row.outputAmount()==1000&&row.amountA()==500&&row.amountB()==0
                &&row.solidCount()==1&&row.duration()==50&&row.energyPerTick()==50,"Original egg1/solvent500→EGG1000 source bill changed");
        mix(h,mixer,49);h.assertTrue(mixer.getInventory().getStackInSlot(1).getCount()==1&&mixer.getTanks()[0].getFill()==500&&mixer.getTanks()[2].isEmpty(),"Egg extraction consumed ingredients before complete paid work");mix(h,mixer,1);
        h.assertTrue(mixer.getEnergyStored()==0&&mixer.getInventory().getStackInSlot(1).isEmpty()&&mixer.getTanks()[0].isEmpty()&&mixer.getTanks()[2].getFill()==1000,"Actual paid egg extraction lost1000EGG/2500HE");
        var at=new BlockPos(16,1,5);h.setBlock(at,ModBlocks.FRACTION_TOWER.get());var fraction=(MachineFractionTowerBlockEntity)h.getBlockEntity(at);
        h.assertTrue(fraction.setSelectedFluid(ModFluids.EGG.getSource()),"Actual fractionation rejected genuine earned EGG");var fractionFluids=fraction.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        transfer(h,fluids,fractionFluids,ModFluids.EGG.getSource(),1000);
        h.runAfterDelay(105,()->{
            h.assertTrue(fraction.getInputTanks()[0].isEmpty()&&fraction.getOutputTanks()[0].getStoredFluid()==ModFluids.CHOLESTEROL.getSource()&&fraction.getOutputTanks()[0].getFill()==500
                    &&fraction.getOutputTanks()[1].getStoredFluid()==ModFluids.RADIOSOLVENT.getSource()&&fraction.getOutputTanks()[1].getFill()==500,"Ten real egg-fractionation cycles lost cholesterol or the complete recovered solvent batch");
            transfer(h,fractionFluids,fluids,ModFluids.RADIOSOLVENT.getSource(),500);
            var pc=new ItemStack(ModItems.getIngot(ModIngots.POLYMER_COMPOSITE).get());var co=new ItemStack(ModItems.getPowder(ModIngots.COBALT).get());var bi=new ItemStack(ModItems.getIngot(ModIngots.BISMUTH).get());
            var catalyst=WatzProgressionGameTests.craft(h,"crafting/catalytic_converter",List.of(pc,co,pc,pc,bi,pc,pc,co,pc));var reusable=catalyst.copy();
            var reformer=ReformerGameTests.build(h,new BlockPos(32,1,12),Direction.NORTH);reformer.getInventory().setStackInSlot(10,catalyst);
            h.assertTrue(reformer.setSelectedFluid(ModFluids.CHOLESTEROL.getSource()),"Actual Reformer rejected source-earned cholesterol");
            var reformerFluids=reformer.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);transfer(h,fractionFluids,reformerFluids,ModFluids.CHOLESTEROL.getSource(),500);
            var power=reformer.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);h.assertTrue(power.receiveEnergy(100000,false)==100000,"Actual five-cycle source Reformer invoice rejected");
            h.runAfterDelay(8,()->{
                h.assertTrue(reformer.getAllTanks()[0].isEmpty()&&reformer.getAllTanks()[1].getStoredFluid()==ModFluids.ESTRADIOL.getSource()&&reformer.getAllTanks()[1].getFill()==250
                        &&reformer.getAllTanks()[2].getStoredFluid()==ModFluids.REFORMGAS.getSource()&&reformer.getAllTanks()[2].getFill()==175
                        &&reformer.getAllTanks()[3].getStoredFluid()==ModFluids.HYDROGEN.getSource()&&reformer.getAllTanks()[3].getFill()==75&&reformer.getEnergyStored()==0
                        &&ItemStack.matches(reformer.getInventory().getStackInSlot(10),reusable),"Actual source cholesterol processing lost a coproduct, catalyst or100kHE");
                h.assertTrue(mixer.getTanks()[0].getStoredFluid()==ModFluids.RADIOSOLVENT.getSource()&&mixer.getTanks()[0].getFill()==500&&mixer.getTanks()[2].isEmpty()
                        &&mixer.getInventory().getStackInSlot(1).isEmpty()&&mixer.getEnergyStored()==0&&fraction.getOutputTanks()[0].isEmpty()&&fraction.getOutputTanks()[1].isEmpty(),
                        "Complete biological route lost the reusable500solvent, manufactured another egg or retained unaccounted coproducts");h.succeed();
            });
        });
    }
    @GameTest(template="pwr_vessel",batch="coker_upstream")
    public static void petroleumCokeHasOriginalForgeAndRotaryBurnProfilesWithoutPretendingToBeCoalCoke(GameTestHelper h){
        var fuel=new ItemStack(ModItems.PETROLEUM_COKE.get());fuel.getOrCreateTag().putInt("BurnTime",Integer.MAX_VALUE);fuel.getOrCreateTag().putLong("heat",Long.MAX_VALUE);
        h.assertTrue(ForgeHooks.getBurnTime(fuel,RecipeType.SMELTING)==3200&&MachineRotaryFurnaceBlockEntity.fuelTicks(fuel)==2000&&MachineRotaryFurnaceBlockEntity.fuelHeat(fuel)==1,
                "Original PETCOKE3200/Rotary2000heat1 fuel contract was aliased or trusted forged NBT");
        var coal=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","coal_coke"));var any=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","gems/coke"));
        h.assertTrue(!fuel.is(coal)&&fuel.is(any),"PETCOKE was silently turned into the distinct COALCOKE recipe identity");
        var steelCoke=RotaryFurnaceRecipes.all().stream().filter(recipe->recipe.id().getPath().equals("rotary/steel_coke")).findFirst().orElseThrow();
        h.assertTrue(steelCoke.ingredients().get(1).ingredient().test(fuel),"Original ANY_COKE steel reductant wrongly rejects legitimate petroleum coke");
        for(var hazard:List.of(HazardRegistry.RADIATION,HazardRegistry.HOT,HazardRegistry.HYDROACTIVE,HazardRegistry.BLINDING,HazardRegistry.EXPLOSIVE,HazardRegistry.DIGAMMA))
            h.assertTrue(HazardSystem.getHazardLevelFromStack(fuel,hazard)==0,"Plain petroleum coke acquired an invented HBM hazard");
        var pos=new BlockPos(15,1,5);
        // This local position lies outside the seven-cell template reset. Always
        // replace any previous furnace rather than retaining its inventory/timers.
        var prior=h.getLevel().getBlockEntity(h.absolutePos(pos));
        var previous=prior instanceof FurnaceBlockEntity old?old.saveWithoutMetadata():null;
        h.setBlock(pos,Blocks.AIR);h.setBlock(pos,Blocks.FURNACE);var furnace=(FurnaceBlockEntity)h.getBlockEntity(pos);
        h.assertTrue(furnace!=prior&&furnace.isEmpty()&&furnace.saveWithoutMetadata().getInt("BurnTime")==0
                &&furnace.saveWithoutMetadata().getInt("CookTime")==0,"Petroleum-coke furnace fixture retained previous inventory or paid timers");
        com.hbm_m.main.MainRegistry.LOGGER.info("HBM_PETCOKE_FURNACE_FIXTURE_RESET absolute={} previous={} freshEmptyZeroTimers=true",furnace.getBlockPos(),previous);
        furnace.setItem(0,new ItemStack(Items.SAND));furnace.setItem(1,fuel);
        for(int tick=0;tick<200;tick++)AbstractFurnaceBlockEntity.serverTick(h.getLevel(),furnace.getBlockPos(),furnace.getBlockState(),furnace);
        h.assertTrue(furnace.getItem(0).isEmpty()&&furnace.getItem(1).isEmpty()&&furnace.getItem(2).is(Items.GLASS)&&furnace.getItem(2).getCount()==1&&furnace.saveWithoutMetadata().getInt("BurnTime")==3001,
                "Real vanilla furnace did not consume one genuine petroleum-coke fuel for its exact200tick glass batch: "+furnace.saveWithoutMetadata());
        com.hbm_m.main.MainRegistry.LOGGER.info("HBM_PETCOKE_FURNACE_PAID_PASS actualFuel3200=true actualFurnaceCalls200=true absoluteTickPosition=true glass1=true remainingFuelCredit3001=true");
        var rotary=RotaryFurnaceGameTests.place(h);rotary.getInventory().setStackInSlot(0,new ItemStack(Items.IRON_INGOT));rotary.getInventory().setStackInSlot(1,new ItemStack(Items.COAL));rotary.getInventory().setStackInSlot(4,new ItemStack(ModItems.PETROLEUM_COKE.get()));
        for(int tick=0;tick<100;tick++){h.assertTrue(rotary.transferFluid(ModFluids.STEAM.getSource(),0,100)==0,"Rotary refused finite paid steam");MachineRotaryFurnaceBlockEntity.tick(h.getLevel(),rotary.getBlockPos(),rotary.getBlockState(),rotary);}
        h.assertTrue(rotary.getOutputMaterial()==MaterialType.STEEL&&rotary.getOutputAmount()==1000&&rotary.getBurnTime()==1900&&rotary.getInventory().getStackInSlot(4).isEmpty()
                &&rotary.getInventory().getStackInSlot(0).isEmpty()&&rotary.getInventory().getStackInSlot(1).isEmpty()&&rotary.getAllTanks()[1].isEmpty()
                &&rotary.getAllTanks()[2].getStoredFluid()==ModFluids.SPENTSTEAM.getSource()&&rotary.getAllTanks()[2].getFill()==100,
                "Actual petroleum-coke-fired Rotary lost source burn/10000steam/100spent/one-ingot steel invoice");h.succeed();
    }
}
