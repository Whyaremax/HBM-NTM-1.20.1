package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCombinationOvenBlock;
import com.hbm_m.blockentity.machines.BarrelSteelBlockEntity;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.MachineCombinationOvenMenu;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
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
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Source geometry/ownership, compact-save safety, and actual recovery contracts. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CombinationFacilityGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    public static MachineCombinationOvenBlockEntity build(GameTestHelper h,BlockPos local,Direction facing){
        h.setBlock(local,ModBlocks.COMBINATION_OVEN.get().defaultBlockState().setValue(MachineCombinationOvenBlock.FACING,facing));
        var be=(MachineCombinationOvenBlockEntity)h.getBlockEntity(local);h.assertTrue(be.isFacilityReady(),"Source18-cell oven did not form");return be;
    }
    private static HeatExBlockEntity heat(GameTestHelper h,MachineCombinationOvenBlockEntity be){
        h.getLevel().setBlockAndUpdate(be.getBlockPos().below(),ModBlocks.HEATEX.get().defaultBlockState());
        var source=(HeatExBlockEntity)h.getLevel().getBlockEntity(be.getBlockPos().below());
        h.assertTrue(source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),1000),EXECUTE)==1000,"Actual below-core finite heat source refused coolant");return source;
    }
    private static MachineCombinationOvenBlock block(){return (MachineCombinationOvenBlock)ModBlocks.COMBINATION_OVEN.get();}
    @GameTest(template="chimney_facility",batch="combination_facility")
    public static void fourRotationsKeepEighteenCellsThirtyThreeFacesAndNoElectricalOrContainerAutomation(GameTestHelper h){
        int i=0;for(var face:Direction.Plane.HORIZONTAL){var be=build(h,new BlockPos(6+i%2*8,2,6+i/2*8),face);i++;
            var helper=block().getStructureHelper();h.assertTrue(helper.getStructureMap().size()==17&&block().getOffset()==1&&be.getInventory().getSlots()==4&&be.getConnections().size()==33,"Source footprint/offset/four-slot inventory/33faces changed");
            h.assertTrue(be.getConnections().stream().filter(p->p.side()==Direction.UP).count()==9&&be.getConnections().stream().noneMatch(p->p.side()==Direction.DOWN),"Native provision invented bottom faces or omitted the original top grid");
            for(var local:helper.getStructureMap().keySet()){var at=helper.getRotatedPos(be.getBlockPos(),local,face);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);
                h.assertTrue(part!=null&&be.getBlockPos().equals(part.getControllerPos())&&be.isValidFluidPart(part),"Source proxy is not owned by its actual core");
                for(var side:Direction.values()){
                    h.assertTrue(part.getCapability(ForgeCapabilities.FLUID_HANDLER,side).isPresent()&&part.getCapability(ForgeCapabilities.ITEM_HANDLER,side).orElseThrow(AssertionError::new).getSlots()==2,"Original shared fluid/item proxy lost access or exposed container slots");
                    h.assertTrue(!part.getCapability(ForgeCapabilities.ENERGY,side).isPresent()&&!part.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR,side).isPresent(),"Thermal proxy advertised electrical power");
                }
            }
            h.assertTrue(!be.getCapability(ForgeCapabilities.ENERGY).isPresent()&&be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).getSlots()==2,"Core electrical/container automation contract changed");
        }
        var far=h.absolutePos(new BlockPos(100000,2,100000));h.assertTrue(!h.getLevel().hasChunkAt(far),"Unloaded-boundary fixture already loaded");
        h.assertTrue(!block().canOccupy(h.getLevel(),far,Direction.NORTH,false)&&!h.getLevel().hasChunkAt(far),"Placement validation forced an unloaded chunk");com.hbm_m.main.MainRegistry.LOGGER.info("HBM_COMBINATION_FACILITY_GEOMETRY_PASS fourRotations=true eighteenCells=true thirtyThreeFaces=true sharedOwnedProxies=true twoAutomationSlots=true noFE=true noForcedChunks=true");h.succeed();
    }
    @GameTest(template="chimney_facility",batch="combination_facility",timeoutTicks=100)
    public static void sourceContainerFramesAreRealTakeOnlySlotsAndFillVanillaWaterWithoutAutomationLeak(GameTestHelper h){
        var be=build(h,new BlockPos(8,2,8),Direction.NORTH);
        var player=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.fromString("e310bd11-e906-4195-aebc-a391f505ab01"),"[hbm-combo-menu]"));
        var menu=new MachineCombinationOvenMenu(1,player.getInventory(),be);
        h.assertTrue(menu.slots.size()==40&&menu.slots.get(2).x==136&&menu.slots.get(2).y==18&&menu.slots.get(3).x==136&&menu.slots.get(3).y==54&&!menu.slots.get(1).mayPlace(new ItemStack(Items.DIRT))&&!menu.slots.get(3).mayPlace(new ItemStack(Items.BUCKET)),"Original40-slot menu or take-only recovery frames changed");
        be.getTank().conform(net.minecraft.world.level.material.Fluids.WATER);be.getTank().fillNativeMb(net.minecraft.world.level.material.Fluids.WATER,0,1000);be.getInventory().setStackInSlot(2,new ItemStack(Items.BUCKET));
        CombinationThermalTestDriver.when(h,()->be.getInventory().getStackInSlot(3).is(Items.WATER_BUCKET),()->{
            h.assertTrue(be.getTank().isEmpty()&&be.getInventory().getStackInSlot(2).isEmpty()&&be.getInventory().getStackInSlot(3).getCount()==1&&be.getProgress()==0&&be.getGeneratedSmoke()==0,"Container recovery duplicated water/empty containers or generated unpaid work/smoke");com.hbm_m.main.MainRegistry.LOGGER.info("HBM_COMBINATION_FACILITY_CONTAINERS_PASS originalFortySlots=true takeOnlyOutputs=true guiOnlyContainerFrames=true actualVanillaWaterBucket=true noUnpaidWork=true");h.succeed();
        });
    }
    @GameTest(template="chimney_facility",batch="combination_facility",timeoutTicks=150)
    public static void earnedFluidKeepsNativeExportingAfterTheLastFeedAndStalePartHandlesStayDead(GameTestHelper h){
        var be=build(h,new BlockPos(8,2,8),Direction.NORTH);be.getInventory().setStackInSlot(0,new ItemStack(Items.COAL));var source=heat(h,be);var ledger=new CombinationThermalTestDriver.Ledger(h,()->be,source,300000);
        var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(be.getBlockPos().north());var stale=part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).orElseThrow(AssertionError::new);
        // No receiver exists during the reaction. A transfer on its completion
        // tick therefore cannot masquerade as retained, recipe-independent export.
        CombinationThermalTestDriver.when(h,()->be.getInventory().getStackInSlot(0).isEmpty()&&be.getInventory().getStackInSlot(1).getCount()==1&&be.getTank().getFill()==100,()->{
            h.assertTrue(be.getCurrentRecipe()==null&&ledger.paid()==20000,"Post-feed export fixture did not genuinely earn its retained source batch");
            long completedAt=h.getLevel().getGameTime();var at=be.getBlockPos().offset(0,1,-2);h.getLevel().setBlockAndUpdate(at,ModBlocks.BARREL_STEEL.get().defaultBlockState());var receiver=(BarrelSteelBlockEntity)h.getLevel().getBlockEntity(at);receiver.getFluidTank().conform(ModFluids.COALCREOSOTE.getSource());
            CombinationThermalTestDriver.when(h,()->receiver.getFluidTank().getFill()==100,()->{
                h.assertTrue(h.getLevel().getGameTime()>completedAt&&be.getCurrentRecipe()==null&&be.getInventory().getStackInSlot(0).isEmpty()&&be.getInventory().getStackInSlot(1).getCount()==1&&be.getTank().isEmpty()&&ledger.paid()==20000,"Retained source product required another feed or duplicated its invoice");ledger.assertConserved();
                h.assertTrue(be.getSmokeTank().getFill()>0&&stale.getFluidInTank(1).getAmount()>0,"Stale-proxy test needs positive retained smoke, not an already-empty handler");
                h.getLevel().setBlock(part.getBlockPos(),Blocks.STONE.defaultBlockState(),3);
                h.assertTrue(stale.drain(1000,EXECUTE).isEmpty(),"Removed source proxy resurrected a retained fluid view");com.hbm_m.main.MainRegistry.LOGGER.info("HBM_COMBINATION_FACILITY_RETAINED_EXPORT_PASS receiverInstalledAfterFinalFeed=true laterNaturalEpoch=true paidTwentyThousandTU=true exactOneHundredCreosote=true positiveSmokeStaleHandle=true");h.succeed();
            });
        });
    }
    @GameTest(template="chimney_facility",batch="combination_facility",timeoutTicks=180)
    public static void compactSaveKeepsRealPaidWorkAndCannotExpandThroughANeighborUntilExplicitRebuild(GameTestHelper h){
        var be=build(h,new BlockPos(8,2,8),Direction.NORTH);be.getInventory().setStackInSlot(0,new ItemStack(Items.COAL));var source=heat(h,be);var ledger=new CombinationThermalTestDriver.Ledger(h,()->be,source,300000);
        CombinationThermalTestDriver.after(h,5,()->{
            int work=be.getProgress(),stored=be.getHeat();h.assertTrue(work>0&&work<20000,"Legacy fixture did not genuinely earn partial work");var old=be.saveWithoutMetadata();old.remove("comboAssembly");old.remove("comboFingerprintVersion");old.getCompound("inventory").putInt("Size",2);old.putString("paidFingerprint",old.getString("paidFingerprint").replaceFirst("^THERMAL\\|",""));
            block().getStructureHelper().destroyStructure(h.getLevel(),be.getBlockPos(),Direction.NORTH);var protectedCell=be.getBlockPos().north();h.getLevel().setBlock(protectedCell,Blocks.STONE.defaultBlockState(),3);be.load(old);
            long pausedEpoch=be.getLastProcessEpoch();var pausedSmoke=be.saveWithoutMetadata().getCompound("comboSmoke").copy();
            var player=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.fromString("e310bd11-e906-4195-aebc-a391f505ab02"),"[hbm-combo-rebuild]"));var before=player.position();var hand=player.getMainHandItem().copy();
            try{player.setPos(be.getBlockPos().getX()+.5,be.getBlockPos().getY(),be.getBlockPos().getZ()-3);player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                h.assertTrue(be.isLegacyRecoveryMode()&&!be.isFacilityReady()&&be.getProgress()==work&&be.getHeat()==stored&&!be.tryRebuildFacility(player)&&h.getLevel().getBlockState(protectedCell).is(Blocks.STONE),"Legacy migration overwrote a neighbor, reset real work or silently formed");
            }finally{player.setItemInHand(InteractionHand.MAIN_HAND,hand);player.setPos(before.x,before.y,before.z);}
            // Observe actual new world epochs; a repeated callback in the saved
            // epoch would prove only the ordinary process-epoch deduplication.
            CombinationThermalTestDriver.after(h,3,()->{
                h.assertTrue(h.getLevel().getGameTime()>pausedEpoch&&be.isLegacyRecoveryMode()&&!be.isFacilityReady()&&!be.isActive()&&be.getProgress()==work&&be.getHeat()==stored&&be.getLastProcessEpoch()==pausedEpoch&&be.saveWithoutMetadata().getCompound("comboSmoke").equals(pausedSmoke)&&be.getInventory().getSlots()==4&&be.getInventory().getStackInSlot(0).getCount()==1&&h.getLevel().getBlockState(protectedCell).is(Blocks.STONE),"Naturally paused compact recovery changed heat/work, inventory, epochs, smoke or its protected neighbor");
                var resumeBefore=player.position();var resumeHand=player.getMainHandItem().copy();
                try{player.setPos(be.getBlockPos().getX()+.5,be.getBlockPos().getY(),be.getBlockPos().getZ()-3);player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    h.getLevel().setBlock(protectedCell,Blocks.AIR.defaultBlockState(),3);h.assertTrue(be.tryRebuildFacility(player)&&be.isFacilityReady()&&!be.isLegacyRecoveryMode()&&be.getProgress()==work&&be.getHeat()==stored,"Explicit clear-footprint rebuild lost retained work or failed source formation");
                }finally{player.setItemInHand(InteractionHand.MAIN_HAND,resumeHand);player.setPos(resumeBefore.x,resumeBefore.y,resumeBefore.z);}
                CombinationThermalTestDriver.when(h,()->!be.getInventory().getStackInSlot(1).isEmpty(),()->{h.assertTrue(ledger.paid()==20000&&be.getTank().getFill()==100&&be.getInventory().getStackInSlot(0).isEmpty(),"Equivalent old fingerprint reset paid work or replayed a batch after rebuild");ledger.assertConserved();com.hbm_m.main.MainRegistry.LOGGER.info("HBM_COMBINATION_FACILITY_LEGACY_PASS actualPaidPartialWork=true oldTwoSlotSchema=true threeNaturallyPausedEpochs=true heatWorkSmokeAndEpochsPreserved=true neighborProtected=true explicitRebuild=true equivalentFingerprintMigrated=true exactTwentyThousandTU=true");h.succeed();});
            });
        });
    }
    @GameTest(template="chimney_facility",batch="combination_facility")
    public static void actualBreakOwnsEveryInventorySlotAndFluidExactlyOnceAndSurvivalPlacementRestoresIt(GameTestHelper h){
        var be=build(h,new BlockPos(6,2,8),Direction.NORTH);be.getInventory().setStackInSlot(0,new ItemStack(Items.COAL,2));be.getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,3));be.getInventory().setStackInSlot(2,new ItemStack(Items.BUCKET));be.getInventory().setStackInSlot(3,new ItemStack(Items.PAPER,4));be.getTank().conform(ModFluids.COALCREOSOTE.getSource());be.getTank().fillNativeMb(ModFluids.COALCREOSOTE.getSource(),0,50);
        var stale=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var bounds=new AABB(be.getBlockPos()).inflate(4);var baseline=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().map(ItemEntity::getUUID).collect(java.util.stream.Collectors.toSet());h.getLevel().destroyBlock(be.getBlockPos(),true);var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().filter(e->!baseline.contains(e.getUUID())).toList();
        h.assertTrue(drops.size()==1&&drops.get(0).getItem().is(ModBlocks.COMBINATION_OVEN.get().asItem())&&drops.get(0).getItem().getCount()==1&&stale.drain(1000,EXECUTE).isEmpty(),"Actual break duplicated/loose-dropped contents or revived the removed core");var portable=drops.get(0).getItem().copy();var saved=portable.getTagElement("BlockEntityTag");h.assertTrue(saved!=null&&saved.contains("inventory")&&saved.getInt("tank_amount")==50,"Portable controller did not exclusively own inventory and fluid");
        // Transfer ownership from the real drop before putting that same finite
        // controller into the hand. Never leave a second live copy on the floor.
        drops.get(0).discard();h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().noneMatch(e->!e.isRemoved()&&!baseline.contains(e.getUUID())),"Portable pickup left a second live controller or loose material");
        var player=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.fromString("e310bd11-e906-4195-aebc-a391f505ab03"),"[hbm-combo-portable]"));var before=player.position();var hand=player.getMainHandItem().copy();var mode=player.gameMode.getGameModeForPlayer();float yaw=player.getYRot();
        try{var core=h.absolutePos(new BlockPos(20,2,8));var facade=core.north();h.getLevel().setBlock(facade.below(),Blocks.STONE.defaultBlockState(),3);player.setGameMode(GameType.SURVIVAL);player.setYRot(0);player.setPos(core.getX()+.5,core.getY(),core.getZ()-3);player.setItemInHand(InteractionHand.MAIN_HAND,portable);
            var hit=new BlockHitResult(Vec3.atCenterOf(facade.below()).add(0,.5,0),Direction.UP,facade.below(),false);var result=portable.getItem().useOn(new UseOnContext(player,InteractionHand.MAIN_HAND,hit));
            h.assertTrue(result.consumesAction()&&player.getMainHandItem().isEmpty()&&h.getLevel().getBlockEntity(core) instanceof MachineCombinationOvenBlockEntity,"Real Survival facade-offset placement did not consume its controller");var restored=(MachineCombinationOvenBlockEntity)h.getLevel().getBlockEntity(core);
            h.assertTrue(restored.isFacilityReady()&&restored.getTank().getFill()==50&&restored.getInventory().getStackInSlot(0).getCount()==2&&restored.getInventory().getStackInSlot(1).is(Items.DIRT)&&restored.getInventory().getStackInSlot(1).getCount()==3&&restored.getInventory().getStackInSlot(2).is(Items.BUCKET)&&restored.getInventory().getStackInSlot(3).getCount()==4,"Portable full facility lost or duplicated one of its four slots/fluid");
        }finally{for(var drop:drops)drop.discard();player.setItemInHand(InteractionHand.MAIN_HAND,hand);player.setGameMode(mode);player.setYRot(yaw);player.setPos(before.x,before.y,before.z);}
        com.hbm_m.main.MainRegistry.LOGGER.info("HBM_COMBINATION_FACILITY_PORTABLE_PASS actualBreak=true oneExclusiveDrop=true allFourSlotsAndFluid=true consumedFloorDropBeforePlacement=true actualSurvivalOffsetPlacement=true oldCoreHandleDead=true");h.succeed();
    }
    @GameTest(template="chimney_facility",batch="combination_facility",timeoutTicks=100)
    public static void unknownRawAssemblyAndFingerprintSchemasPreservePaidStateWithoutFreshProduction(GameTestHelper h){
        var ovens=new MachineCombinationOvenBlockEntity[]{build(h,new BlockPos(6,2,6),Direction.NORTH),build(h,new BlockPos(14,2,6),Direction.SOUTH)};
        for(var be:ovens){be.getInventory().setStackInSlot(0,new ItemStack(Items.COAL));heat(h,be);}
        CombinationThermalTestDriver.after(h,5,()->{
            var checkpoints=new net.minecraft.nbt.CompoundTag[2];
            var future=new net.minecraft.nbt.CompoundTag();future.putInt("version",99);future.putBoolean("legacyRecovery",false);
            for(int i=0;i<ovens.length;i++){
                var be=ovens[i];h.assertTrue(be.getProgress()>0&&be.getProgress()<20000,"Quarantine fixture never earned real partial thermal work");
                var saved=be.saveWithoutMetadata();if(i==0)saved.put("comboAssembly",future.copy());else saved.putString("comboFingerprintVersion","future-format");be.load(saved);checkpoints[i]=be.saveWithoutMetadata();
            }
            long quarantinedAt=h.getLevel().getGameTime();
            CombinationThermalTestDriver.after(h,3,()->{
                h.assertTrue(h.getLevel().getGameTime()>=quarantinedAt+3,"Quarantine was not observed through fresh natural epochs");
                for(int i=0;i<ovens.length;i++){
                    var be=ovens[i];var expected=checkpoints[i];var actual=be.saveWithoutMetadata();String schema=i==0?"comboAssembly":"comboFingerprintVersion";
                    h.assertTrue(actual.get(schema).equals(expected.get(schema))&&be.getProgress()==expected.getInt("progress")&&be.getHeat()==expected.getInt("heat")&&actual.getString("paidFingerprint").equals(expected.getString("paidFingerprint"))&&actual.getCompound("comboProcessEpoch").equals(expected.getCompound("comboProcessEpoch"))&&actual.getCompound("comboSmoke").equals(expected.getCompound("comboSmoke"))&&be.getInventory().getStackInSlot(0).getCount()==1&&be.getInventory().getStackInSlot(1).isEmpty()&&be.getTank().isEmpty()&&!be.isActive(),"Unknown raw schema was rewritten, reset paid state or manufactured a fresh batch: "+schema);
                }
                com.hbm_m.main.MainRegistry.LOGGER.info("HBM_COMBINATION_FACILITY_QUARANTINE_PASS futureAssemblyVersion=true malformedFingerprintTag=true actualPaidPartialWork=true threeFreshEpochs=true exactRawTagsAndLedgersPreserved=true noFreshProduction=true");h.succeed();
            });
        });
    }
}
