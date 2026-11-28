package com.hbm_m.recipe;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IcfLaserCapacityTest {
    @Test void originalSquareRootScalingAndTurboLimit(){
        assertEquals(0,IcfLaserCapacity.calculate(0,0,2_500_000,5_000_000));
        assertEquals(2_500_000,IcfLaserCapacity.calculate(1,0,2_500_000,5_000_000));
        assertEquals(7_500_000,IcfLaserCapacity.calculate(1,1,2_500_000,5_000_000));
        assertEquals(7_500_000,IcfLaserCapacity.calculate(1,9,2_500_000,5_000_000));
        assertEquals(15_000_000,IcfLaserCapacity.calculate(4,4,2_500_000,5_000_000));
        assertEquals((long)(Math.sqrt(18)*2_500_000),IcfLaserCapacity.calculate(18,0,2_500_000,5_000_000));
    }
    @Test void corruptCountsAndConfigurationCannotInventAnUnboundedLaser(){
        for(int[] counts:new int[][]{{-1,0},{0,-1},{1024,0},{512,512}})
            assertThrows(IllegalArgumentException.class,()->IcfLaserCapacity.calculate(counts[0],counts[1],2_500_000,5_000_000));
        assertThrows(IllegalArgumentException.class,()->IcfLaserCapacity.calculate(1,1,Long.MAX_VALUE,5_000_000));
        assertThrows(IllegalArgumentException.class,()->IcfLaserCapacity.calculate(1,1,2_500_000,0));
    }
}
