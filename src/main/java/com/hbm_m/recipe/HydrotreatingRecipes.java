package com.hbm_m.recipe;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
/** Exact six original100mB oil + pressure-one hydrogen source rows. */
public final class HydrotreatingRecipes {
    public static final int INPUT_AMOUNT=100,INPUT_PRESSURE=0,HYDROGEN_PRESSURE=1,DURATION=2;public static final long POWER_PER_BATCH=20000;
    private HydrotreatingRecipes(){}
    public enum SourceRow {
        OIL("crude_oil",5,"oil_ds",90,15),CRACKOIL("crackoil",5,"crackoil_ds",90,15),GAS("gas",5,"petroleum",80,15),DIESEL_CRACK("diesel_crack",10,"diesel",80,30),DIESEL_CRACK_REFORM("diesel_crack_reform",10,"diesel_reform",80,30),COALOIL("coaloil",10,"coalgas",80,15);
        final String input,output;final int hydrogen,first,second;SourceRow(String input,int hydrogen,String output,int first,int second){this.input=input;this.hydrogen=hydrogen;this.output=output;this.first=first;this.second=second;}public String inputId(){return "hbm_m:"+input;}public int hydrogenAmount(){return hydrogen;}public int firstAmount(){return first;}public int secondAmount(){return second;}
        private Entry bind(){return new Entry(ResourceLocation.fromNamespaceAndPath("hbm_m","hydrotreating/"+input),fluid(input),hydrogen,1,fluid(output),first,fluid("sourgas"),second);}
    }
    public record Entry(ResourceLocation id,Fluid input,int hydrogenAmount,int hydrogenPressure,Fluid first,int firstAmount,Fluid second,int secondAmount){public Entry{if(id==null||!id.getNamespace().equals("hbm_m")||!CompressorRecipes.validFluid(input)||!CompressorRecipes.validFluid(first)||!CompressorRecipes.validFluid(second)||hydrogenAmount<1||hydrogenAmount>64000||hydrogenPressure!=1||firstAmount<1||firstAmount>24000||secondAmount<1||secondAmount>24000)throw new IllegalArgumentException("Invalid source hydrotreating row");}}
    private static Fluid fluid(String name){var key=ResourceLocation.fromNamespaceAndPath("hbm_m",name);if(!BuiltInRegistries.FLUID.containsKey(key))throw new IllegalStateException("Missing hydrotreating fluid "+key);return BuiltInRegistries.FLUID.get(key);}
    private static final class Defaults{static final List<Entry> ROWS=java.util.Arrays.stream(SourceRow.values()).map(SourceRow::bind).toList();}
    public static List<Entry> all(){return Defaults.ROWS;}public static @Nullable Entry resolve(Fluid input){for(var row:all())if(row.input()==input)return row;return null;}public static @Nullable Entry get(Fluid input){return resolve(input);}
}
