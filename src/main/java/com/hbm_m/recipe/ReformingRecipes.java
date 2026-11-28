package com.hbm_m.recipe;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
/** All nine fixed source rows, denominated per100mB and20000HE operation. */
public final class ReformingRecipes {
    public static final int INPUT_AMOUNT=100,DURATION=1;public static final long POWER_PER_BATCH=20000,ENERGY_CAPACITY=1000000;
    private ReformingRecipes(){}
    public enum SourceRow {
        HEATINGOIL("heatingoil","naphtha",50,"petroleum",15,10),NAPHTHA("naphtha","reformate",50,"petroleum",15,10),
        NAPHTHA_CRACK("naphtha_crack","reformate",50,"aromatics",10,5),NAPHTHA_COKER("naphtha_coker","reformate",50,"reformgas",10,5),
        LIGHTOIL("lightoil","aromatics",50,"reformgas",10,15),LIGHTOIL_CRACK("lightoil_crack","aromatics",50,"reformgas",5,20),
        PETROLEUM("petroleum","unsaturateds",85,"reformgas",10,5),SOURGAS("sourgas","sulfuric_acid",75,"petroleum",10,15),
        CHOLESTEROL("cholesterol","estradiol",50,"reformgas",35,15);
        private final String input,first,second;private final int firstAmount,secondAmount,thirdAmount;
        SourceRow(String input,String first,int firstAmount,String second,int secondAmount,int thirdAmount){this.input=input;this.first=first;this.firstAmount=firstAmount;this.second=second;this.secondAmount=secondAmount;this.thirdAmount=thirdAmount;}
        public String inputId(){return "hbm_m:"+input;}public String firstId(){return "hbm_m:"+first;}public String secondId(){return "hbm_m:"+second;}public int firstAmount(){return firstAmount;}public int secondAmount(){return secondAmount;}public int thirdAmount(){return thirdAmount;}
        private Entry bind(){return new Entry(ResourceLocation.fromNamespaceAndPath("hbm_m","reforming/"+input),fluid(input),fluid(first),firstAmount,fluid(second),secondAmount,fluid("hydrogen"),thirdAmount);}
    }
    public record Entry(ResourceLocation id,Fluid input,Fluid first,int firstAmount,Fluid second,int secondAmount,Fluid third,int thirdAmount){
        public Entry{if(id==null||!id.getNamespace().equals("hbm_m")||!CompressorRecipes.validFluid(input)||!CompressorRecipes.validFluid(first)||!CompressorRecipes.validFluid(second)||!CompressorRecipes.validFluid(third)||firstAmount<1||firstAmount>24000||secondAmount<1||secondAmount>24000||thirdAmount<1||thirdAmount>24000)throw new IllegalArgumentException("Invalid bounded reformer row");}
    }
    private static Fluid fluid(String name){var id=ResourceLocation.fromNamespaceAndPath("hbm_m",name);if(!BuiltInRegistries.FLUID.containsKey(id))throw new IllegalStateException("Missing source reformer fluid "+id);return BuiltInRegistries.FLUID.get(id);}
    private static final class Table{static final List<Entry> ALL=Arrays.stream(SourceRow.values()).map(SourceRow::bind).toList();}
    public static List<Entry> all(){return Table.ALL;}public static @Nullable Entry resolve(Fluid fluid){for(var row:all())if(row.input()==fluid)return row;return null;}public static @Nullable Entry get(Fluid fluid){return resolve(fluid);}
}
