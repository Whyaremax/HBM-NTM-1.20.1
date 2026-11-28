package com.hbm_m.worldgen;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class LegacyBedrockNoiseTest {
    private static double density(int x,int z,int type){return Math.min(2,Math.abs(new LegacyBedrockNoise(2114043).value(x*.01,z*.01)*new LegacyBedrockNoise(2082127+type).value(x*.01,z*.01))*.05);}
    @Test void sourceSeedsOctaveAmplitudesAndNegativeCoordinatesKeepGoldenField(){
        double[] expected={.6592529974070193,1.7057306428660475,.5236148195176266,.9713086188620011,1.4342208773459673,.11038560130707704};
        for(int type=0;type<6;type++){assertEquals(expected[type],density(123,-456,type),1e-14);assertEquals(0,density(0,0,type));assertEquals(2,density(-3144,-3760,type));}
    }
    @Test void immutableSeededFieldsRemainRepeatableAndAllOriginalDensityTiersArePossible(){
        var level=new LegacyBedrockNoise(2114043);var ores=new LegacyBedrockNoise[6];for(int i=0;i<6;i++)ores[i]=new LegacyBedrockNoise(2082127+i);
        boolean[] tiers=new boolean[5];
        for(int x=-4096;x<=4096;x+=64)for(int z=-4096;z<=4096;z+=64){double total=0,l=level.value(x*.01,z*.01);
            assertEquals(l,level.value(x*.01,z*.01));
            for(var ore:ores){double amount=Math.min(2,Math.abs(l*ore.value(x*.01,z*.01))*.05);assertTrue(Double.isFinite(amount)&&amount>=0&&amount<=2);total+=amount;}
            total/=6;tiers[total>1.5?4:total>1?3:total>.75?2:1]=true;
        }
        for(int tier=1;tier<=4;tier++)assertTrue(tiers[tier],"Original density tier became unreachable: "+tier);
    }
}
