package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineStorageDrumBlockEntity;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.block.machines.FluidDuctBlock;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.TypedNuclearWaste;
import com.hbm_m.item.industrial.TypedNuclearWaste.Family;
import com.hbm_m.item.industrial.TypedNuclearWaste.Isotope;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.StorageDrumDecay;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/** Exact original typed outputs with deterministic clocks, not isotope guesses or random trials. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class StorageDrumGameTests {
    private static final BlockPos POS=new BlockPos(3,1,3);
    private static MachineStorageDrumBlockEntity place(GameTestHelper h){h.setBlock(POS,ModBlocks.MACHINE_STORAGE_DRUM.get());return (MachineStorageDrumBlockEntity)h.getBlockEntity(POS);}
    private static ItemStack waste(Family family,Isotope isotope,boolean tiny){return TypedNuclearWaste.stack(family,isotope,false,tiny,1);}
    private static void tick(MachineStorageDrumBlockEntity be){MachineStorageDrumBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void rates(int longTicks,int shortTicks,Runnable action){var config=ModClothConfig.get();int oldLong=config.storageDrumLongDecayTicks,oldShort=config.storageDrumShortDecayTicks;try{config.storageDrumLongDecayTicks=longTicks;config.storageDrumShortDecayTicks=shortTicks;action.run();}finally{config.storageDrumLongDecayTicks=oldLong;config.storageDrumShortDecayTicks=oldShort;}}
    @GameTest(template="pwr_vessel",batch="storage_drum") public static void allThirtyTwoOriginalDecaysPreserveTypedResultsAndBothFluidTotals(GameTestHelper h){
        var be=place(h);h.assertTrue(StorageDrumDecay.all().size()==32,"Drum lacks26typed waste forms or six original isotope decays");
        rates(12,10,()->{
            int liquid=0,gas=0;for(var rule:StorageDrumDecay.all()){
                be.getInventory().setStackInSlot(0,rule.input());for(int tick=0;tick<rule.durationTicks();tick++)tick(be);
                liquid+=rule.liquid();gas+=rule.gas();
                h.assertTrue(ItemStack.matches(be.getInventory().getStackInSlot(0),rule.output())&&be.getProgress(0)==0&&be.getOutputTanks()[0].getFill()==liquid&&be.getOutputTanks()[1].getFill()==gas,"Typed drum source/result or coproduct accounting mismatch: "+rule.input());
            }
        });h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="storage_drum") public static void canonicalIsotopeUnitsAndOriginalDefaultDurationsAreExplicit(GameTestHelper h){
        rates(216_000,18_000,()->{
            h.assertTrue(StorageDrumDecay.find(waste(Family.LONG,Isotope.U233,false)).durationTicks()==216_000&&StorageDrumDecay.find(waste(Family.LONG,Isotope.U233,true)).durationTicks()==21_600&&StorageDrumDecay.find(waste(Family.SHORT,Isotope.PU241,false)).durationTicks()==18_000&&StorageDrumDecay.find(waste(Family.SHORT,Isotope.PU241,true)).durationTicks()==1800,"Original expected long/short/tiny aging times changed");
            var gold=StorageDrumDecay.find(new ItemStack(ModItems.getIngot(ModIngots.AU198).get()));var tinyGold=StorageDrumDecay.find(new ItemStack(ModItems.NUGGET_AU198.get()));
            h.assertTrue(gold.durationTicks()==900&&gold.output().is(ModItems.NUGGET_MERCURY.get())&&tinyGold.durationTicks()==180&&tinyGold.output().is(ModItems.NUGGET_MERCURY_TINY.get()),"Legacy mercury full/tiny unit names were conflated");
            h.assertTrue(StorageDrumDecay.find(new ItemStack(ModItems.getPowder(ModIngots.SR90).get())).output().is(ModItems.getPowder(ModIngots.ZIRCONIUM).get()),"Modern canonical powder source/output were lost");
        });
        for(var generic:new ItemStack[]{new ItemStack(ModItems.NUCLEAR_WASTE.get()),new ItemStack(ModItems.NUCLEAR_WASTE_SHORT.get()),new ItemStack(ModItems.NUCLEAR_WASTE_LONG.get()),new ItemStack(Items.IRON_INGOT)})h.assertTrue(StorageDrumDecay.find(generic)==null,"Generic or third-party-interchangeable material acquired a guessed source isotope");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="storage_drum") public static void eitherFullCoproductTankHoldsReadyWasteWithoutVentingOrPartialConversion(GameTestHelper h){
        var be=place(h);rates(2,2,()->{
            var source=waste(Family.SHORT,Isotope.SCHRABIDIUM,false);be.getInventory().setStackInSlot(0,source);be.getOutputTanks()[1].fillMb(ModFluids.WASTEGAS.getSource(),16_000);for(int i=0;i<10;i++)tick(be);
            h.assertTrue(ItemStack.matches(source,be.getInventory().getStackInSlot(0))&&be.getProgress(0)==2&&be.getBlockedSlots()==1&&be.getOutputTanks()[0].isEmpty()&&be.getOutputTanks()[1].getFill()==16_000,"Full gas tank voided liquid, vented fluid, or consumed waste");
            be.getOutputTanks()[1].drainMb(1000);tick(be);h.assertTrue(be.getOutputTanks()[0].getFill()==1000&&be.getOutputTanks()[1].getFill()==16_000&&StorageDrumDecay.find(be.getInventory().getStackInSlot(0))==null,"Unblocking gas did not atomically finish the held conversion");
            be.getOutputTanks()[0].fillMb(ModFluids.WASTEFLUID.getSource(),15_000);be.getOutputTanks()[1].drainMb(16_000);be.getInventory().setStackInSlot(0,source.copy());tick(be);tick(be);
            h.assertTrue(ItemStack.matches(source,be.getInventory().getStackInSlot(0))&&be.getOutputTanks()[1].isEmpty()&&be.getOutputTanks()[0].getFill()==16_000,"Full liquid tank produced partial gas or discarded waste");
        });h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="storage_drum") public static void savedPerSlotClocksResumeAndManualSourceReplacementResetsOnlyItsOwnAge(GameTestHelper h){
        var be=place(h);rates(20,10,()->{
            be.getInventory().setStackInSlot(0,waste(Family.SHORT,Isotope.NP237,false));be.getInventory().setStackInSlot(1,waste(Family.LONG,Isotope.U233,false));for(int i=0;i<5;i++)tick(be);
            var restored=new MachineStorageDrumBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(be.saveWithFullMetadata());
            h.assertTrue(restored.getProgress(0)==5&&restored.getProgress(1)==5,"Independent saved clocks were reset or merged");
            for(int i=0;i<5;i++)tick(restored);h.assertTrue(StorageDrumDecay.find(restored.getInventory().getStackInSlot(0))==null&&restored.getProgress(1)==10&&restored.getOutputTanks()[0].getFill()==150&&restored.getOutputTanks()[1].getFill()==500,"Saved clock did not finish exactly the remaining decay duration");
            var removed=restored.getInventory().extractItem(1,1,false);restored.getInventory().setStackInSlot(1,removed);h.assertTrue(restored.getProgress(1)==0,"Removing/reinserting a source carried another slot's paid age");
            tick(restored);h.assertTrue(restored.getProgress(1)==1&&restored.getOutputTanks()[0].getFill()==150&&restored.getOutputTanks()[1].getFill()==500,"Completed waste replayed fluid outputs after reload");
        });h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="storage_drum") public static void singleItemInsertionAndOversizedSavedStacksNeverLoseMaterial(GameTestHelper h){
        var be=place(h);var port=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);var source=waste(Family.SHORT,Isotope.PU241,false).copyWithCount(64);
        h.assertTrue(port.insertItem(0,source,true).getCount()==63&&be.getInventory().getStackInSlot(0).isEmpty()&&source.getCount()==64,"Single-slot simulation lost or inserted waste");
        h.assertTrue(port.insertItem(0,source,false).getCount()==63&&be.getInventory().getStackInSlot(0).getCount()==1&&port.insertItem(0,source,false).getCount()==64&&port.extractItem(0,1,false).isEmpty(),"Automation exceeded a single-item slot or removed unfinished waste");
        be.getInventory().setStackInSlot(0,source.copy());var restored=new MachineStorageDrumBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(be.saveWithFullMetadata());
        rates(1,1,()->{for(int i=0;i<10;i++)tick(restored);});
        h.assertTrue(restored.getInventory().getStackInSlot(0).getCount()==64&&restored.getOutputTanks()[0].isEmpty()&&restored.getOutputTanks()[1].isEmpty()&&restored.getBlockedSlots()==1,"Oversized saved source was truncated or converted to one item");
        h.assertTrue(restored.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(0,64,false).getCount()==64,"Oversized legacy waste cannot be recovered intact");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="storage_drum") public static void outputSimulationFinalBatchAndStaleCapabilitiesAreConservative(GameTestHelper h){
        var be=place(h);be.getOutputTanks()[0].fillMb(ModFluids.WASTEFLUID.getSource(),150);be.getOutputTanks()[1].fillMb(ModFluids.WASTEGAS.getSource(),500);
        var fluidOptional=be.getCapability(ForgeCapabilities.FLUID_HANDLER);var itemOptional=be.getCapability(ForgeCapabilities.ITEM_HANDLER);var fluid=fluidOptional.orElseThrow(AssertionError::new);var items=itemOptional.orElseThrow(AssertionError::new);
        h.assertTrue(!be.getCapability(ForgeCapabilities.ENERGY).isPresent()&&fluid.fill(new FluidStack(Fluids.WATER,100),FluidAction.EXECUTE)==0,"Passive drum gained energy or fluid input");
        h.assertTrue(fluid.drain(new FluidStack(ModFluids.WASTEGAS.getSource(),500),FluidAction.SIMULATE).getAmount()==500&&be.getOutputTanks()[1].getFill()==500,"Fluid simulation mutated waste");
        h.assertTrue(fluid.drain(new FluidStack(ModFluids.WASTEGAS.getSource(),500),FluidAction.EXECUTE).getAmount()==500&&be.getOutputTanks()[1].isEmpty()&&be.getOutputTanks()[0].getFill()==150,"Final typed gas extraction voided or drained another coproduct");
        h.assertTrue(be.getFluidAvailable(ModFluids.WASTEFLUID.getSource(),0)==150&&be.getFluidAvailable(ModFluids.WASTEGAS.getSource(),0)==0,"Native output advertisement conflated the two waste fluids");
        be.useUpFluid(ModFluids.WASTEFLUID.getSource(),0,150);h.assertTrue(be.getOutputTanks()[0].isEmpty(),"Native final-batch extraction failed");be.getOutputTanks()[0].fillMb(ModFluids.WASTEFLUID.getSource(),150);
        be.invalidateCaps();be.reviveCaps();h.assertTrue(!fluidOptional.isPresent()&&!itemOptional.isPresent()&&fluid.drain(1000,FluidAction.EXECUTE).isEmpty()&&items.getStackInSlot(0).isEmpty()&&items.insertItem(0,waste(Family.SHORT,Isotope.PU241,false),false).getCount()==1,"Stale views revived and mutated shielded contents");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="storage_drum") public static void installedDrumDoesNotEmitLegacyInventoryRadiationOrForceUnloadedChunks(GameTestHelper h){
        var be=place(h);be.getInventory().setStackInSlot(0,waste(Family.SHORT,Isotope.PU241,false));var pig=EntityType.PIG.create(h.getLevel());if(pig==null)throw new AssertionError("Missing shielding fixture");
        try{pig.moveTo(be.getBlockPos().getX()+1.5,be.getBlockPos().getY(),be.getBlockPos().getZ()+.5,0,0);h.getLevel().addFreshEntity(pig);float before=HbmLivingProps.getRadiation(pig);for(int i=0;i<100;i++)tick(be);h.assertTrue(HbmLivingProps.getRadiation(pig)==before,"Installed shielded contents emitted legacy scanner radiation");}finally{pig.discard();}
        var pos=new BlockPos(23_000_000,200,-23_000_000);h.assertTrue(!h.getLevel().hasChunkAt(pos),"No-force drum fixture is loaded");var detached=new MachineStorageDrumBlockEntity(pos,be.getBlockState());detached.setLevel(h.getLevel());MachineStorageDrumBlockEntity.tick(h.getLevel(),pos,be.getBlockState(),detached);h.assertTrue(!h.getLevel().hasChunkAt(pos),"Drum neighbor discovery forced unloaded terrain");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="storage_drum",timeoutTicks=80) public static void actualServerTickersFinishAValidSavedNearCompleteDecay(GameTestHelper h){
        var be=place(h);be.getInventory().setStackInSlot(0,waste(Family.SHORT,Isotope.NP237,false));var state=be.saveWithFullMetadata();var progress=new int[24];progress[0]=be.getDuration(0)-5;state.putIntArray("decayProgress",progress);be.load(state);
        // This explicitly tests resuming the final five actual ticks, not a
        // claim that a fifteen-minute acceptance test has elapsed instantly.
        h.runAfterDelay(10,()->{h.assertTrue(StorageDrumDecay.find(be.getInventory().getStackInSlot(0))==null&&be.getOutputTanks()[0].getFill()==150&&be.getOutputTanks()[1].getFill()==500,"Actual tickers failed a resumed finishing cycle or duplicated its fluids");h.succeed();});
    }
    @GameTest(template="pwr_vessel",batch="storage_drum") public static void savedSnapshotsDoNotAliasLiveAgesInventoryOrFluidBuffers(GameTestHelper h){
        var be=place(h);rates(20,10,()->{
            var source=waste(Family.SHORT,Isotope.NP237,false);source.getOrCreateTag().putString("snapshot_marker","original");be.getInventory().setStackInSlot(0,source);
            be.getOutputTanks()[0].fillMb(ModFluids.WASTEFLUID.getSource(),125);be.getOutputTanks()[1].fillMb(ModFluids.WASTEGAS.getSource(),250);
            for(int i=0;i<5;i++)tick(be);var snapshot=be.saveWithFullMetadata();tick(be);
            be.getInventory().getStackInSlot(0).getOrCreateTag().putString("snapshot_marker","changed_after_save");be.getInventory().extractItem(0,1,false);be.getOutputTanks()[0].drainMb(125);be.getOutputTanks()[1].drainMb(250);
            h.assertTrue(be.getProgress(0)==0&&snapshot.getIntArray("decayProgress")[0]==5,"A saved progress snapshot changed after live ticking or source removal");
            var restored=new MachineStorageDrumBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(snapshot);
            h.assertTrue(restored.getProgress(0)==5&&restored.getInventory().getStackInSlot(0).getCount()==1&&"original".equals(restored.getInventory().getStackInSlot(0).getTag().getString("snapshot_marker"))&&restored.getOutputTanks()[0].getFill()==125&&restored.getOutputTanks()[1].getFill()==250,"Saved inventory or fluid state aliased later live mutations");
        });h.succeed();
    }
}
