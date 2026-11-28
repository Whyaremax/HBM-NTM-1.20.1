package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineHydrotreaterBlockEntity;
import com.hbm_m.blockentity.machines.MachineVacuumDistillBlockEntity;
import com.hbm_m.blockentity.machines.PressureOilFacilityBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.ItemStackHandler;

/** Save compatibility and actual survival item placement, independent of the production clock fixtures. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class PressureOilPersistenceGameTests {
    @GameTest(template="fusion_facility",batch="pressure_oil")
    public static void publishedSixSlotCounterStubsKeepEveryOldItemWithoutBecomingPaidPressureWork(GameTestHelper h){
        var oldInventory=new ItemStackHandler(6);for(int i=0;i<6;i++)oldInventory.setStackInSlot(i,new ItemStack(Items.DIRT,i+1));var old=new CompoundTag();old.put("inventory",oldInventory.serializeNBT());old.putLong("energy",12345);old.putLong("capacity",1000000);old.putInt("progress",999999);old.putBoolean("active",true);
        var vacuum=PressureOilGameTests.vacuum(h,new BlockPos(12,1,12),Direction.NORTH);var hydro=PressureOilGameTests.hydro(h,new BlockPos(28,1,12),Direction.NORTH);
        for(var be:new PressureOilFacilityBlockEntity[]{vacuum,hydro}){
            be.load(old.copy());h.assertTrue(be.isProcessingStateValid()&&be.getInventory().getSlots()==(be==vacuum?12:11)&&be.getCompletedBatches()==0&&be.getLastEpoch()==Long.MIN_VALUE&&be.getEnergyStored()==12345,"Legacy six-slot stub was reinterpreted as free paid pressure work");
            for(int i=0;i<6;i++)h.assertTrue(be.getInventory().getStackInSlot(i).is(Items.DIRT)&&be.getInventory().getStackInSlot(i).getCount()==i+1,"Legacy six-slot migration lost an old item at slot="+i);
            for(var tank:be.getAllTanks())h.assertTrue(tank.isEmpty(),"Old counter stub fabricated pressurized process material");
            h.assertTrue(be.setSelectedFluid(ModFluids.CRUDE_OIL.getSource()),"Migrated empty source tank cannot select a genuine feed");
            h.assertTrue(be.getAllTanks()[0].getPressure()==(be==vacuum?2:0)&&(be==vacuum||be.getAllTanks()[1].getPressure()==1),"Migrated empty source buffers did not acquire canonical pressure safely");
            if(be instanceof MachineVacuumDistillBlockEntity machine)MachineVacuumDistillBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),machine);else MachineHydrotreaterBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),(MachineHydrotreaterBlockEntity)be);
            h.assertTrue(be.getEnergyStored()==12345&&be.getCompletedBatches()==0&&be.getInventory().getSlots()==(be==vacuum?12:11),"First real post-migration callback lost slots or invented work from the old counter");
        }
        h.assertTrue(old.getCompound("inventory").getInt("Size")==6,"Loading the new machine mutated the caller's historical inventory snapshot");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="pressure_oil")
    public static void actualBreakAndSurvivalBlockItemRestoreNativeBuffersOnceWithoutInventoryEnergyOrEpochDuplication(GameTestHelper h){
        var be=PressureOilGameTests.vacuum(h,new BlockPos(12,1,12),Direction.NORTH);be.transferFluid(ModFluids.CRUDE_OIL.getSource(),2,200);be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(10000,false);MachineVacuumDistillBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.getCompletedBatches()==1&&be.getAllTanks()[0].getFill()==100,"Portable fixture did not actually pay one source Vacuum reaction");be.getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,3));var oldFluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var oldPower=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        var bounds=new AABB(be.getBlockPos()).inflate(5);var baseline=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().map(ItemEntity::getUUID).collect(Collectors.toSet());h.getLevel().destroyBlock(be.getBlockPos(),true);var dropped=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().filter(entity->!baseline.contains(entity.getUUID())).toList();
        var player=FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.fromString("76d79983-c226-4715-9463-1055e9105da4"),"[hbm-pressure-portable]"));var previousMode=player.gameMode.getGameModeForPlayer();var previousHand=player.getMainHandItem().copy();float previousYaw=player.getYRot();var previousPosition=player.position();
        try{
            int machineCount=0,dirt=0;ItemStack portable=ItemStack.EMPTY;for(var entity:dropped){var stack=entity.getItem();if(stack.is(ModItems.VACUUM_DISTILL.get())){machineCount+=stack.getCount();portable=stack.copy();}if(stack.is(Items.DIRT))dirt+=stack.getCount();}
            h.assertTrue(machineCount==1&&dirt==3&&portable.hasTag(),"Actual break duplicated/lost machine or separately dropped contents: machines="+machineCount+" dirt="+dirt+" baseline="+baseline.size());var state=portable.getTag().getCompound("BlockEntityTag");
            h.assertTrue(!state.contains("inventory")&&state.getLong("energy")==0&&state.getLong("lastEpoch")==Long.MIN_VALUE&&state.getLong("lastProcessingEpoch")==Long.MIN_VALUE&&state.getLong("completedBatches")==1&&state.getInt("tank0_amount")==100&&state.getShort("tank0_p")==2,"Portable state copied inventory/FE/absolute world fence or lost native material");
            var core=h.absolutePos(new BlockPos(28,1,12));var facade=core.north();h.getLevel().setBlock(facade.below(),Blocks.STONE.defaultBlockState(),3);player.setGameMode(GameType.SURVIVAL);player.setYRot(0);player.setPos(core.getX()+.5,core.getY(),core.getZ()-3);player.setItemInHand(InteractionHand.MAIN_HAND,portable);
            var hit=new BlockHitResult(Vec3.atCenterOf(facade.below()).add(0,.5,0),Direction.UP,facade.below(),false);var result=portable.getItem().useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,hit));
            h.assertTrue(result.consumesAction()&&player.getMainHandItem().isEmpty()&&h.getLevel().getBlockEntity(core) instanceof MachineVacuumDistillBlockEntity,"Actual survival MultiblockBlockItem failed attachment or did not consume its one paid item");var restored=(MachineVacuumDistillBlockEntity)h.getLevel().getBlockEntity(core);
            h.assertTrue(restored.isFacilityReady()&&restored.getCompletedBatches()==1&&restored.getEnergyStored()==0&&restored.getAllTanks()[0].getFill()==100&&restored.getAllTanks()[0].getPressure()==2&&restored.getAllTanks()[1].getFill()==40&&restored.getAllTanks()[2].getFill()==25&&restored.getAllTanks()[3].getFill()==20&&restored.getAllTanks()[4].getFill()==15,"Actual fresh placed BE lost paid coproducts/native pressure or invented FE");for(int i=0;i<12;i++)h.assertTrue(restored.getInventory().getStackInSlot(i).isEmpty(),"Portable BlockEntityTag duplicated separately dropped inventory");
            var retained=restored.getAllTanks()[0].getFill();MachineVacuumDistillBlockEntity.tick(h.getLevel(),core,restored.getBlockState(),restored);MachineVacuumDistillBlockEntity.tick(h.getLevel(),core,restored.getBlockState(),restored);h.assertTrue(restored.getCompletedBatches()==1&&restored.getAllTanks()[0].getFill()==retained&&oldFluid.drain(1000,net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).isEmpty()&&oldPower.receiveEnergy(1,false)==0,"Unfunded placement or stale broken-owner handles replayed paid work");h.succeed();
        }finally{for(var entity:dropped)entity.discard();player.setItemInHand(InteractionHand.MAIN_HAND,previousHand);player.setGameMode(previousMode);player.setYRot(previousYaw);player.setPos(previousPosition.x,previousPosition.y,previousPosition.z);}
    }
}
