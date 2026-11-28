package com.hbm_m.recipe;

import com.hbm_m.blockentity.machines.fusion.FusionPlasmaPulse;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FusionPlasmaPulseTest {
    @Test void sourceAttenuationUsesExactCeilingAndRetainsFluxAndColor(){
        for(long plasma:new long[]{1,2,3,4,5,1_250_000,1_000_000_000}){
            var original=new FusionPlasmaPulse(plasma,50,1,.2F,.6F);
            var forwarded=original.forwardedThreeQuarters();
            assertEquals((long)Math.ceil(plasma*.75D),forwarded.plasma());
            assertEquals(50,forwarded.neutronFlux());
            assertEquals(original.red(),forwarded.red());assertEquals(original.green(),forwarded.green());assertEquals(original.blue(),forwarded.blue());
        }
    }
    @Test void corruptOrUnboundedDeliveriesAreNeverValidTransientPulses(){
        for(long plasma:new long[]{Long.MIN_VALUE,-1,0,1_000_000_001L,Long.MAX_VALUE})
            assertThrows(IllegalArgumentException.class,()->new FusionPlasmaPulse(plasma,50,1,1,1));
        for(double flux:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,1_000_001})
            assertThrows(IllegalArgumentException.class,()->new FusionPlasmaPulse(1,flux,1,1,1));
        for(float color:new float[]{-1,Float.NaN,Float.POSITIVE_INFINITY,1.001F})
            assertThrows(IllegalArgumentException.class,()->new FusionPlasmaPulse(1,50,color,1,1));
    }
}
