package com.hbm_m.recipe;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class ReformingProcessTest {
    @Test void authenticPerEpochInvoiceAndCapacities(){assertEquals(100,ReformingRecipes.INPUT_AMOUNT);assertEquals(20000,ReformingRecipes.POWER_PER_BATCH);assertEquals(1000000,ReformingRecipes.ENERGY_CAPACITY);assertEquals(64000,ReformingProcess.capacity(0));for(int i=1;i<4;i++)assertEquals(24000,ReformingProcess.capacity(i));assertEquals(0,ReformingProcess.capacity(4));}
    @Test void duplicateRestartAndNegativeEpochCannotBecomeExtraWork(){assertTrue(ReformingProcess.isNewEpoch(0,Long.MIN_VALUE));assertFalse(ReformingProcess.isNewEpoch(5,5));assertFalse(ReformingProcess.isNewEpoch(4,5));assertFalse(ReformingProcess.isNewEpoch(-1,Long.MIN_VALUE));assertTrue(ReformingProcess.isNewEpoch(6,5));}
    @Test void allNineSourceFractionTriplesRemainDistinctAndComplete(){assertEquals(9,ReformingRecipes.SourceRow.values().length);assertEquals(85,ReformingRecipes.SourceRow.PETROLEUM.firstAmount());assertEquals(5,ReformingRecipes.SourceRow.PETROLEUM.thirdAmount());assertEquals("hbm_m:sulfuric_acid",ReformingRecipes.SourceRow.SOURGAS.firstId());assertEquals(35,ReformingRecipes.SourceRow.CHOLESTEROL.secondAmount());assertEquals(20,ReformingRecipes.SourceRow.LIGHTOIL_CRACK.thirdAmount());}
}
