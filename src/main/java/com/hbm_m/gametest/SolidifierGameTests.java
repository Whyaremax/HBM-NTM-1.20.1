package com.hbm_m.gametest;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineSolidifierBlock;
import com.hbm_m.blockentity.machines.MachineSolidifierBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import com.hbm_m.multiblock.PartRole;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidifierGameTests {
    private static final BlockPos CORE=new BlockPos(10,1,10);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    public static MachineSolidifierBlockEntity build(GameTestHelper h,BlockPos pos,Direction face){h.setBlock(pos,ModBlocks.SOLIDIFIER.get().defaultBlockState().setValue(MachineSolidifierBlock.FACING,face));var be=(MachineSolidifierBlockEntity)h.getBlockEntity(pos);h.assertTrue(be.isFacilityReady(),"Real36-cell Solidifier did not form");return be;}
    public static void tick(MachineSolidifierBlockEntity be,int ticks){for(int n=0;n<ticks;n++)MachineSolidifierBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void pay(MachineSolidifierBlockEntity be,int amount){if(be.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new).receiveEnergy(amount,false)!=amount)throw new AssertionError("Actual bottom Solidifier power port rejected finite payment");}
    private static IFluidHandler fluids(MachineSolidifierBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);}
    private static ItemStack upgrade(ItemMachineUpgrade.UpgradeType type){for(var item:BuiltInRegistries.ITEM)if(item instanceof ItemMachineUpgrade up&&up.getUpgradeType()==type&&up.getTier()==1)return new ItemStack(item);throw new AssertionError("Missing actual tier1 "+type+" upgrade");}

    @GameTest(template="fusion_facility",batch="solidifier")
    public static void genuineWatzFluidRequiresExactlyTwentyFiveThousandHeBeforeOneMudIngotExists(GameTestHelper h){
        var be=build(h,CORE,Direction.NORTH);var fluid=fluids(be);var before=be.saveWithoutMetadata();
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.WATZ.getSource(),1000),SIMULATE)==1000&&before.equals(be.saveWithoutMetadata()),"Fluid simulation mutated physical machine");fluid.fill(new FluidStack(ModFluids.WATZ.getSource(),1000),EXECUTE);pay(be,24750);tick(be,105);
        h.assertTrue(be.getProgressTicks()==99&&be.getEnergyStored()==0&&be.getTank().getFill()==1000&&be.getInventory().getStackInSlot(0).isEmpty(),"Blackout reset paid99/100work or gave a free WATZ product");pay(be,250);tick(be,1);
        h.assertTrue(be.getProgressTicks()==0&&be.getEnergyStored()==0&&be.getTank().isEmpty()&&be.getInventory().getStackInSlot(0).is(ModItems.getIngot(ModIngots.MUD).get())&&be.getInventory().getStackInSlot(0).getCount()==1,"Source1000WATZ→MUD failed exact100t×250HE transaction");
        var output=be.getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);h.assertTrue(output.getSlots()==1&&output.insertItem(0,new ItemStack(Items.DIRT),false).getCount()==1&&output.extractItem(0,1,false).is(ModItems.getIngot(ModIngots.MUD).get()),"Output-only automation inserted arbitrary inputs or could not retrieve real product");tick(be,2);h.assertTrue(be.getInventory().getStackInSlot(0).isEmpty(),"Completed source batch replayed");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="solidifier")
    public static void outputBackpressurePausesPaidWorkAndRetargetingCannotEraseRetainedInput(GameTestHelper h){
        var be=build(h,CORE,Direction.NORTH);fluids(be).fill(new FluidStack(Fluids.WATER,1000),EXECUTE);pay(be,25000);tick(be,50);be.getInventory().setStackInSlot(0,new ItemStack(Items.DIRT,64));long energy=be.getEnergyStored();tick(be,100);
        h.assertTrue(be.getProgressTicks()==50&&be.getEnergyStored()==energy&&be.getTank().getFill()==1000&&!be.setSelectedFluid(Fluids.LAVA),"Output blockage charged additional work or retarget erased cold water");
        h.assertTrue(fluids(be).drain(1000,EXECUTE).isEmpty(),"Normal automation drained unprocessed input");be.setRecoveryPaused(true);var before=be.saveWithoutMetadata();h.assertTrue(fluids(be).drain(new FluidStack(Fluids.WATER,1000),SIMULATE).getAmount()==1000&&before.equals(be.saveWithoutMetadata()),"Explicit recovery simulation mutated paid work");
        tick(be,5);h.assertTrue(be.getProgressTicks()==50&&be.getEnergyStored()==energy,"Recovery pause reset already-paid work");be.setRecoveryPaused(false);be.getInventory().setStackInSlot(0,ItemStack.EMPTY);tick(be,50);
        h.assertTrue(be.getTank().isEmpty()&&be.getInventory().getStackInSlot(0).is(Items.ICE)&&be.getEnergyStored()==0,"Unblocked Solidifier did not finish exact remaining50paidticks");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="solidifier")
    public static void exactPaidProgressSurvivesFreshInstanceDiskReloadAndRecipeChangeResetsOnlyItsPaidWork(GameTestHelper h){
        var be=build(h,CORE,Direction.NORTH);fluids(be).fill(new FluidStack(Fluids.WATER,1000),EXECUTE);pay(be,24750);tick(be,99);var saved=be.saveWithoutMetadata();
        var next=build(h,new BlockPos(24,1,10),Direction.NORTH);next.load(saved);tick(next,3);h.assertTrue(next.getProgressTicks()==99&&next.getEnergyStored()==0&&next.getTank().getFill()==1000,"Fresh loaded machine lost paid99/100");
        pay(next,250);tick(next,1);h.assertTrue(next.getInventory().getStackInSlot(0).is(Items.ICE)&&next.getTank().isEmpty()&&saved.getInt("progress")==99&&saved.getInt("tank_amount")==1000,"Disk replay lost mass or aliased original snapshot");
        next.getInventory().setStackInSlot(0,ItemStack.EMPTY);h.assertTrue(next.setSelectedFluid(Fluids.LAVA),"Empty machine cannot select another bound source fluid");fluids(next).fill(new FluidStack(Fluids.LAVA,1000),EXECUTE);pay(next,25000);tick(next,100);h.assertTrue(next.getInventory().getStackInSlot(0).is(Items.OBSIDIAN)&&next.getEnergyStored()==0,"Recipe retarget reused prior water work or wrong output");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="solidifier")
    public static void installedSourceSpeedAndPowerUpgradesCannotLeaveFastWorkBehindWhenRemoved(GameTestHelper h){
        var be=build(h,CORE,Direction.NORTH);fluids(be).fill(new FluidStack(Fluids.WATER,1000),EXECUTE);be.getInventory().setStackInSlot(2,upgrade(ItemMachineUpgrade.UpgradeType.SPEED));be.getInventory().setStackInSlot(3,upgrade(ItemMachineUpgrade.UpgradeType.POWER));
        h.assertTrue(be.getMaxProgress()==75&&be.getConsumption()==250,"Source speed/power multiplier differs");pay(be,5000);tick(be,20);h.assertTrue(be.getProgressTicks()==20&&be.getEnergyStored()==0,"Installed source upgrades did not pay20ticks");
        be.getInventory().setStackInSlot(2,ItemStack.EMPTY);be.getInventory().setStackInSlot(3,ItemStack.EMPTY);tick(be,1);h.assertTrue(be.getProgressTicks()==0&&be.getMaxProgress()==100&&be.getConsumption()==250&&be.getTank().getFill()==1000,"Moved upgrades left stale accelerated progress or refunded source input");pay(be,25000);tick(be,100);h.assertTrue(be.getInventory().getStackInSlot(0).is(Items.ICE)&&be.getEnergyStored()==0,"Actual installed-config restart did not pay full baseline bill");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="solidifier")
    public static void allFourFacingsHaveSixOriginalPortsOneSharedStoreAndNoUnmarkedProxyEnergy(GameTestHelper h){
        int n=0;for(var face:Direction.Plane.HORIZONTAL){var be=build(h,new BlockPos(12+(n%2)*20,1,12+(n/2)*20),face);n++;var block=(MachineSolidifierBlock)be.getBlockState().getBlock();h.assertTrue(block.getStructureHelper().getStructureMap().size()==35,"Source3×3×4 body changed");int ports=1;
            var core=be.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR,Direction.DOWN).orElseThrow(AssertionError::new);h.assertTrue(core.energyStorageIdentity()==be&&!be.getCapability(ForgeCapabilities.ENERGY,Direction.UP).isPresent()&&!be.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).isPresent(),"Core bottom source port lost canonical store or invented output");
            for(var local:block.getStructureHelper().getStructureMap().keySet()){var at=block.getStructureHelper().getRotatedPos(be.getBlockPos(),local,face);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);if(part.getPartRole()==PartRole.UNIVERSAL_CONNECTOR){ports++;h.assertTrue(part.getAllowedFluidSides().size()==1&&part.getAllowedEnergySides().size()==1,"Source proxy gained nonphysical faces");var side=part.getAllowedFluidSides().iterator().next();h.assertTrue(part.getCapability(ForgeCapabilities.FLUID_HANDLER,side).isPresent()&&part.getCapability(ForgeCapabilities.ENERGY,side).isPresent()&&part.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR,side).orElseThrow(AssertionError::new).energyStorageIdentity()==be&&!part.getCapability(ForgeCapabilities.ENERGY,side.getOpposite()).isPresent(),"Rotated genuine Solidifier port has wrong IO/owner");}else h.assertTrue(!part.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Ordinary body proxy accepted power");}
            h.assertTrue(ports==6,"Source top/four-middle/bottom layout changed");
        }h.succeed();
    }

    @GameTest(template="fusion_facility",batch="solidifier")
    public static void capturedViewsPressureRecoveryAndFutureSchemaCannotBypassTheActualServerContract(GameTestHelper h)throws Exception{
        var be=build(h,CORE,Direction.NORTH);fluids(be).fill(new FluidStack(Fluids.WATER,1000),EXECUTE);var old=fluids(be);var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);be.onChunkUnloaded();be.reviveCaps();
        h.assertTrue(old.fill(new FluidStack(Fluids.WATER,1),EXECUTE)==0&&power.receiveEnergy(1,false)==0,"Captured capability revived after actual unload");
        var compressed=be.saveWithoutMetadata();compressed.putShort("tank_p",(short)1);be.load(compressed);pay(be,25000);tick(be,100);h.assertTrue(be.getTank().getFill()==1000&&be.getInventory().getStackInSlot(0).isEmpty()&&be.getEnergyStored()==25000,"Unsupported native pressure was processed as Forge fluid");be.setRecoveryPaused(true);
        h.assertTrue(fluids(be).drain(1000,EXECUTE).isEmpty()&&be.getFluidAvailable(Fluids.WATER,1)==1000,"Forge laundered pressure while native recovery could not see actual retained input");be.useUpFluid(Fluids.WATER,1,1000);h.assertTrue(be.getTank().isEmpty()&&be.setSelectedFluid(Fluids.WATER),"Empty native recovery cannot restore pressure-zero selection");
        var field=MachineSolidifierBlockEntity.class.getDeclaredField("chunks");field.setAccessible(true);var actual=field.get(be);var far=new BlockPos(23111904,200,-23111904);h.assertTrue(!h.getLevel().hasChunkAt(far),"No-force Solidifier boundary probe unexpectedly loaded");
        try{var chunks=new java.util.ArrayList<BlockPos>((java.util.List<BlockPos>)actual);chunks.add(far);field.set(be,java.util.List.copyOf(chunks));long energy=be.getEnergyStored();h.assertTrue(be.getDemand(Fluids.WATER,0)==0&&be.receiveEnergy(1,false)==0&&be.getEnergyStored()==energy&&!h.getLevel().hasChunkAt(far),"Unloaded cached physical topology forced a chunk or accepted new energy");}finally{field.set(be,actual);}
        var future=be.saveWithoutMetadata();future.putInt("solidifierVersion",99);future.putLong("capacity",Long.MAX_VALUE);future.putLong("energy",Long.MAX_VALUE);be.load(future);var cap=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);h.assertTrue(!cap.canReceive()&&cap.receiveEnergy(1,false)==0&&be.getMaxEnergyStored()==100000&&fluids(be).fill(new FluidStack(Fluids.WATER,1000),EXECUTE)==0,"Future schema accepted new resources or expanded physical power storage");h.succeed();
    }
}

