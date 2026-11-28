package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.*;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.recipe.CombinationOvenRecipe;
import com.hbm_m.recipe.CokerRecipes;
import com.hbm_m.recipe.RotaryFurnaceRecipes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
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

/** Actual source cokes: four paid coproduct routes, legitimate common consumers, and no invented hazards. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CokeGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static ItemStack input(int row){return switch(row){case 0->new ItemStack(Items.COAL);case 1->new ItemStack(ModItems.getPowders(ModPowders.COAL).get());case 2->new ItemStack(ModItems.LIGNITE.get());default->new ItemStack(ModItems.LIGNITE_POWDER.get());};}
    private static Item coke(int row){return row<2?ModItems.COAL_COKE.get():ModItems.LIGNITE_COKE.get();}
    public static MachineCombinationOvenBlockEntity oven(GameTestHelper h,BlockPos pos,ItemStack input){h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.COMBINATION_OVEN.get());var be=(MachineCombinationOvenBlockEntity)h.getBlockEntity(pos);be.getInventory().setStackInSlot(0,input);return be;}
    public static HeatExBlockEntity heat(GameTestHelper h,MachineCombinationOvenBlockEntity oven,int hotAmount){
        var at=oven.getBlockPos().below();h.getLevel().setBlockAndUpdate(at,Blocks.AIR.defaultBlockState());h.getLevel().setBlockAndUpdate(at,ModBlocks.HEATEX.get().defaultBlockState());var be=(HeatExBlockEntity)h.getLevel().getBlockEntity(at);var cap=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(cap.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),hotAmount),EXECUTE)==hotAmount,"Finite genuine hot-coolant input rejected");HeatExBlockEntity.tick(h.getLevel(),at,be.getBlockState(),be);h.assertTrue(be.getHeatStored()==300L*hotAmount&&be.getTanks()[0].isEmpty()&&be.getTanks()[1].getFill()==hotAmount,"Real primary-loop heating did not convert the exact finite hot-coolant bill: hot="+hotAmount+" heat="+be.getHeatStored()+" retainedHot="+be.getTanks()[0].getFill()+" cold="+be.getTanks()[1].getFill());return be;
    }
    private static IFluidHandler fluids(MachineCombinationOvenBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}
    private static void tick(MachineCombinationOvenBlockEntity be){MachineCombinationOvenBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}

    @GameTest(template="chimney_facility",batch="coke",timeoutTicks=100)
    public static void fourSourceGemAndDustRowsActuallyPayTwentyThousandHeatAndKeepBothCoproducts(GameTestHelper h){
        String[] names={"coal_coke","coal_dust_coke","lignite_coke","lignite_dust_coke"};var ovens=new ArrayList<MachineCombinationOvenBlockEntity>();var ledgers=new ArrayList<CombinationThermalTestDriver.Ledger>();
        for(int i=0;i<4;i++){var row=(CombinationOvenRecipe)h.getLevel().getRecipeManager().byKey(id("combination_oven/"+names[i])).orElseThrow();var stock=input(i);h.assertTrue(row.matchesInput(stock)&&row.getInputCount()==1&&row.isPyrolysis()&&row.getHeatRequired()==20000&&row.getFluidAmount()==0&&row.getOutput().is(coke(i))&&row.getOutput().getCount()==1&&row.getFluidOutput()==ModFluids.COALCREOSOTE.getSource()&&row.getFluidOutputAmount()==(i<2?100:50),"Original coal/lignite gem/dust invoice changed: "+names[i]);var oven=oven(h,new BlockPos(8+i%2*12,2,8+i/2*12),stock);var source=heat(h,oven,1000);ovens.add(oven);ledgers.add(new CombinationThermalTestDriver.Ledger(h,()->oven,source,300000));}
        CombinationThermalTestDriver.when(h,()->ovens.stream().allMatch(be->!be.getInventory().getStackInSlot(1).isEmpty()),()->{for(int i=0;i<4;i++){var be=ovens.get(i);h.assertTrue(be.getInventory().getStackInSlot(0).isEmpty()&&be.getInventory().getStackInSlot(1).is(coke(i))&&be.getInventory().getStackInSlot(1).getCount()==1&&be.getTank().getStoredFluid()==ModFluids.COALCREOSOTE.getSource()&&be.getTank().getFill()==(i<2?100:50)&&ledgers.get(i).paid()==20000&&be.getEnergyStored()==0&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Natural source coking lost an atomic coproduct or20kTU work");ledgers.get(i).assertConserved();}h.succeed();});
    }

    @GameTest(template="chimney_facility",batch="coke",timeoutTicks=1100)
    public static void thirtyTwoActualCoalCokeCyclesEarnAllCreosoteBeforeTheRealTallCokerConsumesItsSourceBatch(GameTestHelper h){
        var row=CokerRecipes.resolve(ModFluids.COALCREOSOTE.getSource());h.assertTrue(row!=null&&row.inputAmount()==3200&&row.output().is(ModItems.PETROLEUM_COKE.get())&&row.byproduct()==ModFluids.NAPHTHA_COKER.getSource()&&row.byproductAmount()==320,"Default source250kTU/bucket creosote Coker invoice changed");
        var oven=oven(h,new BlockPos(8,2,8),new ItemStack(Items.COAL,32));var source=heat(h,oven,4000);var ledger=new CombinationThermalTestDriver.Ledger(h,()->oven,source,1200000);
        CombinationThermalTestDriver.when(h,()->oven.getInventory().getStackInSlot(0).isEmpty(),()->{
            h.assertTrue(ledger.paid()==640000&&oven.getInventory().getStackInSlot(1).is(ModItems.COAL_COKE.get())&&oven.getInventory().getStackInSlot(1).getCount()==32&&oven.getTank().getFill()==3200&&source.getTanks()[1].getFill()==4000,"Real32coal failed its32coke/3200creosote/640kTU invoice");ledger.assertConserved();
            var coker=CokerGameTests.build(h,new BlockPos(26,2,24),Direction.NORTH);h.assertTrue(coker.setSelectedFluid(row.input()),"Actual tall Coker rejected source-earned coal creosote");var point=coker.getConnectionPositions().get(0);var cap=h.getLevel().getBlockEntity(point.position()).getCapability(ForgeCapabilities.FLUID_HANDLER,point.side()).orElseThrow(AssertionError::new);var from=fluids(oven);var offered=from.drain(new FluidStack(row.input(),3200),SIMULATE);var before=oven.saveWithoutMetadata();h.assertTrue(offered.getAmount()==3200&&cap.fill(offered,SIMULATE)==3200&&before.equals(oven.saveWithoutMetadata()),"Earned creosote simulation changed material");var paid=from.drain(new FluidStack(row.input(),3200),EXECUTE);h.assertTrue(cap.fill(paid,EXECUTE)==3200&&oven.getTank().isEmpty(),"Actual physical Coker port lost earned creosote");var cokerSource=CokerGameTests.heatSource(h,coker);long started=h.getLevel().getGameTime();
            CombinationThermalTestDriver.when(h,()->!coker.getInventory().getStackInSlot(1).isEmpty(),()->{h.assertTrue(coker.getAllTanks()[0].isEmpty()&&coker.getInventory().getStackInSlot(1).is(ModItems.PETROLEUM_COKE.get())&&coker.getInventory().getStackInSlot(1).getCount()==1&&coker.getAllTanks()[1].getStoredFluid()==ModFluids.NAPHTHA_COKER.getSource()&&coker.getAllTanks()[1].getFill()==320&&coker.getConsumedHeat()==20000L+coker.getProgress()&&coker.getPulledHeat()==coker.getHeat()+coker.getConsumedHeat()+coker.getLostHeat(),"Real coal creosote Coker lost coke/naphtha or exact paid work with retained carry");long donorLoss=300000-cokerSource.getHeatStored()-coker.getPulledHeat();h.assertTrue(donorLoss>=0&&donorLoss<=(h.getLevel().getGameTime()-started+2)*300&&cokerSource.getTanks()[1].getFill()==1000,"Coker finite300kTU donor or primary coolant was not conserved");h.assertTrue(oven.getInventory().getStackInSlot(1).getCount()==32&&!ModItems.COAL_COKE.get().equals(ModItems.PETROLEUM_COKE.get()),"Downstream petroleum coke aliased or consumed independently earned coal coke");h.succeed();});
        });
    }

    @GameTest(template="chimney_facility",batch="coke",timeoutTicks=180)
    public static void outputBackpressurePaidReloadAndDuplicateEpochsPreserveTheExactCoalInvoiceAndKillStaleViews(GameTestHelper h){
        var current=new MachineCombinationOvenBlockEntity[]{oven(h,new BlockPos(8,2,8),new ItemStack(Items.COAL))};var source=heat(h,current[0],1000);var ledger=new CombinationThermalTestDriver.Ledger(h,()->current[0],source,300000);current[0].getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,64));var old=fluids(current[0]);
        CombinationThermalTestDriver.after(h,5,()->{var be=current[0];h.assertTrue(ledger.paid()==0&&be.getProgress()==0&&be.getInventory().getStackInSlot(0).getCount()==1&&be.getTank().isEmpty(),"Blocked coke item released fluid or spent process work");be.getInventory().setStackInSlot(1,ItemStack.EMPTY);be.getTank().conform(ModFluids.COALCREOSOTE.getSource());be.getTank().fillMb(ModFluids.COALCREOSOTE.getSource(),24000);
            CombinationThermalTestDriver.after(h,5,()->{h.assertTrue(ledger.paid()==0&&be.getProgress()==0&&be.getInventory().getStackInSlot(1).isEmpty()&&old.drain(new FluidStack(ModFluids.COALCREOSOTE.getSource(),24000),EXECUTE).getAmount()==24000,"Full creosote output released unpaired coke or prevented explicit recovery");
                CombinationThermalTestDriver.after(h,5,()->{int paid=be.getProgress();h.assertTrue(paid>0&&paid<20000&&paid==ledger.paid(),"Five real paid epochs did not retain partial source work");var saved=be.saveWithoutMetadata();long sourceHeat=source.getHeatStored();for(int i=0;i<20;i++)tick(be);h.assertTrue(saved.equals(be.saveWithoutMetadata())&&source.getHeatStored()==sourceHeat,"Repeated same-world epoch paid heat/work/transport again");var oldItems=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(()->new AssertionError("Live pre-replacement item cap missing: "+CombinationThermalTestDriver.diagnostic(be)));be.getInventory().setStackInSlot(0,ItemStack.EMPTY);h.getLevel().setBlock(be.getBlockPos(),Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(be.getBlockPos(),ModBlocks.COMBINATION_OVEN.get().defaultBlockState(),3);current[0]=(MachineCombinationOvenBlockEntity)h.getLevel().getBlockEntity(be.getBlockPos());current[0].load(saved);for(int i=0;i<20;i++)tick(current[0]);h.assertTrue(saved.equals(current[0].saveWithoutMetadata())&&old.drain(1,EXECUTE).isEmpty()&&oldItems.extractItem(1,64,false).isEmpty(),"Fresh-instance same-epoch reload replayed work or revived replaced-owner handles");
                    CombinationThermalTestDriver.when(h,()->!current[0].getInventory().getStackInSlot(1).isEmpty(),()->{var done=current[0];h.assertTrue(ledger.paid()==20000&&done.getProgress()==0&&done.getInventory().getStackInSlot(0).isEmpty()&&done.getTank().getFill()==100,"Resumed coal cycle skipped/double-charged retained paid work");ledger.assertConserved();var items=done.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(items.extractItem(0,1,false).isEmpty()&&items.extractItem(1,1,true).is(ModItems.COAL_COKE.get())&&items.extractItem(1,1,false).is(ModItems.COAL_COKE.get())&&fluids(done).drain(new FluidStack(ModFluids.COALCREOSOTE.getSource(),100),EXECUTE).getAmount()==100,"Actual output-only item/fluid recovery did not keep both coproducts");CombinationThermalTestDriver.after(h,10,()->{h.assertTrue(done.getProgress()==0&&done.getInventory().getStackInSlot(1).isEmpty()&&done.getTank().isEmpty()&&ledger.paid()==20000,"Completed coal cycle replayed into ten fresh idle epochs");h.succeed();});});
                });
            });
        });
    }

    @GameTest(template="fusion_facility",batch="coke")
    public static void allThreeLegitimateCokesKeepDistinctIdentityAndActualForgeAndRotaryFuelAndSteelInvoices(GameTestHelper h){
        var any=TagKey.create(Registries.ITEM,idTag("gems/coke"));var coalOnly=TagKey.create(Registries.ITEM,idTag("coal_coke"));var all=List.of(ModItems.COAL_COKE.get(),ModItems.LIGNITE_COKE.get(),ModItems.PETROLEUM_COKE.get());h.assertTrue(all.stream().distinct().count()==3,"Published coke families became aliases");
        for(int i=0;i<3;i++){var item=all.get(i);var stack=new ItemStack(item);stack.getOrCreateTag().putInt("BurnTime",Integer.MAX_VALUE);stack.getOrCreateTag().putLong("heat",Long.MAX_VALUE);h.assertTrue(stack.is(any)&&stack.is(coalOnly)==(i==0)&&ForgeHooks.getBurnTime(stack,RecipeType.SMELTING)==3200&&MachineRotaryFurnaceBlockEntity.fuelTicks(stack)==2000&&MachineRotaryFurnaceBlockEntity.fuelHeat(stack)==1,"Coke source fuel values trusted forged NBT or erased coal-specific identity");
            var pos=new BlockPos(8+i*16,1,24);h.setBlock(pos,Blocks.FURNACE);var furnace=(FurnaceBlockEntity)h.getBlockEntity(pos);furnace.setItem(0,new ItemStack(Items.SAND));furnace.setItem(1,stack);for(int n=0;n<200;n++)AbstractFurnaceBlockEntity.serverTick(h.getLevel(),furnace.getBlockPos(),furnace.getBlockState(),furnace);h.assertTrue(furnace.getItem(0).isEmpty()&&furnace.getItem(1).isEmpty()&&furnace.getItem(2).is(Items.GLASS)&&furnace.saveWithoutMetadata().getInt("BurnTime")==3001,"Actual vanilla furnace did not consume the source3200tick coke fuel");
            var rotary=RotaryFurnaceGameTests.place(h);rotary.getInventory().setStackInSlot(0,new ItemStack(Items.IRON_INGOT));rotary.getInventory().setStackInSlot(1,new ItemStack(item));rotary.getInventory().setStackInSlot(4,new ItemStack(item));for(int n=0;n<100;n++){h.assertTrue(rotary.transferFluid(ModFluids.STEAM.getSource(),0,100)==0,"Actual source Rotary rejected finite steam");MachineRotaryFurnaceBlockEntity.tick(h.getLevel(),rotary.getBlockPos(),rotary.getBlockState(),rotary);}h.assertTrue(rotary.getOutputMaterial()==MaterialType.STEEL&&rotary.getOutputAmount()==1000&&rotary.getBurnTime()==1900&&rotary.getInventory().getStackInSlot(0).isEmpty()&&rotary.getInventory().getStackInSlot(1).isEmpty()&&rotary.getInventory().getStackInSlot(4).isEmpty()&&rotary.getAllTanks()[2].getFill()==100,"Original ANY_COKE Rotary source steel/fuel/10000steam/100spent invoice rejected a legitimate family");
            for(var hazard:List.of(HazardRegistry.RADIATION,HazardRegistry.HOT,HazardRegistry.HYDROACTIVE,HazardRegistry.BLINDING,HazardRegistry.EXPLOSIVE,HazardRegistry.DIGAMMA))h.assertTrue(HazardSystem.getHazardLevelFromStack(stack,hazard)==0,"Ordinary coke acquired an invented HBM hazard");
        }h.succeed();
    }
    private static ResourceLocation idTag(String path){return ResourceLocation.fromNamespaceAndPath("forge",path);}

    @GameTest(template="fusion_facility",batch="coke")
    public static void realFlatStampAndBlastConsumersAcceptAllSourceCokesButNeverArbitraryForgedFuelNbt(GameTestHelper h){
        int index=0;for(var coke:List.of(ModItems.COAL_COKE.get(),ModItems.LIGNITE_COKE.get(),ModItems.PETROLEUM_COKE.get())){
            var pos=new BlockPos(10+index*16,1,12);index++;h.setBlock(pos,ModBlocks.PRESS.get());var press=(MachinePressBlockEntity)h.getBlockEntity(pos);press.getInventory().setStackInSlot(0,new ItemStack(Items.COAL));press.getInventory().setStackInSlot(1,new ItemStack(ModItems.STAMP_IRON_FLAT.get()));press.getInventory().setStackInSlot(2,new ItemStack(coke));for(int t=0;t<500&&press.getInventory().getStackInSlot(3).isEmpty();t++)MachinePressBlockEntity.tick(h.getLevel(),press.getBlockPos(),press.getBlockState(),press);h.assertTrue(press.getInventory().getStackInSlot(2).isEmpty()&&press.getInventory().getStackInSlot(3).is(ModItems.getIngot(ModIngots.GRAPHITE).get())&&press.getInventory().getStackInSlot(3).getCount()==1&&press.getInventory().getStackInSlot(1).getDamageValue()==1,"Actual source flat stamp rejected an ANY_COKE graphite alternative or omitted stamp wear");
            var at=pos.south(12);h.setBlock(at,ModBlocks.BLAST_FURNACE.get());var blast=(BlastFurnaceBlockEntity)h.getBlockEntity(at);blast.getInventory().setStackInSlot(0,new ItemStack(Items.COAL_BLOCK));blast.getInventory().setStackInSlot(1,new ItemStack(Items.IRON_INGOT));blast.getInventory().setStackInSlot(2,new ItemStack(coke));for(int t=0;t<400;t++)blast.tick(h.getLevel(),blast.getBlockPos(),blast.getBlockState());h.assertTrue(blast.getInventory().getStackInSlot(1).isEmpty()&&blast.getInventory().getStackInSlot(2).isEmpty()&&blast.getInventory().getStackInSlot(3).is(ModItems.getIngot(ModIngots.STEEL).get())&&blast.getInventory().getStackInSlot(3).getCount()==1,"Actual original blast-furnace ANY_COKE steel route rejected a source family");
        }
        var fake=new ItemStack(Items.DIRT);fake.getOrCreateTag().putBoolean("coke",true);fake.getOrCreateTag().putInt("BurnTime",3200);h.assertTrue(ForgeHooks.getBurnTime(fake,RecipeType.SMELTING)==0&&MachineRotaryFurnaceBlockEntity.fuelTicks(fake)==0&&RotaryFurnaceRecipes.all().stream().filter(row->row.id().getPath().contains("coke")||row.id().getPath().endsWith("fragment_flux")).noneMatch(row->row.ingredients().stream().anyMatch(ingredient->ingredient.ingredient().test(fake))),"Synthetic foreign fuel metadata impersonated a real coke tag/identity");h.succeed();
    }

    @GameTest(template="chimney_facility",batch="coke")
    public static void invalidOrFutureProcessEpochSchemasRemainQuarantinedWithoutSilentlyResettingPaidState(GameTestHelper h){
        var be=oven(h,new BlockPos(8,2,8),new ItemStack(Items.COAL));heat(h,be,1000);tick(be);var baseline=be.saveWithoutMetadata();
        for(int mode=0;mode<3;mode++){var saved=baseline.copy();var epoch=new CompoundTag();epoch.putInt("version",mode==0?99:1);if(mode==2)epoch.putInt("lastEpoch",123);else epoch.putLong("lastEpoch",mode==1?-1:h.getLevel().getGameTime());saved.put("comboProcessEpoch",epoch);be.load(saved);int heat=be.getHeat(),progress=be.getProgress();tick(be);h.assertTrue(!be.isProcessEpochValid()&&be.getHeat()==heat&&be.getProgress()==progress&&be.getInventory().getStackInSlot(0).getCount()==1&&be.getInventory().getStackInSlot(1).isEmpty()&&be.saveWithoutMetadata().getCompound("comboProcessEpoch").equals(epoch),"Unknown/malformed process epoch silently became fresh paid coking work");}h.succeed();
    }
}
