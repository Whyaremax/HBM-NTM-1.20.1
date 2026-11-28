package com.hbm_m.recipe;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FusionRecipesTest {
    @Test void positiveSourcePhaseLimitsAllowLowAndHighIgnitionWithoutForcingNeutrons(){
        assertEquals(25_000,FusionRecipes.DEFAULT_MAGNET_POWER);assertEquals(100,FusionRecipes.DURATION);
        assertDoesNotThrow(()->FusionRecipes.validateScalars(250_000,1_250_000,50,25_000,100,1,.2F,.6F));
        assertDoesNotThrow(()->FusionRecipes.validateScalars(500_000,3_750_000,0,25_000,100,.2F,.2F,1));
        assertDoesNotThrow(()->FusionRecipes.validateScalars(10_000_000,50_000_000,10_000,25_000,100,1,.4F,.1F));
    }
    @Test void invalidEnergyNonfiniteFluxAndColorCannotBecomeAFreeOrOverflowingPhase(){
        for(long value:new long[]{0,-1,Long.MIN_VALUE,Long.MAX_VALUE}){
            assertThrows(IllegalArgumentException.class,()->FusionRecipes.validateScalars(value,1,0,1,1,1,1,1));
            assertThrows(IllegalArgumentException.class,()->FusionRecipes.validateScalars(1,value,0,1,1,1,1,1));
        }
        for(double value:new double[]{-1,Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY,Double.MAX_VALUE})
            assertThrows(IllegalArgumentException.class,()->FusionRecipes.validateScalars(1,1,value,1,1,1,1,1));
        for(float value:new float[]{-.1F,1.1F,Float.NaN,Float.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->FusionRecipes.validateScalars(1,1,0,1,1,value,1,1));
        assertThrows(IllegalArgumentException.class,()->FusionRecipes.validateScalars(1,1,0,0,1,1,1,1));
        assertThrows(IllegalArgumentException.class,()->FusionRecipes.validateScalars(1,1,0,1,0,1,1,1));
    }
}
