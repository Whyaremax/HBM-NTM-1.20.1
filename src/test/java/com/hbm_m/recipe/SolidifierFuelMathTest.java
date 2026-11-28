package com.hbm_m.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SolidifierFuelMathTest {
    @Test void originalPenaltyAndDecimalRoundingAreExactForOrdinaryFuelValues(){
        assertEquals(18000,SolidifierFuelMath.inputAmount(1_440_000,100_000,24000));
        assertEquals(3600,SolidifierFuelMath.inputAmount(1_440_000,500_000,24000));
        assertEquals(610,SolidifierFuelMath.inputAmount(1_440_000,2_940_000,24000));
        assertEquals(120,SolidifierFuelMath.inputAmount(24_000_000,233_000_000,24000));
    }
    @Test void invalidAndOverCapacityTraitsNeverTurnIntoCheapFallbacks(){
        for(long invalid:new long[]{Long.MIN_VALUE,-1,0})assertEquals(0,SolidifierFuelMath.inputAmount(1_440_000,invalid,24000));
        assertEquals(0,SolidifierFuelMath.inputAmount(1_440_000,1,24000));
        assertEquals(0,SolidifierFuelMath.inputAmount(Long.MAX_VALUE,1,24000));
        assertEquals(0,SolidifierFuelMath.inputAmount(-1,100000,24000));
        assertEquals(0,SolidifierFuelMath.inputAmount(1_440_000,100000,0));
    }
    @Test void subMillibucketRoundingCannotCreateMoreHeatThanActualInput(){
        assertEquals(0,SolidifierFuelMath.inputAmount(1_440_000,1_000_000_000,24000));
        assertEquals(1,SolidifierFuelMath.inputAmount(1_440_000,2_000_000_000,24000));
        assertEquals(1,SolidifierFuelMath.inputAmount(1_440_000,Long.MAX_VALUE,24000));
    }
    @Test void boundedSourceFormulaMatchesLegacyRoundingUnlessItWouldUnderfundFuel(){
        for(long target:new long[]{1_440_000,24_000_000})for(long energy=75_000;energy<500_000_000;energy=energy*109/100+1){
            long original=(long)(target*1000L*1.25D/energy);
            if(original>10000)original-=original%1000;else if(original>1000)original-=original%100;else if(original>100)original-=original%10;
            original=Math.max(original,1);
            int expected=original>24000||original*energy<target*1000?0:(int)original;
            assertEquals(expected,SolidifierFuelMath.inputAmount(target,energy,24000),"target="+target+" energy="+energy);
        }
    }
}
