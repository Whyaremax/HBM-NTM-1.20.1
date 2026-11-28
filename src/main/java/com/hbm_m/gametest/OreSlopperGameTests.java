package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineOreSlopperBlock;
import com.hbm_m.blockentity.machines.MachineOreSlopperBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemBedrockOreBase;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.worldgen.BedrockOreDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real source-density samples and finite external power, not a synthetic recipe input. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class OreSlopperGameTests {
    private static final BlockPos CORE=new BlockPos(12,1,12);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static MachineOreSlopperBlockEntity build(GameTestHelper h){h.setBlock(CORE,ModBlocks.ORE_SLOPPER.get());var be=(MachineOreSlopperBlockEntity)h.getBlockEntity(CORE);h.assertTrue(be.isFacilityReady(),"Original Slopper physical body did not form");return be;}
    private static ItemStack sample(){return ItemBedrockOreBase.create(-3144,-3760,1);}
    public static void tick(MachineOreSlopperBlockEntity be,int ticks){for(int i=0;i<ticks;i++)MachineOreSlopperBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static int count(MachineOreSlopperBlockEntity be,BedrockOreDensity.Type type){int result=0;for(int slot=3;slot<=8;slot++)if(be.getInventory().getStackInSlot(slot).is(ItemBedrockOreBase.outputItem(type)))result+=be.getInventory().getStackInSlot(slot).getCount();return result;}
    private static void feed(MachineOreSlopperBlockEntity be){be.getInventory().setStackInSlot(2,sample());if(be.transferFluid(Fluids.WATER,0,1000)!=0)throw new AssertionError("Actual water input rejected source-cycle bill");}

    @GameTest(template="solar_facility",batch="ore_slopper")
    public static void originalSixHundredTickWaterSlopAndAllSixFractionsArePaidExactly(GameTestHelper h){
        var be=build(h);feed(be);var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(power.receiveEnergy(100000,false)==100000,"Finite external FE could not fill100kHE machine");tick(be,500);
        h.assertTrue(be.getProgress()==500&&be.getEnergyStored()==0&&!be.getInventory().getStackInSlot(2).isEmpty()&&be.getTanks()[0].getFill()==1000&&be.getTanks()[1].isEmpty(),"Paid source inputs changed before original600tick completion");
        tick(be,3);h.assertTrue(be.getProgress()==500,"Power starvation erased paid work");h.assertTrue(power.receiveEnergy(20000,false)==20000,"External remaining20kFE rejected");tick(be,99);
        h.assertTrue(be.getProgress()==599&&be.getEnergyStored()==200&&!be.getInventory().getStackInSlot(2).isEmpty(),"Slopper used previous400tick shortcut");tick(be,1);
        var composition=ItemBedrockOreBase.decode(sample()).orElseThrow();
        for(var type:BedrockOreDensity.Type.values())h.assertTrue(count(be,type)==(int)Math.floor(composition[type.ordinal()])&&Math.abs(be.getFraction(type)-(composition[type.ordinal()]%1))<1e-10,"Source fraction mass changed for "+type);
        h.assertTrue(be.getEnergyStored()==0&&be.getInventory().getStackInSlot(2).isEmpty()&&be.getTanks()[0].isEmpty()&&be.getTanks()[1].getFill()==1000&&be.getTanks()[1].getStoredFluid()==ModFluids.SLOP.getSource(),"Original120kHE/1000water→1000slop atomic bill changed");
        var saved=be.saveWithoutMetadata();tick(be,1);h.assertTrue(be.getTanks()[1].getFill()==1000&&be.getEnergyStored()==0&&be.getProgress()==0,"Completed cycle replayed without source");h.succeed();
    }

    @GameTest(template="solar_facility",batch="ore_slopper")
    public static void retainedWrongFluidsAndFullOutputPauseWithoutDeletingMaterialOrPaidWork(GameTestHelper h){
        var be=build(h);feed(be);be.setEnergyStored(100000);tick(be,100);long energy=be.getEnergyStored();
        be.getTanks()[1].fillMb(ModFluids.SLOP.getSource(),16000);tick(be,3);
        h.assertTrue(be.getProgress()==100&&be.getEnergyStored()==energy&&be.getTanks()[0].getFill()==1000,"Full slop output erased work or consumed inputs");
        var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluid.drain(new FluidStack(ModFluids.SLOP.getSource(),16000),EXECUTE).getAmount()==16000,"Full slop cannot be genuinely recovered");
        for(int slot=3;slot<=8;slot++)be.getInventory().setStackInSlot(slot,new ItemStack(Items.DIRT,64));tick(be,1);
        h.assertTrue(be.getProgress()==100&&be.getEnergyStored()==energy,"Blocked six coproduct slots created free paid progress");
        be.getTanks()[0].drainMb(1000);be.getTanks()[0].conform(Fluids.LAVA);be.getTanks()[0].fillMb(Fluids.LAVA,123);be.setRecoveryPaused(true);
        var before=be.saveWithoutMetadata();h.assertTrue(fluid.drain(new FluidStack(Fluids.LAVA,123),SIMULATE).getAmount()==123&&before.equals(be.saveWithoutMetadata()),"Fluid recovery simulation mutated retained inputs");
        h.assertTrue(fluid.drain(new FluidStack(Fluids.LAVA,123),EXECUTE).getAmount()==123&&be.getTanks()[0].isEmpty(),"Retained incompatible fluid was silently deleted or unrecoverable");h.succeed();
    }

    @GameTest(template="solar_facility",batch="ore_slopper")
    public static void everyPhysicalPortIsOutwardOnlyAndStalePartAndControllerHandlesStayDead(GameTestHelper h){
        var be=build(h);var block=(MachineOreSlopperBlock)be.getBlockState().getBlock();int ports=0;
        for(var local:block.getStructureHelper().getStructureMap().keySet()){
            var at=block.getStructureHelper().getRotatedPos(be.getBlockPos(),local,Direction.NORTH);
            if(!(h.getLevel().getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part))continue;
            if(part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR){h.assertTrue(!part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent(),"Opaque body gained fake fluid intake");continue;}ports++;
            Direction face=part.getAllowedFluidSides().iterator().next();var fluid=part.getCapability(ForgeCapabilities.FLUID_HANDLER,face).orElseThrow(AssertionError::new);var energy=part.getCapability(ForgeCapabilities.ENERGY,face).orElseThrow(AssertionError::new);var items=part.getCapability(ForgeCapabilities.ITEM_HANDLER,face).orElseThrow(AssertionError::new);
            h.assertTrue(!part.getCapability(ForgeCapabilities.FLUID_HANDLER,face.getOpposite()).isPresent()&&!part.getCapability(ForgeCapabilities.ENERGY,Direction.UP).isPresent(),"Physical port exposes wrong/vertical face");
            h.assertTrue(fluid.fill(new FluidStack(Fluids.WATER,1),SIMULATE)==1&&be.getTanks()[0].isEmpty()&&energy.receiveEnergy(1,true)==1&&be.getEnergyStored()==0,"Physical port simulation changed mass or energy");
            part.invalidateCaps();part.reviveCaps();h.assertTrue(fluid.fill(new FluidStack(Fluids.WATER,1),EXECUTE)==0&&energy.receiveEnergy(1,false)==0&&items.insertItem(0,sample(),false).getCount()==1,"Old raw part handler revived after its lifecycle ended");
            h.assertTrue(part.getCapability(ForgeCapabilities.FLUID_HANDLER,face).orElseThrow(AssertionError::new).fill(new FluidStack(Fluids.WATER,1),EXECUTE)==1,"Fresh part capability did not recover");be.getTanks()[0].drainMb(1);
        }
        h.assertTrue(ports==8&&block.getStructureHelper().getStructureMap().size()+1==84,"Original3x7x4 body/eight-port contract changed: ports="+ports+", parts="+block.getStructureHelper().getStructureMap().size());
        h.assertTrue(!be.getCapability(ForgeCapabilities.ENERGY,Direction.NORTH).isPresent()&&!be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent(),"Local controller leaked external ports");
        var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);be.invalidateCaps();be.reviveCaps();h.assertTrue(fluid.fill(new FluidStack(Fluids.WATER,1),EXECUTE)==0,"Stale raw root fluid capability was revived");h.succeed();
    }

    @GameTest(template="solar_facility",batch="ore_slopper")
    public static void legacyEightSlotsMigrateWithoutAliasingAndLargeFiniteCreditsFlushBoundedly(GameTestHelper h){
        var be=build(h);var old=new CompoundTag();var inventory=new CompoundTag();var entries=new ListTag();
        var input=sample().save(new CompoundTag());input.putByte("Slot",(byte)0);entries.add(input);var out=new ItemStack(ModItems.BEDROCK_ORE_BASE_LIGHT.get(),7).save(new CompoundTag());out.putByte("Slot",(byte)1);entries.add(out);var battery=new ItemStack(Items.STICK).save(new CompoundTag());battery.putByte("Slot",(byte)7);entries.add(battery);inventory.putInt("Size",8);inventory.put("Items",entries);old.put("inventory",inventory);old.putDouble("ores_light",1000.5);old.putLong("energy",500);
        var snapshot=old.copy();be.load(old);h.assertTrue(old.equals(snapshot)&&be.getInventory().getSlots()==11&&ItemBedrockOreBase.decode(be.getInventory().getStackInSlot(2)).isPresent()&&be.getInventory().getStackInSlot(3).getCount()==7&&be.getInventory().getStackInSlot(0).is(Items.STICK),"Published eight-slot migration lost items or mutated caller snapshot");
        tick(be,1);h.assertTrue(be.getFraction(BedrockOreDensity.Type.LIGHT)==623.5&&count(be,BedrockOreDensity.Type.LIGHT)==384,"Large valid paid credit was voided, infinitely flushed, or exceeded actual six output stacks");
        var saved=be.saveWithoutMetadata();be.getInventory().setStackInSlot(3,ItemStack.EMPTY);tick(be,1);h.assertTrue(saved.getDouble("ores_light")==623.5&&saved.getCompound("inventory").getList("Items",10).getCompound(2).contains("id"),"Saved fraction/inventory snapshot aliased live mutation");h.succeed();
    }

    @GameTest(template="solar_facility",batch="ore_slopper")
    public static void invalidForeignAndNonFiniteSamplesNeverProduceCreditAndBadStoredStateIsQuarantined(GameTestHelper h){
        var be=build(h);be.transferFluid(Fluids.WATER,0,1000);be.setEnergyStored(100000);
        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1,3}){
            var item=sample();item.getOrCreateTag().putDouble("light",bad);be.getInventory().setStackInSlot(2,item);tick(be,2);
            h.assertTrue(be.getProgress()==0&&be.getEnergyStored()==100000&&be.getTanks()[0].getFill()==1000&&be.getTanks()[1].isEmpty(),"Invalid sample paid/free-processed: "+bad);
        }
        var foreign=new ItemStack(Items.DIRT);foreign.setTag(sample().getTag().copy());be.getInventory().setStackInSlot(2,foreign);tick(be,1);h.assertTrue(be.getProgress()==0,"Foreign item with HBM-like keys became ore");
        var saved=be.saveWithoutMetadata();saved.putDouble("ores_light",Double.POSITIVE_INFINITY);be.load(saved);tick(be,2);
        h.assertTrue(!be.isFractionStateValid()&&be.getEnergyStored()==100000&&Double.isInfinite(be.saveWithoutMetadata().getDouble("ores_light"))&&count(be,BedrockOreDensity.Type.LIGHT)==0,"Corrupt accumulator emitted an infinite output stream or was silently overwritten");h.succeed();
    }

    @GameTest(template="solar_facility",batch="ore_slopper")
    public static void persistedPaidWorkPausesAndCannotBeAppliedToADifferentInput(GameTestHelper h){
        var be=build(h);feed(be);be.setEnergyStored(100000);tick(be,200);var saved=be.saveWithoutMetadata();be.load(saved);be.setRecoveryPaused(true);tick(be,10);
        h.assertTrue(be.getProgress()==200&&be.getEnergyStored()==60000,"Saved paused work lost paid clock or consumed extraFE");be.setRecoveryPaused(false);
        var different=sample();different.getOrCreateTag().putDouble("light",1);be.getInventory().setStackInSlot(2,different);tick(be,1);
        h.assertTrue(be.getProgress()==1&&be.getEnergyStored()==59800&&be.getTanks()[0].getFill()==1000&&be.getTanks()[1].isEmpty(),"Changed composition reused paid old-input progress");h.succeed();
    }

    @GameTest(template="solar_facility",batch="ore_slopper")
    public static void originalSpeedAndEffectMultipliersRemainPaidEvenWhenUpgradesAreRemovedMidCycle(GameTestHelper h){
        var be=build(h);feed(be);be.getInventory().setStackInSlot(9,new ItemStack(ModItems.UPGRADE_SPEED_3.get()));be.getInventory().setStackInSlot(10,new ItemStack(ModItems.UPGRADE_EFFECT_3.get()));
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);h.assertTrue(power.receiveEnergy(100000,false)==100000,"Actual FE could not pay first upgrade batch");tick(be,90);
        h.assertTrue(be.getMaxProgress()==150&&be.getConsumption()==1100&&be.getProgress()==90&&be.getEnergyStored()==1000,"Original speed3/effect3 arithmetic changed");
        be.getInventory().setStackInSlot(9,ItemStack.EMPTY);be.getInventory().setStackInSlot(10,ItemStack.EMPTY);h.assertTrue(power.receiveEnergy(65000,false)==65000,"Finite remaining upgrade energy rejected");tick(be,60);
        for(var type:BedrockOreDensity.Type.values())h.assertTrue(count(be,type)==2&&Math.abs(be.getFraction(type)-.6)<1e-10,"Original30%fraction yield lost or awarded without its165kFE bill");
        h.assertTrue(be.getEnergyStored()==0&&be.getProgress()==0&&be.getMaxProgress()==600&&be.getTanks()[1].getFill()==1000,"Removing upgrades discounted unfinished cycle or changed next cycle");h.succeed();
    }

    @GameTest(template="solar_facility",batch="ore_slopper_blades")
    public static void visibleOperatingBladesRespectToggleAndTotemWhileIdleAndNearbyAreasAreSafe(GameTestHelper h){
        var be=build(h);feed(be);be.setEnergyStored(100000);var level=h.getLevel();var config=ModClothConfig.get();boolean previous=config.enableSlopperBladeDamage;
        var victim=EntityType.COW.create(level);var protectedVictim=EntityType.COW.create(level);var outside=EntityType.COW.create(level);
        if(victim==null||protectedVictim==null||outside==null)throw new AssertionError("Cannot create real blade-contact living fixtures");
        var center=be.getBladeBounds().getCenter();victim.setPos(center);protectedVictim.setPos(center);outside.setPos(center.add(5,0,0));protectedVictim.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.TOTEM_OF_UNDYING));
        level.addFreshEntity(victim);level.addFreshEntity(protectedVictim);level.addFreshEntity(outside);
        try{
            config.enableSlopperBladeDamage=false;tick(be,1);h.assertTrue(victim.getHealth()==victim.getMaxHealth()&&protectedVictim.getHealth()==protectedVictim.getMaxHealth(),"Disabled mechanical hazard still damages living entities");
            config.enableSlopperBladeDamage=true;be.setRecoveryPaused(true);tick(be,1);h.assertTrue(victim.isAlive(),"Paused/nonoperating Slopper blades dealt damage");be.setRecoveryPaused(false);tick(be,1);
            h.assertTrue(!victim.isAlive()&&protectedVictim.isAlive()&&protectedVictim.getHealth()>0&&protectedVictim.getOffhandItem().isEmpty()&&outside.getHealth()==outside.getMaxHealth(),"Actual1000blade damage bypassed totem pipeline or affected outside entities");h.succeed();
        }finally{config.enableSlopperBladeDamage=previous;victim.discard();protectedVictim.discard();outside.discard();}
    }

    @GameTest(template="solar_facility",batch="ore_slopper")
    public static void normalBreakReturnsOnePortablePaidBufferAndDropsInventoryWithoutEnergyOrWorkDuplication(GameTestHelper h){
        var be=build(h);feed(be);be.setEnergyStored(100000);tick(be,5);var saved=be.saveWithoutMetadata();saved.putDouble("ores_light",.25);be.load(saved);
        var at=be.getBlockPos();var bounds=new AABB(at).inflate(5);
        // Persistent QA worlds retain earlier runs' dropped items. Observe
        // this actual break's new entity UUIDs only; never erase ambient items
        // or count a previous portable machine as a new duplication.
        var baseline=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().map(ItemEntity::getUUID).collect(java.util.stream.Collectors.toSet());
        h.getLevel().destroyBlock(at,true);var items=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().filter(entity->!baseline.contains(entity.getUUID())).toList();
        try{
            int machines=0,sources=0;ItemStack portable=ItemStack.EMPTY;for(var entity:items){var item=entity.getItem();if(item.is(ModBlocks.ORE_SLOPPER.get().asItem())){machines+=item.getCount();portable=item.copy();}if(item.is(ModItems.BEDROCK_ORE_BASE.get()))sources+=item.getCount();}
            com.hbm_m.main.MainRegistry.LOGGER.info("HBM_SLOPPER_BREAK_PROBE pos={} baselineEntities={} newEntities={} machines={} sources={}",at,baseline.size(),items.size(),machines,sources);
            h.assertTrue(machines==1&&sources==1&&portable.getTag()!=null,"Machine break duplicated/lost portable source buffers or inventory: machines="+machines+", sources="+sources+", baseline="+baseline.size()+", newEntities="+items.size());
            var state=portable.getTag().getCompound("BlockEntityTag");h.assertTrue(state.getDouble("ores_light")==.25&&state.getLong("energy")==0&&state.getInt("progress")==0&&!state.contains("inventory"),"Portable machine contains duplicated inventory, storedFE or transferable paid input work");
            h.getLevel().setBlock(at,ModBlocks.ORE_SLOPPER.get().defaultBlockState(),3);var restored=(MachineOreSlopperBlockEntity)h.getLevel().getBlockEntity(at);restored.load(state);
            h.assertTrue(restored.getFraction(BedrockOreDensity.Type.LIGHT)==.25&&restored.getTanks()[0].getFill()==1000&&restored.getEnergyStored()==0&&restored.getInventory().getStackInSlot(2).isEmpty(),"Portable buffers did not restore independently of dropped source item");h.succeed();
        }finally{for(var entity:items)entity.discard();}
    }

    @GameTest(template="solar_facility",batch="ore_slopper")
    public static void originalOpenShredderIsPhysicallyEnterableWhileBaseAndOwnershipRemainSolid(GameTestHelper h){
        var be=build(h);var level=h.getLevel();var core=be.getBlockPos();var cow=EntityType.COW.create(level);if(cow==null)throw new AssertionError("No real collision fixture cow");
        cow.setPos(core.getX()+.5,core.getY()+3.5,core.getZ()-.5);
        cow.move(MoverType.SELF,new Vec3(0,-2,0));
        h.assertTrue(Math.abs(cow.getY()-(core.getY()+2))<1e-6&&cow.getBoundingBox().intersects(be.getBladeBounds()),"Invisible full-cell collision prevented physical entry into the visible source shredder: y="+cow.getY());
        cow.setPos(core.getX()+.5,core.getY()+4.5,core.getZ()+3);cow.move(MoverType.SELF,new Vec3(0,-5,0));
        h.assertTrue(Math.abs(cow.getY()-(core.getY()+3.25))<1e-6,"Actual source solid bucket lost its upper collision surface");
        var upper=level.getBlockState(core.above(3));h.assertTrue(upper.is(ModBlocks.UNIVERSAL_MACHINE_PART.get())&&upper.getShape(level,core.above(3)).bounds().getYsize()>=4&&be.isFacilityReady(),"Open collision removed ownership cells or selection footprint");cow.discard();h.succeed();
    }
}
