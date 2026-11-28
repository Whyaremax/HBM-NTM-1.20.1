package com.hbm_m.recipe;

import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.trait.FT_Flammable;
import com.hbm_m.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** Actual electric PyroOven source rows. Tar deliberately retains BOTH declared gases:
 * the original single-output setter accidentally discarded the hydrogen declaration. */
public final class PyroOvenRecipes {
    public static final int TANK_CAPACITY=24000;
    public static final long BASE_POWER=10000;
    public record FluidAmount(Fluid fluid,int amount){
        public FluidAmount {if(!CompressorRecipes.validFluid(fluid)||amount<1||amount>TANK_CAPACITY)throw new IllegalArgumentException("Invalid pyro fluid");}
        public FluidStack stack(){return new FluidStack(fluid,amount);}
    }
    public record Entry(ResourceLocation id,@Nullable Ingredient input,int inputCount,@Nullable FluidAmount fluidInput,
                        List<FluidAmount> fluidOutputs,ItemStack output,int duration,long sourceEnergyPerBucket) {
        public Entry(ResourceLocation id,@Nullable Ingredient input,int inputCount,@Nullable FluidAmount fluidInput,
                     List<FluidAmount> fluidOutputs,ItemStack output,int duration){
            this(id,input,inputCount,fluidInput,fluidOutputs,output,duration,0);
        }
        public Entry {
            if(id==null||duration<1||duration>1000000||sourceEnergyPerBucket<0||inputCount<0||inputCount>64||input==null!=(inputCount==0)||fluidOutputs.size()>2||input==null&&fluidInput==null)
                throw new IllegalArgumentException("Invalid pyro recipe");
            fluidOutputs=List.copyOf(fluidOutputs);output=output.copy();
            if(output.getCount()>64||output.isEmpty()&&fluidOutputs.isEmpty())throw new IllegalArgumentException("Invalid pyro output");
        }
        @Override public ItemStack output(){return output.copy();}
        public boolean accepts(ItemStack stack){return input==null?stack.isEmpty():!stack.isEmpty()&&!stack.hasTag()&&input.test(stack);}
        public long energyCost(){return BASE_POWER*duration;}
    }
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static @Nullable Fluid fluid(String path){var key=id(path);return BuiltInRegistries.FLUID.containsKey(key)?BuiltInRegistries.FLUID.get(key):null;}
    private static ItemStack item(String path){var key=id(path);return BuiltInRegistries.ITEM.containsKey(key)?new ItemStack(BuiltInRegistries.ITEM.get(key)):ItemStack.EMPTY;}
    private static Ingredient tag(String path){return Ingredient.of(TagKey.create(net.minecraft.core.registries.Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path)));}
    private static Ingredient either(Item item,String path){return Ingredient.fromValues(java.util.stream.Stream.of(new Ingredient.ItemValue(new ItemStack(item)),new Ingredient.TagValue(TagKey.create(net.minecraft.core.registries.Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path)))));}
    private static final class FuelBinding {
        final SolidificationRecipes.FuelRow source;final Fluid fluid;long heat=Long.MIN_VALUE;@Nullable Entry cached;
        FuelBinding(SolidificationRecipes.FuelRow source){this.source=source;this.fluid=BuiltInRegistries.FLUID.get(ResourceLocation.parse(source.inputId()));}
        synchronized @Nullable Entry resolve(){
            var trait=FluidType.getTrait(fluid,FT_Flammable.class);long now=trait==null?0:trait.getHeatEnergy();
            if(now!=heat){
                heat=now;cached=null;
                if(now<=0||!CompressorRecipes.validFluid(fluid))return null;
                // Original PyroOven registerSFAuto intentionally uses0.5, NOT Solidifier's1.25.
                long n=source.targetTu()*500L/now;
                if(n>10000)n-=n%1000;else if(n>1000)n-=n%100;else if(n>100)n-=n%10;n=Math.max(n,1);
                if(n<=TANK_CAPACITY)cached=new Entry(id("pyrooven/solid_fuel/"+source.name().toLowerCase(java.util.Locale.ROOT)),
                        null,0,new FluidAmount(fluid,(int)n),List.of(),item(source.outputId().substring("hbm_m:".length())),60,now);
            }
            return cached;
        }
    }
    private static final class Table {
        static final List<Entry> STATIC=build();
        static final List<FuelBinding> FUEL=java.util.Arrays.stream(SolidificationRecipes.FuelRow.values()).map(FuelBinding::new).toList();
        static final java.util.Map<Fluid,FuelBinding> BY_FLUID=new java.util.HashMap<>();
        static{FUEL.forEach(row->BY_FLUID.put(row.fluid,row));}
    }
    public static List<Entry> all(){var rows=new ArrayList<>(Table.STATIC);for(var binding:Table.FUEL){var row=binding.resolve();if(row!=null)rows.add(row);}return List.copyOf(rows);}
    public static @Nullable Entry get(ResourceLocation id){for(var r:all())if(r.id().equals(id))return r;return null;}
    public static @Nullable Entry resolve(ItemStack input,Fluid selected){
        for(var r:Table.STATIC)if(r.accepts(input)&&(r.fluidInput()==null||com.hbm_m.api.fluids.VanillaFluidEquivalence.sameSubstance(r.fluidInput().fluid(),selected)))return r;
        var fuel=input.isEmpty()?Table.BY_FLUID.get(selected):null;return fuel==null?null:fuel.resolve();
    }
    public static List<String> unsupportedSourceRows(){return List.of("Typed bedrock BASE/PRIMARY/SULFURIC/SOLVENT/RAD roasting: original grade identity and roasted products are not yet restored; no generic fragment substitution.");}
    private static void add(List<Entry> rows,String key,int duration,Ingredient input,int count,String cold,int amount,ItemStack output,Object... gases){
        FluidAmount in=null;if(cold!=null){var f=fluid(cold);if(!CompressorRecipes.validFluid(f))return;in=new FluidAmount(f,amount);}
        List<FluidAmount> out=new ArrayList<>();for(int i=0;i<gases.length;i+=2){var f=fluid((String)gases[i]);if(!CompressorRecipes.validFluid(f))return;out.add(new FluidAmount(f,(int)gases[i+1]));}
        rows.add(new Entry(id("pyrooven/"+key),input,count,in,out,output,duration));
    }
    private static List<Entry> build(){
        List<Entry> rows=new ArrayList<>();
        add(rows,"tar_soot",40,either(ModItems.COAL_TAR.get(),"tar"),4,null,0,new ItemStack(ModItems.SOOT_POWDER.get()),"carbondioxide",1000,"hydrogen",250);
        add(rows,"biomass_syngas",100,Ingredient.of(ModItems.BIOMASS.get()),4,null,0,new ItemStack(Items.CHARCOAL),"syngas",1000);
        add(rows,"tungsten_carbide",300,tag("dusts/tungsten"),1,"syngas",2000,new ItemStack(ModItems.INGOT_TUNGSTEN_CARBIDE.get()),"spentsteam",1000);
        Ingredient[] coals={either(Items.COAL,"gems/coal"),tag("dusts/coal"),tag("gems/coke")};String[] keys={"coal","coal_dust","coke"};
        for(int i=0;i<3;i++){
            add(rows,keys[i]+"_syngas",100,coals[i],1,"steam",i==2?250:500,ItemStack.EMPTY,"syngas",1000);
            if(i<2)add(rows,keys[i]+"_oil",100,coals[i],1,"hydrogen",500,ItemStack.EMPTY,"heavyoil",1000);
            add(rows,keys[i]+"_gas",50,coals[i],1,"heavyoil",500,ItemStack.EMPTY,"coalgas",1000);
        }
        add(rows,"coker_reforming",60,null,0,"gas_coker",4000,ItemStack.EMPTY,"reformgas",100);
        var graphite=item("graphite_ingot");if(!graphite.isEmpty())add(rows,"gas_cracking",60,null,0,"gas",12000,graphite,"hydrogen",8000);
        return List.copyOf(rows);
    }
    public static int duration(Entry recipe,int speed,int overdrive){return Math.max(1,(recipe.duration()-Math.max(0,Math.min(3,speed))*(recipe.duration()/4))/(Math.max(0,Math.min(3,overdrive))*2+1));}
    public static long power(int speed,int power,int overdrive){long multiplier=Math.max(0,Math.min(3,speed))+2L*Math.max(0,Math.min(3,overdrive))+1;return BASE_POWER*multiplier*multiplier/(Math.max(0,Math.min(3,power))+1);}
}

