package com.hbm_m.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

final class PyroOvenPowerTest {
    @Test void electricBaseBillIsTenThousandPerTickAndTarIsFourHundredThousand(){assertEquals(10000,PyroOvenRecipes.power(0,0,0));assertEquals(400000,PyroOvenRecipes.power(0,0,0)*40);}
    @Test void exactSourceQuadraticSpeedOverdriveAndPowerSavings(){assertEquals(40000,PyroOvenRecipes.power(1,0,0));assertEquals(90000,PyroOvenRecipes.power(0,0,1));assertEquals(22500,PyroOvenRecipes.power(0,3,1));assertEquals(1000000,PyroOvenRecipes.power(3,0,3));}
    @Test void UpgradeLevelsRemainBounded(){assertEquals(10000,PyroOvenRecipes.power(-1,-1,-1));assertEquals(250000,PyroOvenRecipes.power(Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MAX_VALUE));}
}

