package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFractionTowerBlock;
import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.FractionRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual fractionator accounting, stack transport and restart/lifecycle regressions. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FractionTowerGameTests {
    private static final BlockPos POS=new BlockPos(3,1,3);
    private static MachineFractionTowerBlockEntity place(GameTestHelper h){h.setBlock(POS,ModBlocks.FRACTION_TOWER.get());return (MachineFractionTowerBlockEntity)h.getBlockEntity(POS);}
    private static void tick(MachineFractionTowerBlockEntity be){MachineFractionTowerBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static void run(MachineFractionTowerBlockEntity be,int count){for(int i=0;i<count;i++)tick(be);}
    @GameTest(template="empty",batch="fraction_tower") public static void allNineteenLegacyFractionsConsumeExactlyOnePassiveBatch(GameTestHelper h){
        var be=place(h);h.assertTrue(FractionRecipes.all().size()==19,"Legacy fraction table is incomplete");
        for(var recipe:FractionRecipes.all()){
            h.assertTrue(recipe.leftAmount()+recipe.rightAmount()==100&&be.setSelectedFluid(recipe.input()),"Missing/invalid legacy fraction row");
            var port=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(port.fill(new FluidStack(recipe.input(),100),FluidAction.EXECUTE)==100,"Fractionator rejected selected feed");
            run(be,9);h.assertTrue(be.getInputTanks()[0].getFill()==100&&be.getOutputTanks()[0].isEmpty()&&be.getOutputTanks()[1].isEmpty(),"Fractionation finished before ten ticks");
            run(be,1);h.assertTrue(be.getInputTanks()[0].isEmpty()&&be.getOutputTanks()[0].getStoredFluid()==recipe.left()&&be.getOutputTanks()[0].getFill()==recipe.leftAmount()
                &&be.getOutputTanks()[1].getStoredFluid()==recipe.right()&&be.getOutputTanks()[1].getFill()==recipe.rightAmount()&&be.getEnergyStored()==0,"Legacy fraction coproducts or zero-energy contract changed");
            h.assertTrue(port.drain(new FluidStack(recipe.left(),4000),FluidAction.EXECUTE).getAmount()==recipe.leftAmount()&&port.drain(new FluidStack(recipe.right(),4000),FluidAction.EXECUTE).getAmount()==recipe.rightAmount(),"Cannot automate both fraction coproducts");
        }h.succeed();
    }
    @GameTest(template="empty",batch="fraction_tower") public static void eitherBlockedOutputPreventsAnyPartialFractionation(GameTestHelper h){
        var be=place(h);be.setSelectedFluid(ModFluids.LIGHTOIL.getSource());be.getInputTanks()[0].fillMb(ModFluids.LIGHTOIL.getSource(),100);
        be.getOutputTanks()[0].fillMb(ModFluids.DIESEL.getSource(),4000);run(be,20);
        h.assertTrue(be.getInputTanks()[0].getFill()==100&&be.getOutputTanks()[1].isEmpty()&&be.getProgress()==0,"Full first output consumed feed or generated only the second coproduct");
        be.getOutputTanks()[0].drainMb(40);be.getOutputTanks()[1].fillMb(ModFluids.KEROSENE.getSource(),3941);run(be,20);
        h.assertTrue(be.getInputTanks()[0].getFill()==100&&be.getOutputTanks()[0].getFill()==3960&&be.getOutputTanks()[1].getFill()==3941,"Full second output created a partial first coproduct");
        be.getOutputTanks()[1].drainMb(1);run(be,10);
        h.assertTrue(be.getInputTanks()[0].isEmpty()&&be.getOutputTanks()[0].getFill()==4000&&be.getOutputTanks()[1].getFill()==4000,"Unblocked complete batch lost either fraction");h.succeed();
    }
    @GameTest(template="empty",batch="fraction_tower") public static void workingPhaseAndExplicitRecoverySurviveSaveWithoutReplay(GameTestHelper h){
        var be=place(h);be.setSelectedFluid(ModFluids.LIGHTOIL.getSource());be.getInputTanks()[0].fillMb(ModFluids.LIGHTOIL.getSource(),100);run(be,5);
        var restored=new MachineFractionTowerBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(be.saveWithFullMetadata());
        h.assertTrue(restored.getProgress()==5&&restored.getSelectedFluid()==ModFluids.LIGHTOIL.getSource(),"Saved fraction phase/feed identity was lost");run(restored,5);
        h.assertTrue(restored.getInputTanks()[0].isEmpty()&&restored.getOutputTanks()[0].getFill()==40&&restored.getOutputTanks()[1].getFill()==60,"Restart did not finish exactly the remaining half-cycle");run(restored,20);
        h.assertTrue(restored.getOutputTanks()[0].getFill()==40&&restored.getOutputTanks()[1].getFill()==60,"Restarted tower repeats a batch without feed");
        be.setRecoveryPaused(true);var paused=new MachineFractionTowerBlockEntity(be.getBlockPos(),be.getBlockState());paused.setLevel(h.getLevel());paused.load(be.saveWithFullMetadata());run(paused,10);
        h.assertTrue(paused.isRecoveryPaused()&&paused.getProgress()==5&&paused.getInputTanks()[0].getFill()==100,"Recovery pause was not persisted");h.succeed();
    }
    @GameTest(template="empty",batch="fraction_tower") public static void fourPortsHaveStrictFeedsRecoveryAndGenerationGuardedForgeHandlers(GameTestHelper h){
        var be=place(h);be.setSelectedFluid(ModFluids.LIGHTOIL.getSource());
        h.assertTrue(!be.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Passive fraction tower advertises an invented energy buffer");
        for(var dir:Direction.Plane.HORIZONTAL){var part=h.getLevel().getBlockEntity(be.getBlockPos().relative(dir));h.assertTrue(part!=null&&part.getCapability(ForgeCapabilities.FLUID_HANDLER,dir).isPresent(),"Missing original cardinal fluid port");}
        var optional=be.getCapability(ForgeCapabilities.FLUID_HANDLER);var port=optional.orElseThrow(AssertionError::new);var feed=new FluidStack(ModFluids.LIGHTOIL.getSource(),500);
        h.assertTrue(port.fill(feed,FluidAction.SIMULATE)==500&&be.getInputTanks()[0].isEmpty(),"Simulated fluid fill mutated tank");
        h.assertTrue(port.fill(feed,FluidAction.EXECUTE)==500&&port.drain(500,FluidAction.EXECUTE).isEmpty(),"Automation drained protected active feed");
        h.assertTrue(port.fill(new FluidStack(Fluids.WATER,100),FluidAction.EXECUTE)==0&&be.getDemand(Fluids.WATER,0)==0&&be.transferFluid(Fluids.WATER,0,100)==100&&be.transferFluid(ModFluids.LIGHTOIL.getSource(),1,100)==100,"Wrong fluid or pressure entered tower");
        h.assertTrue(!be.setSelectedFluid(ModFluids.NAPHTHA.getSource())&&be.getInputTanks()[0].getFill()==500,"Retarget voided retained feed");
        be.invalidateCaps();h.assertTrue(!optional.isPresent(),"Invalidated tower retained live optional");be.reviveCaps();
        h.assertTrue(port.fill(feed,FluidAction.EXECUTE)==0,"Stale raw handler became live after capability revival");
        h.assertTrue(be.setRecoveryPaused(true)&&be.getFluidAvailable(ModFluids.LIGHTOIL.getSource(),0)==500,"Native recovery does not expose retained feed");
        var fresh=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(fresh.drain(500,FluidAction.EXECUTE).getAmount()==500&&be.setSelectedFluid(ModFluids.NAPHTHA.getSource()),"Explicit paused recovery cannot drain and retarget safely");h.succeed();
    }
    @GameTest(template="empty",batch="fraction_tower") public static void stackedSegmentsMoveFeedUpProductsDownAndAddRealThroughput(GameTestHelper h){
        var bottom=place(h);h.setBlock(POS.above(3),ModBlocks.FRACTION_TOWER.get());var top=(MachineFractionTowerBlockEntity)h.getBlockEntity(POS.above(3));
        h.assertTrue(bottom.setSelectedFluid(ModFluids.LIGHTOIL.getSource())&&!top.isBottomSegment()&&!top.setSelectedFluid(ModFluids.NAPHTHA.getSource()),"Upper segment can override the bottom configuration");
        bottom.getInputTanks()[0].fillMb(ModFluids.LIGHTOIL.getSource(),4000);top.getInputTanks()[0].fillMb(ModFluids.LIGHTOIL.getSource(),4000);
        for(int i=0;i<10;i++){tick(bottom);tick(top);}
        h.assertTrue(bottom.getInputTanks()[0].getFill()+top.getInputTanks()[0].getFill()==7800&&bottom.getOutputTanks()[0].getFill()+top.getOutputTanks()[0].getFill()==80&&bottom.getOutputTanks()[1].getFill()+top.getOutputTanks()[1].getFill()==120,"Stacked fractionator lost mass or failed to add per-segment throughput");
        int topProducts=top.getOutputTanks()[0].getFill()+top.getOutputTanks()[1].getFill();tick(bottom);
        h.assertTrue(topProducts>0&&top.getOutputTanks()[0].isEmpty()&&top.getOutputTanks()[1].isEmpty(),"Stack did not pull completed fractions down");
        h.assertTrue(bottom.setRecoveryPaused(true)&&top.isRecoveryPaused(),"Recovery did not pause the complete stack");
        h.assertTrue(!bottom.setSelectedFluid(ModFluids.HEAVYOIL.getSource()),"Nonempty stack was retyped and its material discarded");h.succeed();
    }
    @GameTest(template="empty",batch="fraction_tower") public static void incompatibleExistingUpperSegmentNeverGetsRelabeledOrVoided(GameTestHelper h){
        var bottom=place(h);bottom.setSelectedFluid(ModFluids.LIGHTOIL.getSource());h.setBlock(POS.above(3),ModBlocks.FRACTION_TOWER.get());var top=(MachineFractionTowerBlockEntity)h.getBlockEntity(POS.above(3));
        top.getInputTanks()[0].fillMb(ModFluids.HEAVYOIL.getSource(),100);bottom.getInputTanks()[0].fillMb(ModFluids.LIGHTOIL.getSource(),100);
        tick(bottom);h.assertTrue(top.getInputTanks()[0].getFill()==100&&top.getInputTanks()[0].getStoredFluid()==ModFluids.HEAVYOIL.getSource()&&bottom.getInputTanks()[0].getFill()==100,"Appending an incompatible segment silently relabeled or moved feed");h.succeed();
    }
    @GameTest(template="empty",batch="fraction_tower",timeoutTicks=100) public static void actualServerTicksProcessFiniteFeedExactlyOnce(GameTestHelper h){
        var be=place(h);be.setSelectedFluid(ModFluids.LIGHTOIL.getSource());be.getInputTanks()[0].fillMb(ModFluids.LIGHTOIL.getSource(),300);
        h.runAfterDelay(45,()->{h.assertTrue(be.getInputTanks()[0].isEmpty()&&be.getOutputTanks()[0].getFill()==120&&be.getOutputTanks()[1].getFill()==180&&be.getProgress()==0,"Actual server ticks failed passive finite-feed processing or duplicated a batch");h.succeed();});
    }
    @GameTest(template="empty",batch="fraction_tower") public static void placementChecksObstructionsAndUnloadedNeighborsNeverForceChunks(GameTestHelper h){
        h.setBlock(POS.west(),Blocks.STONE);var state=ModBlocks.FRACTION_TOWER.get().defaultBlockState().setValue(MachineFractionTowerBlock.FACING,Direction.NORTH);
        h.assertTrue(!state.canSurvive(h.getLevel(),h.absolutePos(POS)),"Fraction tower placement would overwrite unrelated solid blocks");
        var far=new BlockPos(26_000_000,200,-26_000_000);h.assertTrue(!h.getLevel().hasChunkAt(far),"No-force fixture is unexpectedly loaded");
        var detached=new MachineFractionTowerBlockEntity(far,state);detached.setLevel(h.getLevel());tick(detached);
        h.assertTrue(!h.getLevel().hasChunkAt(far),"Fraction tower neighbor discovery forced an absent chunk");h.succeed();
    }
}
