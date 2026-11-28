package com.hbm_m.recipe;

import com.hbm_m.config.ModClothConfig;
import java.util.EnumMap;
import java.util.Map;

/** Immutable epoch/quote snapshots of the single native server-config authority. */
public final class SolidFuelHeaterProfiles {
    public static final int MAX_HEAT=1_000_000_000;
    public enum Family { LOG,WOOD,COAL,LIGNITE,COKE,SOLID,ROCKET,BALEFIRE,NONE }
    public record Profile(int baseHeat,double burnTimeMultiplier,int heatCap,double heatPullEfficiency,
            Map<Family,Double> timeMultipliers,Map<Family,Double> heatMultipliers){
        public Profile{
            if(baseHeat<0||baseHeat>1_000_000||heatCap<1||heatCap>MAX_HEAT)throw new IllegalArgumentException("Invalid heater rate/cap");
            multiplier(burnTimeMultiplier);if(!Double.isFinite(heatPullEfficiency)||heatPullEfficiency<0||heatPullEfficiency>1)throw new IllegalArgumentException("Invalid heat transfer efficiency");
            timeMultipliers=immutable(timeMultipliers);heatMultipliers=immutable(heatMultipliers);
        }
        public double familyTime(Family family){return timeMultipliers.get(family);}
        public double familyHeat(Family family){return heatMultipliers.get(family);}
    }
    private SolidFuelHeaterProfiles(){}
    private static void multiplier(double value){if(!Double.isFinite(value)||value<0||value>1000)throw new IllegalArgumentException("Invalid heater multiplier");}
    private static Map<Family,Double> immutable(Map<Family,Double> input){
        var copy=new EnumMap<Family,Double>(Family.class);
        for(var family:Family.values()){double value=family==Family.NONE?1:input.getOrDefault(family,1D);multiplier(value);copy.put(family,value);}
        return Map.copyOf(copy);
    }
    private static final ModClothConfig.SolidFuelHeaterSettings FIREBOX_DEFAULT=new ModClothConfig.SolidFuelHeaterSettings(false),OVEN_DEFAULT=new ModClothConfig.SolidFuelHeaterSettings(true);
    private static final Stamp FIREBOX_STAMP=new Stamp(FIREBOX_DEFAULT),OVEN_STAMP=new Stamp(OVEN_DEFAULT);
    private record Cached(Stamp stamp,Profile profile){}
    private static volatile Cached firebox,oven;
    /** Fast path compares raw scalar values only: no maps, arrays or profile allocation per heater tick. */
    public static Profile current(boolean isOven){
        var cfg=ModClothConfig.get();var settings=isOven?cfg.heatingOven:cfg.firebox;
        if(settings==null)settings=isOven?OVEN_DEFAULT:FIREBOX_DEFAULT;
        var cached=isOven?oven:firebox;if(cached!=null&&cached.stamp.matches(settings,isOven))return cached.profile;
        synchronized(SolidFuelHeaterProfiles.class){
            cached=isOven?oven:firebox;if(cached!=null&&cached.stamp.matches(settings,isOven))return cached.profile;
            var stamp=new Stamp(settings);cached=new Cached(stamp,stamp.profile(isOven));if(isOven)oven=cached;else firebox=cached;return cached.profile;
        }
    }
    public static Profile defaults(boolean isOven){return (isOven?OVEN_STAMP:FIREBOX_STAMP).profile(isOven);}
    public static Profile snapshot(ModClothConfig config,boolean isOven){var settings=isOven?config.heatingOven:config.firebox;return new Stamp(settings==null?(isOven?OVEN_DEFAULT:FIREBOX_DEFAULT):settings).profile(isOven);}
    private static double safe(double value,double fallback,double max){return !Double.isFinite(value)?fallback:Math.max(0,Math.min(max,value));}
    private static boolean same(double a,double b){return Double.doubleToLongBits(a)==Double.doubleToLongBits(b);}
    private static final class Stamp {
        final int base,cap;final double duration,efficiency;final double[] times,heats;
        Stamp(ModClothConfig.SolidFuelHeaterSettings s){
            base=s.baseHeat;cap=s.heatCap;duration=s.burnTimeMultiplier;efficiency=s.heatPullEfficiency;
            times=new double[]{s.timeLog,s.timeWood,s.timeCoal,s.timeLignite,s.timeCoke,s.timeSolid,s.timeRocket,s.timeBalefire};
            heats=new double[]{s.heatLog,s.heatWood,s.heatCoal,s.heatLignite,s.heatCoke,s.heatSolid,s.heatRocket,s.heatBalefire};
        }
        boolean matches(ModClothConfig.SolidFuelHeaterSettings s,boolean isOven){
            return base==s.baseHeat&&cap==s.heatCap&&same(duration,s.burnTimeMultiplier)&&(!isOven||same(efficiency,s.heatPullEfficiency))
                    &&same(times[0],s.timeLog)&&same(times[1],s.timeWood)&&same(times[2],s.timeCoal)&&same(times[3],s.timeLignite)
                    &&same(times[4],s.timeCoke)&&same(times[5],s.timeSolid)&&same(times[6],s.timeRocket)&&same(times[7],s.timeBalefire)
                    &&same(heats[0],s.heatLog)&&same(heats[1],s.heatWood)&&same(heats[2],s.heatCoal)&&same(heats[3],s.heatLignite)
                    &&same(heats[4],s.heatCoke)&&same(heats[5],s.heatSolid)&&same(heats[6],s.heatRocket)&&same(heats[7],s.heatBalefire);
        }
        Profile profile(boolean isOven){
            var fallback=isOven?OVEN_STAMP:FIREBOX_STAMP;var timeMap=new EnumMap<Family,Double>(Family.class);var heatMap=new EnumMap<Family,Double>(Family.class);
            for(var family:Family.values())if(family!=Family.NONE){int i=family.ordinal();timeMap.put(family,safe(times[i],fallback.times[i],1000));heatMap.put(family,safe(heats[i],fallback.heats[i],1000));}
            return new Profile(Math.max(0,Math.min(1_000_000,base)),safe(duration,fallback.duration,1000),Math.max(1,Math.min(MAX_HEAT,cap)),
                    isOven?safe(efficiency,fallback.efficiency,1):0,timeMap,heatMap);
        }
    }
}
