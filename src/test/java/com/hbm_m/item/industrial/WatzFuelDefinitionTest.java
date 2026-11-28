package com.hbm_m.item.industrial;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

class WatzFuelDefinitionTest {
    private static double squirt(double x){return Math.sqrt(x+1/((x+2)*(x+2)))-1/(x+2);}
    @Test void twelveSourceProfilesKeepTheirRealYieldAndHalvedMud(){
        assertEquals(12,WatzFuelDefinition.values().length);var ids=new HashSet<String>();
        for(var kind:WatzFuelDefinition.values()){assertTrue(ids.add(kind.id()));assertEquals(500_000_000,kind.yield());}
        assertEquals(.005,WatzFuelDefinition.SCHRABIDIUM.mudContent());
        assertEquals(.0025,WatzFuelDefinition.HES.mudContent());
        assertEquals(.00125,WatzFuelDefinition.MES.mudContent());
        assertEquals(.000625,WatzFuelDefinition.LES.mudContent());
        assertEquals(.00025,WatzFuelDefinition.MEU.mudContent());
        assertEquals(.00125,WatzFuelDefinition.BORON.mudContent());
        assertEquals(1750,WatzFuelDefinition.HES.passive());assertEquals(1250,WatzFuelDefinition.LES.passive());
        assertEquals(30,WatzFuelDefinition.NQR.heatEmission());assertEquals(0,WatzFuelDefinition.LEAD.heatEmission());
    }
    @Test void legacySmoothSqrtAndNegativeTemperatureFeedbackAreNotOrdinarySquareRoots(){
        double flux=25,heat=2400;
        assertEquals(1.5*flux/(squirt(heat+100)/10),WatzFuelDefinition.SCHRABIDIUM.burn(flux,heat),1e-12);
        assertEquals(1.25*flux/(squirt(heat+225)/15),WatzFuelDefinition.HES.burn(flux,heat),1e-12);
        assertEquals(1.15*flux/(squirt(heat+225)/15),WatzFuelDefinition.MES.burn(flux,heat),1e-12);
        assertEquals(flux/(squirt(heat+400)/20),WatzFuelDefinition.LES.burn(flux,heat),1e-12);
        assertEquals(100*squirt(flux)/(squirt(heat+100)/10),WatzFuelDefinition.HEN.burn(flux,heat),1e-12);
        assertEquals(75*squirt(flux)/(squirt(heat+100)/10),WatzFuelDefinition.MEU.burn(flux,heat),1e-12);
        assertEquals(150*squirt(flux)/(squirt(heat+100)/10),WatzFuelDefinition.MEP.burn(flux,heat),1e-12);
        assertEquals(2*flux/(squirt(heat+625)/25),WatzFuelDefinition.NQD.burn(flux,heat),1e-12);
        assertEquals(1.5*flux/(squirt(heat+625)/25),WatzFuelDefinition.NQR.burn(flux,heat),1e-12);
        for(var kind:WatzFuelDefinition.values())if(kind.heatEmission()>0)assertTrue(kind.burn(flux,0)>kind.burn(flux,heat));
    }
    @Test void absorbersRemainDistinctIncludingDepletedUraniumZeroFluxOffset(){
        assertEquals(10*squirt(25),WatzFuelDefinition.LEAD.absorb(25),1e-12);
        assertEquals(250,WatzFuelDefinition.BORON.absorb(25));
        assertEquals(1,WatzFuelDefinition.DU.absorb(0));assertEquals(2,WatzFuelDefinition.DU.absorb(100));
        for(var kind:WatzFuelDefinition.values())for(double bad:new double[]{-1,Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY}){
            assertEquals(0,kind.burn(bad,0));assertEquals(0,kind.burn(25,bad));assertEquals(0,kind.absorb(bad));
        }
    }
}
