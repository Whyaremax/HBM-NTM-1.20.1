package com.hbm_m.blockentity.machines.fusion;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FusionMhdtPowerTest {
    @Test void conversionRespectsTheThresholdAndRatedOutput(){
        assertEquals(20_000_000_000_000L, FusionMhdtPower.energyForPulse(1_250_000, 5_000_000));
        assertEquals(20_000_000_000_000L, FusionMhdtPower.energyForPulse(6_250_000, 5_000_000));
        assertEquals(9_999_980_000_000L, FusionMhdtPower.energyForPulse(499_999, 500_000));
        assertEquals(20_000_000_000_000L, FusionMhdtPower.energyForPulse(500_000, 500_000));
        assertEquals(60_000_000L, FusionMhdtPower.energyForPulse(3, 5_000_000));
        assertEquals(10_000_000_000_000L, FusionMhdtPower.energyForPulse(1_250_000, 5_000_000, 10_000_000_000_000L));
    }
    @Test void hostileValuesCannotOverflowOrBecomePositiveCredit(){
        for(long bad:new long[]{Long.MIN_VALUE,-1,0,1000000001L,Long.MAX_VALUE})assertEquals(0,FusionMhdtPower.energyForPulse(bad,5000000));
        for(long bad:new long[]{Long.MIN_VALUE,-1,0,1000000001L,Long.MAX_VALUE})assertEquals(0,FusionMhdtPower.energyForPulse(5000000,bad));
        assertEquals(20_000_000_000_000L, FusionMhdtPower.energyForPulse(1_000_000_000, 5_000_000));
    }
}
