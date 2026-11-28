package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.BedrockOreFragments;
import com.hbm_m.item.industrial.ItemBedrockOreBase;
import com.hbm_m.item.industrial.ItemBedrockOreGraded.Grade;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.CentrifugeRecipes;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import com.hbm_m.recipe.CrystallizerRecipes;
import com.hbm_m.worldgen.BedrockOreDensity.Type;
import java.util.ArrayList;
import java.util.HashSet;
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

/** Real processing of earned composition-bearing ore, not a recipe-graph seed. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class BedrockProgressionGameTests {
    private static final BlockPos PLANT=new BlockPos(4,1,5),SLOPPER=new BlockPos(14,1,5),CRYSTALLIZER=new BlockPos(24,1,5),CENTRIFUGE=new BlockPos(34,1,5);
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private record Batch(List<ItemStack> items,List<FluidStack> fluids){}
    private static ItemStack take(GameTestHelper h,List<ItemStack> stock,Item item,int count){
        ItemStack result=ItemStack.EMPTY;int remaining=count;
        for(var stack:stock)if(stack.is(item)&&remaining>0){int amount=Math.min(remaining,stack.getCount());if(result.isEmpty())result=stack.copyWithCount(amount);else result.grow(amount);stack.shrink(amount);remaining-=amount;}
        h.assertTrue(remaining==0,"Actual upstream stock cannot supply "+count+" of "+item+", missing="+remaining);return result;
    }
    private static FluidStack takeFluid(GameTestHelper h,List<FluidStack> stock,Fluid fluid,int count){
        int remaining=count;for(var stack:stock)if(stack.getFluid()==fluid&&remaining>0){int amount=Math.min(remaining,stack.getAmount());stack.shrink(amount);remaining-=amount;}
        h.assertTrue(remaining==0,"Actual upstream fluids cannot supply "+count+"mB "+fluid+", missing="+remaining);return new FluidStack(fluid,count);
    }
    private static int count(List<ItemStack> stock,Item item){return stock.stream().filter(stack->stack.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static int fluidCount(List<FluidStack> stock,Fluid fluid){return stock.stream().filter(stack->stack.getFluid()==fluid).mapToInt(FluidStack::getAmount).sum();}
    private static Batch chemical(GameTestHelper h,String path,List<ItemStack> solids,List<FluidStack> liquids){
        var recipe=(ChemicalPlantRecipe)h.getLevel().getRecipeManager().byKey(id(path)).orElseThrow();
        h.setBlock(PLANT,Blocks.AIR);h.setBlock(PLANT,ModBlocks.CHEMICAL_PLANT.get());var machine=(MachineChemicalPlantBlockEntity)h.getBlockEntity(PLANT);machine.setSelectedRecipe(recipe.getId());
        h.assertTrue(solids.size()==recipe.getItemInputs().size()&&liquids.size()==recipe.getFluidInputs().size(),"Processing fixture omitted a real source bill: "+path);
        for(int slot=0;slot<solids.size();slot++){var input=solids.get(slot);var required=recipe.getItemInputs().get(slot);h.assertTrue(input.getCount()==required.count()&&required.ingredient().test(input),"Wrong real chemical solid bill: "+path);machine.getInventory().setStackInSlot(4+slot,input.copy());}
        var fluids=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        for(int slot=0;slot<liquids.size();slot++){var input=liquids.get(slot);var required=recipe.getFluidInputs().get(slot);h.assertTrue(input.getAmount()==required.amount()&&net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(input.getFluid()).equals(required.fluidId()),"Wrong real chemical fluid bill: "+path);h.assertTrue(fluids.fill(input.copy(),IFluidHandler.FluidAction.EXECUTE)==input.getAmount(),"Working plant refused source fluid: "+path);}
        var power=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int tick=0;tick<recipe.getDuration();tick++){h.assertTrue(power.receiveEnergy(recipe.getPowerConsumption(),false)==recipe.getPowerConsumption(),"Chemical route refused its paid power: "+path);MachineChemicalPlantBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);}
        h.assertTrue(machine.getEnergyStored()==0,"Chemical source route discounted actual paid work: "+path);
        for(int slot=4;slot<=6;slot++)h.assertTrue(machine.getInventory().getStackInSlot(slot).isEmpty(),"Chemical route duplicated a solid feed: "+path);
        for(var tank:machine.getInputTanks())h.assertTrue(tank.isEmpty(),"Chemical route did not consume its exact source fluid bill: "+path);
        var items=new ArrayList<ItemStack>();for(int slot=7;slot<=9;slot++){var output=machine.getInventory().extractItem(slot,64,false);if(!output.isEmpty())items.add(output);}
        var outputFluids=new ArrayList<FluidStack>();for(var tank:machine.getOutputTanks())if(!tank.isEmpty()){int amount=tank.getFill();var fluid=tank.getStoredFluid();var output=fluids.drain(new FluidStack(fluid,amount),IFluidHandler.FluidAction.EXECUTE);h.assertTrue(output.getAmount()==amount&&output.getFluid()==fluid,"Final chemical coproduct extraction lost material: "+path);outputFluids.add(output);}
        for(var output:recipe.getItemOutputs())h.assertTrue(count(items,output.getItem())==output.getCount(),"Chemical source lost an item coproduct: "+path);
        for(var output:recipe.getFluidOutputs())h.assertTrue(fluidCount(outputFluids,output.getFluid())==output.getAmount(),"Chemical source lost a fluid coproduct: "+path);
        return new Batch(items,outputFluids);
    }
    private static List<ItemStack> centrifuge(GameTestHelper h,ItemStack input){
        h.setBlock(CENTRIFUGE,Blocks.AIR);h.setBlock(CENTRIFUGE,ModBlocks.CENTRIFUGE.get());var machine=(MachineCentrifugeBlockEntity)h.getBlockEntity(CENTRIFUGE);machine.getInventory().setStackInSlot(1,input.copy());var outputs=new ArrayList<ItemStack>();
        var power=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);int cycles=input.getCount(),duration=machine.getContainerData().get(1);
        for(int cycle=0;cycle<cycles;cycle++){
            for(int tick=0;tick<duration;tick++){h.assertTrue(power.receiveEnergy(25,false)==25,"Centrifuge refused paid work");MachineCentrifugeBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);}
            for(int slot=2;slot<6;slot++){var output=machine.getInventory().extractItem(slot,64,false);if(!output.isEmpty())outputs.add(output);}
        }
        h.assertTrue(machine.getInventory().getStackInSlot(1).isEmpty()&&machine.getEnergyStored()==0&&!outputs.isEmpty(),"Real source centrifuging failed its exact input/power bill: "+input);return outputs;
    }
    private static ItemStack crystallize(GameTestHelper h,ItemStack input,Fluid fluid){
        var recipe=CrystallizerRecipes.findRecipe(input,dev.architectury.fluid.FluidStack.create(fluid,8000));h.assertTrue(recipe!=null,"Source grade lacks real crystallizer route: "+input+"/"+fluid);
        int cycles=input.getCount()/recipe.getInputCount();h.assertTrue(cycles>0&&cycles*recipe.getInputCount()==input.getCount(),"Invalid crystallizer batch size");
        h.setBlock(CRYSTALLIZER,Blocks.AIR);h.setBlock(CRYSTALLIZER,ModBlocks.CRYSTALLIZER.get());var machine=(MachineCrystallizerBlockEntity)h.getBlockEntity(CRYSTALLIZER);machine.getInventory().setStackInSlot(0,input.copy());
        int amount=recipe.getAcidAmount()*cycles;h.assertTrue(machine.getTank().fillMb(fluid,amount)==amount,"Crystallizer rejected actual finite washing/solvent bill");
        var power=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);ItemStack earned=ItemStack.EMPTY;
        for(int cycle=0;cycle<cycles;cycle++){
            for(int tick=0;tick<recipe.getDuration();tick++){int cost=machine.getPowerRequired();h.assertTrue(power.receiveEnergy(cost,false)==cost,"Crystallizer rejected real paid work");MachineCrystallizerBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);}
            var output=machine.getInventory().extractItem(2,64,false);h.assertTrue(ItemStack.matches(output,recipe.getOutput()),"Actual grade washing lost its exact output");if(earned.isEmpty())earned=output;else earned.grow(output.getCount());
        }
        h.assertTrue(machine.getEnergyStored()==0&&machine.getInventory().getStackInSlot(0).isEmpty()&&machine.getTank().isEmpty(),"Crystallizer source route lost power/fluid/input conservation");return earned;
    }
    @GameTest(template="silex_beam",batch="bedrock_progression",timeoutTicks=400)
    public static void originalMiningDrillConstructionActuallyConsumesItsCompletePaidMaterialBill(GameTestHelper h){
        var recipe=(com.hbm_m.recipe.AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("excavator")).orElseThrow();
        h.assertTrue(recipe.getDuration()==200&&recipe.getPowerConsumption()==100,"Original excavator construction work/energy changed");
        var output=WatzProgressionGameTests.assemble(h,"excavator",List.of(new ItemStack(Items.STONE_BRICKS,8),new ItemStack(ModItems.getIngot(ModIngots.STEEL).get(),8),
                new ItemStack(Items.IRON_INGOT,8),new ItemStack(ModItems.MOTOR.get(),2),new ItemStack(ModItems.ANALOG_CIRCUIT.get())));
        h.assertTrue(output.is(ModItems.MINING_DRILL.get())&&output.getCount()==1,"Actual source materials do not construct the working mining drill");h.succeed();
    }
    @GameTest(template="silex_beam",batch="bedrock_progression")
    public static void allSixSourceTablesPreserveFortyThreeFragmentIdentitiesOriginalMassAndEveryCrumb(GameTestHelper h){
        h.assertTrue(BedrockOreFragments.Kind.values().length==43,"Source fragment catalogue changed");var found=new HashSet<BedrockOreFragments.Kind>();
        for(var type:Type.values())for(var grade:new Grade[]{Grade.PRIMARY,Grade.PRIMARY_ROASTED,Grade.PRIMARY_NOSULFURIC,Grade.PRIMARY_NOSOLVENT,Grade.PRIMARY_NORAD,Grade.PRIMARY_FIRST,Grade.PRIMARY_SECOND,Grade.SULFURIC_WASHED,Grade.SOLVENT_WASHED,Grade.RAD_WASHED}){
            var outputs=CentrifugeRecipes.getOutput(h.getLevel(),BedrockOreFragments.grade(grade,type,1));h.assertTrue(outputs!=null,"Source extraction row missing: "+type+"/"+grade);
            int crumbs=0;for(var output:outputs)if(!output.isEmpty()){
                if(output.getItem() instanceof com.hbm_m.item.industrial.BedrockOreFragmentItem fragment){found.add(fragment.kind());h.assertTrue(output.getCount()<=64,"Source fragment batch exceeds its actual stack capacity");}
                else{h.assertTrue(output.is(BedrockOreFragments.grade(Grade.CRUMBS,type,1).getItem()),"Full ingots/ores silently replaced1/9-unit source fragments");crumbs+=output.getCount();}
            }
            h.assertTrue(crumbs==((grade==Grade.PRIMARY||grade==Grade.PRIMARY_ROASTED)?0:1),"Original crumb coproduct lost or duplicated: "+grade);
        }
        h.assertTrue(found.size()==43,"Some newly registered fragments are not earned by actual source extraction");
        for(var kind:found)if(kind.requiresModernRecovery())h.assertTrue(!kind.modernRecoveryOutput().isEmpty(),"Mineral lacks its explicit modern recovery output: "+kind);else{
            var recipe=CrucibleSmeltingRecipes.resolve(BedrockOreFragments.stack(kind,1));h.assertTrue(recipe!=null&&recipe.output()==kind.moltenMaterial()&&recipe.amountNinths()==kind.moltenQuanta()*125L,"Fragment changed original integer-quanta/smeltsInto mass: "+kind);
        }
        h.assertTrue(CrucibleSmeltingRecipes.resolve(new ItemStack(ModItems.BEDROCK_ORE_FRAGMENT.get()))==null,"Unproven published generic fragments were reinterpreted as a material");h.succeed();
    }
    @GameTest(template="silex_beam",batch="bedrock_progression",timeoutTicks=400)
    public static void everyNonSmeltableMineralHasActualPaidNineToOneRecoveryAndUsefulSourceOutputs(GameTestHelper h){
        int tested=0;for(var kind:BedrockOreFragments.Kind.values())if(kind.requiresModernRecovery()){
            var result=chemical(h,"bedrock/recover_"+kind.id(),List.of(BedrockOreFragments.stack(kind,9)),List.of(new FluidStack(Fluids.WATER,250)));
            h.assertTrue(result.items().size()==1&&ItemStack.matches(result.items().get(0),kind.modernRecoveryOutput())&&fluidCount(result.fluids(),ModFluids.SLOP.getSource())==250,"Modern mineral recovery changed9:1identity or discarded its wash effluent: "+kind);tested++;
        }
        h.assertTrue(tested==11,"Modern wash accidentally replaced genuine melting or omitted a non-smeltable");
        var bauxite=chemical(h,"bedrock/bauxite_powder_solution",List.of(new ItemStack(ModItems.POWDER_BAUXITE.get())),List.of(new FluidStack(ModFluids.LYE.getSource(),50)));
        h.assertTrue(fluidCount(bauxite.fluids(),ModFluids.BAUXITE_SOLUTION.getSource())==300,"Recovered bauxite has no real downstream Mixer-equivalent route");
        var rare=centrifuge(h,new ItemStack(ModItems.RAREGROUND_ORE_CHUNK.get()));h.assertTrue(rare.size()==4&&count(rare,ModItems.NUGGET_ZIRCONIUM.get())==3,"Original rare-earth ingot/chunk lost its real elemental separation");h.succeed();
    }
    @GameTest(template="silex_beam",batch="bedrock_progression")
    public static void originalCrystallizerProductivityOnlyAppliesToInstalledRealEffectUpgrades(GameTestHelper h){
        h.setBlock(CRYSTALLIZER,Blocks.AIR);h.setBlock(CRYSTALLIZER,ModBlocks.CRYSTALLIZER.get());var machine=(MachineCrystallizerBlockEntity)h.getBlockEntity(CRYSTALLIZER);
        var recipe=CrystallizerRecipes.findRecipe(new ItemStack(ModItems.BORAX.get()),dev.architectury.fluid.FluidStack.create(ModFluids.SULFURIC_ACID.getSource(),500));
        h.assertTrue(recipe!=null&&recipe.getDuration()==600&&recipe.getProductivity()==.25F&&machine.getFreeChance(recipe)==0,"Original borax recipe granted free baseline input retention");
        machine.getInventory().setStackInSlot(5,new ItemStack(ModItems.UPGRADE_EFFECT_1.get()));h.assertTrue(machine.getFreeChance(recipe)==.25F,"Real EFFECT1 did not apply source productivity coefficient");
        machine.getInventory().setStackInSlot(6,new ItemStack(ModItems.UPGRADE_EFFECT_3.get()));h.assertTrue(machine.getFreeChance(recipe)==.75F,"EFFECT sum ignored original level3 cap");
        machine.getInventory().setStackInSlot(5,ItemStack.EMPTY);machine.getInventory().setStackInSlot(6,new ItemStack(ModItems.UPGRADE_SPEED_3.get()));h.assertTrue(machine.getFreeChance(recipe)==0,"A non-EFFECT upgrade enabled free resource production");h.succeed();
    }
    @GameTest(template="silex_beam",batch="bedrock_progression",timeoutTicks=400)
    public static void realMinedOreMakesChlorineAndPvcForTheActualWatzColumnWithoutOreOrIsotopeGuessing(GameTestHelper h){
        var sample=BedrockResourceGameTests.mineSample(h,-3144,-3760);var second=BedrockResourceGameTests.mineSample(h,-3144,-3760);h.assertTrue(ItemStack.isSameItemSameTags(sample,second),"Repeated original deposit produced inconsistent composition");sample.grow(second.getCount());
        h.setBlock(SLOPPER,Blocks.AIR);h.setBlock(SLOPPER,ModBlocks.ORE_SLOPPER.get());var slopper=(MachineOreSlopperBlockEntity)h.getBlockEntity(SLOPPER);
        h.assertTrue(slopper.isFacilityReady(),"Actual placed Slopper did not form its source structure");slopper.getInventory().setStackInSlot(MachineOreSlopperBlockEntity.SLOT_INPUT,sample);
        var slopFluids=slopper.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(slopFluids.fill(new FluidStack(Fluids.WATER,2000),IFluidHandler.FluidAction.EXECUTE)==2000,"Actual slopper rejected its finite natural-water bill");
        var power=slopper.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int tick=0;tick<1200;tick++){h.assertTrue(power.receiveEnergy(200,false)==200,"Slopper rejected real paid work");MachineOreSlopperBlockEntity.tick(h.getLevel(),slopper.getBlockPos(),slopper.getBlockState(),slopper);}
        var bases=new ArrayList<ItemStack>();for(int slot=MachineOreSlopperBlockEntity.OUTPUT_START;slot<=MachineOreSlopperBlockEntity.OUTPUT_END;slot++)bases.add(slopper.getInventory().extractItem(slot,64,false));
        for(var type:Type.values())h.assertTrue(count(bases,ItemBedrockOreBase.outputItem(type))==4&&Math.abs(slopper.getFraction(type)-.4)<1e-12,"Mined-sample sorting lost actual source amounts or fractional carry: "+type);
        h.assertTrue(slopper.getEnergyStored()==0&&slopper.getInputTanks()[0].isEmpty()&&slopper.getOutputTanks()[0].getFill()==2000,"Slopper did not pay240000HE/2000water or retain2000slop");
        var light=take(h,bases,ModItems.BEDROCK_ORE_BASE_LIGHT.get(),4);var washed=crystallize(h,light,Fluids.WATER);
        var primary=centrifuge(h,washed);var solvated=crystallize(h,take(h,primary,ModItems.BEDROCK_ORE_PRIMARY_LIGHT.get(),8),ModFluids.SOLVENT.getSource());
        var separated=centrifuge(h,solvated);var washedByproduct=crystallize(h,take(h,separated,ModItems.BEDROCK_ORE_SOLVENT_BYPRODUCT_LIGHT.get(),16),Fluids.WATER);
        var minerals=centrifuge(h,washedByproduct);h.assertTrue(count(minerals,BedrockOreFragments.stack(BedrockOreFragments.Kind.CHLOROCALCITE,1).getItem())==80&&count(minerals,ModItems.BEDROCK_ORE_CRUMBS_LIGHT.get())==16,"Actual solvent mineral extraction lost its original fragments/crumbs");
        var chlorine=new ArrayList<FluidStack>();var retained=new ArrayList<FluidStack>();
        for(int cycle=0;cycle<8;cycle++){
            var recovered=chemical(h,"bedrock/recover_chlorocalcite",List.of(take(h,minerals,BedrockOreFragments.stack(BedrockOreFragments.Kind.CHLOROCALCITE,1).getItem(),9)),List.of(new FluidStack(Fluids.WATER,250)));retained.addAll(recovered.fluids());
            var solution=chemical(h,"chemplant/processing_chlorocalcite_solution",List.of(recovered.items().get(0)),List.of(new FluidStack(Fluids.WATER,250),new FluidStack(ModFluids.NITRIC_ACID.getSource(),250)));
            var mixture=chemical(h,"chemplant/processing_chlorocalcite_mix",List.of(new ItemStack(ModItems.POWDER_FLUX.get())),List.of(takeFluid(h,solution.fluids(),ModFluids.CHLOROCALCITE_SOLUTION.getSource(),500),new FluidStack(ModFluids.SULFURIC_ACID.getSource(),500)));
            // Already-ported chemical envelope has both original passive
            // fractionation coproducts; no convenient one-fluid shortcut.
            var fractions=chemical(h,"chemplant/processing_chlorocalcite_fractionation",List.of(),List.of(takeFluid(h,mixture.fluids(),ModFluids.CHLOROCALCITE_MIX.getSource(),1000)));retained.add(takeFluid(h,fractions.fluids(),ModFluids.COLLOID.getSource(),500));
            var chlorides=chemical(h,"chemplant/chem_cccentrifuge",List.of(),List.of(takeFluid(h,fractions.fluids(),ModFluids.CHLOROCALCITE_CLEANED.getSource(),500),new FluidStack(ModFluids.SULFURIC_ACID.getSource(),8000)));retained.add(takeFluid(h,chlorides.fluids(),ModFluids.POTASSIUM_CHLORIDE.getSource(),250));
            var electrolysis=chemical(h,"chemplant/processing_calcium_chloride_electrolysis",List.of(),List.of(takeFluid(h,chlorides.fluids(),ModFluids.CALCIUM_CHLORIDE.getSource(),250)));chlorine.add(takeFluid(h,electrolysis.fluids(),ModFluids.CHLORINE.getSource(),125));retained.addAll(electrolysis.fluids());
        }
        h.assertTrue(fluidCount(chlorine,ModFluids.CHLORINE.getSource())==1000&&count(minerals,BedrockOreFragments.stack(BedrockOreFragments.Kind.CHLOROCALCITE,1).getItem())==8,"Full source chlorocalcite processing lost chlorine or invented whole dust per fragment");
        var pvc=new ArrayList<ItemStack>();for(int cycle=0;cycle<2;cycle++){var polymer=chemical(h,"watz/source_pvc",List.of(new ItemStack(ModItems.getPowder(ModIngots.CADMIUM).get())),List.of(new FluidStack(ModFluids.UNSATURATEDS.getSource(),250),takeFluid(h,chlorine,ModFluids.CHLORINE.getSource(),250)));pvc.addAll(polymer.items());}
        var column=WatzProgressionGameTests.assemble(h,"watzrod",List.of(new ItemStack(ModItems.PLATE_CAST_STEEL.get(),3),new ItemStack(ModItems.getIngot(ModIngots.ZIRCONIUM).get(),2),new ItemStack(ModItems.getIngot(ModIngots.SATURNITE).get(),2),take(h,pvc,ModItems.getIngot(ModIngots.PVC).get(),4)));
        h.assertTrue(column.is(ModBlocks.WATZ_ELEMENT.get().asItem())&&column.getCount()==3&&fluidCount(chlorine,ModFluids.CHLORINE.getSource())==500,"Earned PVC cannot build actual WATZ columns or source chlorine was lost");
        // The independent crystalline fraction retains its actual identity.
        // Earn radiosolvent from part of the SAME finite chlorine stock, then
        // recover borax via original RAD processing and real fractional metal
        // melting/casting, not guessed isotope/mineral output.
        var radio=chemical(h,"chemplant/processing_radiosolvent",List.of(),List.of(new FluidStack(ModFluids.REFORMGAS.getSource(),750),takeFluid(h,chlorine,ModFluids.CHLORINE.getSource(),250)));
        var crystalPrimary=centrifuge(h,take(h,bases,ModItems.BEDROCK_ORE_BASE_CRYSTAL.get(),2));
        var irradiated=crystallize(h,take(h,crystalPrimary,ModItems.BEDROCK_ORE_PRIMARY_CRYSTAL.get(),2),ModFluids.RADIOSOLVENT.getSource());
        takeFluid(h,radio.fluids(),ModFluids.RADIOSOLVENT.getSource(),500); // actual crystallizer bill, other500retained
        var radSeparated=centrifuge(h,irradiated);var radWashed=crystallize(h,take(h,radSeparated,ModItems.BEDROCK_ORE_RAD_BYPRODUCT_CRYSTAL.get(),4),Fluids.WATER);
        var radMinerals=centrifuge(h,radWashed);var boraxItem=BedrockOreFragments.stack(BedrockOreFragments.Kind.BORAX,1).getItem();
        h.assertTrue(count(radMinerals,boraxItem)==12&&count(radMinerals,ModItems.BEDROCK_ORE_CRUMBS_CRYSTAL.get())==4,"Authentic RAD-crystal centrifuging lost its borax fragments or crumbs");
        h.setBlock(PLANT,Blocks.AIR);h.setBlock(PLANT,ModBlocks.CRUCIBLE.get());var crucible=(MachineCrucibleBlockEntity)h.getBlockEntity(PLANT);
        var crucibleItems=crucible.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(crucibleItems.insertItem(0,take(h,radMinerals,boraxItem,9),false).isEmpty(),"Real crucible refused earned borax fragments");
        var heater=crucible.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int tick=0;tick<9*MachineCrucibleBlockEntity.PROCESS_TIME;tick++){h.assertTrue(heater.receiveEnergy(3,false)==3,"Real finite crucible heating bill was rejected");MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);}
        h.assertTrue(crucibleItems.getStackInSlot(0).isEmpty()&&crucible.getMaterialStack()!=null&&crucible.getMaterialStack().type==MaterialType.BORAX&&crucible.getMaterialStack().amount==1000&&crucible.getFractionalMeltNinths(MaterialType.BORAX)==0,"Nine real borax fragments lost exact original mass in crucible");
        var basinPos=PLANT.west(2);h.setBlock(basinPos,ModBlocks.FOUNDRY_BASIN.get());var basin=(MachineFoundryBasinBlockEntity)h.getBlockEntity(basinPos);h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_INGOT.get())),"Real basin refused borax's source ingot mold");
        for(int tick=0;tick<4;tick++)MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
        for(int tick=0;tick<MachineFoundryBasinBlockEntity.COOLOFF_TIME;tick++)MachineFoundryBasinBlockEntity.tick(h.getLevel(),basin.getBlockPos(),basin.getBlockState(),basin);
        var boraxIngot=basin.takeOutput();h.assertTrue(boraxIngot.is(ModItems.INGOT_BORAX.get())&&boraxIngot.getCount()==1&&crucible.getMaterialStack()==null,"Real molten borax could not finish one earned ingot");
        h.setBlock(PLANT,Blocks.AIR);h.setBlock(PLANT,ModBlocks.SHREDDER.get());var shredder=(MachineShredderBlockEntity)h.getBlockEntity(PLANT);shredder.getInventory().setStackInSlot(0,boraxIngot);shredder.getInventory().setStackInSlot(27,new ItemStack(ModItems.BLADE_STEEL.get()));shredder.getInventory().setStackInSlot(28,new ItemStack(ModItems.BLADE_STEEL.get()));shredder.setEnergyStored(300);
        for(int tick=0;tick<60;tick++)MachineShredderBlockEntity.tick(h.getLevel(),shredder.getBlockPos(),shredder.getBlockState(),shredder);
        var boraxDust=shredder.getInventory().extractItem(9,64,false);h.assertTrue(boraxDust.is(ModItems.BORAX.get())&&boraxDust.getCount()==1&&shredder.getEnergyStored()==0,"Source ingot->dust processing lost borax or skipped paid shredding");
        var boron=crystallize(h,boraxDust,ModFluids.SULFURIC_ACID.getSource());h.assertTrue(boron.is(ModItems.getTinyPowder(ModIngots.BORON).orElseThrow().get())&&boron.getCount()==3,"Genuinely mined borax cannot finish the original boron-recovery route");
        h.assertTrue(count(radMinerals,boraxItem)==3&&fluidCount(chlorine,ModFluids.CHLORINE.getSource())==250&&fluidCount(radio.fluids(),ModFluids.RADIOSOLVENT.getSource())==500,"Borax recovery duplicated feed or discarded retained solvent/chlorine");
        h.assertTrue(fluidCount(retained,ModFluids.SLOP.getSource())==2000&&fluidCount(retained,ModFluids.COLLOID.getSource())==4000&&fluidCount(retained,ModFluids.POTASSIUM_CHLORIDE.getSource())==2000&&fluidCount(retained,ModFluids.CALCIUM_SOLUTION.getSource())==1000,"Long source pipeline discarded a mandatory coproduct");
        h.assertTrue(slopper.getOutputTanks()[0].getFill()==2000&&Math.abs(slopper.getFraction(Type.LIGHT)-.4)<1e-12,"Downstream processing silently reset original Slopper fractions/effluent");h.succeed();
    }
}
