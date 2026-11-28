package com.hbm_m.recipe;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** Original FusionRecipes30-121. Fuel quantities are PER TICK; coproducts are PER CYCLE. */
public final class FusionRecipes {
    public static final int DEFAULT_MAGNET_POWER=25_000,DURATION=100;
    private FusionRecipes(){}
    public record FluidInput(Fluid fluid,int amount){
        public FluidInput {if(!CompressorRecipes.validFluid(fluid)||amount<1||amount>4000)throw new IllegalArgumentException("Invalid fusion fuel input");}
    }
    public record Entry(ResourceLocation id,List<FluidInput> inputs,long ignitionEnergy,long thermalOutput,double neutronFlux,int magnetPower,int duration,
                        List<ItemStack> itemOutputs,List<FluidStack> fluidOutputs,float red,float green,float blue){
        public Entry {
            Objects.requireNonNull(id);inputs=List.copyOf(inputs);
            validateScalars(ignitionEnergy,thermalOutput,neutronFlux,magnetPower,duration,red,green,blue);
            if(!id.getNamespace().equals("hbm_m")||inputs.isEmpty()||inputs.size()>3||inputs.stream().map(FluidInput::fluid).distinct().count()!=inputs.size()
                    ||itemOutputs.size()>1||fluidOutputs.size()>1||itemOutputs.isEmpty()&&fluidOutputs.isEmpty())throw new IllegalArgumentException("Invalid bounded fusion phase");
            itemOutputs=itemOutputs.stream().map(stack->{if(stack.isEmpty()||stack.hasTag()||stack.getCount()>stack.getMaxStackSize())throw new IllegalArgumentException("Invalid fusion solid coproduct");return stack.copy();}).toList();
            fluidOutputs=fluidOutputs.stream().map(stack->{if(stack.isEmpty()||stack.hasTag()||!CompressorRecipes.validFluid(stack.getFluid())||stack.getAmount()>4000)throw new IllegalArgumentException("Invalid fusion fluid coproduct");return stack.copy();}).toList();
        }
        @Override public List<ItemStack> itemOutputs(){return itemOutputs.stream().map(ItemStack::copy).toList();}
        @Override public List<FluidStack> fluidOutputs(){return fluidOutputs.stream().map(FluidStack::copy).toList();}
    }
    public static void validateScalars(long ignition,long thermal,double flux,int magnetPower,int duration,float red,float green,float blue){
        if(ignition<1||ignition>1_000_000_000||thermal<1||thermal>1_000_000_000||!Double.isFinite(flux)||flux<0||flux>1_000_000
                ||magnetPower<1||magnetPower>1_000_000_000||duration<1||duration>1_000_000)throw new IllegalArgumentException("Invalid bounded fusion energy/flux/cycle");
        for(float value:new float[]{red,green,blue})if(!Float.isFinite(value)||value<0||value>1)throw new IllegalArgumentException("Invalid plasma color");
    }
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static Fluid fluid(String path){var key=id(path);if(!BuiltInRegistries.FLUID.containsKey(key))throw new IllegalStateException("Missing original fusion fluid "+key);return BuiltInRegistries.FLUID.get(key);}
    private static FluidInput input(String path,int amount){return new FluidInput(fluid(path),amount);}
    private static Entry phase(String key,long ignition,long heat,double flux,float r,float g,float b,List<FluidInput> inputs,ItemStack item,String output){
        return new Entry(id("fusion/"+key),inputs,ignition,heat,flux,DEFAULT_MAGNET_POWER,DURATION,item.isEmpty()?List.of():List.of(item),
                output==null?List.of():List.of(new FluidStack(fluid(output),1000)),r,g,b);
    }
    private static final class Table {
        private static final List<Entry> ROWS=List.of(
                phase("dd",750_000,1_000_000,50,1,.2F,.2F,List.of(input("deuterium",20)),ItemStack.EMPTY,"helium4"),
                phase("do",250_000,1_250_000,50,1,.2F,.6F,List.of(input("deuterium",10),input("oxygen",10)),new ItemStack(ModItems.PELLET_CHARGED.get()),null),
                phase("dt",750_000,3_750_000,100,1,.2F,.6F,List.of(input("deuterium",10),input("tritium",10)),ItemStack.EMPTY,"helium4"),
                phase("tcl",2_500_000,6_250_000,500,.8F,.6F,.4F,List.of(input("tritium",10),input("chlorine",10)),new ItemStack(ModItems.POWDER_CHLOROPHYTE.get()),null),
                phase("h3",500_000,3_750_000,0,.2F,.2F,1,List.of(input("helium3",20)),ItemStack.EMPTY,"helium4"),
                phase("th4",875_000,4_000_000,500,.2F,.2F,1,List.of(input("tritium",10),input("helium4",10)),new ItemStack(ModItems.PELLET_CHARGED.get()),null),
                phase("cl",3_750_000,10_000_000,1000,1,.6F,.2F,List.of(input("chlorine",20)),new ItemStack(ModItems.POWDER_CHLOROPHYTE.get()),null),
                phase("dhc",10_000_000,25_000_000,2000,.2F,.8F,.8F,List.of(input("dhc",20)),new ItemStack(ModItems.POWDER_CHLOROPHYTE.get()),null),
                phase("bf",1_000_000,12_500_000,2000,.2F,1,.2F,List.of(input("balefire",15),input("amat",5)),new ItemStack(ModItems.POWDER_BALEFIRE.get()),null),
                phase("stellar",10_000_000,50_000_000,10000,1,.4F,.1F,List.of(input("stellar_flux",10)),new ItemStack(ModItems.getPowders(ModPowders.GOLD).get()),null));
    }
    public static List<Entry> all(){return Table.ROWS;}
    public static @Nullable Entry get(ResourceLocation id){return all().stream().filter(recipe->recipe.id().equals(id)).findFirst().orElse(null);}
}
