package com.hbm_m.recipe;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlasmaForgeRecipesTest {
    @Test void sourceWeldingUsesAnExactTwelveIngotBatchWithoutRoundingWorkOrFluid(){
        var dry=PlasmaForgeRecipes.sourceWeldBatch(50,0);
        assertEquals(6,dry.castCount());assertEquals(3,dry.weldedCount());assertEquals(100,dry.duration());
        assertEquals(dry.castCount()*2,dry.weldedCount()*4);assertEquals(0,dry.fluidAmount());
        var wet=PlasmaForgeRecipes.sourceWeldBatch(3_000,16_000);
        assertEquals(6_000,wet.duration());assertEquals(32_000,wet.fluidAmount());
        assertEquals(2L*3_000*50_000_000,wet.duration()*50_000_000L);
    }
    @Test void unsafeSourceScalingAndFreeOrOverflowingRecipesAreRejected(){
        for(int duration:new int[]{0,-1,Integer.MAX_VALUE})assertThrows(IllegalArgumentException.class,()->PlasmaForgeRecipes.sourceWeldBatch(duration,0));
        for(int fluid:new int[]{-1,Integer.MAX_VALUE})assertThrows(IllegalArgumentException.class,()->PlasmaForgeRecipes.sourceWeldBatch(1,fluid));
        assertDoesNotThrow(()->PlasmaForgeRecipe.validateScalars(12,12_000,50_000_000,25_000_000));
        for(int count:new int[]{0,-1,13})assertThrows(IllegalArgumentException.class,()->PlasmaForgeRecipe.validateScalars(count,1,1,1));
        for(long value:new long[]{0,-1,Long.MAX_VALUE}){
            assertThrows(IllegalArgumentException.class,()->PlasmaForgeRecipe.validateScalars(1,1,value,1));
            assertThrows(IllegalArgumentException.class,()->PlasmaForgeRecipe.validateScalars(1,1,1,value));
        }
    }
}
