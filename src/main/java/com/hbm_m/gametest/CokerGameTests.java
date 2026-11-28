package com.hbm_m.gametest;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.HeatExBlock;
import com.hbm_m.block.machines.MachineCokerBlock;
import com.hbm_m.blockentity.machines.MachineCokerBlockEntity;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.trait.FT_Flammable;
import com.hbm_m.inventory.fluid.trait.FT_Combustible;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.CokerRecipes;
import java.util.ArrayList;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CokerGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static final java.util.Map<HeatExBlockEntity,Long> SOURCE_STARTS=new java.util.WeakHashMap<>();
    public static MachineCokerBlockEntity build(GameTestHelper h,BlockPos pos,Direction facing){h.setBlock(pos,ModBlocks.COKER.get().defaultBlockState().setValue(MachineCokerBlock.FACING,facing));var be=(MachineCokerBlockEntity)h.getBlockEntity(pos);h.assertTrue(be.isFacilityReady(),"Actual307-cell coker did not form");return be;}
    public static MachineCokerBlockEntity build(GameTestHelper h,BlockPos pos){return build(h,pos,Direction.NORTH);}
    public static HeatExBlockEntity heatSource(GameTestHelper h,MachineCokerBlockEntity be){
        var at=be.getBlockPos().below();h.getLevel().setBlockAndUpdate(at,ModBlocks.HEATEX.get().defaultBlockState());var source=(HeatExBlockEntity)h.getLevel().getBlockEntity(at);h.assertTrue(source!=null,"Real heat source below core was obstructed by wrong leg coordinates");var cap=source.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(cap.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),1000),EXECUTE)==1000,"Real finite hot coolant rejected");HeatExBlockEntity.tick(h.getLevel(),at,source.getBlockState(),source);h.assertTrue(source.getHeatStored()==300000&&source.getTanks()[0].isEmpty()&&source.getTanks()[1].getFill()==1000,"Actual thermal source did not earn300kTU/1000cold coolant");SOURCE_STARTS.put(source,h.getLevel().getGameTime());return source;
    }
    private static IFluidHandler fluid(MachineCokerBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}
    private static void feed(GameTestHelper h,MachineCokerBlockEntity be,int amount){h.assertTrue(fluid(be).fill(new FluidStack(be.getSelectedFluid(),amount),EXECUTE)==amount,"Finite coker feed rejected");}
    private static void tick(MachineCokerBlockEntity be){MachineCokerBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void budget(GameTestHelper h,MachineCokerBlockEntity be,HeatExBlockEntity source){
        h.assertTrue(be.getPulledHeat()==be.getHeat()+be.getConsumedHeat()+be.getLostHeat(),"Coker diffusion/work/idle loss did not exactly conserve actual extracted heat");
        // The existing real HeatEx independently loses0.1% each tick. It can
        // lose at most300TU/t from this finite300k source, never gain heat.
        long sourceLoss=300000-source.getHeatStored()-be.getPulledHeat();long ticks=Math.max(0,h.getLevel().getGameTime()-SOURCE_STARTS.get(source))+1;
        h.assertTrue(sourceLoss>=0&&sourceLoss<=ticks*300,"Actual HeatEx source created heat or lost more than its bounded documented idle decay");
    }
    private static boolean sourceReady(GameTestHelper h,HeatExBlockEntity source){
        var level=h.getLevel();var at=source.getBlockPos();
        if(source.getLevel()!=level||!source.isLoaded()||!level.hasChunkAt(at)||level.getBlockEntity(at)!=source
                ||!(source.getBlockState().getBlock() instanceof HeatExBlock block))return false;
        var helper=block.getStructureHelper();var facing=source.getBlockState().getValue(HeatExBlock.FACING);
        for(var local:helper.getStructureMap().keySet()){
            var member=helper.getRotatedPos(at,local,facing);
            if(!level.hasChunkAt(member)||!(level.getBlockEntity(member) instanceof UniversalMachinePartBlockEntity part)
                    ||part.isRemoved()||!at.equals(part.getControllerPos())||part.getPartRole()!=helper.resolvePartRole(local,block))return false;
        }
        return true;
    }
    private static String invoiceDiagnostic(GameTestHelper h,MachineCokerBlockEntity be,HeatExBlockEntity source,
                                            CokerRecipes.Entry row,int observed,long first,int stalled,int unready){
        var input=be.getAllTanks()[0];var output=be.getAllTanks()[1];
        return "row="+row.id()+" pos="+be.getBlockPos()+" worldEpoch="+h.getLevel().getGameTime()
                +" machineEpoch="+be.getLastEpoch()+" firstObservedEpoch="+first+" distinctReadyEpochs="+observed
                +" stalledObservations="+stalled+" unreadyObservations="+unready+" live="+be.isLoaded()+" formed="+be.isFacilityReady()
                +" heat="+be.getHeat()+" progress="+be.getProgress()+" consumed="+be.getConsumedHeat()
                +" pulled="+be.getPulledHeat()+" lost="+be.getLostHeat()+" input="+input.getStoredFluid()+":"+input.getFill()+"@"+input.getPressure()
                +" outputFluid="+output.getStoredFluid()+":"+output.getFill()+"@"+output.getPressure()
                +" item="+be.getInventory().getStackInSlot(1).save(new net.minecraft.nbt.CompoundTag())
                +" expectedInput="+row.inputAmount()+" expectedItem="+row.output().save(new net.minecraft.nbt.CompoundTag())
                +" expectedByproduct="+row.byproduct()+":"+row.byproductAmount()+" recipeUnchanged="+(be.getCurrentRecipe()==row)
                +" sourcePos="+source.getBlockPos()+" sourceHeat="+source.getHeatStored()+" sourceLive="+source.isLoaded()
                +" sourceFormedOwned="+sourceReady(h,source);
    }

    @GameTest(template="coker_facility",batch="coker",timeoutTicks=160)
    public static void allThirtyThreeOriginalRowsUseRealFiniteThermalSourcesAndProduceEveryCoproduct(GameTestHelper h){
        var rows=CokerRecipes.all();
        h.assertTrue(rows.size()==33&&CokerRecipes.unsupportedSourceRows().isEmpty(),"Default source coking table is not fully bound: "+CokerRecipes.unsupportedSourceRows());var machines=new ArrayList<MachineCokerBlockEntity>();var sources=new ArrayList<HeatExBlockEntity>();int n=0;
        for(var row:rows){var be=build(h,new BlockPos(6+n%6*10,2,6+n/6*10));n++;h.assertTrue(be.setSelectedFluid(row.input()),"Bound coking source cannot be selected");feed(h,be,row.inputAmount());sources.add(heatSource(h,be));machines.add(be);}
        var seen=new long[machines.size()];var first=new long[machines.size()];
        java.util.Arrays.fill(seen,Long.MIN_VALUE);java.util.Arrays.fill(first,Long.MIN_VALUE);
        var observed=new int[machines.size()];var stalled=new int[machines.size()];var unready=new int[machines.size()];
        var verified=new boolean[machines.size()];int[] completed={0};
        // A loaded structure can precede natural block-entity ticking, especially
        // at the distant corners of this33-machine fixture. Never turn elapsed
        // world time (or an epoch-number jump) into fictional machine callbacks.
        CombinationThermalTestDriver.observe(h,()->{
            for(int i=0;i<machines.size();i++){
                var be=machines.get(i);var source=sources.get(i);var row=rows.get(i);
                budget(h,be,source); // The finite thermal invoice holds even while chunks become ticking.
                if(verified[i])continue;
                long epoch=be.getLastEpoch();
                boolean ready=be.isLoaded()&&be.isFacilityReady()&&sourceReady(h,source);
                boolean advanced=epoch!=Long.MIN_VALUE&&epoch>seen[i];
                if(!advanced)stalled[i]++;
                if(!ready)unready[i]++;
                if(advanced)seen[i]=epoch;
                if(!advanced||!ready)continue;
                if(first[i]==Long.MIN_VALUE)first[i]=epoch;
                if(++observed[i]!=65)continue;
                var diagnostic=invoiceDiagnostic(h,be,source,row,observed[i],first[i],stalled[i],unready[i]);
                h.assertTrue(be.getCurrentRecipe()==row&&be.getAllTanks()[0].isEmpty()
                        &&ItemStack.matches(be.getInventory().getStackInSlot(1),row.output())
                        &&be.getAllTanks()[1].getFill()==row.byproductAmount()
                        &&(row.byproduct()==null||be.getAllTanks()[1].getStoredFluid()==row.byproduct()),
                        "Actual coking material invoice differs after65 real ready machine epochs: "+diagnostic);
                h.assertTrue(be.getConsumedHeat()==20000L+be.getProgress()&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent()
                        &&!be.getCapability(ModCapabilities.HBM_ENERGY_CONNECTOR).isPresent()&&be.getEnergyStored()==0,
                        "Coker fabricated FE or skipped the exact20k thermal work plus retained paid overshoot: "+diagnostic);
                verified[i]=true;completed[0]++;
            }
            if(completed[0]==machines.size()){
                MainRegistry.LOGGER.info("HBM_COKER_ALL_ROWS_PASS rows=33 all65DistinctReadyMachineEpochs=true unchangedWorldTimeout160=true exactOriginalMaterialInvoices=true finite300kSources=true thermalBudgetEveryWorldEpoch=true noAddedHeatResourcesOrMachineTicks=true");
                h.succeed();
            }
        });
        CombinationThermalTestDriver.after(h,65,()->{
            for(int i=0;i<machines.size();i++)if(!verified[i])MainRegistry.LOGGER.info("HBM_COKER_ORIGINAL_GLOBAL65_DIAGNOSTIC {}",
                    invoiceDiagnostic(h,machines.get(i),sources.get(i),rows.get(i),observed[i],first[i],stalled[i],unready[i]));
        });
        CombinationThermalTestDriver.after(h,159,()->{
            for(int i=0;i<machines.size();i++)if(!verified[i])h.assertTrue(false,"Coker did not reach65 distinct ready machine epochs within original160tick cap: "
                    +invoiceDiagnostic(h,machines.get(i),sources.get(i),rows.get(i),observed[i],first[i],stalled[i],unready[i]));
        });
    }
    @GameTest(template="coker_facility",batch="coker",timeoutTicks=160)
    public static void paidHeatProgressAndEpochFenceSurviveFreshReloadWithoutRepeatedDiffusionOrWork(GameTestHelper h){
        var be=build(h,new BlockPos(12,2,12));be.setSelectedFluid(ModFluids.SLOP.getSource());feed(h,be,1000);var source=heatSource(h,be);tick(be);var first=be.saveWithoutMetadata();h.assertTrue(be.getProgress()>0&&be.getConsumedHeat()==be.getProgress(),"Actual source did not pay its first work quantum");for(int n=0;n<20;n++)tick(be);h.assertTrue(first.equals(be.saveWithoutMetadata()),"Duplicate callbacks replayed same-epoch heat extraction or paid work");var restored=build(h,new BlockPos(28,2,12));restored.load(first);for(int n=0;n<20;n++)tick(restored);h.assertTrue(first.equals(restored.saveWithoutMetadata()),"Fresh-instance reload replayed the saved source epoch");restored.setRecoveryPaused(true);
        h.runAfterDelay(60,()->{h.assertTrue(be.getAllTanks()[0].isEmpty()&&be.getInventory().getStackInSlot(1).getCount()==1&&be.getAllTanks()[1].getFill()==250&&first.getInt("progress")>0&&first.getInt("tank0_amount")==1000,"Restarted paid source lost mass or aliased an earlier snapshot");budget(h,be,source);h.assertTrue(restored.getProgress()==first.getInt("progress")&&restored.getInventory().getStackInSlot(1).isEmpty(),"Recovery pause lost paid progress or crafted without permission");h.succeed();});
    }
    @GameTest(template="coker_facility",batch="coker",timeoutTicks=180)
    public static void itemOrFluidBackpressurePausesPaidWorkAndInstalledIdentifiersCannotEraseRetainedBuffers(GameTestHelper h){
        var machines=new ArrayList<MachineCokerBlockEntity>();var sources=new ArrayList<HeatExBlockEntity>();for(int i=0;i<2;i++){var be=build(h,new BlockPos(12+i*16,2,12));be.setSelectedFluid(ModFluids.SLOP.getSource());feed(h,be,1000);sources.add(heatSource(h,be));if(i==0)be.getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,64));else be.getAllTanks()[1].fillNativeMb(ModFluids.COLLOID.getSource(),0,8000);var id=new ItemStack(ModItems.FLUID_IDENTIFIER.get());com.hbm_m.item.liquids.FluidIdentifierItem.setType(id,ModFluids.WATZ.getSource(),true);be.getInventory().setStackInSlot(0,id);machines.add(be);}
        h.runAfterDelay(5,()->{for(int i=0;i<2;i++){var be=machines.get(i);h.assertTrue(be.getProgress()==0&&be.getConsumedHeat()==0&&be.getAllTanks()[0].getFill()==1000&&be.getSelectedFluid()==ModFluids.SLOP.getSource()&&be.getHeat()>0,"Blocked/retargeted coker spent work or erased source feed");budget(h,be,sources.get(i));be.getInventory().setStackInSlot(0,ItemStack.EMPTY);}machines.get(0).getInventory().setStackInSlot(1,ItemStack.EMPTY);h.assertTrue(fluid(machines.get(1)).drain(8000,EXECUTE).getAmount()==8000,"Cannot clear actual full coproduct tank");
            h.runAfterDelay(60,()->{for(int i=0;i<2;i++){var be=machines.get(i);h.assertTrue(be.getAllTanks()[0].isEmpty()&&be.getAllTanks()[1].getFill()==250&&be.getInventory().getStackInSlot(1).getCount()==1,"Unblocked coker did not complete exact atomic item/fluid source bill");budget(h,be,sources.get(i));}h.succeed();});
        });
    }
    @GameTest(template="coker_facility",batch="coker")
    public static void allFourOrientationsKeepTallSourceBodyFourDualFacePortsAndARealHeatSourceBelow(GameTestHelper h){
        int n=0;for(var facing:Direction.Plane.HORIZONTAL){var be=build(h,new BlockPos(12+n%2*24,2,12+n/2*24),facing);n++;var block=(MachineCokerBlock)be.getBlockState().getBlock();var helper=block.getStructureHelper();h.assertTrue(helper.getStructureMap().size()==306&&helper.getStructureMap().containsKey(new BlockPos(0,22,0))&&helper.getStructureMap().containsKey(new BlockPos(2,0,2))&&!helper.getStructureMap().containsKey(new BlockPos(0,-1,0))&&be.getConnectionPositions().size()==8,"Original307-cell tower/legs or eight actual outward faces changed");var cells=be.getConnectionPositions().stream().map(MachineCokerBlockEntity.Connection::position).distinct().toList();h.assertTrue(cells.size()==4,"Source4cornerproxies were replaced by8 invented blocks");
            for(var at:cells){var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);var sides=be.getConnectionPositions().stream().filter(point->point.position().equals(at)).map(MachineCokerBlockEntity.Connection::side).collect(java.util.stream.Collectors.toSet());h.assertTrue(be.isValidFluidPart(part)&&part.getAllowedFluidSides().equals(sides)&&sides.size()==2&&!part.canConnectEnergy(null),"Corner source port did not expose its two outward faces");for(var side:sides)h.assertTrue(part.getCapability(ForgeCapabilities.FLUID_HANDLER,side).isPresent()&&part.getCapability(ForgeCapabilities.ITEM_HANDLER,side).orElseThrow(AssertionError::new).getSlots()==1&&!part.getCapability(ForgeCapabilities.ENERGY,side).isPresent(),"Source inventory/fluid proxy lost actual IO or invented FE");h.assertTrue(!part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent(),"Proxy accepted fluid on a non-source face");}
            var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);h.assertTrue(items.getSlots()==1&&items.insertItem(0,new ItemStack(ModItems.FLUID_IDENTIFIER.get()),false).getCount()==1,"External item automation exposed the manual identifier slot");for(var side:Direction.values())h.assertTrue(!be.canConnect(ModFluids.HEAVYOIL.getSource(),side)&&!be.getCapability(ForgeCapabilities.FLUID_HANDLER,side).isPresent(),"Native/Forge core gained a hidden fluid port");var identifier=new ItemStack(ModItems.FLUID_IDENTIFIER.get());com.hbm_m.item.liquids.FluidIdentifierItem.setType(identifier,ModFluids.HEAVYOIL.getSource(),true);be.getInventory().setStackInSlot(0,identifier);var unchanged=be.saveWithoutMetadata();h.assertTrue(!be.setSelectedFluid(ModFluids.NAPHTHA.getSource())&&unchanged.equals(be.saveWithoutMetadata())&&be.getInventory().getStackInSlot(0)==identifier,"GUI acknowledged a feed that the retained installed identifier would immediately undo");be.getInventory().setStackInSlot(0,ItemStack.EMPTY);h.assertTrue(be.setSelectedFluid(ModFluids.NAPHTHA.getSource()),"Removing the contradictory identifier did not restore explicit empty-feed selection");heatSource(h,be);
        }h.succeed();
    }
    @GameTest(template="coker_facility",batch="coker")
    public static void pressureRecoveryStaleViewsFutureSchemasAndUnloadedTopologyCannotCreateMaterialOrHeat(GameTestHelper h)throws Exception{
        var be=build(h,new BlockPos(12,2,12));be.setSelectedFluid(ModFluids.SLOP.getSource());feed(h,be,1000);var at=be.getConnectionPositions().get(0);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at.position());var old=part.getCapability(ForgeCapabilities.FLUID_HANDLER,at.side()).orElseThrow(AssertionError::new);var oldItems=part.getCapability(ForgeCapabilities.ITEM_HANDLER,at.side()).orElseThrow(AssertionError::new);be.onChunkUnloaded();be.reviveCaps();h.assertTrue(old.fill(new FluidStack(ModFluids.SLOP.getSource(),1),EXECUTE)==0&&oldItems.extractItem(0,1,false).isEmpty(),"Captured coker views revived after unload");var nbt=be.saveWithoutMetadata();nbt.putShort("tank0_p",(short)1);be.load(nbt);be.setRecoveryPaused(true);h.assertTrue(fluid(be).getFluidInTank(0).isEmpty()&&fluid(be).drain(1000,EXECUTE).isEmpty()&&be.getFluidAvailable(ModFluids.SLOP.getSource(),1)==1000,"Forge laundered retained native pressure or recovery trapped it");be.useUpFluid(ModFluids.SLOP.getSource(),1,1000);h.assertTrue(be.setSelectedFluid(ModFluids.SLOP.getSource())&&be.getAllTanks()[0].getPressure()==0,"Fully recovered empty feed cannot resume pressure-zero operation");be.setRecoveryPaused(false);
        var valid=be.saveWithoutMetadata();var future=valid.copy();future.putInt("cokerVersion",99);future.putLong("energy",Long.MAX_VALUE);future.putLong("capacity",Long.MAX_VALUE);be.load(future);h.assertTrue(!be.isProcessingStateValid()&&be.getEnergyStored()==0&&be.getMaxEnergyStored()==0&&fluid(be).fill(new FluidStack(ModFluids.SLOP.getSource(),1000),EXECUTE)==0,"Future schema fabricated power or accepted unusable fresh feed");be.load(valid);h.assertTrue(be.isFacilityReady(),"Reloaded source facility invalid");var field=MachineCokerBlockEntity.class.getDeclaredField("chunks");field.setAccessible(true);var actual=field.get(be);var far=new BlockPos(22440192,200,-22440192);h.assertTrue(!h.getLevel().hasChunkAt(far),"No-force probe unexpectedly loaded");try{var chunks=new ArrayList<BlockPos>((java.util.List<BlockPos>)actual);chunks.add(far);field.set(be,java.util.List.copyOf(chunks));h.assertTrue(be.getDemand(ModFluids.SLOP.getSource(),0)==0&&!be.isValidFluidPart(part)&&!h.getLevel().hasChunkAt(far),"Coker forced unloaded terrain or accepted a missing facility");}finally{field.set(be,actual);}h.succeed();
    }
    @GameTest(template="coker_facility",batch="coker")
    public static void actualBreakDropsInventoryOnceAndExclusivePortableStatePreservesOnlyPaidHeatWorkAndFluids(GameTestHelper h){
        var be=build(h,new BlockPos(12,2,12));be.setSelectedFluid(ModFluids.SLOP.getSource());feed(h,be,1000);heatSource(h,be);tick(be);int paid=be.getProgress(),heat=be.getHeat();be.getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,3));var bounds=new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(5);var previous=new HashSet<java.util.UUID>();for(var entity:h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds))previous.add(entity.getUUID());h.getLevel().destroyBlock(be.getBlockPos(),true);var own=h.getLevel().getEntitiesOfClass(ItemEntity.class,bounds).stream().filter(entity->!previous.contains(entity.getUUID())).toList();int machines=0,dirt=0;net.minecraft.nbt.CompoundTag state=null;
        for(var entity:own){var item=entity.getItem();if(item.is(ModBlocks.COKER.get().asItem())){machines+=item.getCount();state=item.getTagElement("BlockEntityTag");}if(item.is(Items.DIRT))dirt+=item.getCount();}
        h.assertTrue(machines==1&&dirt==3&&state!=null&&!state.contains("inventory")&&state.getInt("heat")==heat&&state.getInt("progress")==paid&&state.getInt("tank0_amount")==1000&&state.getLong("energy")==0&&state.getLong("lastEpoch")==Long.MIN_VALUE,"Actual machine break duplicated/lost exclusive portable heat/fluid/work or separately dropped inventory: machines="+machines+" dirt="+dirt);var restored=build(h,new BlockPos(28,2,12));restored.load(state.copy());h.assertTrue(restored.getHeat()==heat&&restored.getProgress()==paid&&restored.getInventory().getStackInSlot(1).isEmpty(),"Portable reload duplicated output or discarded paid thermal work");for(var entity:own)entity.discard();h.succeed();
    }
    @GameTest(template="coker_facility",batch="coker_trait_tuning",timeoutTicks=100)
    public static void bothFuelTraitsAreImmutableBatchSnapshotsAndRetuningCannotKeepBlockedOrSavedPaidWork(GameTestHelper h){
        var type=ModFluids.NAPHTHA.getSource();var oldFlammable=FluidType.getTrait(type,FT_Flammable.class);var oldCombustible=FluidType.getTrait(type,FT_Combustible.class);h.assertTrue(oldFlammable!=null&&oldCombustible!=null,"Source NAPHTHA lacks its expected fuel traits");
        FluidType.addTrait(type,new FT_Flammable(820000));FluidType.addTrait(type,new FT_Combustible(FT_Combustible.FuelGrade.MEDIUM,0));
        try{var be=build(h,new BlockPos(12,2,12));be.setSelectedFluid(type);feed(h,be,1000);heatSource(h,be);var original=CokerRecipes.resolve(type);h.assertTrue(original!=null&&original.inputAmount()==1000&&CokerRecipes.resolve(type)==original,"Unchanged source traits rebuilt a mutable batch snapshot");var copy=build(h,new BlockPos(28,2,12));
            h.runAfterDelay(5,()->{try{h.assertTrue(be.getProgress()>0&&be.getProgress()<20000,"Genuine heat source did not earn partial paid work");var saved=be.saveWithoutMetadata();be.getInventory().setStackInSlot(1,new ItemStack(Items.DIRT,64));FluidType.addTrait(type,new FT_Combustible(FT_Combustible.FuelGrade.MEDIUM,1));var changed=CokerRecipes.resolve(type);h.assertTrue(changed!=null&&changed!=original&&changed.inputAmount()==original.inputAmount()&&changed.sourceEnergyPerBucket()==original.sourceEnergyPerBucket()&&original.sourceFlammable()==820000&&original.sourceCombustible()==0&&changed.sourceCombustible()==1,"Retuning a non-maximal source trait mutated old snapshots or ignored unchanged rounded quantities");copy.load(saved);h.assertTrue(copy.getProgress()==0&&copy.getHeat()==saved.getInt("heat")&&copy.getAllTanks()[0].getFill()==1000,"Reload reused old-trait paid work or erased retained resources");copy.setRecoveryPaused(true);
                h.runAfterDelay(2,()->{try{h.assertTrue(be.getProgress()==0&&be.getLastHeatConsumed()==0&&be.getAllTanks()[0].getFill()==1000,"Blocked live machine retained stale paid work after dynamic heat tuning");}finally{FluidType.addTrait(type,oldFlammable);FluidType.addTrait(type,oldCombustible);}h.succeed();});
            }catch(RuntimeException|Error failure){FluidType.addTrait(type,oldFlammable);FluidType.addTrait(type,oldCombustible);throw failure;}});
        }catch(RuntimeException|Error failure){FluidType.addTrait(type,oldFlammable);FluidType.addTrait(type,oldCombustible);throw failure;}
    }
}
