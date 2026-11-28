package com.hbm_m.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class IcfFuelTest {
    @Test void thirteenOriginalDefinitionsKeepSourceCoefficientsAndIdentifiers(){
        assertEquals(13,IcfFuel.values().length);
        double[][] coefficients={{1,.85,1},{1.25,1,1},{1.5,1,1.05},{1.75,1,1.25},{2,1,1.5},
            {1.25,.85,2},{2,1,2.5},{3,.5,3.5},{2,1,5},{1.25,1.5,7.5},{3,.75,8.75},{2.5,1,9.25},{3,1,9.75}};
        for(var fuel:IcfFuel.values()){
            assertSame(fuel,IcfFuel.byId(fuel.id()).orElseThrow());
            assertEquals(coefficients[fuel.ordinal()][0],fuel.reactionMult());
            assertEquals(coefficients[fuel.ordinal()][1],fuel.depletionSpeed());
            assertEquals(coefficients[fuel.ordinal()][2],fuel.fusingDifficulty());
        }
        assertTrue(IcfFuel.byId("DEUTERIUM").isEmpty());assertTrue(IcfFuel.byId("unknown").isEmpty());
        assertEquals(0x4040FF,IcfFuel.HYDROGEN.color());assertEquals(0xD2C7A9,IcfFuel.CALCIUM.color());
    }
    @Test void actualDtAndMuonThresholdsHaveNoInventedPowerConversion(){
        assertEquals(50_000_000_000L,IcfFuel.maxDepletion(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM));
        assertEquals(10_500_000L,IcfFuel.ignitionEnergy(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM,false));
        assertEquals(2_625_000L,IcfFuel.ignitionEnergy(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM,true));
        assertEquals(1.875,IcfFuel.reactivity(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM));
    }
    @Test void everyOrderedPairPreservesSequentialLongTruncationAndFiniteBounds(){
        for(var first:IcfFuel.values())for(var second:IcfFuel.values()){
            long expected=50_000_000_000L;expected/=first.depletionSpeed();expected/=second.depletionSpeed();
            assertEquals(expected,IcfFuel.maxDepletion(first,second));
            long ignition=10_000_000L;ignition*=first.fusingDifficulty()*second.fusingDifficulty();
            assertEquals(ignition,IcfFuel.ignitionEnergy(first,second,false));
            assertEquals(ignition/4,IcfFuel.ignitionEnergy(first,second,true));
            assertTrue(expected>0&&Double.isFinite(IcfFuel.reactivity(first,second)));
        }
    }
}
