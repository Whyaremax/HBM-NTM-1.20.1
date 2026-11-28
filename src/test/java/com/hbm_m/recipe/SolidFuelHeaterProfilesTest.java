package com.hbm_m.recipe;

import static org.junit.jupiter.api.Assertions.*;
import com.hbm_m.config.ModClothConfig;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import com.hbm_m.recipe.SolidFuelHeaterProfiles.Family;
import com.hbm_m.recipe.SolidFuelHeaterProfiles.Profile;

/** Pure snapshots; real Forge fuel contexts and natural heater epochs have GameTests. */
final class SolidFuelHeaterProfilesTest {
    @Test void bothMachinesRetainTheOriginalIndependentDefaults() {
        var fire=SolidFuelHeaterProfiles.defaults(false);var oven=SolidFuelHeaterProfiles.defaults(true);
        assertEquals(100,fire.baseHeat());assertEquals(1,fire.burnTimeMultiplier());assertEquals(100000,fire.heatCap());assertEquals(0,fire.heatPullEfficiency());
        assertEquals(500,oven.baseHeat());assertEquals(.125,oven.burnTimeMultiplier());assertEquals(500000,oven.heatCap());assertEquals(.5,oven.heatPullEfficiency());
        double[] times={1,1,1.25,1.25,1.25,1.5,1.5,.5,1},heats={1,1,2,2,2,3,5,15,1};
        for(var family:Family.values()) {
            assertEquals(times[family.ordinal()],fire.familyTime(family));assertEquals(heats[family.ordinal()],fire.familyHeat(family));
            assertEquals(fire.familyTime(family),oven.familyTime(family));assertEquals(fire.familyHeat(family),oven.familyHeat(family));
        }
    }
    @Test void constructorDefensivelyCopiesBothMapsAndNeverLetsNoneBecomeAModifier() {
        var times=new EnumMap<Family,Double>(Family.class);times.put(Family.LOG,2D);times.put(Family.NONE,999D);
        var heat=new EnumMap<Family,Double>(Family.class);heat.put(Family.WOOD,3D);
        var profile=new Profile(100,1,100000,0,times,heat);times.put(Family.LOG,9D);heat.clear();
        assertEquals(2,profile.familyTime(Family.LOG));assertEquals(3,profile.familyHeat(Family.WOOD));
        assertEquals(1,profile.familyTime(Family.NONE));assertEquals(1,profile.familyHeat(Family.NONE));
        assertThrows(UnsupportedOperationException.class,()->profile.timeMultipliers().put(Family.LOG,8D));
        assertThrows(UnsupportedOperationException.class,()->profile.heatMultipliers().clear());
    }
    @Test void malformedExplicitProfilesCannotCreateUnboundedOrNonFiniteQuotes() {
        for(double value:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,-1,1001}) {
            assertThrows(IllegalArgumentException.class,()->new Profile(1,value,1,0,Map.of(),Map.of()));
            assertThrows(IllegalArgumentException.class,()->new Profile(1,1,1,0,Map.of(Family.LOG,value),Map.of()));
        }
        assertThrows(IllegalArgumentException.class,()->new Profile(1,1,0,0,Map.of(),Map.of()));
        assertThrows(IllegalArgumentException.class,()->new Profile(1_000_001,1,1,0,Map.of(),Map.of()));
        assertThrows(IllegalArgumentException.class,()->new Profile(1,1,1,1.01,Map.of(),Map.of()));
    }
    @Test void localSnapshotsSeparateWoodFromLogAndDoNotRetainTheMutableHolder() {
        var cfg=new ModClothConfig();cfg.firebox.timeLog=2.25;cfg.firebox.timeWood=.75;cfg.firebox.heatLog=3.5;
        var old=SolidFuelHeaterProfiles.snapshot(cfg,false);cfg.firebox.timeLog=8;cfg.firebox.heatLog=9;
        assertEquals(2.25,old.familyTime(Family.LOG));assertEquals(.75,old.familyTime(Family.WOOD));assertEquals(3.5,old.familyHeat(Family.LOG));
        assertNotEquals(old,SolidFuelHeaterProfiles.snapshot(cfg,false));
    }
    @Test void unsafeProgrammaticValuesHaveFiniteBoundedSnapshotFallbacks() {
        var cfg=new ModClothConfig();cfg.heatingOven.timeLog=Double.NaN;cfg.heatingOven.heatRocket=Double.POSITIVE_INFINITY;
        cfg.heatingOven.burnTimeMultiplier=-2;cfg.heatingOven.heatCap=Integer.MAX_VALUE;cfg.heatingOven.baseHeat=-1;cfg.heatingOven.heatPullEfficiency=2;
        var profile=SolidFuelHeaterProfiles.snapshot(cfg,true);
        assertEquals(1,profile.familyTime(Family.LOG));assertEquals(5,profile.familyHeat(Family.ROCKET));
        assertEquals(0,profile.baseHeat());assertEquals(0,profile.burnTimeMultiplier());assertEquals(SolidFuelHeaterProfiles.MAX_HEAT,profile.heatCap());assertEquals(1,profile.heatPullEfficiency());
    }
}
