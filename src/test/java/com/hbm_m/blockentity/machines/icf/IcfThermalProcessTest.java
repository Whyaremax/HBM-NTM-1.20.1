package com.hbm_m.blockentity.machines.icf;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class IcfThermalProcessTest {
    @Test void originalQuarterHeatLimitUsesIcfEfficiencyAndNeverMoreHeatThanExists(){assertEquals(70312,IcfThermalProcess.heatLimitedCycles(37500000,400,3));assertEquals(23437,IcfThermalProcess.heatLimitedCycles(37500000,400,1));assertEquals(93750,IcfThermalProcess.heatLimitedCycles(37500000,400,100));for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1,0})assertEquals(0,IcfThermalProcess.heatLimitedCycles(100,1,bad));}
    @Test void stellarCeilingAndPassiveDecayMatchSourceWithoutFloatingPointOverflow(){assertEquals(0,IcfThermalProcess.stellarForHeat(0));assertEquals(1,IcfThermalProcess.stellarForHeat(1));assertEquals(1,IcfThermalProcess.stellarForHeat(100000000000L));assertEquals(2,IcfThermalProcess.stellarForHeat(100000000001L));assertEquals(10,IcfThermalProcess.stellarForHeat(1000000000000L));assertEquals(33466500,IcfThermalProcess.passive(33500000));assertEquals(1000000000000L,IcfThermalProcess.passive(Long.MAX_VALUE));assertEquals(0,IcfThermalProcess.passive(Long.MIN_VALUE));}
}
