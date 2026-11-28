package com.hbm_m.recipe;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/** Source arithmetic only; actual items, ports, world epochs and consumers have GameTests. */
final class SolidFuelHeaterProcessTest {
    @Test void ignitionGeneratesHeatWithoutSpendingTheFirstCountdownTick() {
        var step=SolidFuelHeaterProcess.burning(0,100000,2000,200,true);
        assertEquals(200,step.heat());assertEquals(2000,step.remaining());
        assertEquals(200,step.spentTU());assertEquals(200,step.generatedTU());
        assertEquals(0,step.wastedTU());assertFalse(step.decrement());assertTrue(step.on());
    }
    @Test void oneSourceCoalCreditHasExactlyTwoThousandAndOneFireboxEpochs() {
        int remaining=2000;long spent=0,exported=0;int epochs=0;
        var step=SolidFuelHeaterProcess.burning(0,100000,remaining,200,true);
        spent+=step.spentTU();exported+=step.generatedTU();epochs++;
        // An explicitly modeled consumer drains each result; nothing is discarded.
        while(remaining>0){step=SolidFuelHeaterProcess.burning(0,100000,remaining,200,false);
            remaining=step.remaining();spent+=step.spentTU();exported+=step.generatedTU();epochs++;}
        assertEquals(2001,epochs);assertEquals(400200,spent);assertEquals(spent,exported);
    }
    @Test void sourceOvenCoalCreditHasExactlyTwoHundredAndFiftyOneHotEpochs() {
        int remaining=250;long exported=0;int epochs=0;
        var step=SolidFuelHeaterProcess.burning(0,500000,remaining,1000,true);
        exported+=step.generatedTU();epochs++;
        while(remaining>0){step=SolidFuelHeaterProcess.burning(0,500000,remaining,1000,false);
            remaining=step.remaining();exported+=step.generatedTU();epochs++;}
        assertEquals(251,epochs);assertEquals(251000,exported);
    }
    @Test void fullCapacityKeepsItsCountdownAndDoesNotSpendAnotherThermalCredit() {
        var step=SolidFuelHeaterProcess.burning(100000,100000,1999,200,false);
        assertEquals(1999,step.remaining());assertEquals(100000,step.heat());assertTrue(step.on());
        assertFalse(step.decrement());assertEquals(0,step.spentTU());
        assertEquals(0,step.generatedTU());assertEquals(0,step.wastedTU());
    }
    @Test void partialRoomSpendsOneFullTickAndRecordsRatherThanHidesClipping() {
        var step=SolidFuelHeaterProcess.burning(99999,100000,1999,200,false);
        assertTrue(step.decrement());assertEquals(1998,step.remaining());assertEquals(100000,step.heat());
        assertEquals(200,step.spentTU());assertEquals(1,step.generatedTU());assertEquals(199,step.wastedTU());
        assertEquals(step.spentTU(),step.generatedTU()+step.wastedTU());
    }
    @Test void fullBufferIgnitionStillPaysItsSingleSourceIgnitionCredit() {
        var step=SolidFuelHeaterProcess.burning(100000,100000,2000,200,true);
        assertEquals(2000,step.remaining());assertEquals(200,step.spentTU());
        assertEquals(0,step.generatedTU());assertEquals(200,step.wastedTU());
    }
    @Test void idleLossUsesSourceFloorAndMinimumOneNotElectricHeaterCeiling() {
        assertEquals(1998,SolidFuelHeaterProcess.idle(1999,100000).heat());
        assertEquals(99900,SolidFuelHeaterProcess.idle(100000,100000).heat());
        assertEquals(0,SolidFuelHeaterProcess.idle(1,100000).heat());
        var empty=SolidFuelHeaterProcess.idle(0,100000);
        assertEquals(0,empty.heat());assertEquals(0,empty.lostTU());assertFalse(empty.on());
    }
    @Test void integerLimitCannotOverflowTheResultOrConservationEquation() {
        var step=SolidFuelHeaterProcess.burning(Integer.MAX_VALUE-1,Integer.MAX_VALUE,2,Integer.MAX_VALUE,false);
        assertEquals(Integer.MAX_VALUE,step.heat());assertEquals(1,step.generatedTU());
        assertEquals(Integer.MAX_VALUE-1,step.wastedTU());assertEquals(1,step.remaining());
        assertEquals((long)step.spentTU(),(long)step.generatedTU()+step.wastedTU());
    }
    @Test void malformedOrExhaustedBurnStatesFailClosed() {
        assertThrows(IllegalArgumentException.class,()->SolidFuelHeaterProcess.burning(-1,100,1,1,false));
        assertThrows(IllegalArgumentException.class,()->SolidFuelHeaterProcess.burning(101,100,1,1,true));
        assertThrows(IllegalArgumentException.class,()->SolidFuelHeaterProcess.burning(0,0,1,1,false));
        assertThrows(IllegalArgumentException.class,()->SolidFuelHeaterProcess.burning(0,100,-1,1,false));
        assertThrows(IllegalArgumentException.class,()->SolidFuelHeaterProcess.burning(0,100,0,1,false));
        assertThrows(IllegalArgumentException.class,()->SolidFuelHeaterProcess.burning(0,100,1,0,false));
        assertThrows(IllegalArgumentException.class,()->SolidFuelHeaterProcess.idle(0,0));
    }
    @Test void zeroShortenedTicksStillAllowOnePaidIgnitionOnly() {
        var ignition=SolidFuelHeaterProcess.burning(0,500000,0,500,true);
        assertTrue(ignition.on());assertEquals(500,ignition.generatedTU());assertEquals(0,ignition.remaining());
        var next=SolidFuelHeaterProcess.idle(ignition.heat(),500000);
        assertFalse(next.on());assertEquals(499,next.heat());assertEquals(1,next.lostTU());
    }
    @Test void capacityReductionHoldsPreviouslyPaidHeatAndEveryUnspentBurnTick() {
        var held=SolidFuelHeaterProcess.burning(500000,100000,1999,200,false);
        assertEquals(500000,held.heat());assertEquals(1999,held.remaining());
        assertTrue(held.on());assertFalse(held.decrement());
        assertEquals(0,held.spentTU());assertEquals(0,held.generatedTU());
        assertEquals(0,held.wastedTU());assertEquals(0,held.lostTU());
    }
    @Test void idleOverCapacityHeatStillUsesOrdinarySourceDecayNotAnImmediateClamp() {
        var idle=SolidFuelHeaterProcess.idle(500000,100000);
        assertEquals(499500,idle.heat());assertEquals(500,idle.lostTU());
        assertFalse(idle.on());assertEquals(0,idle.spentTU());
    }
    @Test void retainedIntegerLimitHeatCannotBecomeNegativeGenerationAfterCapReduction() {
        var held=SolidFuelHeaterProcess.burning(Integer.MAX_VALUE,1,100,Integer.MAX_VALUE,false);
        assertEquals(Integer.MAX_VALUE,held.heat());assertEquals(100,held.remaining());
        assertEquals(0,held.generatedTU());assertEquals(0,held.spentTU());assertEquals(0,held.wastedTU());
        var idle=SolidFuelHeaterProcess.idle(Integer.MAX_VALUE,1);
        assertEquals(Integer.MAX_VALUE/1000,idle.lostTU());
        assertEquals(Integer.MAX_VALUE,(long)idle.heat()+idle.lostTU());
    }
    @Test void ordinaryBurnAndExplicitClippingResumeOnlyOnceRoomExists() {
        var held=SolidFuelHeaterProcess.burning(100001,100000,10,200,false);
        assertFalse(held.decrement());assertEquals(10,held.remaining());
        // A separately modeled consumer has exported two TU; real extraction is a GameTest.
        var resumed=SolidFuelHeaterProcess.burning(held.heat()-2,100000,held.remaining(),200,false);
        assertTrue(resumed.decrement());assertEquals(9,resumed.remaining());
        assertEquals(200,resumed.spentTU());assertEquals(1,resumed.generatedTU());
        assertEquals(199,resumed.wastedTU());assertEquals(100000,resumed.heat());
    }
    @Test void raisingCapDoesNotCreateHeatAndAllowsOnlyTheNextPaidPulse() {
        var held=SolidFuelHeaterProcess.burning(100000,100000,5,200,false);
        var expanded=SolidFuelHeaterProcess.burning(held.heat(),500000,held.remaining(),200,false);
        assertEquals(100200,expanded.heat());assertEquals(200,expanded.spentTU());
        assertEquals(200,expanded.generatedTU());assertEquals(0,expanded.wastedTU());
        assertEquals(4,expanded.remaining());
    }
}
