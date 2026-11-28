package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.WatzComponentBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real asynchronous skylight updates, never an emitted/fullbright renderer workaround. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class WatzLightingGameTests {
    private WatzLightingGameTests(){}

    @GameTest(template="solar_facility",batch="watz_lighting",timeoutTicks=200)
    public static void formedCellsPassActualSkylightAndDismantledMaterialsBecomeOpaqueAgain(GameTestHelper h){
        var level=h.getLevel();var core=h.absolutePos(new BlockPos(12,1,12)).atY(200);
        // The normal GameTest template can sit below natural terrain. This
        // disposable sky fixture removes its own narrow overhead column only.
        for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++)for(int y=core.getY();y<level.getMaxBuildHeight();y++){
            var at=new BlockPos(core.getX()+x,y,core.getZ()+z);
            if(!level.getBlockState(at).isAir())level.setBlock(at,Blocks.AIR.defaultBlockState(),3);
        }
        WatzReactorGameTests.buildVessel(level,core);
        var roof=core.above(2);var exterior=core.east(5);
        var formed=level.getBlockState(roof);
        h.assertTrue(formed.getValue(WatzComponentBlock.ASSEMBLED)&&formed.getLightBlock(level,roof)==0
                &&formed.propagatesSkylightDown(level,roof)&&formed.getOcclusionShape(level,roof).isEmpty()
                &&Block.isShapeFullBlock(formed.getCollisionShape(level,roof))&&formed.getLightEmission(level,roof)==0,
                "Formed light proxy lost full collision, emits fake light, or retained opaque material geometry");
        h.startSequence().thenWaitUntil(()->{
            int outside=level.getBrightness(LightLayer.SKY,exterior),inside=level.getBrightness(LightLayer.SKY,core);
            h.assertTrue(outside>=14&&inside>=outside-1,"Actual formed WATZ core remained dark under open sky: inside="+inside+", exterior="+outside);
        }).thenExecute(()->{
            // An actual cold/off component break must restore the source core
            // and ordinary opaque casings through the production teardown path.
            level.destroyBlock(core.east(3),false);
            var restored=level.getBlockState(roof);
            h.assertTrue(level.getBlockState(core).is(ModBlocks.STRUCT_WATZ_CORE.get())&&!restored.getValue(WatzComponentBlock.ASSEMBLED)
                    &&restored.getLightBlock(level,roof)==15&&!restored.propagatesSkylightDown(level,roof)
                    &&Block.isShapeFullBlock(restored.getOcclusionShape(level,roof))&&Block.isShapeFullBlock(restored.getCollisionShape(level,roof))
                    &&restored.getLightEmission(level,roof)==0,"Dismantled material did not regain ordinary opacity and collision");
        }).thenWaitUntil(()->{
            int outside=level.getBrightness(LightLayer.SKY,exterior),inside=level.getBrightness(LightLayer.SKY,core);
            h.assertTrue(outside>=14&&inside<outside-1,"Asynchronous light engine did not restore unassembled roof occlusion: inside="+inside+", exterior="+outside);
        }).thenSucceed();
    }
}
