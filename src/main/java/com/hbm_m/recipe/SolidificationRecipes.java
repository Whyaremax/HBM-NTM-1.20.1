package com.hbm_m.recipe;

import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.trait.FT_Flammable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Final original catalog:20 static rows and27 trait-valued fuel rules.
 * Early BALEFIRE250 was overwritten by registerSFAuto in the original. */
public final class SolidificationRecipes {
    public static final int BASE_DURATION=100,BASE_POWER=250,TANK_CAPACITY=24_000;
    private SolidificationRecipes(){}
    private static ResourceLocation key(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static ResourceLocation recipeId(String name){return key("solidification/"+name.toLowerCase(Locale.ROOT));}
    /** Registry-independent source transcription for JVM contract tests. */
    public enum SourceRow {
        WATER("minecraft:water",1000,"minecraft:ice",1),
        LAVA("minecraft:lava",1000,"minecraft:obsidian",1),
        MERCURY("hbm_m:mercury",125,"hbm_m:nugget_mercury",1),
        BIOGAS("hbm_m:biogas",250,"hbm_m:biomass_compressed",4),
        SALIENT("hbm_m:salient",1280,"hbm_m:bio_wafer",8),
        ENDERJUICE("hbm_m:enderjuice",100,"minecraft:ender_pearl",1),
        WATZ("hbm_m:watz",1000,"hbm_m:mud_ingot",1),
        REDMUD("hbm_m:redmud",450,"minecraft:iron_ingot",1),
        SODIUM("hbm_m:sodium",100,"hbm_m:powder_sodium",1),
        LEAD("hbm_m:lead",100,"hbm_m:lead_ingot",1),
        SLOP("hbm_m:slop",250,"hbm_m:ore_oil_sand",1),
        OIL("hbm_m:crude_oil",200,"hbm_m:crude_tar",1),
        CRACKOIL("hbm_m:crackoil",200,"hbm_m:crack_tar",1),
        COALOIL("hbm_m:coaloil",200,"hbm_m:coal_tar",1),
        HEAVYOIL("hbm_m:heavyoil",150,"hbm_m:crude_tar",1),
        HEAVYOIL_VACUUM("hbm_m:heavyoil_vacuum",150,"hbm_m:crude_tar",1),
        BITUMEN("hbm_m:bitumen",100,"hbm_m:crude_tar",1),
        COALCREOSOTE("hbm_m:coalcreosote",200,"hbm_m:coal_tar",1),
        WOODOIL("hbm_m:woodoil",1000,"hbm_m:wood_tar",1),
        LUBRICANT("hbm_m:lubricant",100,"hbm_m:paraffin_tar",1);
        private final String inputId,outputId;private final int inputAmount,outputCount;
        SourceRow(String inputId,int inputAmount,String outputId,int outputCount){this.inputId=inputId;this.inputAmount=inputAmount;this.outputId=outputId;this.outputCount=outputCount;}
        public String inputId(){return inputId;}public int inputAmount(){return inputAmount;}
        public String outputId(){return outputId;}public int outputCount(){return outputCount;}
        private Entry bind(){return new Entry(recipeId(name()),fluid(inputId),inputAmount,stack(outputId,outputCount));}
    }
    /** Explicit original allowlist, never arbitrary third-party flammable fluids. */
    public enum FuelRow {
        SMEAR,HEATINGOIL,HEATINGOIL_VACUUM,RECLAIMED,PETROIL,NAPHTHA,NAPHTHA_CRACK,
        DIESEL,DIESEL_REFORM,DIESEL_CRACK,DIESEL_CRACK_REFORM,LIGHTOIL,LIGHTOIL_CRACK,
        LIGHTOIL_VACUUM,KEROSENE,KEROSENE_REFORM,SOURGAS,REFORMGAS,SYNGAS,PETROLEUM,
        LPG,BIOFUEL,AROMATICS,UNSATURATEDS,REFORMATE,XYLENE,BALEFIRE;
        public String inputId(){return "hbm_m:"+name().toLowerCase(Locale.ROOT);}
        public String outputId(){return this==BALEFIRE?"hbm_m:solid_fuel_bf":"hbm_m:solid_fuel";}
        public long targetTu(){return this==BALEFIRE?SolidifierFuelMath.BALEFIRE_TARGET_TU:SolidifierFuelMath.NORMAL_TARGET_TU;}
    }
    public record Entry(ResourceLocation id,Fluid input,int inputAmount,ItemStack output,long sourceEnergyPerBucket){
        public Entry(ResourceLocation id,Fluid input,int inputAmount,ItemStack output){this(id,input,inputAmount,output,0);}
        public Entry {
            if(id==null||!id.getNamespace().equals("hbm_m")||!CompressorRecipes.validFluid(input)||inputAmount<1||inputAmount>TANK_CAPACITY
                ||sourceEnergyPerBucket<0||output==null||output.isEmpty()||output.hasTag()||output.getCount()>output.getMaxStackSize())
                throw new IllegalArgumentException("Invalid bounded solidification recipe");
            output=output.copy();
        }
        @Override public ItemStack output(){return output.copy();}
        public boolean dynamic(){return sourceEnergyPerBucket>0;}
    }
    private static Fluid fluid(String id){var key=ResourceLocation.parse(id);if(!BuiltInRegistries.FLUID.containsKey(key))throw new IllegalStateException("Missing solidifier fluid "+id);return BuiltInRegistries.FLUID.get(key);}
    private static ItemStack stack(String id,int count){var key=ResourceLocation.parse(id);if(!BuiltInRegistries.ITEM.containsKey(key))throw new IllegalStateException("Missing solidifier item "+id);return new ItemStack(BuiltInRegistries.ITEM.get(key),count);}
    private static final class FuelBinding {
        final FuelRow source;final Fluid fluid;long energy=Long.MIN_VALUE;@Nullable Entry cached;
        FuelBinding(FuelRow source){this.source=source;this.fluid=fluid(source.inputId());}
        synchronized @Nullable Entry resolve(){
            var trait=FluidType.getTrait(fluid,FT_Flammable.class);long now=trait==null?0:trait.getHeatEnergy();
            if(now!=energy){
                energy=now;int amount=SolidifierFuelMath.inputAmount(source.targetTu(),now,TANK_CAPACITY);
                cached=amount==0?null:new Entry(recipeId(source.name()),fluid,amount,stack(source.outputId(),1),now);
            }
            return cached;
        }
    }
    private static final class Table {
        static final List<Entry> STATIC=Arrays.stream(SourceRow.values()).map(SourceRow::bind).toList();
        static final List<FuelBinding> FUEL=Arrays.stream(FuelRow.values()).map(FuelBinding::new).toList();
        static final Map<Fluid,Entry> BY_FLUID=new LinkedHashMap<>();
        static final Map<Fluid,FuelBinding> DYNAMIC=new LinkedHashMap<>();
        static {STATIC.forEach(row->BY_FLUID.put(row.input(),row));FUEL.forEach(row->DYNAMIC.put(row.fluid,row));}
    }
    /** Bounded UI/audit snapshot; machine resolve does not rebuild the full catalog. */
    public static List<Entry> all(){var rows=new ArrayList<>(Table.STATIC);for(var row:Table.FUEL){var entry=row.resolve();if(entry!=null)rows.add(entry);}return List.copyOf(rows);}
    public static @Nullable Entry get(ResourceLocation id){if(id==null)return null;for(var row:all())if(row.id().equals(id))return row;return null;}
    public static @Nullable Entry resolve(Fluid input){
        if(input==null)return null;
        var canonical=VanillaFluidEquivalence.forVanillaContainerFill(input);
        var fixed=Table.BY_FLUID.get(canonical);if(fixed!=null)return fixed;
        var fuel=Table.DYNAMIC.get(canonical);return fuel==null?null:fuel.resolve();
    }
    public static List<String> unsupportedSourceRows(){
        var reasons=new ArrayList<String>();
        for(var binding:Table.FUEL)if(binding.resolve()==null){
            var trait=FluidType.getTrait(binding.fluid,FT_Flammable.class);long energy=trait==null?0:trait.getHeatEnergy();
            reasons.add(binding.source.inputId()+": invalid/unprocessable FT_Flammable heat="+energy
                    +" TU/bucket; source target="+binding.source.targetTu()+" TU, 25% penalty/decimal rounding, tank limit="+TANK_CAPACITY
                    +"mB; missing/nonpositive traits, over-capacity batches and energy-underfunded rounding are disabled");
        }
        return List.copyOf(reasons);
    }
}
