package com.hbm_m.recipe;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class CokerProcessTest {
    @Test void exactSourceWorkAndSourceHeatQuanta(){assertEquals(20000,CokerProcess.PROCESS_TIME);assertEquals(100000,CokerProcess.MAX_HEAT);assertEquals(0,CokerProcess.burn(99));assertEquals(1,CokerProcess.burn(100));assertEquals(1000,CokerProcess.burn(100000));}
    @Test void quarterDiffusionCannotOverdrawOrOverfillTheFiniteBuffer(){assertEquals(75000,CokerProcess.pullRequest(0,300000));assertEquals(25000,CokerProcess.pullRequest(75000,225000));assertEquals(1,CokerProcess.pullRequest(99999,Long.MAX_VALUE));assertEquals(0,CokerProcess.pullRequest(100000,Long.MAX_VALUE));assertEquals(0,CokerProcess.pullRequest(1000,999));}
    @Test void sourceFuelRoundingUsesTheActualIntegerBoundaries(){assertEquals(1000,CokerProcess.fuelAmount(820000,820000));assertEquals(1000,CokerProcess.fuelAmount(820000,819999));assertEquals(10000,CokerProcess.fuelAmount(820000,75000));assertEquals(16000,CokerProcess.fuelAmount(820000,50000));assertEquals(2600,CokerProcess.fuelAmount(340000,130000));}
    @Test void invalidOrUnboundedTraitsNeverCreateZeroCostFuel(){assertEquals(0,CokerProcess.fuelAmount(820000,0));assertEquals(0,CokerProcess.fuelAmount(820000,-1));assertEquals(0,CokerProcess.fuelAmount(820000,Long.MAX_VALUE));assertEquals(0,CokerProcess.fuelAmount(820000,1));assertEquals(0,CokerProcess.fuelAmount(Long.MAX_VALUE,1));}
    @Test void originalIdleLossAndEpochFenceStayBounded(){assertEquals(0,CokerProcess.idleHeat(0));assertEquals(99,CokerProcess.idleHeat(100));assertEquals(99900,CokerProcess.idleHeat(100000));assertFalse(CokerProcess.isNewEpoch(-1,Long.MIN_VALUE));assertFalse(CokerProcess.isNewEpoch(1,1));assertTrue(CokerProcess.isNewEpoch(2,1));}
    @Test void allExplicitOwnedFuelRowsRemainPresentWithoutGenericForeignInference(){assertEquals(25,CokerRecipes.FuelRow.values().length);assertEquals(340000,CokerRecipes.FuelRow.WOODOIL.targetEnergy());assertEquals(820000,CokerRecipes.FuelRow.FISHOIL.targetEnergy());assertEquals("hbm_m:mercury",CokerRecipes.FuelRow.FISHOIL.byproductId());}
}
