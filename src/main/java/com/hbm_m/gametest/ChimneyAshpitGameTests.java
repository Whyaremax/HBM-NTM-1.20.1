package com.hbm_m.gametest;

import com.hbm_m.api.fluids.FluidNet;
import com.hbm_m.api.fluids.IFluidStandardSenderMK2;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.*;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.item.ModItems;
import com.hbm_m.multiblock.PartRole;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ChimneyAshpitGameTests {
    private static final BlockPos CORE=new BlockPos(10,2,10);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    public static MachineAshpitBlockEntity ashpit(GameTestHelper h,BlockPos at){h.setBlock(at,ModBlocks.ASHPIT.get());var be=(MachineAshpitBlockEntity)h.getBlockEntity(at);h.assertTrue(be.isFacilityReady(),"Original nine-cell ash drawer failed formation");return be;}
    public static MachineChimneyIndustrialBlockEntity chimney(GameTestHelper h,BlockPos at){h.setBlock(at,ModBlocks.CHIMNEY_INDUSTRIAL.get());var be=(MachineChimneyIndustrialBlockEntity)h.getBlockEntity(at);h.assertTrue(be.isFacilityReady(),"Original207-cell industrial stack failed formation");return be;}
    private static int count(MachineAshpitBlockEntity be,net.minecraft.world.item.Item type){int n=0;for(int slot=0;slot<5;slot++)if(be.getInventory().getStackInSlot(slot).is(type))n+=be.getInventory().getStackInSlot(slot).getCount();return n;}

    @GameTest(template="chimney_facility",batch="chimney_ashpit")
    public static void sourceGeometryAndOnlyFourHorizontalBasePortsPreserveNoPowerAndTakeOnlyDrawer(GameTestHelper h){
        var ash=ashpit(h,CORE.below());var stack=chimney(h,CORE);
        var block=(com.hbm_m.block.machines.MachineChimneyIndustrialBlock)stack.getBlockState().getBlock();h.assertTrue(block.getStructureHelper().getStructureMap().size()==206,"Source3x3x23 chimney material cells changed");
        for(var side:Direction.Plane.HORIZONTAL){var be=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(stack.getBlockPos().relative(side));h.assertTrue(be.getPartRole()==PartRole.FLUID_CONNECTOR&&be.getCapability(ForgeCapabilities.FLUID_HANDLER,side).isPresent()&&!be.getCapability(ForgeCapabilities.FLUID_HANDLER,side.getOpposite()).isPresent()&&!be.getCapability(ForgeCapabilities.ENERGY,side).isPresent()&&!be.getCapability(ForgeCapabilities.ITEM_HANDLER,side).isPresent(),"Horizontal source port gained wrong fluid/item/energy faces");}
        h.assertTrue(!stack.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent()&&!stack.getCapability(ForgeCapabilities.ENERGY).isPresent()&&!ash.getCapability(ForgeCapabilities.ENERGY).isPresent()&&!ash.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR).isPresent()&&!stack.canConnectEnergy(Direction.NORTH)&&!ash.canConnectEnergy(Direction.NORTH),"Passive ash facility exposed phantom energy/core top inlet");
        var items=ash.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(items.getSlots()==5&&items.insertItem(0,new ItemStack(ModItems.SOOT_POWDER.get()),false).getCount()==1,"Original take-only drawer accepted an arbitrary inserted ash item");
        int parts=0;for(var local:((com.hbm_m.block.machines.MachineAshpitBlock)ash.getBlockState().getBlock()).getStructureHelper().getStructureMap().keySet()){parts++;var at=ash.getBlockPos().offset(local);var be=h.getLevel().getBlockEntity(at);h.assertTrue(be.getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.DOWN).isPresent(),"Original ash drawer proxy lost inventory extraction");}h.assertTrue(parts==8,"Source3x3x1 drawer changed");h.succeed();
    }

    @GameTest(template="chimney_facility",batch="chimney_ashpit")
    public static void allThreeOwnedSmokeFamiliesPayExactAtomicSootAndFlyCoproductsThroughForgeAndNative(GameTestHelper h){
        var ash=ashpit(h,CORE.below());var stack=chimney(h,CORE);var part=h.getLevel().getBlockEntity(stack.getBlockPos().west());var port=part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.WEST).orElseThrow(AssertionError::new);
        var beforeAsh=ash.saveWithoutMetadata();var beforeStack=stack.saveWithoutMetadata();h.assertTrue(port.fill(new FluidStack(ModFluids.SMOKE.getSource(),8000),SIMULATE)==8000&&beforeAsh.equals(ash.saveWithoutMetadata())&&beforeStack.equals(stack.saveWithoutMetadata()),"Forge demand/simulation mutated credits or outputs");
        h.assertTrue(port.fill(new FluidStack(ModFluids.SMOKE.getSource(),8000),EXECUTE)==8000,"Actual source smoke not accepted");
        for(var type:new net.minecraft.world.level.material.Fluid[]{ModFluids.SMOKE_LEADED.getSource(),ModFluids.SMOKE_POISON.getSource()}){
            var tank=new FluidTank(type,8000);tank.fillMb(type,8000);var provider=new IFluidStandardSenderMK2(){@Override public FluidTank[] getSendingTanks(){return new FluidTank[]{tank};}@Override public FluidTank[] getAllTanks(){return getSendingTanks();}@Override public boolean isLoaded(){return true;}};
            var net=new FluidNet(type);try{net.addProvider(provider);net.addReceiver(stack);net.update();h.assertTrue(tank.isEmpty()&&net.fluidTracker==8000,"Native finite smoke transfer lost or created input");}finally{net.destroy();}
        }
        h.assertTrue(count(ash,ModItems.SOOT_POWDER.get())==3&&count(ash,ModItems.FLY_ASH_POWDER.get())==12&&ash.getFlyRemainder()==0&&ash.getSootRemainder()==0&&ash.getCapturedSmoke()==24000&&stack.getAcceptedSmoke()==24000&&stack.getCapturedSmoke()==24000&&stack.getVentedSmoke()==0,"Twenty-four thousand actual smoke did not pay3soot+12fly atomically");
        h.assertTrue(stack.transferFluid(Fluids.WATER,0,8000)==8000&&stack.transferFluid(ModFluids.SMOKE.getSource(),1,8000)==8000&&port.drain(8000,EXECUTE).isEmpty(),"Unsupported substance/pressure or invented drain bypassed source invoice");h.succeed();
    }

    @GameTest(template="chimney_facility",batch="chimney_ashpit")
    public static void fullDrawerHoldsFiniteResiduesAndNeitherCoproductCanBeDiscardedToMakeRoomForTheOther(GameTestHelper h){
        var ash=ashpit(h,CORE.below());var stack=chimney(h,CORE);for(int slot=0;slot<5;slot++)ash.getInventory().setStackInSlot(slot,new ItemStack(ModItems.SOOT_POWDER.get(),64));
        var smoke=ModFluids.SMOKE.getSource();h.assertTrue(stack.acceptSmoke(smoke,0,8000,false)==1999&&ash.getFlyRemainder()==1999&&ash.getSootRemainder()==1999,"Full inventory failed bounded sub-item credit acceptance");
        var before=ash.saveWithoutMetadata();h.assertTrue(stack.acceptSmoke(smoke,0,1,false)==0&&before.equals(ash.saveWithoutMetadata())&&stack.getCapturedSmoke()==1999,"Blocked fly coproduct was voided or credits charged twice");
        var items=ash.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(items.extractItem(0,64,false).getCount()==64,"Take-only drawer cannot be unloaded");
        h.assertTrue(stack.acceptSmoke(smoke,0,6001,false)==6000&&ash.getFlyRemainder()==1999&&ash.getSootRemainder()==7999&&count(ash,ModItems.FLY_ASH_POWDER.get())==3,"Soot backpressure failed bounded atomic partial acceptance");
        before=ash.saveWithoutMetadata();h.assertTrue(stack.acceptSmoke(smoke,0,1,false)==0&&before.equals(ash.saveWithoutMetadata())&&stack.getAcceptedSmoke()==7999,"Full soot slots sacrificed the other coproduct or reset paid remainder");
        items.extractItem(1,1,false);h.assertTrue(stack.acceptSmoke(smoke,0,1,false)==1&&ash.getFlyRemainder()==0&&ash.getSootRemainder()==0&&count(ash,ModItems.FLY_ASH_POWDER.get())==4&&count(ash,ModItems.SOOT_POWDER.get())==256&&stack.getCapturedSmoke()==8000,"Unblocked final1mB failed to finish both exact outputs");h.succeed();
    }

    @GameTest(template="chimney_facility",batch="chimney_ashpit")
    public static void missingDrawerVentsWithoutResourcesButUnloadedTopologyNeverForcesChunksOrAcceptsSmoke(GameTestHelper h)throws Exception{
        var stack=chimney(h,CORE);var smoke=ModFluids.SMOKE.getSource();h.assertTrue(stack.acceptSmoke(smoke,0,8000,false)==8000&&stack.getVentedSmoke()==8000&&stack.getCapturedSmoke()==0&&stack.getAcceptedSmoke()==8000&&stack.isActive(),"Source missing-drawer behavior did not visibly vent without free ash");
        var field=AshFacilityBlockEntity.class.getDeclaredField("chunks");field.setAccessible(true);var actual=field.get(stack);var far=new BlockPos(23111888,200,-23111888);h.assertTrue(!h.getLevel().hasChunkAt(far),"No-force probe chunk unexpectedly loaded");
        try{var chunks=new java.util.ArrayList<BlockPos>((List<BlockPos>)actual);chunks.add(far);field.set(stack,List.copyOf(chunks));h.assertTrue(stack.getDemand(smoke,0)==0&&stack.acceptSmoke(smoke,0,8000,false)==0&&!h.getLevel().hasChunkAt(far)&&stack.getVentedSmoke()==8000,"Unloaded cached member probe forced a chunk or lost input");}finally{field.set(stack,actual);}
        h.succeed();
    }

    @GameTest(template="chimney_facility",batch="chimney_ashpit")
    public static void freshReloadRetainsExactCreditsAndCapturedCapabilityViewsNeverRevive(GameTestHelper h){
        var ash=ashpit(h,CORE.below());var stack=chimney(h,CORE);h.assertTrue(stack.acceptSmoke(ModFluids.SMOKE.getSource(),0,3333,false)==3333,"Initial finite ash fraction rejected");var saved=ash.saveWithoutMetadata();
        var next=ashpit(h,new BlockPos(26,1,10));next.load(saved);h.assertTrue(next.captureSmoke(4667,false)==4667&&count(next,ModItems.FLY_ASH_POWDER.get())==4&&count(next,ModItems.SOOT_POWDER.get())==1&&saved.getInt("flyRemainder")==1333&&saved.getInt("sootRemainder")==3333,"Fresh-instance disk reload reset, aliased or duplicated paid residue");
        var oldItems=next.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);next.onChunkUnloaded();next.reviveCaps();h.assertTrue(oldItems.extractItem(0,64,false).isEmpty()&&next.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(0,64,true).getCount()==4,"Raw old item view revived across unload");
        var oldFluid=stack.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);stack.onChunkUnloaded();stack.reviveCaps();h.assertTrue(oldFluid.fill(new FluidStack(ModFluids.SMOKE.getSource(),8000),EXECUTE)==0,"Raw old smoke receiver revived across unload");
        var future=next.saveWithoutMetadata();future.putInt("ashpitVersion",99);future.putLong("energy",1000000);future.putLong("capacity",1000000);next.load(future);h.assertTrue(next.captureSmoke(8000,false)==0&&count(next,ModItems.SOOT_POWDER.get())==1&&!next.getCapability(ForgeCapabilities.ENERGY).isPresent()&&next.getEnergyStored()==0,"Future schema/fake power became fresh capture");h.succeed();
    }

    @GameTest(template="chimney_facility",batch="chimney_ashpit")
    public static void brokenDrawerDropsItsExistingProductsOnceAndPortableRemaindersCannotCloneThem(GameTestHelper h){
        var ash=ashpit(h,CORE.below());h.assertTrue(ash.captureSmoke(3333,false)==3333,"Portable test finite input rejected");var center=ash.getBlockPos();var box=new AABB(center).inflate(3);var baseline=h.getLevel().getEntitiesOfClass(ItemEntity.class,box).stream().map(ItemEntity::getUUID).collect(Collectors.toSet());
        h.getLevel().destroyBlock(center,true);var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,box).stream().filter(item->!baseline.contains(item.getUUID())).toList();
        var machine=drops.stream().filter(item->item.getItem().is(ModBlocks.ASHPIT.get().asItem())).toList();int fly=drops.stream().filter(item->item.getItem().is(ModItems.FLY_ASH_POWDER.get())).mapToInt(item->item.getItem().getCount()).sum();
        h.assertTrue(machine.size()==1&&machine.get(0).getItem().getCount()==1&&fly==1,"Drawer break duplicated/lost core/products");
        var tag=machine.get(0).getItem().getTag().getCompound("BlockEntityTag");var restored=ashpit(h,new BlockPos(26,1,10));restored.load(tag);
        h.assertTrue(count(restored,ModItems.FLY_ASH_POWDER.get())==0&&restored.captureSmoke(4667,false)==4667&&count(restored,ModItems.FLY_ASH_POWDER.get())==3&&count(restored,ModItems.SOOT_POWDER.get())==1,"Portable remainder duplicated separately dropped products or lost paid fractions");for(var item:drops)item.discard();h.succeed();
    }
}

