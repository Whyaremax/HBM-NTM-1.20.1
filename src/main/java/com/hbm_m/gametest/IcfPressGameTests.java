package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineIcfPressBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.IcfPelletItem;
import com.hbm_m.recipe.IcfFuel;
import com.hbm_m.recipe.IcfPressRecipes;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfPressGameTests {
    private static final BlockPos POS=new BlockPos(3,1,3);
    private static MachineIcfPressBlockEntity place(GameTestHelper h){
        h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.MACHINE_ICF_PRESS.get());
        return (MachineIcfPressBlockEntity)h.getBlockEntity(POS);
    }
    private static void tick(GameTestHelper h,MachineIcfPressBlockEntity be){MachineIcfPressBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void dt(GameTestHelper h,MachineIcfPressBlockEntity be,int count){
        var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.DEUTERIUM.getSource(),1000*count),FluidAction.EXECUTE)==1000*count
            &&fluids.fill(new FluidStack(ModFluids.TRITIUM.getSource(),1000*count),FluidAction.EXECUTE)==1000*count,"Real press rejected finite D/T");
        be.getInventory().setStackInSlot(0,new ItemStack(ModItems.ICF_PELLET_EMPTY.get(),count));
    }
    @GameTest(template="pwr_vessel",batch="icf_press")
    public static void everySourcePairHasIndependentStrictVersionedStateAndBoundedActualReaction(GameTestHelper h){
        var plain=new ItemStack(ModItems.ICF_PELLET.get());var before=plain.save(new CompoundTag());
        h.assertTrue(IcfPelletItem.read(plain).orElseThrow().primary()==IcfFuel.DEUTERIUM
            &&IcfPelletItem.read(plain).orElseThrow().secondary()==IcfFuel.TRITIUM&&before.equals(plain.save(new CompoundTag())),"Plain published pellet lost its nonmutating legacy D/T meaning");
        var ids=new HashSet<>();
        for(var recipe:IcfPressRecipes.all()){
            h.assertTrue(ids.add(recipe.id()),"Duplicate source ordered ICF pair");
            var pellet=recipe.output();var original=pellet.save(new CompoundTag());var copied=ItemStack.of(original.copy());
            var state=IcfPelletItem.read(copied).orElseThrow();
            h.assertTrue(state.primary()==recipe.primary()&&state.secondary()==recipe.secondary()&&state.muon()==recipe.muon(),"Serialized ICF state lost source composition");
            long maximum=IcfPelletItem.maxDepletion(copied);copied.getOrCreateTag().putLong("depletion",maximum-1);
            long heat=IcfPelletItem.react(copied,Long.MAX_VALUE);
            h.assertTrue(heat==(long)IcfPelletItem.reactivity(state)&&IcfPelletItem.getDepletion(copied)==maximum
                &&IcfPelletItem.react(copied,1)==0&&pellet.save(new CompoundTag()).equals(original),"Final paid laser overflowed yield, repeated heat, or aliased another pellet");
        }
        h.assertTrue(ids.size()==312,"Source 13×12×2 ordered recipes incomplete");
        var valid=IcfPelletItem.create(IcfFuel.HYDROGEN,IcfFuel.CALCIUM,false);
        for(int corruption=0;corruption<7;corruption++){
            var bad=valid.copy();var tag=bad.getOrCreateTag();switch(corruption){
                case 0->tag.putInt(IcfPelletItem.VERSION_KEY,2);case 1->tag.putString("fuel1","unknown");
                case 2->tag.putString("fuel2","hydrogen");case 3->tag.putLong("depletion",-1);
                case 4->tag.putDouble("depletion",Double.NaN);case 5->tag.putByte("muon",(byte)2);
                case 6->tag.putInt("unexpectedPhysics",1);
            }
            var snapshot=bad.save(new CompoundTag());h.assertTrue(!IcfPelletItem.valid(bad)&&IcfPelletItem.react(bad,1)==0
                &&snapshot.equals(bad.save(new CompoundTag())),"Corrupt/future ICF state was used or silently rewritten: "+corruption);
        }
        h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="icf_press")
    public static void realPassivePressCommitsOnlyWholeDistinctFuelBatchesAndNeverInventsPower(GameTestHelper h){
        var be=place(h);dt(h,be,2);be.getInventory().setStackInSlot(1,new ItemStack(Items.STONE));tick(h,be);
        h.assertTrue(be.getTanks()[0].getFill()==2000&&be.getTanks()[1].getFill()==2000&&be.getInventory().getStackInSlot(0).getCount()==2,"Blocked output spent source fuel");
        be.getInventory().setStackInSlot(1,ItemStack.EMPTY);tick(h,be);var state=IcfPelletItem.read(be.getInventory().getStackInSlot(1)).orElseThrow();
        h.assertTrue(state.primary()==IcfFuel.DEUTERIUM&&state.secondary()==IcfFuel.TRITIUM&&!state.muon()
            &&be.getTanks()[0].getFill()==1000&&be.getTanks()[1].getFill()==1000&&be.getInventory().getStackInSlot(0).getCount()==1
            &&be.getEnergyStored()==0&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Passive source press changed batch or fabricated FE");
        be.getInventory().setStackInSlot(1,ItemStack.EMPTY);be.getTanks()[1].drainMb(1);tick(h,be);
        h.assertTrue(be.getInventory().getStackInSlot(1).isEmpty()&&be.getTanks()[0].getFill()==1000&&be.getTanks()[1].getFill()==999,"Sub-1000 fluid consumed a partial pellet");
        be=place(h);h.assertTrue(be.setSelectedFluid(1,ModFluids.DEUTERIUM.getSource()),"Empty source tank could not select D");
        be.getTanks()[0].fillNativeMb(ModFluids.DEUTERIUM.getSource(),0,1000);
        be.getTanks()[1].fillNativeMb(ModFluids.DEUTERIUM.getSource(),0,1000);
        be.getInventory().setStackInSlot(0,new ItemStack(ModItems.ICF_PELLET_EMPTY.get()));tick(h,be);
        h.assertTrue(be.getInventory().getStackInSlot(1).isEmpty()&&be.getTanks()[0].getFill()+be.getTanks()[1].getFill()==2000,"Equal fuel components produced a pellet");
        h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="icf_press")
    public static void sixteenMuonCreditsReturnRealContainersSurviveReloadAndNeverDuplicate(GameTestHelper h){
        var be=place(h);dt(h,be,16);be.getInventory().setStackInSlot(2,new ItemStack(ModItems.PARTICLE_MUON.get(),2));
        be.getInventory().setStackInSlot(3,new ItemStack(Items.STONE));tick(h,be);
        h.assertTrue(be.getMuon()==0&&be.getInventory().getStackInSlot(2).getCount()==2,"Blocked muon return consumed the actual particle");
        // A non-muon pellet can still be pressed while catalyst loading is blocked, as in the source.
        be.getInventory().setStackInSlot(1,ItemStack.EMPTY);be.getInventory().setStackInSlot(3,ItemStack.EMPTY);
        var refill=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(refill.fill(new FluidStack(ModFluids.DEUTERIUM.getSource(),1000),FluidAction.EXECUTE)==1000
            &&refill.fill(new FluidStack(ModFluids.TRITIUM.getSource(),1000),FluidAction.EXECUTE)==1000,"Could not replace the ordinary un-catalyzed pellet's fuel");
        be.getInventory().setStackInSlot(0,new ItemStack(ModItems.ICF_PELLET_EMPTY.get(),16));
        for(int i=0;i<16;i++){
            tick(h,be);h.assertTrue(IcfPelletItem.read(be.getInventory().getStackInSlot(1)).orElseThrow().muon(),"Actual muon credit failed on pellet "+i);
            be.getInventory().setStackInSlot(1,ItemStack.EMPTY);
            if(i==7){var saved=be.saveWithoutMetadata();be.load(saved);h.assertTrue(be.getMuon()==8,"Persisted muon credit changed");}
        }
        h.assertTrue(be.getMuon()==0&&be.getInventory().getStackInSlot(2).getCount()==1
            &&be.getInventory().getStackInSlot(3).is(ModItems.PARTICLE_EMPTY.get())&&be.getInventory().getStackInSlot(3).getCount()==1
            &&be.getTanks()[0].isEmpty()&&be.getTanks()[1].isEmpty(),"Sixteen source credits/container/mass accounting changed");
        tick(h,be);h.assertTrue(be.getMuon()==16&&be.getInventory().getStackInSlot(2).isEmpty()
            &&be.getInventory().getStackInSlot(3).getCount()==2,"Exhausted credit did not reload exactly one real catalyst/container");
        h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="icf_press")
    public static void realOneIngotSolidFeedsExcludeCoalNuggetsBlocksAndPreferAvailableGas(GameTestHelper h){
        for(var fuel:new IcfFuel[]{IcfFuel.LITHIUM,IcfFuel.BERYLLIUM,IcfFuel.BORON,IcfFuel.CARBON,IcfFuel.SODIUM,IcfFuel.CALCIUM}){
            ItemStack source=java.util.Arrays.stream(IcfPressRecipes.solidInputs(fuel).getItems()).filter(s->IcfPressRecipes.fuelForSolid(s)==fuel).findFirst().orElseThrow(()->new AssertionError("No genuine full-unit solid for "+fuel));
            var be=place(h);be.getInventory().setStackInSlot(0,new ItemStack(ModItems.ICF_PELLET_EMPTY.get()));be.getInventory().setStackInSlot(4,source.copyWithCount(2));
            be.transferFluid(ModFluids.TRITIUM.getSource(),0,1000);tick(h,be);
            h.assertTrue(IcfPelletItem.read(be.getInventory().getStackInSlot(1)).orElseThrow().primary()==fuel
                &&be.getInventory().getStackInSlot(4).getCount()==1,"Solid source did not consume exactly one full unit: "+fuel);
        }
        h.assertTrue(IcfPressRecipes.fuelForSolid(new ItemStack(Items.COAL))==null
            &&IcfPressRecipes.fuelForSolid(new ItemStack(Items.COAL_BLOCK))==null,"Generic carbon/coal was laundered into MAT_GRAPHITE");
        var be=place(h);dt(h,be,1);var graphite=java.util.Arrays.stream(IcfPressRecipes.solidInputs(IcfFuel.CARBON).getItems()).filter(s->IcfPressRecipes.fuelForSolid(s)==IcfFuel.CARBON).findFirst().orElseThrow();
        be.getInventory().setStackInSlot(4,graphite.copy());tick(h,be);
        h.assertTrue(IcfPelletItem.read(be.getInventory().getStackInSlot(1)).orElseThrow().primary()==IcfFuel.DEUTERIUM
            &&ItemStack.matches(be.getInventory().getStackInSlot(4),graphite),"Press ignored source fluid priority or consumed unused solid");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="icf_press")
    public static void recoverySimulationPressureAndCapabilityGenerationsCannotLaunderOrReplayStocks(GameTestHelper h){
        var be=place(h);var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER,Direction.UP).orElseThrow(AssertionError::new);var before=be.saveWithoutMetadata();
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.DEUTERIUM.getSource(),1000),FluidAction.SIMULATE)==1000
            &&before.equals(be.saveWithoutMetadata()),"SIMULATE changed typing/state");dt(h,be,1);
        h.assertTrue(be.transferFluid(ModFluids.DEUTERIUM.getSource(),1,1000)==1000&&!be.setSelectedFluid(0,ModFluids.HYDROGEN.getSource())
            &&fluid.drain(1000,FluidAction.EXECUTE).isEmpty()&&items.extractItem(0,1,false).isEmpty(),"Pressure/retarget/normal extraction bypassed retention");
        h.assertTrue(be.setRecoveryPaused(true)&&fluid.drain(1000,FluidAction.EXECUTE).getAmount()==1000
            &&items.extractItem(0,1,false).is(ModItems.ICF_PELLET_EMPTY.get()),"Recovery could not return actual input stocks");
        be.invalidateCaps();be.reviveCaps();h.assertTrue(fluid.fill(new FluidStack(ModFluids.DEUTERIUM.getSource(),1000),FluidAction.EXECUTE)==0
            &&items.extractItem(0,64,false).isEmpty(),"Old capability revived after invalidation");
        var unknown=be.saveWithoutMetadata();unknown.putInt("icfPressVersion",2);unknown.putLong("energy",Long.MAX_VALUE);unknown.putLong("capacity",Long.MAX_VALUE);
        be.load(unknown);h.assertTrue(be.isRecoveryPaused()&&!be.setRecoveryPaused(false)&&be.getEnergyStored()==0&&!be.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Future passive machine state became active FE storage");h.succeed();
    }
}
