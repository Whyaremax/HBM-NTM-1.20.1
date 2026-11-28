package com.hbm_m.recipe;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
final class SolidifierProcessTest {
    @Test void baseSourceRecipeCostsExactlyTwentyFiveThousandHe(){assertEquals(100,SolidifierProcess.duration(0));assertEquals(250,SolidifierProcess.power(0,0));assertEquals(25000,SolidifierProcess.duration(0)*SolidifierProcess.power(0,0));}
    @Test void allActualSourceUpgradeCurvesRemainIntegerExact(){for(int speed=0;speed<=3;speed++)for(int power=0;power<=3;power++){assertEquals(100-25*speed,SolidifierProcess.duration(speed));assertEquals(250*(speed+1)/(power+1),SolidifierProcess.power(speed,power));}}
    @Test void unboundedUpgradeInputsCannotBecomeNegativeTimeOrFreePower(){assertEquals(25,SolidifierProcess.duration(Integer.MAX_VALUE));assertEquals(100,SolidifierProcess.duration(Integer.MIN_VALUE));assertEquals(62,SolidifierProcess.power(Integer.MIN_VALUE,Integer.MAX_VALUE));}
}

