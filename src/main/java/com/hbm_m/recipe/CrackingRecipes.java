package com.hbm_m.recipe;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** All twelve original passive catalytic-cracker rows; steam cost is not FE. */
public final class CrackingRecipes {
    public static final int DURATION=5,INPUT_AMOUNT=100,STEAM_AMOUNT=200,SPENT_AMOUNT=2,MAX_BATCHES=2;
    private CrackingRecipes(){}
    public enum SourceRow {
        OIL("crude_oil","crackoil",80,"petroleum",20),BITUMEN("bitumen","crude_oil",80,"aromatics",20),
        SMEAR("smear","naphtha",60,"petroleum",40),GAS("gas","petroleum",30,"unsaturateds",20),
        DIESEL("diesel","kerosene",40,"petroleum",30),DIESEL_CRACK("diesel_crack","kerosene",40,"petroleum",30),
        KEROSENE("kerosene","petroleum",60,"none",0),WOODOIL("woodoil","heatingoil",40,"aromatics",10),
        XYLENE("xylene","aromatics",80,"petroleum",20),HEATINGOIL_VACUUM("heatingoil_vacuum","heatingoil",80,"reformgas",20),
        REFORMATE("reformate","unsaturateds",40,"reformgas",60),BIOGAS("biogas","petroleum",20,"aromatics",20);
        private final String input,left,right;private final int leftAmount,rightAmount;
        SourceRow(String input,String left,int leftAmount,String right,int rightAmount){this.input=input;this.left=left;this.leftAmount=leftAmount;this.right=right;this.rightAmount=rightAmount;}
        public String inputId(){return "hbm_m:"+input;}public String leftId(){return "hbm_m:"+left;}public String rightId(){return "hbm_m:"+right;}
        public int leftAmount(){return leftAmount;}public int rightAmount(){return rightAmount;}
        private Entry bind(){return new Entry(ResourceLocation.fromNamespaceAndPath("hbm_m","cracking/"+input),fluid(input),fluid(left),leftAmount,fluid(right),rightAmount);}
    }
    public record Entry(ResourceLocation id,Fluid input,Fluid left,int leftAmount,Fluid right,int rightAmount){
        public Entry{if(id==null||!id.getNamespace().equals("hbm_m")||!CompressorRecipes.validFluid(input)||!CompressorRecipes.validFluid(left)||leftAmount<1||leftAmount>4000||right==null||rightAmount<0||rightAmount>4000||rightAmount>0&&!CompressorRecipes.validFluid(right)||rightAmount==0&&right!=com.hbm_m.inventory.fluid.ModFluids.NONE.getSource())throw new IllegalArgumentException("Invalid source cracking row");}
    }
    private static Fluid fluid(String path){var id=ResourceLocation.fromNamespaceAndPath("hbm_m",path);if(!BuiltInRegistries.FLUID.containsKey(id))throw new IllegalStateException("Missing cracking source fluid "+id);return BuiltInRegistries.FLUID.get(id);}
    private static final class Table{static final List<Entry> ALL=Arrays.stream(SourceRow.values()).map(SourceRow::bind).toList();}
    public static List<Entry> all(){return Table.ALL;}public static @Nullable Entry resolve(Fluid input){for(var row:all())if(row.input()==input)return row;return null;}public static @Nullable Entry get(Fluid input){return resolve(input);}
}
