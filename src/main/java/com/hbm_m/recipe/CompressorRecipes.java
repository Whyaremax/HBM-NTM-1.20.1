package com.hbm_m.recipe;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** Original CompressorRecipes25-31, retaining pressure as real state, never as a new fluid identity. */
public final class CompressorRecipes {
    public static final int POWER_PER_TICK=2500,DEFAULT_DURATION=100,BASE_AMOUNT=1000,TANK_CAPACITY=16000;
    private CompressorRecipes(){}
    public enum SourceRow {
        PETROLEUM("petroleum_compression","petroleum",0,2000,"petroleum",1,2000,20),
        LPG("petroleum_lpg","petroleum",1,2000,"lpg",0,1000,20),
        BLOOD("blood_oil","blood",3,1000,"heavyoil",0,250,200),
        PERFLUOROMETHYL("perfluoromethyl_compression","perfluoromethyl",0,1000,"perfluoromethyl",1,1000,50),
        COLD_PERFLUOROMETHYL("perfluoromethyl_cooling","perfluoromethyl",1,1000,"perfluoromethyl_cold",0,1000,50);
        private final String key,input,output;private final int inputPressure,inputAmount,outputPressure,outputAmount,duration;
        SourceRow(String key,String input,int inputPressure,int inputAmount,String output,int outputPressure,int outputAmount,int duration){
            validateAmounts(inputPressure,inputAmount,outputPressure,outputAmount,duration);
            this.key=key;this.input=input;this.inputPressure=inputPressure;this.inputAmount=inputAmount;this.output=output;this.outputPressure=outputPressure;this.outputAmount=outputAmount;this.duration=duration;
        }
        public String key(){return key;}public String inputPath(){return input;}public String outputPath(){return output;}
        public int inputPressure(){return inputPressure;}public int inputAmount(){return inputAmount;}public int outputPressure(){return outputPressure;}public int outputAmount(){return outputAmount;}public int duration(){return duration;}
        public long energyCost(){return (long)duration*POWER_PER_TICK;}
        private Entry entry(){return new Entry(id("compressor/"+key),fluid(input),inputPressure,inputAmount,fluid(output),outputPressure,outputAmount,duration,false);}
    }
    public record Entry(ResourceLocation id,Fluid input,int inputPressure,int inputAmount,Fluid output,int outputPressure,int outputAmount,int duration,boolean generic){
        public Entry{
            Objects.requireNonNull(id,"id");validateAmounts(inputPressure,inputAmount,outputPressure,outputAmount,duration);
            if(!validFluid(input)||!validFluid(output))throw new IllegalArgumentException("Compressor requires registered non-empty source fluids");
            if(generic&&(input!=output||inputAmount!=BASE_AMOUNT||outputAmount!=BASE_AMOUNT||outputPressure!=inputPressure+1||duration!=DEFAULT_DURATION))throw new IllegalArgumentException("Invalid generic compression contract");
        }
        public long energyCost(){return (long)duration*POWER_PER_TICK;}
    }
    public static boolean validInputPressure(int pressure){return pressure>=0&&pressure<=4;}
    public static void validateAmounts(int inputPressure,int inputAmount,int outputPressure,int outputAmount,int duration){
        if(!validInputPressure(inputPressure)||outputPressure<0||outputPressure>5||inputAmount<1||inputAmount>TANK_CAPACITY||outputAmount<1||outputAmount>TANK_CAPACITY||duration<1||duration>1_000_000)throw new IllegalArgumentException("Invalid bounded compressor operation");
    }
    public static boolean validFluid(@Nullable Fluid fluid){
        if(fluid==null||fluid==Fluids.EMPTY||fluid instanceof FlowingFluid flowing&&flowing.getSource()!=fluid)return false;
        var key=BuiltInRegistries.FLUID.getKey(fluid);
        return key!=null&&BuiltInRegistries.FLUID.get(key)==fluid&&!key.equals(id("none"));
    }
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static Fluid fluid(String path){var key=id(path);if(!BuiltInRegistries.FLUID.containsKey(key))throw new IllegalStateException("Missing original compressor fluid "+key);return BuiltInRegistries.FLUID.get(key);}
    private static final class Table {private static final List<Entry> ROWS=Arrays.stream(SourceRow.values()).map(SourceRow::entry).toList();}
    public static List<Entry> all(){return Table.ROWS;}
    public static @Nullable Entry resolve(Fluid fluid,int pressure){
        if(!validInputPressure(pressure)||!validFluid(fluid))return null;
        for(var recipe:all())if(recipe.input()==fluid&&recipe.inputPressure()==pressure)return recipe;
        var key=BuiltInRegistries.FLUID.getKey(fluid);
        return new Entry(id("compressor/generic/"+key.getNamespace()+"/"+key.getPath()+"/"+pressure),fluid,pressure,BASE_AMOUNT,fluid,pressure+1,BASE_AMOUNT,DEFAULT_DURATION,true);
    }
}
