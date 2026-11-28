package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.blockentity.machines.MachineMixerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.MixerRecipes;
import com.hbm_m.recipe.MoldCastingRecipes;
import com.hbm_m.recipe.PressRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual source assembly, omitted ordinary blending, and a complete finite lye/redmud route. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class OilTreatmentRecipeGameTests {
    private static final BlockPos MIXER=new BlockPos(4,1,5);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static Item ingot(ModIngots kind){return ModItems.getIngot(kind).get();}
    private static ItemStack stack(Item item,int amount){return new ItemStack(item,amount);}
    private static MachineMixerBlockEntity mixer(GameTestHelper h){
        h.setBlock(MIXER,Blocks.AIR);h.setBlock(MIXER,ModBlocks.MIXER.get());return (MachineMixerBlockEntity)h.getBlockEntity(MIXER);
    }
    private static IFluidHandler fluids(MachineMixerBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}
    private static void mix(GameTestHelper h,MachineMixerBlockEntity be,int ticks){
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int t=0;t<ticks;t++){
            h.assertTrue(power.receiveEnergy(50,false)==50,"Source Mixer rejected a genuine50HE payment");
            MachineMixerBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        }
    }
    @GameTest(template="pwr_vessel",batch="oil_treatment_recipes")
    public static void normalSourceConstructionConsumesTheExactModernMoldMassAndAllEightHydrotreaterLines(GameTestHelper h){
        h.assertTrue(MoldCastingRecipes.getCost(ItemCastMold.MoldType.PLATE_CAST)==2000
                &&MoldCastingRecipes.getCost(ItemCastMold.MoldType.PIPE)==1000&&MoldCastingRecipes.getCost(ItemCastMold.MoldType.SHELL)==1000,
                "Oil treatment source3/3/4-ingot forms no longer normalize to real modern2/1/1-ingot molds");
        var copper=(PressRecipe)h.getLevel().getRecipeManager().byKey(id("plate_copper")).orElseThrow();
        h.assertTrue(ItemStack.matches(copper.getResultItem(h.getLevel().registryAccess()),new ItemStack(ModItems.PLATE_COPPER.get()))
                &&copper.getIngredients().get(1).test(new ItemStack(Items.COPPER_INGOT)),"Ordinary copper plate stopped being one ingot per plate");
        for(var material:List.of(ModIngots.TCALLOY,ModIngots.CDALLOY)){
            var vac=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("vacuum_distill")).orElseThrow();
            var hydro=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("hydrotreater")).orElseThrow();
            h.assertTrue(vac.getDuration()==200&&vac.getPowerConsumption()==100&&vac.getInputDisplaySlots().size()==7
                    &&hydro.getDuration()==200&&hydro.getPowerConsumption()==100&&hydro.getInputDisplaySlots().size()==8,
                    "Original oil facilities lost paid200t100HE work or a material line");
            var vacuum=WatzProgressionGameTests.assemble(h,"vacuum_distill",List.of(stack(ModItems.PLATE_CAST_STEEL.get(),24),stack(ModItems.PLATE_COPPER.get(),16),
                    stack(ingot(material),4),stack(ModItems.SPHERE_STEEL.get(),1),stack(ModItems.PIPE_STEEL.get(),36),stack(ModItems.MOTOR_DESH.get(),3),stack(ModItems.BISMOID_CHIP.get(),4)));
            var treater=WatzProgressionGameTests.assemble(h,"hydrotreater",List.of(stack(ModItems.PLATE_WELDED_STEEL.get(),12),stack(ModItems.PLATE_CAST_COPPER.get(),6),
                    stack(ingot(ModIngots.NIOBIUM),8),stack(ingot(material),4),stack(ModItems.SHELL_STEEL.get(),8),stack(ModItems.PIPE_STEEL.get(),24),
                    stack(ModItems.MOTOR_DESH.get(),2),stack(ModItems.BISMOID_CIRCUIT.get(),1)));
            h.assertTrue(vacuum.is(ModBlocks.VACUUM_DISTILL.get().asItem())&&vacuum.getCount()==1
                    &&treater.is(ModBlocks.HYDROTREATER.get().asItem())&&treater.getCount()==1,"Paid source construction replaced a published machine identity");
        }h.succeed();
    }

    @GameTest(template="pwr_vessel",batch="oil_treatment_recipes")
    public static void bothGenuineDieselBlendsPayAllFiftyTicksRetainTheirFullFluidBillAndSurviveReload(GameTestHelper h){
        Fluid[] feed={ModFluids.DIESEL.getSource(),ModFluids.DIESEL_CRACK.getSource()};
        Fluid[] output={ModFluids.DIESEL_REFORM.getSource(),ModFluids.DIESEL_CRACK_REFORM.getSource()};
        for(int kind=0;kind<2;kind++)for(boolean swapped:new boolean[]{false,true}){
            var be=mixer(h);var handler=fluids(be);
            h.assertTrue(handler.fill(new FluidStack(swapped?ModFluids.REFORMATE.getSource():feed[kind],swapped?100:900),EXECUTE)==(swapped?100:900)
                    &&handler.fill(new FluidStack(swapped?feed[kind]:ModFluids.REFORMATE.getSource(),swapped?900:100),EXECUTE)==(swapped?900:100),"Genuine900:100 fuel blend refused either source tank order");
            var row=be.getCurrentRecipe();h.assertTrue(row!=null&&row.output()==output[kind]&&row.outputAmount()==1000&&row.amountA()==900&&row.amountB()==100
                    &&row.duration()==50&&row.energyPerTick()==50&&row.solidInput()==null,"Original diesel/reformate50t50HE source invoice changed");
            be.getTanks()[2].conform(output[kind]);be.getTanks()[2].fillNativeMb(output[kind],0,24000);
            var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);h.assertTrue(power.receiveEnergy(50,false)==50,"Mixer payment rejected");
            MachineMixerBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            h.assertTrue(be.getEnergyStored()==50&&be.getProgress()==0&&be.getTanks()[0].getFill()+be.getTanks()[1].getFill()==1000,"Full blended-fuel tank charged or consumed inputs");
            h.assertTrue(handler.drain(new FluidStack(output[kind],24000),EXECUTE).getAmount()==24000,"Could not recover QA output obstruction");
            MachineMixerBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);mix(h,be,48);
            h.assertTrue(be.getProgress()==49&&be.getTanks()[2].isEmpty()&&be.getTanks()[0].getFill()+be.getTanks()[1].getFill()==1000&&be.getEnergyStored()==0,
                    "Diesel blend released early or consumed its physical bill before final paid work");
            be.load(be.saveWithoutMetadata());mix(h,be,1);
            h.assertTrue(be.getProgress()==0&&be.getEnergyStored()==0&&be.getTanks()[0].isEmpty()&&be.getTanks()[1].isEmpty()
                    &&be.getTanks()[2].getStoredFluid()==output[kind]&&be.getTanks()[2].getFill()==1000,"Real2500HE blend lost source900+100mB, restart work, or output identity");
        }h.succeed();
    }

    @GameTest(template="fusion_facility",batch="oil_treatment_recipes",timeoutTicks=120)
    public static void actualWoodAshAndVanillaWaterMakeLyeThenExistingBauxiteChemistryAndFractionationEarnRedmud(GameTestHelper h){
        // Finite already-obtainable WOOD ash and recovered bauxite powder are
        // inputs; this fixture does not claim to mine the complete drill chain.
        var be=mixer(h);be.getInventory().setStackInSlot(1,new ItemStack(ModItems.WOOD_ASH_POWDER.get()));var handler=fluids(be);
        h.assertTrue(handler.fill(new FluidStack(Fluids.WATER,100),EXECUTE)==100,"Actual source lye Mixer refused vanilla water");
        var row=be.getCurrentRecipe();h.assertTrue(row!=null&&row.output()==ModFluids.LYE.getSource()&&row.outputAmount()==100&&row.duration()==100
                &&row.energyPerTick()==50&&row.solidCount()==1&&row.amountA()==100&&row.amountB()==0,"Original woodash1/water100→lye100100t50HE invoice changed");
        for(var invalid:List.of(ModItems.SOOT_POWDER.get(),ModItems.FLY_ASH_POWDER.get(),Items.COAL))
            h.assertTrue(!row.matchesSolid(new ItemStack(invalid)),"An unrelated ash/carbon silently replaced actual wood ash");
        mix(h,be,99);h.assertTrue(be.getProgress()==99&&be.getTanks()[2].isEmpty()&&be.getInventory().getStackInSlot(1).getCount()==1,"Lye production skipped source5000HE work");
        be.load(be.saveWithoutMetadata());mix(h,be,1);
        h.assertTrue(be.getEnergyStored()==0&&be.getTanks()[0].isEmpty()&&be.getInventory().getStackInSlot(1).isEmpty()&&be.getTanks()[2].getFill()==100,"Paid lye extraction lost original material/energy");
        var chemicalPos=new BlockPos(15,1,5);h.setBlock(chemicalPos,ModBlocks.CHEMICAL_PLANT.get());var chemical=(MachineChemicalPlantBlockEntity)h.getBlockEntity(chemicalPos);
        chemical.setSelectedRecipe(id("bedrock/bauxite_powder_solution"));chemical.getInventory().setStackInSlot(4,new ItemStack(ModItems.POWDER_BAUXITE.get()));
        var chemicalFluids=chemical.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var lye=handler.drain(new FluidStack(ModFluids.LYE.getSource(),50),EXECUTE);
        h.assertTrue(lye.getAmount()==50&&chemicalFluids.fill(lye,EXECUTE)==50,"Real lye transfer into the existing bauxite solution route lost material");
        var power=chemical.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int t=0;t<50;t++){h.assertTrue(power.receiveEnergy(100,false)==100,"Existing bauxite solution chemistry rejected paid source work");MachineChemicalPlantBlockEntity.tick(h.getLevel(),chemicalPos,chemical.getBlockState(),chemical);}
        h.assertTrue(chemical.getEnergyStored()==0&&chemical.getInventory().getStackInSlot(4).isEmpty()&&chemical.getInputTanks()[0].isEmpty(),"Existing bauxite solution route lost its one powder/50lye/5000HE invoice");
        var fractionPos=new BlockPos(28,1,5);h.setBlock(fractionPos,ModBlocks.FRACTION_TOWER.get());var fraction=(MachineFractionTowerBlockEntity)h.getBlockEntity(fractionPos);
        h.assertTrue(fraction.setSelectedFluid(ModFluids.BAUXITE_SOLUTION.getSource()),"Fraction Tower refused genuine bauxite solution");var fractionFluids=fraction.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var solution=chemicalFluids.drain(new FluidStack(ModFluids.BAUXITE_SOLUTION.getSource(),300),EXECUTE);
        h.assertTrue(solution.getAmount()==300&&fractionFluids.fill(solution,EXECUTE)==300,"Actual earned300bauxite solution transfer lost material");
        h.runAfterDelay(35,()->{
            h.assertTrue(fraction.getInputTanks()[0].isEmpty()&&fraction.getOutputTanks()[0].getStoredFluid()==ModFluids.REDMUD.getSource()&&fraction.getOutputTanks()[0].getFill()==150
                    &&fraction.getOutputTanks()[1].getStoredFluid()==ModFluids.SODIUM_ALUMINATE.getSource()&&fraction.getOutputTanks()[1].getFill()==150
                    &&be.getTanks()[2].getFill()==50&&chemical.getOutputTanks()[0].isEmpty(),"Genuine paid lye→bauxite→Fraction route lost redmud, aluminate, or retained50lye");h.succeed();
        });
    }
}
