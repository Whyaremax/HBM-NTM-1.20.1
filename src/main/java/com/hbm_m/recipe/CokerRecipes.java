package com.hbm_m.recipe;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.trait.FT_Flammable;
import com.hbm_m.inventory.fluid.trait.FT_Combustible;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;
/** Original24petroleum-coke fuels, wood-oil charcoal and eight fixed material rows. */
public final class CokerRecipes {
    private CokerRecipes(){}
    public enum FuelRow {
        HEAVYOIL("oil_coker"),HEAVYOIL_VACUUM("reformate"),COALCREOSOTE("naphtha_coker"),SMEAR("oil_coker"),HEATINGOIL("oil_coker"),HEATINGOIL_VACUUM("oil_coker"),RECLAIMED("naphtha_coker"),NAPHTHA("naphtha_coker"),NAPHTHA_DS("naphtha_coker"),NAPHTHA_CRACK("naphtha_coker"),DIESEL("naphtha_coker"),DIESEL_REFORM("naphtha_coker"),DIESEL_CRACK("gas_coker"),DIESEL_CRACK_REFORM("gas_coker"),LIGHTOIL("gas_coker"),LIGHTOIL_DS("gas_coker"),LIGHTOIL_CRACK("gas_coker"),LIGHTOIL_VACUUM("gas_coker"),BIOFUEL("gas_coker"),AROMATICS("gas_coker"),REFORMATE("gas_coker"),XYLENE("gas_coker"),FISHOIL("mercury"),SUNFLOWEROIL("gas_coker"),WOODOIL("gas_coker");
        final String byproduct;FuelRow(String byproduct){this.byproduct=byproduct;}public String inputId(){return "hbm_m:"+name().toLowerCase(java.util.Locale.ROOT);}public String byproductId(){return "hbm_m:"+byproduct;}public long targetEnergy(){return this==WOODOIL?340000:820000;}
    }
    public record Entry(ResourceLocation id,Fluid input,int inputAmount,ItemStack output,@Nullable Fluid byproduct,int byproductAmount,long sourceFlammable,long sourceCombustible){
        public Entry{if(id==null||!id.getNamespace().equals("hbm_m")||!CompressorRecipes.validFluid(input)||inputAmount<1||inputAmount>16000||output==null||output.isEmpty()||output.hasTag()||output.getCount()>output.getMaxStackSize()||byproduct==null!=(byproductAmount==0)||byproduct!=null&&!CompressorRecipes.validFluid(byproduct)||byproductAmount<0||byproductAmount>8000||sourceFlammable<0||sourceCombustible<0)throw new IllegalArgumentException("Invalid bounded coker recipe");output=output.copy();}
        @Override public ItemStack output(){return output.copy();}public boolean dynamic(){return sourceFlammable>0||sourceCombustible>0;}public long sourceEnergyPerBucket(){return Math.max(sourceFlammable,sourceCombustible);}public long sourceFlammableTu(){return sourceFlammable;}public long sourceCombustibleTu(){return sourceCombustible;}
    }
    private static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath("hbm_m","coker/"+name);}
    private static Fluid fluid(String name){var key=ResourceLocation.fromNamespaceAndPath("hbm_m",name);if(!BuiltInRegistries.FLUID.containsKey(key))throw new IllegalStateException("Missing source coker fluid "+key);return BuiltInRegistries.FLUID.get(key);}
    private static final class Binding {
        final FuelRow row;final Fluid input;long flammable=Long.MIN_VALUE,combustible=Long.MIN_VALUE;@Nullable Entry cached;
        Binding(FuelRow row){this.row=row;input=fluid(row.name().toLowerCase(java.util.Locale.ROOT));}
        synchronized @Nullable Entry resolve(){var f=FluidType.getTrait(input,FT_Flammable.class);var c=FluidType.getTrait(input,FT_Combustible.class);long a=f==null?0:Math.max(0,f.getHeatEnergy()),b=c==null?0:Math.max(0,c.getCombustionEnergy());if(a!=flammable||b!=combustible){flammable=a;combustible=b;int amount=CokerProcess.fuelAmount(row.targetEnergy(),Math.max(a,b));cached=amount==0?null:new Entry(id(row.name().toLowerCase(java.util.Locale.ROOT)),input,amount,new ItemStack(row==FuelRow.WOODOIL?Items.CHARCOAL:ModItems.PETROLEUM_COKE.get()),fluid(row.byproduct),Math.max(10,amount/10),a,b);}return cached;}
    }
    private static Entry fixed(String input,int amount,ItemStack output,@Nullable String byproduct,int byAmount){return new Entry(id(input),fluid(input),amount,output,byproduct==null?null:fluid(byproduct),byAmount,0,0);}
    private static final class Table {
        static final List<Entry> STATIC=List.of(
            fixed("watz",4000,new ItemStack(ModItems.getIngot(ModIngots.MUD).get(),4),null,0),
            fixed("redmud",450,new ItemStack(Items.IRON_INGOT),"mercury",50),
            fixed("bitumen",16000,new ItemStack(ModItems.PETROLEUM_COKE.get()),"oil_coker",1600),
            fixed("lubricant",12000,new ItemStack(ModItems.PETROLEUM_COKE.get()),"oil_coker",1200),
            fixed("calcium_solution",125,new ItemStack(ModItems.getPowder(ModIngots.CALCIUM).get()),"spentsteam",100),
            fixed("sourgas",1000,new ItemStack(ModItems.SULFUR.get()),"gas_coker",150),
            fixed("slop",1000,new ItemStack(ModItems.getPowders(ModPowders.LIMESTONE).get()),"colloid",250),
            fixed("vitriol",4000,new ItemStack(ModItems.getPowders(ModPowders.IRON).get()),"sulfuric_acid",500));
        static final List<Binding> DYNAMIC=Arrays.stream(FuelRow.values()).map(Binding::new).toList();
        static final Map<Fluid,Entry> FIXED=new java.util.HashMap<>();static final Map<Fluid,Binding> FUEL=new java.util.HashMap<>();static{STATIC.forEach(row->FIXED.put(row.input(),row));DYNAMIC.forEach(row->FUEL.put(row.input,row));}
    }
    public static List<Entry> all(){var rows=new ArrayList<>(Table.STATIC);for(var row:Table.DYNAMIC){var entry=row.resolve();if(entry!=null)rows.add(entry);}return List.copyOf(rows);}
    public static @Nullable Entry resolve(Fluid input){var fixed=Table.FIXED.get(input);if(fixed!=null)return fixed;var dynamic=Table.FUEL.get(input);return dynamic==null?null:dynamic.resolve();}public static @Nullable Entry get(Fluid input){return resolve(input);}
    public static List<String> unsupportedSourceRows(){var disabled=new ArrayList<String>();for(var binding:Table.DYNAMIC)if(binding.resolve()==null){var f=FluidType.getTrait(binding.input,FT_Flammable.class);var c=FluidType.getTrait(binding.input,FT_Combustible.class);long energy=Math.max(f==null?0:f.getHeatEnergy(),c==null?0:c.getCombustionEnergy());disabled.add(binding.row.inputId()+": "+(energy<=0?"missing/nonpositive source fuel traits":"source-rounded quantity is zero or exceeds the16000mB feed capacity"));}return List.copyOf(disabled);}
}
