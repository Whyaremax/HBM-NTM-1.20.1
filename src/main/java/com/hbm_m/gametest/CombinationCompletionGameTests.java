package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCombinationOvenBlock;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.MachinePressBlockEntity;
import com.hbm_m.blockentity.machines.MachineRotaryFurnaceBlockEntity;
import com.hbm_m.blockentity.machines.MachineShredderBlockEntity;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.CokeItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CombinationOvenRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

/** Source completion: real formed ovens, finite hot coolant and naturally ticking machines only. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CombinationCompletionGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private record Row(String path,Item input,Item output,int outputCount,Fluid fluid,int amount){
        ResourceLocation key(){return id("combination_oven/"+path);}
        ItemStack inputStack(){return new ItemStack(input);}
        ItemStack outputStack(){return outputCount==0?ItemStack.EMPTY:new ItemStack(output,outputCount);}
    }
    private static List<Row> rows(){return List.of(
            new Row("coal_briquette",ModItems.COAL_BRIQUETTE.get(),ModItems.COAL_COKE.get(),1,ModFluids.COALCREOSOTE.getSource(),150),
            new Row("lignite_briquette",ModItems.LIGNITE_BRIQUETTE.get(),ModItems.LIGNITE_COKE.get(),1,ModFluids.COALCREOSOTE.getSource(),100),
            new Row("wood_briquette",ModItems.WOOD_BRIQUETTE.get(),Items.CHARCOAL,1,ModFluids.WOODOIL.getSource(),500),
            new Row("molysite",ModItems.MOLYSITE.get(),Items.IRON_INGOT,1,ModFluids.CHLORINE.getSource(),250),
            new Row("cinnabar",ModItems.CINNABAR.get(),ModItems.SULFUR.get(),1,ModFluids.MERCURY.getSource(),100),
            new Row("glowstone",Items.GLOWSTONE_DUST,ModItems.SULFUR.get(),1,ModFluids.CHLORINE.getSource(),100),
            new Row("sodalite",ModItems.GEM_SODALITE.get(),ModItems.POWDER_SODIUM.get(),1,ModFluids.CHLORINE.getSource(),100),
            new Row("cryolite",ModItems.CRYOLITE.get(),ModItems.getPowder(ModIngots.ALUMINUM).get(),1,ModFluids.LYE.getSource(),150),
            new Row("sodium",ModItems.POWDER_SODIUM.get(),Items.AIR,0,ModFluids.SODIUM.getSource(),100),
            new Row("crude_tar",ModItems.CRUDE_TAR.get(),ModItems.PETROLEUM_COKE.get(),1,Fluids.EMPTY,0),
            new Row("crack_tar",ModItems.CRACK_TAR.get(),ModItems.PETROLEUM_COKE.get(),1,Fluids.EMPTY,0),
            new Row("coal_tar",ModItems.COAL_TAR.get(),ModItems.COAL_COKE.get(),1,Fluids.EMPTY,0),
            new Row("wood_tar",ModItems.WOOD_TAR.get(),ModItems.COAL_COKE.get(),1,Fluids.EMPTY,0),
            new Row("sugar_cane",Items.SUGAR_CANE,Items.SUGAR,2,ModFluids.ETHANOL.getSource(),50),
            new Row("clay",Blocks.CLAY.asItem(),Blocks.BRICKS.asItem(),1,Fluids.EMPTY,0));}
    private static CombinationOvenRecipe loaded(GameTestHelper h,Row row){return (CombinationOvenRecipe)h.getLevel().getRecipeManager().byKey(row.key()).orElseThrow();}
    private static IItemHandler items(MachineCombinationOvenBlockEntity be){return be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);}
    private static IFluidHandler fluids(MachineCombinationOvenBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}
    private static MachineCombinationOvenBlockEntity oven(GameTestHelper h,BlockPos at){
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=-1;y<=1;y++)h.setBlock(at.offset(x,y,z),Blocks.AIR);
        h.setBlock(at,ModBlocks.COMBINATION_OVEN.get().defaultBlockState().setValue(MachineCombinationOvenBlock.FACING,Direction.NORTH));
        var be=(MachineCombinationOvenBlockEntity)h.getBlockEntity(at);
        h.assertTrue(be.isFacilityReady()&&be.getInventory().getSlots()==4,"The source completion fixture requires a genuinely formed18-cell/four-slot oven");return be;
    }
    private static HeatExBlockEntity finiteSource(GameTestHelper h,MachineCombinationOvenBlockEntity oven,int hot){
        var at=oven.getBlockPos().below();h.getLevel().setBlockAndUpdate(at,ModBlocks.HEATEX.get().defaultBlockState());
        var source=(HeatExBlockEntity)h.getLevel().getBlockEntity(at);
        h.assertTrue(source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                .fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),hot),EXECUTE)==hot,"Finite actual hot-coolant source rejected its input");
        // No direct HeatEx.tick, clock update, heat bank or paid-progress injection.
        return source;
    }
    private static void assertRow(GameTestHelper h,Row expected,CombinationOvenRecipe actual){
        h.assertTrue(actual.getId().equals(expected.key())&&actual.isThermal()&&actual.isPyrolysis()&&actual.getHeatRequired()==20000&&actual.getDuration()==20000
                &&actual.getInputCount()==1&&actual.matchesInput(expected.inputStack())&&actual.getFluidId()==null&&actual.getFluidAmount()==0,
                "Original source input/mode/20kTU invoice changed: "+expected.key());
        h.assertTrue(actual.hasItemOutput()==(expected.outputCount()>0)&&ItemStack.matches(actual.getOutput(),expected.outputStack())
                &&actual.hasFluidOutput()==(expected.amount()>0)&&actual.getFluidOutput()==expected.fluid()&&actual.getFluidOutputAmount()==expected.amount(),
                "Optional source products were erased or replaced by fake AIR/fluid: "+expected.key());
        var choices=actual.getInput().getItems();h.assertTrue(choices.length>0,"Empty recipe tag in source completion: "+expected.key());
        for(var choice:choices)h.assertTrue(!choice.isEmpty()&&!choice.is(Items.BARRIER),"Source completion displays an empty-tag barrier: "+expected.key());
    }

    @GameTest(template="chimney_facility",batch="combination_completion")
    public static void fifteenLoadedSourceRowsHaveRealBoundInputsAndIndependentThermalOutputShapes(GameTestHelper h){
        int dual=0,itemOnly=0,fluidOnly=0;
        for(var row:rows()){var actual=loaded(h,row);assertRow(h,row,actual);if(actual.hasItemOutput()&&actual.hasFluidOutput())dual++;else if(actual.hasItemOutput())itemOnly++;else fluidOnly++;}
        h.assertTrue(dual==9&&itemOnly==5&&fluidOnly==1,"Original fifteen-row optional-output partition changed");
        Item[] fuels={ModItems.COAL_BRIQUETTE.get(),ModItems.LIGNITE_BRIQUETTE.get(),ModItems.WOOD_BRIQUETTE.get(),ModItems.POWDER_SAWDUST.get()};int[] burn={2000,1600,400,100};
        for(int i=0;i<fuels.length;i++){
            var stock=new ItemStack(fuels[i]);stock.getOrCreateTag().putInt("BurnTime",Integer.MAX_VALUE);stock.getOrCreateTag().putLong("heat",Long.MAX_VALUE);
            h.assertTrue(ForgeHooks.getBurnTime(stock,RecipeType.SMELTING)==burn[i]&&MachineRotaryFurnaceBlockEntity.fuelTicks(stock)==burn[i]/2
                    &&MachineRotaryFurnaceBlockEntity.fuelHeat(stock)==1&&!CokeItem.isAnyCoke(stock),"Source briquette/sawdust fuel trusted forged NBT or became a Coke identity");
            for(var hazard:List.of(HazardRegistry.RADIATION,HazardRegistry.HOT,HazardRegistry.HYDROACTIVE,HazardRegistry.BLINDING,HazardRegistry.EXPLOSIVE,HazardRegistry.DIGAMMA))
                h.assertTrue(HazardSystem.getHazardLevelFromStack(stock,hazard)==0,"Ordinary briquette/sawdust acquired an invented HBM hazard");
        }
        MainRegistry.LOGGER.info("HBM_COMBINATION_CATALOG_PASS rows15=true dual9ItemOnly5FluidOnly1=true boundInputs=true sourceFuelProfiles=true noInventedHazards=true");h.succeed();
    }

    @GameTest(template="chimney_facility",batch="combination_completion",timeoutTicks=1200)
    public static void allFifteenActualSourceRowsShareFiniteNaturalHeatAndRecoverExactlyThreeHundredThousandWork(GameTestHelper h){
        var oven=oven(h,new BlockPos(8,2,8));var source=finiteSource(h,oven,2000);
        CombinationThermalTestDriver.when(h,()->source.getTanks()[0].isEmpty(),()->{
            h.assertTrue(source.getTanks()[1].getFill()==2000,"Natural HeatEx did not retain its finite2000cold-coolant coproduct");
            var ledger=new CombinationThermalTestDriver.Ledger(h,()->oven,source,600000);
            runRow(h,oven,source,ledger,0);
        });
    }
    private static void runRow(GameTestHelper h,MachineCombinationOvenBlockEntity oven,HeatExBlockEntity source,CombinationThermalTestDriver.Ledger ledger,int index){
        if(index==rows().size()){
            CombinationThermalTestDriver.after(h,10,()->{
                h.assertTrue(ledger.paid()==300000&&oven.getProgress()==0&&oven.getInventory().getStackInSlot(0).isEmpty()
                        &&oven.getInventory().getStackInSlot(1).isEmpty()&&oven.getTank().isEmpty(),"Recovered source completion replayed products or exceeded fifteen20kTU invoices");
                ledger.assertConserved();h.assertTrue(source.getTanks()[1].getFill()==2000&&!oven.getCapability(ForgeCapabilities.ENERGY).isPresent()&&oven.getEnergyStored()==0,"Thermal source completion lost coolant or invented FE");
                MainRegistry.LOGGER.info("HBM_COMBINATION_COMPLETION_PASS naturallyPaidRows15=true processTU=300000 finiteHotMb=2000 finiteSourceTU=600000 explicitDecay=true actualItemAndFluidRecovery=true noReplayTenEpochs=true");h.succeed();
            });return;
        }
        var row=rows().get(index);assertRow(h,row,loaded(h,row));
        h.assertTrue(oven.getInventory().getStackInSlot(0).isEmpty()&&oven.getInventory().getStackInSlot(1).isEmpty()&&oven.getTank().isEmpty(),"Next source row would overwrite retained material");
        h.assertTrue(items(oven).insertItem(0,row.inputStack(),false).isEmpty(),"Real source input automation rejected "+row.key());
        CombinationThermalTestDriver.when(h,()->oven.getInventory().getStackInSlot(0).isEmpty(),()->{
            h.assertTrue(ledger.paid()==20000L*(index+1)&&oven.getProgress()==0&&ItemStack.matches(oven.getInventory().getStackInSlot(1),row.outputStack())
                    &&(row.amount()==0?oven.getTank().isEmpty():oven.getTank().getStoredFluid()==row.fluid()&&oven.getTank().getFill()==row.amount()),
                    "Naturally paid source row lost one output or20kTU work: "+row.key()+" "+CombinationThermalTestDriver.diagnostic(oven));
            if(row.outputCount()>0){
                var before=oven.saveWithoutMetadata();h.assertTrue(ItemStack.matches(items(oven).extractItem(1,64,true),row.outputStack())&&before.equals(oven.saveWithoutMetadata()),"Item recovery simulation spent source credit");
                h.assertTrue(ItemStack.matches(items(oven).extractItem(1,64,false),row.outputStack()),"Actual output-only item cap lost "+row.key());
            }
            if(row.amount()>0){
                var before=oven.saveWithoutMetadata();var simulated=fluids(oven).drain(new FluidStack(row.fluid(),row.amount()),SIMULATE);
                h.assertTrue(simulated.getAmount()==row.amount()&&simulated.getFluid()==row.fluid()&&before.equals(oven.saveWithoutMetadata()),"Fluid recovery simulation spent source credit");
                var actual=fluids(oven).drain(new FluidStack(row.fluid(),row.amount()),EXECUTE);h.assertTrue(actual.getAmount()==row.amount()&&actual.getFluid()==row.fluid(),"Actual source fluid cap lost "+row.key());
            }
            h.assertTrue(oven.getInventory().getStackInSlot(1).isEmpty()&&oven.getTank().isEmpty(),"Recovery retained a hidden source product");ledger.assertConserved();
            MainRegistry.LOGGER.info("HBM_COMBINATION_SOURCE_ROW_PASS id={} paidTU=20000 itemCount={} fluidMb={} naturalWorldTick=true",row.key(),row.outputCount(),row.amount());
            runRow(h,oven,source,ledger,index+1);
        });
    }

    @GameTest(template="chimney_facility",batch="combination_completion",timeoutTicks=350)
    public static void optionalOutputsIgnoreOnlyAbsentProductsWhileRealCoproductsBackpressureAtomically(GameTestHelper h){
        var fluidOnly=oven(h,new BlockPos(8,2,8));var itemOnly=oven(h,new BlockPos(20,2,8));var dual=oven(h,new BlockPos(32,2,8));
        var ovens=List.of(fluidOnly,itemOnly,dual);var sources=new ArrayList<HeatExBlockEntity>();
        for(var oven:ovens)sources.add(finiteSource(h,oven,1000));
        CombinationThermalTestDriver.when(h,()->sources.stream().allMatch(source->source.getTanks()[0].isEmpty()),()->{
            var ledgers=new ArrayList<CombinationThermalTestDriver.Ledger>();for(int i=0;i<3;i++){var be=ovens.get(i);ledgers.add(new CombinationThermalTestDriver.Ledger(h,()->be,sources.get(i),300000));}
            fluidOnly.getInventory().setStackInSlot(0,new ItemStack(ModItems.POWDER_SODIUM.get()));fluidOnly.getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,64));
            fluidOnly.getTank().conform(Fluids.WATER);fluidOnly.getTank().fillNativeMb(Fluids.WATER,0,24000);
            itemOnly.getInventory().setStackInSlot(0,new ItemStack(ModItems.CRUDE_TAR.get()));itemOnly.getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,64));
            itemOnly.getTank().conform(Fluids.WATER);itemOnly.getTank().fillNativeMb(Fluids.WATER,0,24000);
            dual.getInventory().setStackInSlot(0,new ItemStack(ModItems.GEM_SODALITE.get()));dual.getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,64));
            CombinationThermalTestDriver.after(h,5,()->{
                for(int i=0;i<3;i++)h.assertTrue(ledgers.get(i).paid()==0&&ovens.get(i).getProgress()==0&&ovens.get(i).getInventory().getStackInSlot(0).getCount()==1,"Blocked real output charged work or consumed source input");
                h.assertTrue(fluids(fluidOnly).drain(new FluidStack(Fluids.WATER,24000),EXECUTE).getAmount()==24000,"Cannot recover explicit fluid-only obstruction");
                h.assertTrue(items(itemOnly).extractItem(1,64,false).getCount()==64&&items(dual).extractItem(1,64,false).getCount()==64,"Cannot recover explicit solid-output obstructions");
                dual.getTank().conform(ModFluids.CHLORINE.getSource());dual.getTank().fillNativeMb(ModFluids.CHLORINE.getSource(),0,24000);
                CombinationThermalTestDriver.after(h,5,()->{
                    h.assertTrue(ledgers.get(2).paid()==0&&dual.getInventory().getStackInSlot(1).isEmpty()&&dual.getInventory().getStackInSlot(0).getCount()==1,"Full fluid coproduct released an unpaired dual-output item");
                    h.assertTrue(fluids(dual).drain(new FluidStack(ModFluids.CHLORINE.getSource(),24000),EXECUTE).getAmount()==24000,"Cannot recover explicit dual-output fluid obstruction");
                    CombinationThermalTestDriver.when(h,()->ovens.stream().allMatch(be->be.getInventory().getStackInSlot(0).isEmpty()),()->{
                        for(var ledger:ledgers){h.assertTrue(ledger.paid()==20000,"Optional-output shape changed its20kTU source price");ledger.assertConserved();}
                        h.assertTrue(fluidOnly.getInventory().getStackInSlot(1).is(Items.DIRT)&&fluidOnly.getInventory().getStackInSlot(1).getCount()==64
                                &&fluidOnly.getTank().getStoredFluid()==ModFluids.SODIUM.getSource()&&fluidOnly.getTank().getFill()==100,"Fluid-only sodium wrongly required/changed an unrelated solid-output slot");
                        h.assertTrue(itemOnly.getInventory().getStackInSlot(1).is(ModItems.PETROLEUM_COKE.get())&&itemOnly.getInventory().getStackInSlot(1).getCount()==1
                                &&itemOnly.getTank().getStoredFluid()==Fluids.WATER&&itemOnly.getTank().getFill()==24000,"Item-only tar wrongly required/changed an unrelated full fluid tank");
                        h.assertTrue(dual.getInventory().getStackInSlot(1).is(ModItems.POWDER_SODIUM.get())&&dual.getInventory().getStackInSlot(1).getCount()==1
                                &&dual.getTank().getStoredFluid()==ModFluids.CHLORINE.getSource()&&dual.getTank().getFill()==100,"Dual-output source atomicity lost its solid or fluid product");
                        MainRegistry.LOGGER.info("HBM_COMBINATION_OPTIONAL_OUTPUT_PASS fluidOnlyIgnoresUnrelatedSolid=true itemOnlyIgnoresUnrelatedFullTank=true dualBothOutputsBackpressure=true eachPaid20kTU=true");h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template="fusion_facility",batch="combination_completion",timeoutTicks=1000)
    public static void genuineLogAndPlankShreddingFeedsReusableFlatStampBriquettesAndActualSourceFurnaceBurns(GameTestHelper h){
        var log=shredder(h,new BlockPos(8,2,8),Items.OAK_LOG);var plank=shredder(h,new BlockPos(20,2,8),Items.OAK_PLANKS);
        CombinationThermalTestDriver.when(h,()->!log.getInventory().getStackInSlot(9).isEmpty()&&!plank.getInventory().getStackInSlot(9).isEmpty(),()->{
            for(var shredder:List.of(log,plank))h.assertTrue(shredder.getInventory().getStackInSlot(0).isEmpty()&&shredder.getEnergyStored()==0
                    &&shredder.getInventory().getStackInSlot(27).getDamageValue()==1&&shredder.getInventory().getStackInSlot(28).getDamageValue()==1,"Real sawdust shredding skipped finite300HE or source blade wear");
            var logDust=log.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(9,64,false);
            var plankDust=plank.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(9,64,false);
            h.assertTrue(logDust.is(ModItems.POWDER_SAWDUST.get())&&logDust.getCount()==4&&plankDust.is(ModItems.POWDER_SAWDUST.get())&&plankDust.getCount()==1,"Authentic log4/plank1 sawdust quantities changed");logDust.grow(plankDust.getCount());
            var coal=press(h,new BlockPos(8,2,22),new ItemStack(ModItems.getPowders(ModPowders.COAL).get()));
            var lignite=press(h,new BlockPos(20,2,22),new ItemStack(ModItems.LIGNITE_POWDER.get()));
            var wood=press(h,new BlockPos(32,2,22),logDust.split(1));var presses=List.of(coal,lignite,wood);
            CombinationThermalTestDriver.when(h,()->presses.stream().allMatch(be->!be.getInventory().getStackInSlot(3).isEmpty()),()->{
                Item[] expected={ModItems.COAL_BRIQUETTE.get(),ModItems.LIGNITE_BRIQUETTE.get(),ModItems.WOOD_BRIQUETTE.get()};var earned=new ArrayList<ItemStack>();
                for(int i=0;i<3;i++){var be=presses.get(i);h.assertTrue(be.getInventory().getStackInSlot(0).isEmpty()&&be.getInventory().getStackInSlot(2).isEmpty()
                        &&be.getInventory().getStackInSlot(1).is(ModItems.STAMP_IRON_FLAT.get())&&be.getInventory().getStackInSlot(1).getDamageValue()==1
                        &&be.saveWithoutMetadata().getInt("burnTime")==1400&&be.getInventory().getStackInSlot(3).is(expected[i])&&be.getInventory().getStackInSlot(3).getCount()==1,
                        "Real reusable flat-stamp press lost its source powder/briquette/fuel invoice");earned.add(be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(3,1,false));}
                h.assertTrue(logDust.getCount()==4,"Sawdust pressing duplicated or discarded genuine shredding output");earned.add(logDust.split(2));
                var furnaces=new ArrayList<FurnaceBlockEntity>();
                for(int i=0;i<4;i++){var at=new BlockPos(8+i*8,2,38);h.setBlock(at,Blocks.FURNACE);var be=(FurnaceBlockEntity)h.getBlockEntity(at);be.setItem(0,new ItemStack(Items.SAND));be.setItem(1,earned.get(i));furnaces.add(be);}
                CombinationThermalTestDriver.when(h,()->furnaces.stream().allMatch(be->be.getItem(2).is(Items.GLASS)),()->{
                    int[] full={2000,1600,400,200};for(int i=0;i<4;i++){var be=furnaces.get(i);int remaining=be.saveWithoutMetadata().getInt("BurnTime");
                        h.assertTrue(be.getItem(0).isEmpty()&&be.getItem(1).isEmpty()&&be.getItem(2).getCount()==1&&Math.abs(remaining-(full[i]-200+1))<=2,
                                "Actual natural furnace did not pay source briquette/sawdust fuel profile: index="+i+" remaining="+remaining);}
                    h.assertTrue(logDust.getCount()==2&&log.getInventory().getStackInSlot(9).isEmpty()&&plank.getInventory().getStackInSlot(9).isEmpty(),"Real upstream sawdust ownership was duplicated/lost after pressing and burning");
                    MainRegistry.LOGGER.info("HBM_COMBINATION_BRIQUETTE_UPSTREAM_PASS naturalLog4Plank1Sawdust=true paidShredder600HE=true actualReusableFlatPresses3=true exactStampWearAndCoalFuel=true actualFourFurnaceSmelts=true sourceBriquetteAndSawdustBurns=true retainedSawdust2=true");h.succeed();
                });
            });
        });
    }
    private static MachineShredderBlockEntity shredder(GameTestHelper h,BlockPos at,Item source){
        h.setBlock(at,ModBlocks.SHREDDER.get());var be=(MachineShredderBlockEntity)h.getBlockEntity(at);
        be.getInventory().setStackInSlot(0,new ItemStack(source));be.getInventory().setStackInSlot(27,new ItemStack(ModItems.BLADE_STEEL.get()));be.getInventory().setStackInSlot(28,new ItemStack(ModItems.BLADE_STEEL.get()));
        h.assertTrue(be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(300,false)==300,"Real sawdust Shredder rejected finite300HE input");return be;
    }
    private static MachinePressBlockEntity press(GameTestHelper h,BlockPos at,ItemStack source){
        h.setBlock(at,ModBlocks.PRESS.get());var be=(MachinePressBlockEntity)h.getBlockEntity(at);var cap=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(cap.insertItem(0,new ItemStack(Items.COAL),false).isEmpty()&&cap.insertItem(1,new ItemStack(ModItems.STAMP_IRON_FLAT.get()),false).isEmpty()
                &&cap.insertItem(2,source,false).isEmpty(),"Actual flat-stamp press rejected source ingredients");return be;
    }
}
