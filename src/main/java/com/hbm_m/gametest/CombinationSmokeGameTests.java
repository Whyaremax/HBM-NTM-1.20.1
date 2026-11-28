package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Natural world-tick smoke production, not direct additions to the output tank. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CombinationSmokeGameTests {
    private static final BlockPos CORE=new BlockPos(10,2,10),OVEN=CORE.east(5);
    private static ItemStack limestone(){return new ItemStack(ModItems.getPowders(ModPowders.LIMESTONE).get(),64);}
    private static MachineCombinationOvenBlockEntity setup(GameTestHelper h){
        h.setBlock(OVEN.below(),ModBlocks.HEATEX.get());var heat=(HeatExBlockEntity)h.getBlockEntity(OVEN.below());
        var fluids=heat.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(),1000),IFluidHandler.FluidAction.EXECUTE)==1000,"Finite primary-loop coolant refused");
        HeatExBlockEntity.tick(h.getLevel(),heat.getBlockPos(),heat.getBlockState(),heat);
        h.assertTrue(heat.getHeatStored()==300000,"Hot coolant did not pay exact thermal source");
        h.setBlock(OVEN,ModBlocks.COMBINATION_OVEN.get());var oven=(MachineCombinationOvenBlockEntity)h.getBlockEntity(OVEN);oven.getInventory().setStackInSlot(0,limestone());return oven;
    }
    private static int count(MachineAshpitBlockEntity ash,net.minecraft.world.item.Item item){int total=0;for(int i=0;i<5;i++)if(ash.getInventory().getStackInSlot(i).is(item))total+=ash.getInventory().getStackInSlot(i).getCount();return total;}

    @GameTest(template="chimney_facility",batch="combination_smoke",timeoutTicks=160)
    public static void realPaidPyrolysisAndPhysicalNativePortFinishHistoricalResiduesWithoutFreeSmoke(GameTestHelper h){
        var ash=ChimneyAshpitGameTests.ashpit(h,CORE.below());var stack=ChimneyAshpitGameTests.chimney(h,CORE);
        // Explicit historical invoice; only the following60mB is produced by this oven.
        h.assertTrue(stack.acceptSmoke(ModFluids.SMOKE.getSource(),0,7950,false)==7950,"Historical capture refused");
        for(int distance=2;distance<=3;distance++){
            var at=CORE.east(distance);h.setBlock(at,ModBlocks.FLUID_DUCT.get());((FluidDuctBlockEntity)h.getBlockEntity(at)).setFluidType(ModFluids.SMOKE.getSource());
        }
        var oven=setup(h);
        h.onEachTick(()->{
            if(oven.getGeneratedSmoke()<60)return;
            oven.getInventory().setStackInSlot(0,ItemStack.EMPTY);
            if(ash.getCapturedSmoke()<8010)return; // Native network may settle after this test callback.
            h.assertTrue(oven.getGeneratedSmoke()==60&&oven.getSmokeWorkTicks()==0&&oven.getExtractedSmoke()==60&&oven.getVentedSmoke()==0&&oven.getSmokeTank().isEmpty(),"One hundred paid world epochs did not conserve exactly60mB through the actual adjacent port");
            h.assertTrue(stack.getCapturedSmoke()==8010&&ash.getCapturedSmoke()==8010&&ash.getFlyRemainder()==10&&ash.getSootRemainder()==10&&count(ash,ModItems.FLY_ASH_POWDER.get())==4&&count(ash,ModItems.SOOT_POWDER.get())==1,"Actual paid smoke failed exact source capture coproducts");h.succeed();
        });
    }

    @GameTest(template="chimney_facility",batch="combination_smoke",timeoutTicks=100)
    public static void nineteenthPaidEpochSurvivesFreshInstanceReloadAndIdleTicksCannotFinishIt(GameTestHelper h){
        var original=setup(h);var current=new MachineCombinationOvenBlockEntity[]{original};var phase=new int[]{0};var pausedAt=new long[]{0};
        h.onEachTick(()->{
            var oven=current[0];
            if(phase[0]==0&&oven.getSmokeWorkTicks()==19){
                oven.getInventory().setStackInSlot(0,ItemStack.EMPTY);var saved=oven.saveWithoutMetadata();var old=oven.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
                h.setBlock(OVEN,Blocks.AIR);h.setBlock(OVEN,ModBlocks.COMBINATION_OVEN.get());current[0]=(MachineCombinationOvenBlockEntity)h.getBlockEntity(OVEN);current[0].load(saved);
                h.assertTrue(current[0].getSmokeWorkTicks()==19&&current[0].getGeneratedSmoke()==0&&old.drain(50,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"Fresh reload lost paid interval or revived old fluid view");pausedAt[0]=h.getLevel().getGameTime();phase[0]=1;
            }else if(phase[0]==1&&h.getLevel().getGameTime()-pausedAt[0]>=5){
                h.assertTrue(oven.getSmokeWorkTicks()==19&&oven.getGeneratedSmoke()==0,"Idle oven manufactured its final paid smoke epoch");oven.getInventory().setStackInSlot(0,limestone());phase[0]=2;
            }else if(phase[0]==2&&oven.getGeneratedSmoke()>0){
                oven.getInventory().setStackInSlot(0,ItemStack.EMPTY);h.assertTrue(oven.getGeneratedSmoke()==12&&oven.getSmokeWorkTicks()==0&&oven.getSmokeTank().getFill()==12,"Resumed twentieth paid epoch lost or duplicated source smoke");
                var port=oven.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var before=oven.saveWithoutMetadata();
                h.assertTrue(port.fill(new FluidStack(ModFluids.SMOKE.getSource(),1),IFluidHandler.FluidAction.EXECUTE)==0&&port.drain(new FluidStack(ModFluids.SMOKE.getSource(),12),IFluidHandler.FluidAction.SIMULATE).getAmount()==12&&before.equals(oven.saveWithoutMetadata()),"Smoke input or simulation manufactured/mutated paid source");
                h.assertTrue(port.drain(new FluidStack(ModFluids.SMOKE.getSource(),12),IFluidHandler.FluidAction.EXECUTE).getAmount()==12&&oven.getExtractedSmoke()==12,"Actual smoke recovery did not consume exact ledger");h.succeed();
            }
        });
    }

    @GameTest(template="chimney_facility",batch="combination_smoke")
    public static void futureUnbalancedAndOverflowingSmokeStateCannotCrashOrManufactureNewResources(GameTestHelper h){
        var oven=setup(h);
        // Earn the real current recipe fingerprint and paid state through the
        // actual heat source, rather than guessing a matching saved string.
        MachineCombinationOvenBlockEntity.tick(h.getLevel(),oven.getBlockPos(),oven.getBlockState(),oven);
        var base=oven.saveWithoutMetadata();h.assertTrue(!base.getString("paidFingerprint").isEmpty()&&oven.getProgress()>0,"Actual recipe did not establish paid thermal work/fingerprint");
        for(int mode=0;mode<2;mode++){
            var saved=base.copy();var smoke=new CompoundTag();smoke.putInt("version",mode==0?99:1);smoke.putInt("buffered",0);smoke.putInt("workTicks",19);smoke.putLong("generated",mode==1?1:Long.MAX_VALUE);smoke.putLong("extracted",0);smoke.putLong("vented",mode==1?0:Long.MAX_VALUE);smoke.putLong("lastEpoch",Long.MIN_VALUE);saved.put("comboSmoke",smoke);oven.load(saved);
            MachineCombinationOvenBlockEntity.tick(h.getLevel(),oven.getBlockPos(),oven.getBlockState(),oven);
            h.assertTrue(!oven.isSmokeStateValid()&&oven.getSmokeTank().isEmpty()&&oven.getGeneratedSmoke()==0&&oven.saveWithoutMetadata().getCompound("comboSmoke").equals(smoke),"Invalid/future/overflowed smoke snapshot became fresh resources or was silently reset");
        }
        // MAX generated==MAX extracted is valid and balanced on disk. Only
        // the next genuine20th paid epoch overflows the generated counter.
        // Near-complete work makes committing before validation observable as
        // a free calcium/CO2 batch, not merely an incorrect diagnostic flag.
        var saved=base.copy();var balanced=new CompoundTag();balanced.putInt("version",1);balanced.putInt("buffered",0);balanced.putInt("workTicks",19);balanced.putLong("generated",Long.MAX_VALUE);balanced.putLong("extracted",Long.MAX_VALUE);balanced.putLong("vented",0);balanced.putLong("lastEpoch",Long.MIN_VALUE);saved.put("comboSmoke",balanced);saved.putInt("progress",oven.getCurrentRecipe().getDuration()-1);oven.load(saved);
        int heat=oven.getHeat(),progress=oven.getProgress(),input=oven.getInventory().getStackInSlot(0).getCount();h.assertTrue(oven.isSmokeStateValid()&&progress==19999,"Balanced overflow boundary was rejected before its actual next paid epoch");
        CombinationThermalTestDriver.after(h,2,()->{
            h.assertTrue(!oven.isSmokeStateValid()&&!oven.isActive()&&oven.getInventory().getStackInSlot(0).getCount()==input&&oven.getInventory().getStackInSlot(1).isEmpty()&&oven.getTank().isEmpty()&&oven.getSmokeTank().isEmpty()&&oven.getProgress()==progress&&oven.getLastHeatConsumed()==0&&oven.getHeat()>=heat&&oven.saveWithoutMetadata().getCompound("comboSmoke").equals(balanced),"Overflowed paid-smoke epoch committed a product, fluid, progress or heat debit before quarantining the entire reaction");h.succeed();
        });
    }
}
