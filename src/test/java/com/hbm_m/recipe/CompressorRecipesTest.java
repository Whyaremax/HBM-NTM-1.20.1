package com.hbm_m.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class CompressorRecipesTest {
    @Test void fiveSourceRowsPreserveTheirActualPressureAndMassContracts(){
        assertEquals(5,CompressorRecipes.SourceRow.values().length);
        var p=CompressorRecipes.SourceRow.PETROLEUM;assertEquals("petroleum",p.inputPath());assertEquals("petroleum",p.outputPath());assertEquals(2000,p.inputAmount());assertEquals(2000,p.outputAmount());assertEquals(0,p.inputPressure());assertEquals(1,p.outputPressure());assertEquals(20,p.duration());
        var l=CompressorRecipes.SourceRow.LPG;assertEquals(1,l.inputPressure());assertEquals(0,l.outputPressure());assertEquals(2000,l.inputAmount());assertEquals(1000,l.outputAmount());assertEquals("lpg",l.outputPath());assertEquals(50_000,l.energyCost());
        var b=CompressorRecipes.SourceRow.BLOOD;assertEquals("blood",b.inputPath());assertEquals(3,b.inputPressure());assertEquals("heavyoil",b.outputPath());assertEquals(1000,b.inputAmount());assertEquals(250,b.outputAmount());assertEquals(200,b.duration());
    }
    @Test void realColdCoolantNeedsTwoPaidPressureStagesNotAnUnpaidRecipeAlias(){
        var warm=CompressorRecipes.SourceRow.PERFLUOROMETHYL;var cold=CompressorRecipes.SourceRow.COLD_PERFLUOROMETHYL;
        assertEquals("perfluoromethyl",warm.inputPath());assertEquals(warm.outputPath(),cold.inputPath());assertEquals(warm.outputPressure(),cold.inputPressure());assertEquals(warm.outputAmount(),cold.inputAmount());
        assertEquals(0,warm.inputPressure());assertEquals(1,warm.outputPressure());assertEquals(0,cold.outputPressure());assertEquals("perfluoromethyl_cold",cold.outputPath());
        assertEquals(50,warm.duration());assertEquals(50,cold.duration());assertEquals(250_000,warm.energyCost()+cold.energyCost());assertEquals(1000,cold.outputAmount());
    }
    @Test void genericOperationBoundsRejectCorruptPressureMassAndDuration(){
        assertEquals(100,CompressorRecipes.DEFAULT_DURATION);assertEquals(1000,CompressorRecipes.BASE_AMOUNT);assertEquals(2500,CompressorRecipes.POWER_PER_TICK);
        for(int pressure=0;pressure<=4;pressure++){assertTrue(CompressorRecipes.validInputPressure(pressure));CompressorRecipes.validateAmounts(pressure,1000,pressure+1,1000,100);}
        for(int pressure:new int[]{-1,5,Integer.MIN_VALUE,Integer.MAX_VALUE})assertFalse(CompressorRecipes.validInputPressure(pressure));
        for(int[] invalid:new int[][]{{-1,1000,0,1000,100},{0,0,1,1000,100},{0,16001,1,1000,100},{0,1000,6,1000,100},{0,1000,1,0,100},{0,1000,1,1000,0},{0,1000,1,1000,1_000_001}})
            assertThrows(IllegalArgumentException.class,()->CompressorRecipes.validateAmounts(invalid[0],invalid[1],invalid[2],invalid[3],invalid[4]));
    }
}
