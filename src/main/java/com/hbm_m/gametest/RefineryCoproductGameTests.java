package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineRefineryBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Genuine ten-batch tar coproducts, bounded source credit, and safe public output automation. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class RefineryCoproductGameTests {
    private static final BlockPos POS=new BlockPos(6,1,5);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static MachineRefineryBlockEntity place(GameTestHelper h,Fluid feed,int amount){
        h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.REFINERY.get());var be=(MachineRefineryBlockEntity)h.getBlockEntity(POS);
        h.assertTrue(be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(feed,amount),EXECUTE)==amount,"Actual Refinery rejected genuine source feed");
        return be;
    }
    private static void tick(GameTestHelper h,MachineRefineryBlockEntity be,int count){for(int n=0;n<count;n++)MachineRefineryBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void pay(GameTestHelper h,MachineRefineryBlockEntity be,int count){
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int n=0;n<count;n++){h.assertTrue(power.receiveEnergy(5,false)==5,"Actual Refinery rejected genuine5HE source invoice");tick(h,be,1);}
    }
    private static void outputs(GameTestHelper h,MachineRefineryBlockEntity be,MachineRefineryBlockEntity.RefineryRecipe row,int cycles){
        for(int i=0;i<4;i++)h.assertTrue(be.getTanks()[i+1].getStoredFluid()==row.outputFluids()[i]&&be.getTanks()[i+1].getFill()==row.outputAmounts()[i]*cycles,
                "Refinery coproduct mismatch after"+cycles+" batches at tank"+(i+1)+": "+be.getTanks()[i+1].getFill());
    }
    private static void drainOutputs(GameTestHelper h,MachineRefineryBlockEntity be){
        var handler=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        for(int i=1;i<5;i++){var tank=be.getTanks()[i];if(!tank.isEmpty())h.assertTrue(handler.drain(new FluidStack(tank.getStoredFluid(),tank.getFill()),EXECUTE).getAmount()>0,"Actual Refinery output recovery failed");}
    }
    @GameTest(template="fusion_facility",batch="refinery_coproducts")
    public static void everyOriginalCrackedAndDesulfurizedTarIsAtomicOnItsTenthPaidBatchAndSurvivesBlockedReload(GameTestHelper h){
        for(var feed:List.of(ModFluids.CRACKOIL.getSource(),ModFluids.OIL_DS.getSource(),ModFluids.CRACKOIL_DS.getSource())){
            Item expected=feed==ModFluids.CRACKOIL.getSource()?ModItems.CRACK_TAR.get():ModItems.PARAFFIN_TAR.get();var row=MachineRefineryBlockEntity.resolveRefineryRecipe(feed);
            h.assertTrue(row!=null&&ItemStack.matches(row.solidByproduct(),new ItemStack(expected)),"Actual Refinery table dropped a source tar identity");
            var be=place(h,feed,1000);pay(h,be,9);outputs(h,be,row,9);
            h.assertTrue(be.getSulfurProgress()==9&&be.getTanks()[0].getFill()==100&&be.getEnergyStored()==0&&be.getInventory().getStackInSlot(11).isEmpty(),"Refinery solid was created before ten actual source batches");
            be.getInventory().setStackInSlot(11,new ItemStack(Items.STONE));
            var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);h.assertTrue(power.receiveEnergy(5,false)==5,"Could not pay finite final source batch");
            be.load(be.saveWithoutMetadata());tick(h,be,4);outputs(h,be,row,9);
            h.assertTrue(be.getSulfurProgress()==9&&be.getEnergyStored()==5&&be.getTanks()[0].getFill()==100&&ItemStack.matches(be.getInventory().getStackInSlot(11),new ItemStack(Items.STONE)),"Wrong solid output consumed the paid feed/counter or released an unpaired fluid coproduct");
            be.getInventory().setStackInSlot(11,new ItemStack(expected,64));tick(h,be,1);outputs(h,be,row,9);
            h.assertTrue(be.getSulfurProgress()==9&&be.getEnergyStored()==5&&be.getTanks()[0].getFill()==100,"Full matching tar output discarded the due solid or charged processing");
            var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(items.extractItem(11,64,false).getCount()==64,"Actual take-only Refinery automation could not unclog a full tar stack");
            tick(h,be,1);outputs(h,be,row,10);
            h.assertTrue(be.getEnergyStored()==0&&be.getTanks()[0].isEmpty()&&be.getSulfurProgress()==0&&ItemStack.matches(items.extractItem(11,64,false),new ItemStack(expected)),"Ten paid5HE/100mB batches lost genuine tar or produced it twice");
            be.load(be.saveWithoutMetadata());tick(h,be,3);outputs(h,be,row,10);
            h.assertTrue(be.getInventory().getStackInSlot(11).isEmpty()&&be.getSulfurProgress()==0&&be.getEnergyStored()==0,"Completed tar replayed after save/load without another paid input batch");
        }h.succeed();
    }

    @GameTest(template="fusion_facility",batch="refinery_coproducts")
    public static void partialSolidCreditIsReactionBoundAndLegacyMigrationRequiresRetainedUnambiguousFeed(GameTestHelper h){
        var be=place(h,ModFluids.OIL_DS.getSource(),1000);pay(h,be,9);var nine=be.saveWithoutMetadata();
        // QA removes only its finite unused source stock; output recovery itself
        // uses the actual port. This is not a new production input-drain feature.
        be.getTanks()[0].drainMb(100);drainOutputs(h,be);
        var handler=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(handler.fill(new FluidStack(ModFluids.CRACKOIL.getSource(),100),EXECUTE)==100,"Actual empty Refinery rejected a valid different feed");pay(h,be,1);
        h.assertTrue(be.getSulfurProgress()==1&&be.getInventory().getStackInSlot(11).isEmpty(),"Nine old DS batches were laundered into a different source CRACK tar");
        var legacy=nine.copy();legacy.remove("solidCycleVersion");legacy.remove("solidCycleRecipe");be.load(legacy);pay(h,be,1);
        h.assertTrue(be.getSulfurProgress()==0&&ItemStack.matches(be.getInventory().getStackInSlot(11),new ItemStack(ModItems.PARAFFIN_TAR.get())),"Unambiguous retained legacy DS feed lost its safely attributable nine-batch credit");
        be.load(nine);be.getTanks()[0].drainMb(100);var ambiguous=be.saveWithoutMetadata();ambiguous.remove("solidCycleVersion");ambiguous.remove("solidCycleRecipe");be.load(ambiguous);
        h.assertTrue(be.getSulfurProgress()==0,"Unversioned empty-feed save was silently promoted into arbitrary future tar credit");
        handler=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(handler.fill(new FluidStack(ModFluids.OIL_DS.getSource(),100),EXECUTE)==100,"Legacy recovery feed rejected");pay(h,be,1);
        h.assertTrue(be.getSulfurProgress()==1&&be.getInventory().getStackInSlot(11).isEmpty(),"Ambiguous legacy credit manufactured a solid from one newly paid batch");
        var future=nine.copy();future.putInt("solidCycleVersion",Integer.MAX_VALUE);be.load(future);h.assertTrue(be.getSulfurProgress()==0,"Unsupported future solid-credit format was trusted");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="refinery_coproducts")
    public static void automationPreservesRealInputsOutputsAndRetainedFluidsWhileStaleViewsRemainInert(GameTestHelper h){
        var be=place(h,ModFluids.OIL_DS.getSource(),1000);var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var id=new ItemStack(ModItems.FLUID_IDENTIFIER.get());FluidIdentifierItem.setType(id,ModFluids.CRACKOIL.getSource(),true);
        var identifierRemainder=items.insertItem(12,id,false);
        h.assertTrue(identifierRemainder.isEmpty(),"Safe Refinery identifier insertion failed: remainder="+identifierRemainder+", valid="+items.isItemValid(12,id)+", actual="+be.getInventory().getStackInSlot(12));
        var waterBucket=new ItemStack(Items.WATER_BUCKET);var bucketRemainder=items.insertItem(1,waterBucket,false);
        h.assertTrue(bucketRemainder.isEmpty(),"Safe Refinery canister insertion failed: remainder="+bucketRemainder+", valid="+items.isItemValid(1,waterBucket)+", fluidCap="+waterBucket.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()+", actual="+be.getInventory().getStackInSlot(1));
        var battery=new ItemStack(ModItems.BATTERY_SPARK.get());var batteryPower=battery.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        // Source EnergyCapabilityProvider.canExtract intentionally requires
        // stored charge. An empty receive-only item is not a power provider.
        h.assertTrue(batteryPower.receiveEnergy(5,false)==5&&com.hbm_m.api.energy.ItemEnergyAccess.getHbmProvider(battery).map(p->p.canExtract()).orElse(false),"Actual finite battery charging did not establish a genuine5HE provider");
        var batteryRemainder=items.insertItem(0,battery,true);
        h.assertTrue(batteryRemainder.isEmpty(),"Safe Refinery battery insertion failed: remainder="+batteryRemainder+", valid="+items.isItemValid(0,battery)+", provider="+com.hbm_m.api.energy.ItemEnergyAccess.getHbmProvider(battery).map(p->p.canExtract()).orElse(false)+", FE="+battery.getCapability(ForgeCapabilities.ENERGY).map(p->p.canExtract()).orElse(false));
        h.assertTrue(batteryPower.getEnergyStored()==5&&be.getInventory().getStackInSlot(0).isEmpty()&&be.getEnergyStored()==0,"Battery insertion simulation transferred real material or energy");
        h.assertTrue(items.extractItem(1,64,false).isEmpty()&&items.extractItem(12,64,false).isEmpty()&&items.insertItem(11,new ItemStack(Items.STONE),false).getCount()==1,
                "Public automation stole live inputs or inserted arbitrary material into the take-only solid output");
        var before=be.saveWithoutMetadata();
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.CRACKOIL.getSource(),100),SIMULATE)==0&&before.equals(be.saveWithoutMetadata()),"Wrong-fluid simulation accepted or erased retained DS oil");
        tick(h,be,1);h.assertTrue(be.getTanks()[0].getStoredFluid()==ModFluids.OIL_DS.getSource()&&be.getTanks()[0].getFill()==1000,"A different identifier silently erased retained source feed");
        be.getInventory().setStackInSlot(2,new ItemStack(Items.BUCKET));var copy=items.getStackInSlot(2);copy.setCount(64);
        h.assertTrue(be.getInventory().getStackInSlot(2).getCount()==1&&items.extractItem(2,1,false).is(Items.BUCKET),"Real returned-container output was disabled or mutable capability views changed its contents");
        be.getInventory().setStackInSlot(11,new ItemStack(ModItems.PARAFFIN_TAR.get()));be.invalidateCaps();be.reviveCaps();be.onLoad();
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.OIL_DS.getSource(),1),EXECUTE)==0&&fluids.drain(100,EXECUTE).isEmpty()
                &&items.extractItem(11,1,false).isEmpty()&&items.insertItem(1,new ItemStack(Items.BUCKET),false).getCount()==1,"Invalidated raw fluid/item views revived and mutated the new capability generation");
        var fresh=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(ItemStack.matches(fresh.extractItem(11,1,false),new ItemStack(ModItems.PARAFFIN_TAR.get()))&&be.getTanks()[0].getFill()==1000,"Fresh guarded automation lost its genuine earned solid or retained fluid");h.succeed();
    }
}
