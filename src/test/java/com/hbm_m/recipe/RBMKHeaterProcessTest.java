package com.hbm_m.recipe;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RBMKHeaterProcessTest {
    @Test void actualCoolantBatchPaysColumnHeat() {
        var p = RBMKHeaterProcess.plan(750, 600, 1, 300, 1, 1, 1000, 16000);
        assertEquals(1000, p.operations()); assertEquals(1000, p.input()); assertEquals(1000, p.output()); assertEquals(150, p.heatDebit());
    }
    @Test void firstWaterStepExpandsByHundredWithoutLosingMass() {
        var p = RBMKHeaterProcess.plan(300, 100, 1, 200, 1, 100, 1000, 16000);
        assertEquals(160, p.operations()); assertEquals(160, p.input()); assertEquals(16000, p.output()); assertEquals(16, p.heatDebit());
    }
    @Test void outputAndInputRequireWholeOperations() {
        assertEquals(RBMKHeaterProcess.Plan.NONE, RBMKHeaterProcess.plan(500, 100, 1, 200, 1, 100, 1, 99));
        assertEquals(RBMKHeaterProcess.Plan.NONE, RBMKHeaterProcess.plan(500, 100, 1, 200, 10, 1, 9, 100));
    }
    @Test void sourceEfficiencyChangesThroughputNotItsFinalDebit() {
        var p = RBMKHeaterProcess.plan(200, 100, .5, 200, 1, 1, 10000, 10000);
        assertEquals(500, p.operations()); assertEquals(50, p.heatDebit());
    }
    @Test void customEfficiencyCannotCreateUnfundedOutput() {
        var p = RBMKHeaterProcess.plan(200, 100, 10, 200, 1, 1, 10000, 10000);
        assertEquals(1000, p.operations()); assertEquals(100, p.heatDebit());
    }
    @Test void invalidAndZeroTraitsDoNotPayAnything() {
        for (double heat : new double[]{Double.NaN, Double.POSITIVE_INFINITY, 100, -1})
            assertEquals(RBMKHeaterProcess.Plan.NONE, RBMKHeaterProcess.plan(heat, 100, 1, 200, 1, 1, 100, 100));
        for (double eff : new double[]{Double.NaN, Double.POSITIVE_INFINITY, 0, -1})
            assertEquals(RBMKHeaterProcess.Plan.NONE, RBMKHeaterProcess.plan(500, 100, eff, 200, 1, 1, 100, 100));
    }
    @Test void integerMultiplicationRemainsBoundedByActualSpace() {
        var p = RBMKHeaterProcess.plan(1e9, 20, 1, 1, 1000, 100000, Integer.MAX_VALUE, Integer.MAX_VALUE);
        assertEquals(21474, p.operations()); assertEquals(21474000, p.input()); assertEquals(2147400000, p.output());
        assertTrue(p.heatDebit() > 0 && p.heatDebit() <= 1e9 - 20);
    }
}
