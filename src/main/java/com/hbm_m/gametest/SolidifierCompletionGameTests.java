package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineMixerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.MixerRecipes;
import com.hbm_m.recipe.PyroOvenRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real paid processing of distinct original tar families; no surrogate coal/wax identities. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidifierCompletionGameTests {
    private static final BlockPos POS=new BlockPos(5,1,5);
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static List<Item> tars(){return List.of(ModItems.CRUDE_TAR.get(),ModItems.CRACK_TAR.get(),ModItems.COAL_TAR.get(),ModItems.WOOD_TAR.get());}
    private static void tick(MachineChemicalPlantBlockEntity be){MachineChemicalPlantBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}

    @GameTest(template="pwr_vessel",batch="solidifier_completion")
    public static void allFourOriginalTarFamiliesActuallyMixWithoutInputFluidAndParaffinNeverActsAsTar(GameTestHelper h){
        var tag=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","tar"));
        h.assertTrue(!new ItemStack(ModItems.PARAFFIN_TAR.get()).is(tag),"Paraffin was incorrectly admitted to original ANY_TAR");
        for(var tar:tars()){
            h.assertTrue(new ItemStack(tar).is(tag),"Genuine tar family absent from recipe-only compatibility tag: "+tar);
            h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.MIXER.get());var be=(MachineMixerBlockEntity)h.getBlockEntity(POS);
            be.getInventory().setStackInSlot(1,new ItemStack(tar));var row=be.getCurrentRecipe();
            h.assertTrue(row!=null&&row.amountA()==0&&row.amountB()==0&&row.solidCount()==1&&row.output()==ModFluids.BITUMEN.getSource()
                    &&row.outputAmount()==50&&row.duration()==20&&row.energyPerTick()==50,"Original Mixer ANY_TAR source bill changed");
            var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for(int t=0;t<20;t++){
                h.assertTrue(power.receiveEnergy(50,false)==50,"Tar mixing rejected paid50HE");MachineMixerBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
                if(t<19)h.assertTrue(be.getTanks()[2].isEmpty()&&be.getInventory().getStackInSlot(1).getCount()==1,"Tar was mixed without the complete source work invoice");
            }
            h.assertTrue(be.getEnergyStored()==0&&be.getInventory().getStackInSlot(1).isEmpty()&&be.getTanks()[0].isEmpty()&&be.getTanks()[1].isEmpty()
                    &&be.getTanks()[2].getFill()==50&&be.getTanks()[2].getStoredFluid()==ModFluids.BITUMEN.getSource(),"Paid tar mixing lost or invented source material/1000HE");
        }
        h.assertTrue(MixerRecipes.findRecipe(net.minecraft.world.level.material.Fluids.EMPTY,net.minecraft.world.level.material.Fluids.EMPTY,new ItemStack(ModItems.PARAFFIN_TAR.get()))==null,
                "Paraffin incorrectly substituted for source tar");h.succeed();
    }

    @GameTest(template="pwr_vessel",batch="solidifier_completion")
    public static void oilSandAndEachActualTarPayTwoHundredTicksAndRetainBothChemicalCoproductsAtomically(GameTestHelper h){
        var recipe=(ChemicalPlantRecipe)h.getLevel().getRecipeManager().byKey(id("chemplant/chem_tarsand")).orElseThrow();
        h.assertTrue(recipe.getDuration()==200&&recipe.getPowerConsumption()==100&&recipe.getFluidInputs().isEmpty()
                &&recipe.getItemInputs().size()==2&&recipe.getItemInputs().get(0).count()==16&&recipe.getItemInputs().get(1).count()==1
                &&recipe.getItemOutputs().size()==1&&recipe.getItemOutputs().get(0).is(Items.SAND)&&recipe.getItemOutputs().get(0).getCount()==16
                &&recipe.getFluidOutputs().size()==1&&recipe.getFluidOutputs().get(0).getFluid()==ModFluids.BITUMEN.getSource()
                &&recipe.getFluidOutputs().get(0).getAmount()==1000,"Original chem.tarsand source bill/coproducts changed");
        for(var tar:tars()){
            h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.CHEMICAL_PLANT.get());var be=(MachineChemicalPlantBlockEntity)h.getBlockEntity(POS);
            be.setSelectedRecipe(recipe.getId());be.getInventory().setStackInSlot(4,new ItemStack(ModBlocks.OIL_SAND.get(),16));be.getInventory().setStackInSlot(5,new ItemStack(tar));
            var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            h.assertTrue(power.receiveEnergy(100,false)==100,"Backpressure setup rejected finite paid power");
            // Outputs are a three-slot shared pool, not positional destinations.
            // Probe before paid work: the established Chemplant resets blocked progress.
            for(int slot=7;slot<=9;slot++)be.getInventory().setStackInSlot(slot,new ItemStack(Items.STONE,64));
            for(int t=0;t<10;t++)tick(be);
            h.assertTrue(be.getProgress()==0&&be.getEnergyStored()==100&&be.getOutputTanks()[0].isEmpty()&&be.getInventory().getStackInSlot(4).getCount()==16
                    &&be.getInventory().getStackInSlot(5).getCount()==1,
                    "Full three-slot sand output charged work or released an atomic coproduct: tar="+tar+" progress="+be.getProgress()+" HE="+be.getEnergyStored()+" gas="+be.getOutputTanks()[0].getFill());
            for(int slot=7;slot<=9;slot++){h.assertTrue(ItemStack.matches(be.getInventory().getStackInSlot(slot),new ItemStack(Items.STONE,64)),"Blocked output changed its exact obstruction");be.getInventory().setStackInSlot(slot,ItemStack.EMPTY);}
            // Explicit test obstruction, not an earned product: remove only the same1mB after checking backpressure.
            be.getOutputTanks()[0].conform(ModFluids.HYDROGEN.getSource());be.getOutputTanks()[0].fillNativeMb(ModFluids.HYDROGEN.getSource(),0,1);
            for(int t=0;t<10;t++)tick(be);
            h.assertTrue(be.getProgress()==0&&be.getEnergyStored()==100&&be.getInventory().getStackInSlot(7).isEmpty()&&be.getInventory().getStackInSlot(8).isEmpty()
                    &&be.getInventory().getStackInSlot(9).isEmpty()&&be.getInventory().getStackInSlot(5).getCount()==1&&be.getInventory().getStackInSlot(4).getCount()==16
                    &&be.getOutputTanks()[0].getStoredFluid()==ModFluids.HYDROGEN.getSource()&&be.getOutputTanks()[0].getFill()==1,
                    "Wrong retained liquid released sand or consumed the other coproduct's ingredients");
            be.getOutputTanks()[0].drainMb(1);
            for(int t=0;t<200;t++){if(t>0)h.assertTrue(power.receiveEnergy(100,false)==100,"Tar chemistry rejected exact paid ticks");tick(be);
                if(t<199)h.assertTrue(be.getInventory().getStackInSlot(7).isEmpty()&&be.getOutputTanks()[0].isEmpty(),"Tar chemistry released a partial/unpaid coproduct batch");}
            h.assertTrue(be.getEnergyStored()==0&&be.getProgress()==0&&be.getInventory().getStackInSlot(4).isEmpty()&&be.getInventory().getStackInSlot(5).isEmpty()
                    &&ItemStack.matches(be.getInventory().getStackInSlot(7),new ItemStack(Items.SAND,16))&&be.getOutputTanks()[0].getStoredFluid()==ModFluids.BITUMEN.getSource()
                    &&be.getOutputTanks()[0].getFill()==1000,"Actual chem.tarsand did not conserve16sand/1000bitumen/20kHE");
        }h.succeed();
    }

    @GameTest(template="solar_facility",batch="solidifier_completion")
    public static void everyOriginalAnyTarFamilyActuallyPyrolyzesWithBothDeclaredGasesAndFourHundredThousandHe(GameTestHelper h){
        for(var tar:tars()){
            var pos=new BlockPos(12,1,10);h.setBlock(pos,Blocks.AIR);var be=PyroOvenGameTests.build(h,pos,Direction.NORTH);
            be.getInventory().setStackInSlot(1,new ItemStack(tar,4));var recipe=be.getCurrentRecipe();
            h.assertTrue(recipe!=null&&recipe.id().equals(id("pyrooven/tar_soot"))&&recipe.inputCount()==4&&recipe.duration()==40,
                    "Genuine original tar family did not bind actual Pyro recipe");
            var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for(int t=0;t<40;t++){h.assertTrue(power.receiveEnergy(10000,false)==10000,"Pyro rejected exact paid source power");PyroOvenGameTests.tick(be,1);
                if(t<39)h.assertTrue(be.getTanks()[1].isEmpty()&&be.getTanks()[2].isEmpty()&&be.getInventory().getStackInSlot(2).isEmpty(),"Pyro released unpaid partial coproducts");}
            h.assertTrue(be.getEnergyStored()==0&&be.getInventory().getStackInSlot(1).isEmpty()&&ItemStack.matches(be.getInventory().getStackInSlot(2),new ItemStack(ModItems.SOOT_POWDER.get()))
                    &&be.getTanks()[1].getStoredFluid()==ModFluids.CARBONDIOXIDE.getSource()&&be.getTanks()[1].getFill()==1000
                    &&be.getTanks()[2].getStoredFluid()==ModFluids.HYDROGEN.getSource()&&be.getTanks()[2].getFill()==250,"Original tar Pyro lost either declared gas/soot or400kHE invoice");
        }
        h.assertTrue(PyroOvenRecipes.get(id("pyrooven/tar_soot")).accepts(new ItemStack(ModItems.PARAFFIN_TAR.get(),4))==false,"Paraffin silently became original ANY_TAR");h.succeed();
    }

    private static TransientCraftingContainer grid(){return new TransientCraftingContainer(new AbstractContainerMenu(null,-1){
        @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
        @Override public boolean stillValid(Player player){return true;}
    },3,3);}
    @GameTest(template="empty",batch="solidifier_completion")
    public static void originalMercuryFullDropPacksNineTinyDropsAndRoundTripsWithoutInventingAnIngot(GameTestHelper h){
        var grid=grid();for(int slot=0;slot<9;slot++)grid.setItem(slot,new ItemStack(ModItems.NUGGET_MERCURY_TINY.get()));
        var packing=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
        var full=packing.assemble(grid,h.getLevel().registryAccess());h.assertTrue(ItemStack.matches(full,new ItemStack(ModItems.NUGGET_MERCURY.get())),"Nine genuine tiny mercury drops did not form the existing full125mB identity");
        for(int slot=0;slot<9;slot++)grid.setItem(slot,ItemStack.EMPTY);grid.setItem(0,full);
        var unpacking=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
        h.assertTrue(ItemStack.matches(unpacking.assemble(grid,h.getLevel().registryAccess()),new ItemStack(ModItems.NUGGET_MERCURY_TINY.get(),9)),"Mercury full/tiny cycle gained or lost actual source mass");h.succeed();
    }
}
