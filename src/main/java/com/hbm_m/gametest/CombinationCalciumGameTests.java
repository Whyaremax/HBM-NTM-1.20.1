package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.recipe.CombinationOvenRecipe;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CombinationCalciumGameTests {
    private static final BlockPos SOURCE=new BlockPos(10,1,8),OVEN=SOURCE.above(),CRUCIBLE=new BlockPos(20,1,8);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static MachineCombinationOvenBlockEntity oven(GameTestHelper h){h.setBlock(OVEN,Blocks.AIR);h.setBlock(OVEN,ModBlocks.COMBINATION_OVEN.get());return (MachineCombinationOvenBlockEntity)h.getBlockEntity(OVEN);}
    private static void tick(GameTestHelper h,MachineCombinationOvenBlockEntity oven){MachineCombinationOvenBlockEntity.tick(h.getLevel(),oven.getBlockPos(),oven.getBlockState(),oven);}
    private static HeatExBlockEntity thermalSource(GameTestHelper h){
        h.setBlock(SOURCE,Blocks.AIR);h.setBlock(SOURCE,ModBlocks.HEATEX.get());var source=(HeatExBlockEntity)h.getBlockEntity(SOURCE);
        var fluids=source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        // Finite actual primary-loop hot coolant, not a direct heat-field injection.
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),1000),EXECUTE)==1000,"Actual exchanger refused finite primary-loop hot coolant");
        HeatExBlockEntity.tick(h.getLevel(),source.getBlockPos(),source.getBlockState(),source);
        h.assertTrue(source.getHeatStored()==300000&&source.getTanks()[0].isEmpty()&&source.getTanks()[1].getFill()==1000,"Actual primary-loop exchanger did not conserve coolant/300k thermal units");return source;
    }
    @GameTest(template="solar_facility",batch="combination_calcium",timeoutTicks=400)
    public static void realThermalPyrolysisRestoresBothCalciumSourcesAndAllTheirFluidCoproducts(GameTestHelper h){
        calciumCase(h,false);
    }
    private static void calciumCase(GameTestHelper h,boolean chloride){
            h.setBlock(SOURCE,Blocks.AIR);var oven=oven(h);var input=chloride?new ItemStack(ModItems.POWDER_CHLOROCALCITE.get()):new ItemStack(ModItems.getPowders(ModPowders.LIMESTONE).get());
            oven.getInventory().setStackInSlot(0,input);CombinationThermalTestDriver.after(h,30,()->{
            h.assertTrue(oven.getProgress()==0&&oven.getInventory().getStackInSlot(1).isEmpty()&&oven.getInventory().getStackInSlot(0).getCount()==1,"Cold oven manufactured calcium or spent waiting source material: "+CombinationThermalTestDriver.diagnostic(oven));
            var source=thermalSource(h);var ledger=new CombinationThermalTestDriver.Ledger(h,()->oven,source,300000);
            CombinationThermalTestDriver.when(h,()->!oven.getInventory().getStackInSlot(1).isEmpty(),()->{
            var calcium=oven.getInventory().extractItem(1,1,false);
            h.assertTrue(calcium.is(ModItems.getPowder(ModIngots.CALCIUM).get())&&calcium.getCount()==1&&ledger.paid()==20000&&oven.getInventory().getStackInSlot(0).isEmpty(),"Actual limestone/chlorocalcite pyrolysis lost calcium or did not consume its exact source20kTU work: chloride="+chloride+" paid="+ledger.paid());ledger.assertConserved();
            var fluids=oven.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var gas=chloride?ModFluids.CHLORINE.getSource():ModFluids.CARBONDIOXIDE.getSource();int amount=chloride?250:50;
            h.assertTrue(oven.getTank().getFill()==amount&&fluids.fill(new FluidStack(gas,amount),EXECUTE)==0,"Pyrolysis output was silently treated as an input or had wrong source amount");
            var produced=fluids.drain(new FluidStack(gas,amount),EXECUTE);h.assertTrue(produced.getAmount()==amount&&produced.getFluid()==gas&&oven.getTank().isEmpty(),"Calcium's actual fluid coproduct was lost");
            // The real recovered powder must become usable molten calcium and a real ingot, not a renamed inert item.
            h.setBlock(CRUCIBLE.west(2),Blocks.AIR);h.setBlock(CRUCIBLE,Blocks.AIR);h.setBlock(CRUCIBLE,ModBlocks.CRUCIBLE.get());var crucible=(MachineCrucibleBlockEntity)h.getBlockEntity(CRUCIBLE);
            var items=crucible.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(items.insertItem(0,calcium,false).isEmpty(),"Actual crucible refused newly recovered calcium");
            var heat=crucible.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for(int i=0;i<MachineCrucibleBlockEntity.PROCESS_TIME;i++){h.assertTrue(heat.receiveEnergy(3,false)==3,"Actual calcium melting refused finite heating payment");MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);}
            h.assertTrue(crucible.getMaterialNinths(MaterialType.CALCIUM)==9000,"A recovered calcium powder could not become exactly one ingot's molten precursor");
            var basinPos=CRUCIBLE.west(2);h.setBlock(basinPos,Blocks.AIR);h.setBlock(basinPos,ModBlocks.FOUNDRY_BASIN.get());var basin=(MachineFoundryBasinBlockEntity)h.getBlockEntity(basinPos);h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_INGOT.get())),"Real basin refused calcium ingot mold");
            for(int i=0;i<4;i++)MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
            for(int i=0;i<MachineFoundryBasinBlockEntity.COOLOFF_TIME;i++)MachineFoundryBasinBlockEntity.tick(h.getLevel(),basin.getBlockPos(),basin.getBlockState(),basin);
            var ingot=basin.takeOutput();h.assertTrue(ingot.is(ModItems.getIngot(ModIngots.CALCIUM).get())&&ingot.getCount()==1,"Actual source calcium could not finish the BSCCO precursor ingot");
            var nuggets=WatzProgressionGameTests.craft(h,"fusion/calcium_nuggets",List.of(ingot));h.assertTrue(nuggets.is(ModItems.NUGGET_CALCIUM.get())&&nuggets.getCount()==9,"Genuine recovered calcium cannot supply the exact BSCCO nugget bill");
            if(chloride)h.succeed();else calciumCase(h,true);
            });});
    }
    @GameTest(template="solar_facility",batch="combination_calcium",timeoutTicks=400)
    public static void pyrolysisRetainsWrongFluidsAndPaidHeatAcrossReloadAndOldFluidHandlesStayDead(GameTestHelper h){
        var current=new MachineCombinationOvenBlockEntity[]{oven(h)};var source=thermalSource(h);current[0].getInventory().setStackInSlot(0,new ItemStack(ModItems.getPowders(ModPowders.LIMESTONE).get()));
        current[0].getTank().conform(ModFluids.CHLORINE.getSource());current[0].getTank().fillMb(ModFluids.CHLORINE.getSource(),1000);
        var old=current[0].getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var ledger=new CombinationThermalTestDriver.Ledger(h,()->current[0],source,300000);
        CombinationThermalTestDriver.after(h,10,()->{
        var oven=current[0];h.assertTrue(oven.getProgress()==0&&oven.getLastHeatConsumed()==0&&oven.getTank().getFill()==1000&&oven.getInventory().getStackInSlot(1).isEmpty(),"Wrong retained coproduct was voided or bypassed output backpressure");
        h.assertTrue(old.drain(new FluidStack(ModFluids.CARBONDIOXIDE.getSource(),1000),EXECUTE).isEmpty()&&old.drain(1000,EXECUTE).getAmount()==1000,"Typed gas drain erased the wrong substance or prevented recovery");
        CombinationThermalTestDriver.after(h,5,()->{
        int work=oven.getProgress();h.assertTrue(work>0&&work<20000&&work==ledger.paid(),"Source oven did not retain actual partially paid heat work");
        oven.getTank().conform(ModFluids.CARBONDIOXIDE.getSource());oven.getTank().fillMb(ModFluids.CARBONDIOXIDE.getSource(),24000);
        CombinationThermalTestDriver.after(h,3,()->{
        h.assertTrue(oven.getProgress()==work&&oven.getLastHeatConsumed()==0&&old.drain(24000,EXECUTE).getAmount()==24000,"Temporary output backpressure erased paid thermal work or consumed extra process heat");int storedHeat=oven.getHeat();
        var saved=oven.saveWithoutMetadata();oven.getInventory().setStackInSlot(0,ItemStack.EMPTY);current[0]=oven(h);current[0].load(saved);
        h.assertTrue(current[0].getProgress()==work&&current[0].getHeat()==storedHeat&&old.drain(1000,EXECUTE).isEmpty(),"Oven restart lost paid heat/work or resurrected a replaced fluid handle");
        CombinationThermalTestDriver.when(h,()->!current[0].getInventory().getStackInSlot(1).isEmpty(),()->{
        var restored=current[0];h.assertTrue(ledger.paid()==20000&&restored.getInventory().getStackInSlot(1).getCount()==1&&restored.getTank().getFill()==50,"Resumed pyrolysis double-charged or skipped saved heat work");ledger.assertConserved();
        var present=restored.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var staleItems=restored.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);restored.invalidateCaps();restored.reviveCaps();
        h.assertTrue(present.drain(50,EXECUTE).isEmpty()&&restored.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).drain(50,EXECUTE).getAmount()==50,"Fluid capability generation revived a stale view or lost fresh recovery access");
        h.assertTrue(staleItems.extractItem(1,1,false).isEmpty()&&restored.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(1,1,false).getCount()==1,"Item capability generation revived a stale view or lost the earned calcium output");
        h.assertTrue(source.getHeatStored()>0,"Finite test source unexpectedly ran out of heat");h.succeed();
        });});});});
    }
    @GameTest(template="solar_facility",batch="combination_calcium",timeoutTicks=650)
    public static void legacyFluidInputWireFormatRemainsDistinctFromRestoredThermalRoastingAndFutureStatesQuarantine(GameTestHelper h){
        // The old serializer remains readable for external compatibility rows;
        // the thirty inverted stock bedrock recipes are deliberately repaired,
        // not retained as free fluid-input alternatives to genuine roasting.
        var compat=new CombinationOvenRecipe(id("qa/legacy_fluid_input"),net.minecraft.world.item.crafting.Ingredient.of(ModItems.BEDROCK_ORE_BASE_LIGHT.get()),1,
                id("vitriol"),50,new ItemStack(ModItems.BEDROCK_ORE_BASE_ROASTED_LIGHT.get()),200);
        var restored=(CombinationOvenRecipe)h.getLevel().getRecipeManager().byKey(id("combination_oven/bedrock_base_to_base_roasted_light")).orElseThrow();
        var pyro=(CombinationOvenRecipe)h.getLevel().getRecipeManager().byKey(id("combination_oven/limestone_pyrolysis")).orElseThrow();
        h.assertTrue(!compat.isPyrolysis()&&compat.getFluidAmount()==50&&compat.getDuration()==200&&restored.isPyrolysis()&&restored.getHeatRequired()==20000
                &&restored.getFluidAmount()==0&&restored.getFluidOutput()==ModFluids.VITRIOL.getSource()&&pyro.isPyrolysis()&&pyro.getHeatRequired()==20000,"Source roasting was not repaired independently of legacy input-wire support");
        for(var recipe:List.of(compat,restored,pyro)){var buf=new FriendlyByteBuf(Unpooled.buffer());try{CombinationOvenRecipe.Serializer.INSTANCE.toNetwork(buf,recipe);var decoded=CombinationOvenRecipe.Serializer.INSTANCE.fromNetwork(recipe.getId(),buf);h.assertTrue(decoded.isPyrolysis()==recipe.isPyrolysis()&&java.util.Objects.equals(decoded.getFluidId(),recipe.getFluidId())&&decoded.getFluidAmount()==recipe.getFluidAmount()&&java.util.Objects.equals(decoded.getFluidOutputId(),recipe.getFluidOutputId())&&decoded.getFluidOutputAmount()==recipe.getFluidOutputAmount(),"Oven networking changed fluid direction/cost");}finally{buf.release();}}
        h.setBlock(SOURCE,Blocks.AIR);var oven=oven(h);oven.getInventory().setStackInSlot(0,restored.getInput().getItems()[0].copyWithCount(1));
        var fluids=oven.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(fluids.fill(new FluidStack(ModFluids.VITRIOL.getSource(),50),EXECUTE)==0,"Corrected thermal roasting still accepted its coproduct as a required input");
        CombinationThermalTestDriver.after(h,250,()->{h.assertTrue(oven.getProgress()==0&&oven.getInventory().getStackInSlot(1).isEmpty()&&oven.getTank().isEmpty()
                &&oven.getGeneratedSmoke()==0,"Corrected stock roasting entered its obsolete free200tick compatibility route");
        var future=oven.saveWithoutMetadata();future.putInt("combinationVersion",2);future.putLong("capacity",Long.MAX_VALUE);future.putLong("energy",Long.MAX_VALUE);oven.load(future);
        h.assertTrue(oven.getEnergyStored()==0&&!oven.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Passive thermal oven accepted forged FE buffer/capacity");
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.VITRIOL.getSource(),50),EXECUTE)==0,"Future schema re-enabled ordinary compatibility fluid input");CombinationThermalTestDriver.after(h,250,()->{
        h.assertTrue(oven.getProgress()==0&&oven.getInventory().getStackInSlot(1).isEmpty()&&oven.getInventory().getStackInSlot(0).getCount()==1,"Unsupported save schema entered the old free compatibility path");h.succeed();
        });});
    }
    @GameTest(template="solar_facility",batch="combination_calcium",timeoutTicks=400)
    public static void invalidFluidCoproductsAndForgedPaidProgressCannotCrashOrBypassTheThermalTransaction(GameTestHelper h){
        for(String fluid:List.of("hbm_m:none","hbm_m:missing_fluid","minecraft:empty","minecraft:flowing_water")){
            var json=com.google.gson.JsonParser.parseString("{\"ingredient\":{\"item\":\"hbm_m:limestone_powder\"},\"result\":{\"item\":\"hbm_m:calcium_powder\"},\"fluid_output\":{\"fluid\":\""+fluid+"\",\"amount\":50},\"heat\":20000}").getAsJsonObject();
            boolean rejected=false;try{CombinationOvenRecipe.Serializer.INSTANCE.fromJson(id("qa/invalid_pyrolysis"),json);}catch(IllegalArgumentException invalid){rejected=true;}
            h.assertTrue(rejected,"Serializer accepted an invalid/NONE/flowing coproduct that could crash an active server: "+fluid);
        }
        var oven=oven(h);thermalSource(h);oven.getInventory().setStackInSlot(0,new ItemStack(ModItems.getPowders(ModPowders.LIMESTONE).get()));
        var items=oven.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(items.extractItem(0,1,false).isEmpty()&&!items.isItemValid(1,new ItemStack(net.minecraft.world.item.Items.DIRT)),"Automation extracted source input or inserted into the earned output slot");
        var copy=items.getStackInSlot(0);copy.setCount(64);h.assertTrue(oven.getInventory().getStackInSlot(0).getCount()==1,"A read-only item view mutated the real source inventory");
        CombinationThermalTestDriver.after(h,3,()->{var corrupt=oven.saveWithoutMetadata();corrupt.putInt("duration",1_000_000);corrupt.putInt("progress",999_999);oven.load(corrupt);CombinationThermalTestDriver.after(h,2,()->{
        h.assertTrue(oven.getMaxProgress()==20000&&oven.getProgress()>0&&oven.getProgress()<20000&&oven.getInventory().getStackInSlot(1).isEmpty()
                &&oven.getInventory().getStackInSlot(0).getCount()==1,"Oversized saved progress either minted a free batch or permanently stalled the current real recipe");h.succeed();
        });});
    }
}
