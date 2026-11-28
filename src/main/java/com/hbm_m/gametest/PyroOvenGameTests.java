package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachinePyroOvenBlock;
import com.hbm_m.blockentity.machines.MachinePyroOvenBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.PyroOvenRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Original electric work, all intended coproducts and real physical automation. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class PyroOvenGameTests {
    private static final BlockPos CORE=new BlockPos(12,1,10);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    public static MachinePyroOvenBlockEntity build(GameTestHelper h,BlockPos at,Direction face){h.setBlock(at,ModBlocks.PYROOVEN.get().defaultBlockState().setValue(MachinePyroOvenBlock.FACING,face));var be=(MachinePyroOvenBlockEntity)h.getBlockEntity(at);h.assertTrue(be.isFacilityReady(),"Source105-cell pyro oven failed real formation");return be;}
    public static void tick(MachinePyroOvenBlockEntity be,int n){for(int i=0;i<n;i++)MachinePyroOvenBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void pay(MachinePyroOvenBlockEntity be,int amount){if(be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(amount,false)!=amount)throw new AssertionError("Finite electric pyro payment rejected");}
    private static void tar(MachinePyroOvenBlockEntity be,int amount){be.getInventory().setStackInSlot(1,new ItemStack(ModItems.COAL_TAR.get(),amount));}
    private static net.minecraft.world.level.material.Fluid fluid(String path){return BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("hbm_m",path));}
    private static ItemStack upgrade(ItemMachineUpgrade.UpgradeType type){for(var item:BuiltInRegistries.ITEM)if(item instanceof ItemMachineUpgrade u&&u.getUpgradeType()==type&&u.getTier()==1)return new ItemStack(item);throw new AssertionError("Missing real source upgrade "+type);}

    @GameTest(template="solar_facility",batch="pyro")
    public static void actualTarRequiresFourHundredThousandElectricHeAndProducesBothDeclaredGasesAndSoot(GameTestHelper h){
        var be=build(h,CORE,Direction.NORTH);tar(be,4);pay(be,390000);tick(be,50);
        h.assertTrue(be.getProgressTicks()==39&&be.getEnergyStored()==0&&be.getInventory().getStackInSlot(1).getCount()==4&&be.getInventory().getStackInSlot(2).isEmpty()&&be.getTanks()[1].isEmpty()&&be.getTanks()[2].isEmpty(),"Electric pyro did not retain atomic39/40 paid work through blackout");
        pay(be,10000);tick(be,1);
        h.assertTrue(be.getInventory().getStackInSlot(1).isEmpty()&&be.getInventory().getStackInSlot(2).is(ModItems.SOOT_POWDER.get())&&be.getInventory().getStackInSlot(2).getCount()==1&&be.getTanks()[1].getStoredFluid()==fluid("carbondioxide")&&be.getTanks()[1].getFill()==1000&&be.getTanks()[2].getStoredFluid()==fluid("hydrogen")&&be.getTanks()[2].getFill()==250&&be.getEnergyStored()==0,"Tar coproducts lost hydrogen or used free/thermal energy");
        tick(be,3);h.assertTrue(be.getTanks()[2].getFill()==250&&be.getInventory().getStackInSlot(2).getCount()==1,"Completed electric batch replayed");h.succeed();
    }

    @GameTest(template="solar_facility",batch="pyro")
    public static void eitherBlockedGasOrSolidOutputPausesWithoutSpendingOrLosingAnyOtherCoproduct(GameTestHelper h){
        var be=build(h,CORE,Direction.NORTH);tar(be,8);pay(be,800000);tick(be,5);
        be.getTanks()[2].fillNativeMb(fluid("hydrogen"),0,24000);long paid=be.getEnergyStored();tick(be,50);
        h.assertTrue(be.getProgressTicks()==5&&be.getEnergyStored()==paid&&be.getInventory().getStackInSlot(1).getCount()==8&&be.getTanks()[1].isEmpty(),"Full secondary hydrogen output failed atomic backpressure");
        be.setRecoveryPaused(true);var handler=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var before=be.saveWithoutMetadata();
        h.assertTrue(handler.drain(new FluidStack(fluid("hydrogen"),24000),SIMULATE).getAmount()==24000&&before.equals(be.saveWithoutMetadata()),"Gas recovery simulation mutated paid work");
        handler.drain(new FluidStack(fluid("hydrogen"),24000),EXECUTE);be.setRecoveryPaused(false);be.getInventory().setStackInSlot(2,new ItemStack(Items.DIRT,64));tick(be,40);
        h.assertTrue(be.getProgressTicks()==5&&be.getEnergyStored()==paid&&be.getTanks()[1].isEmpty()&&be.getTanks()[2].isEmpty(),"Wrong solid coproduct let gas escape or charged unproductive work");
        be.getInventory().setStackInSlot(2,ItemStack.EMPTY);tick(be,35);h.assertTrue(be.getTanks()[1].getFill()==1000&&be.getTanks()[2].getFill()==250&&be.getInventory().getStackInSlot(1).getCount()==4,"Unblocked gas/solid transaction did not resume exact remaining35ticks");h.succeed();
    }

    @GameTest(template="solar_facility",batch="pyro")
    public static void paidProgressAndThreeIndependentTankSnapshotsSurviveFreshInstanceReloadAndWrongFluidRecovery(GameTestHelper h){
        var be=build(h,CORE,Direction.NORTH);tar(be,4);h.assertTrue(be.setSelectedFluid(fluid("hydrogen"))&&be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(Fluids.WATER,1000),SIMULATE)==0&&be.getSelectedFluid()==fluid("hydrogen"),"Incoming pipe overrode explicitly selected inputfluid");pay(be,390000);tick(be,39);var saved=be.saveWithoutMetadata();
        var next=build(h,new BlockPos(26,1,10),Direction.NORTH);next.load(saved);tick(next,4);
        h.assertTrue(next.getProgressTicks()==39&&next.getInventory().getStackInSlot(1).getCount()==4&&next.getEnergyStored()==0,"Fresh-instance restart erased or repriced paid39/40work");
        pay(next,10000);tick(next,1);h.assertTrue(next.getTanks()[1].getFill()==1000&&next.getTanks()[2].getFill()==250&&saved.getInt("progress")==39&&saved.getInt("tank1_amount")==0,"Restart duplicated/lost batch or aliased snapshot");
        h.assertTrue(!next.setSelectedFluid(fluid("gas"))&&next.getTanks()[1].getFill()==1000&&next.getTanks()[2].getFill()==250,"Retarget erased retained incompatible gases");
        next.setRecoveryPaused(true);var output=next.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(output.drain(new FluidStack(fluid("hydrogen"),250),EXECUTE).getAmount()==250&&next.getTanks()[1].getFill()==1000,"Typed second-gas drain mixed unrelated CO2");h.succeed();
    }

    @GameTest(template="solar_facility",batch="pyro")
    public static void installedSourceUpgradesRequireActualPowerAndCannotBeMovedToMultiplyPaidBenefits(GameTestHelper h){
        var be=build(h,CORE,Direction.NORTH);tar(be,4);be.getInventory().setStackInSlot(4,upgrade(ItemMachineUpgrade.UpgradeType.OVERDRIVE));
        h.assertTrue(be.getMaxProgress()==13&&be.getConsumption()==90000,"Source overdrive duration/cost differs");pay(be,10000);tick(be,1);
        h.assertTrue(be.getProgressTicks()==0&&be.getEnergyStored()==10000,"Legacy under-gate allowed negative energy overdrive work");
        pay(be,80000);tick(be,1);h.assertTrue(be.getProgressTicks()==1&&be.getEnergyStored()==0,"Exactly-equal actual overdrive payment rejected");
        be.getInventory().setStackInSlot(4,ItemStack.EMPTY);tick(be,1);h.assertTrue(be.getProgressTicks()==0&&be.getMaxProgress()==40&&be.getInventory().getStackInSlot(1).getCount()==4,"Removed upgrade left cheap/fast paid cycle behind");
        pay(be,400000);tick(be,40);h.assertTrue(be.getInventory().getStackInSlot(2).is(ModItems.SOOT_POWDER.get())&&be.getEnergyStored()==0,"Restarted source cycle did not charge full installed-configuration bill");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="pyro")
    public static void allFourOrientationsExposeOnlySixOriginalPhysicalPortFacesAndCapturedViewsExpire(GameTestHelper h){
        MachinePyroOvenBlockEntity be=null;int index=0;
        for(var facing:Direction.Plane.HORIZONTAL){be=build(h,new BlockPos(12+(index%2)*20,1,12+(index/2)*20),facing);index++;
        var block=(MachinePyroOvenBlock)be.getBlockState().getBlock();h.assertTrue(block.getStructureHelper().getStructureMap().size()==104,"Source3x5x7 body changed");
        int ports=0;for(var local:block.getStructureHelper().getStructureMap().keySet()){var world=block.getStructureHelper().getRotatedPos(be.getBlockPos(),local,facing);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(world);
            if(part.getPartRole()==PartRole.UNIVERSAL_CONNECTOR){ports++;h.assertTrue(part.getAllowedEnergySides().size()==1&&part.getAllowedFluidSides().size()==1,"Source physical port gained extra faces");var face=part.getAllowedFluidSides().iterator().next();h.assertTrue(part.getCapability(ForgeCapabilities.FLUID_HANDLER,face).isPresent()&&part.getCapability(ForgeCapabilities.ENERGY,face).isPresent()&&!part.getCapability(ForgeCapabilities.ENERGY,face.getOpposite()).isPresent(),"Physical pyro automation side escaped role map");}}
        h.assertTrue(ports==6,"Original five lateral + chimney ports missing");}
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(!power.canExtract()&&!be.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).isPresent(),"Electric oven advertised a generator");be.onChunkUnloaded();be.reviveCaps();
        h.assertTrue(power.receiveEnergy(10000,false)==0&&items.insertItem(1,new ItemStack(ModItems.COAL_TAR.get(),4),false).getCount()==4&&fluids.fill(new FluidStack(Fluids.WATER,1000),EXECUTE)==0,"Captured old pyro views revived after unload");
        h.assertTrue(be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(10000,false)==10000,"Fresh post-revive capability did not recover");h.succeed();
    }

    @GameTest(template="solar_facility",batch="pyro")
    public static void futureSchemaAndStatefulInputsCannotBecomeCurrentFreeWorkAndRecoveryDoesNotVoidRetainedFluid(GameTestHelper h){
        var be=build(h,CORE,Direction.NORTH);tar(be,4);var invalid=be.getInventory().getStackInSlot(1).copy();invalid.getOrCreateTag().putInt("fake",1);be.getInventory().setStackInSlot(1,invalid);pay(be,400000);tick(be,50);
        h.assertTrue(be.getEnergyStored()==400000&&be.getInventory().getStackInSlot(2).isEmpty(),"Stateful arbitrary NBT was laundered into soot");
        tar(be,4);var saved=be.saveWithoutMetadata();saved.putInt("pyrooven_version",99);saved.putInt("progress",39);saved.putLong("capacity",Long.MAX_VALUE);saved.putLong("energy",Long.MAX_VALUE);be.load(saved);tick(be,2);
        h.assertTrue(be.getProgressTicks()==0&&be.getMaxEnergyStored()==10000000&&be.getEnergyStored()==10000000&&be.getInventory().getStackInSlot(1).getCount()==4&&!be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).canReceive(),"Unknown schema or corrupt capacity became runnable paid work");
        be.setRecoveryPaused(true);h.assertTrue(be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(Fluids.WATER,1000),EXECUTE)==0,"Future/paused state accepted fresh fluid");h.succeed();
    }
}

