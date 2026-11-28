package com.hbm_m.item.industrial;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

class PWRFuelDefinitionTest {
    @Test void legacyFifteenCurvesKeepTheirCoefficientsAndYields() {
        assertEquals(15, PWRFuelDefinition.values().length);
        assertEquals(600 * Math.log10(2), PWRFuelDefinition.MEU.response(2500), 1e-10);
        assertEquals(675 * Math.log10(2), PWRFuelDefinition.MEN.response(2500), 1e-10);
        assertEquals(750 * Math.log10(2), PWRFuelDefinition.MEA.response(2500), 1e-10);
        double regularized = Math.sqrt(25 + 1D / (27D * 27D)) - 1D / 27;
        assertEquals(22.5 * regularized, PWRFuelDefinition.HEU235.response(25), 1e-10);
        assertEquals(30 * regularized, PWRFuelDefinition.HES327.response(25), 1e-10);
        assertEquals(5, PWRFuelDefinition.MEU.heatEmission());
        assertEquals(12.5, PWRFuelDefinition.HES327.heatEmission());
        assertEquals(250_000_000, PWRFuelDefinition.BFB_PU241.yield());
        assertEquals(1_000_000_000, PWRFuelDefinition.HEP241.yield());
    }
    @Test void finiteMonotonicResponsesAndStrictResourceIds() {
        var ids = new HashSet<String>();
        for (var definition : PWRFuelDefinition.values()) {
            assertTrue(ids.add(definition.id()));
            assertSame(definition, PWRFuelDefinition.byId(definition.id()));
            assertEquals(0, definition.response(0), 1e-12);
            double previous = 0;
            for (double flux : new double[]{0.001, 1, 20, 1000, 2500, 100000, 1_000_000}) {
                double response = definition.response(flux);
                assertTrue(Double.isFinite(response) && response >= previous);
                previous = response;
            }
        }
        assertNull(PWRFuelDefinition.byId("HEU235"));
        assertNull(PWRFuelDefinition.byId("unknown"));
    }
    @Test void corruptFluxNeverEntersTheThermalSimulation() {
        for (var definition : PWRFuelDefinition.values()) for (double flux : new double[]{-1, Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY})
            assertEquals(0, definition.response(flux));
    }
}
