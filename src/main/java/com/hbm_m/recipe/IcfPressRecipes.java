package com.hbm_m.recipe;

import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.IcfPelletItem;
import java.util.ArrayList;
import java.util.List;
import com.google.gson.JsonArray;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Source press components, not recipes which create free fuel from an arbitrary material tag. */
public final class IcfPressRecipes {
    public static final int FLUID_PER_COMPONENT=1_000,MUON_CREDIT=16;
    private IcfPressRecipes(){}
    public record Entry(IcfFuel primary,IcfFuel secondary,boolean muon){
        public Entry{if(primary==null||secondary==null||primary==secondary)throw new IllegalArgumentException("Distinct ICF components required");}
        public ResourceLocation id(){return ResourceLocation.fromNamespaceAndPath("hbm_m","icf_press/"+primary.id()+"_"+secondary.id()+(muon?"_muon":""));}
        public ItemStack output(){return IcfPelletItem.create(primary,secondary,muon);}
    }
    public static List<Entry> all(){var entries=new ArrayList<Entry>();for(var first:IcfFuel.values())for(var second:IcfFuel.values())
        if(first!=second){entries.add(new Entry(first,second,false));entries.add(new Entry(first,second,true));}return List.copyOf(entries);}
    public static @Nullable IcfFuel fuelForFluid(Fluid fluid){
        if(fluid==null)return null;
        for(var fuel:IcfFuel.values()){var source=fluidForFuel(fuel);if(source!=null&&source==fluid)return fuel;}return null;
    }
    public static @Nullable Fluid fluidForFuel(IcfFuel fuel){return switch(fuel){
        case HYDROGEN->ModFluids.HYDROGEN.getSource();case DEUTERIUM->ModFluids.DEUTERIUM.getSource();
        case TRITIUM->ModFluids.TRITIUM.getSource();case HELIUM3->ModFluids.HELIUM3.getSource();
        case HELIUM4->ModFluids.HELIUM4.getSource();case OXYGEN->ModFluids.OXYGEN.getSource();
        case CHLORINE->ModFluids.CHLORINE.getSource();default->null;
    };}
    public static @Nullable IcfFuel fuelForSolid(ItemStack stack){
        if(stack.isEmpty()||stack.is(Items.BARRIER)||stack.hasTag())return null;
        // Source MAT_GRAPHITE is a separate material, never raw coal/charcoal/carbon dust.
        if(stack.is(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","ingots/graphite"))))return IcfFuel.CARBON;
        var source=CrucibleSmeltingRecipes.resolve(stack);
        // Some genuine source ingots (Li/B/Na) have not needed modern molten recipes yet.
        // Their canonical ingot/full-dust forms still contain exactly one source unit.
        if(source==null){IcfFuel found=null;for(var fuel:List.of(IcfFuel.LITHIUM,IcfFuel.BERYLLIUM,IcfFuel.BORON,IcfFuel.SODIUM,IcfFuel.CALCIUM))
            if(solidInputs(fuel).test(stack)){if(found!=null&&found!=fuel)return null;found=fuel;}return found;}
        if(source.amountNinths()!=9_000)return null;
        MaterialType material=source.output();
        if(material==MaterialType.LITHIUM)return IcfFuel.LITHIUM;
        if(material==MaterialType.BERYLLIUM)return IcfFuel.BERYLLIUM;
        if(material==MaterialType.BORON)return IcfFuel.BORON;
        if(material==MaterialType.SODIUM)return IcfFuel.SODIUM;
        if(material==MaterialType.CALCIUM)return IcfFuel.CALCIUM;
        return null;
    }
    public static Ingredient solidInputs(IcfFuel fuel){
        if(fluidForFuel(fuel)!=null)return Ingredient.EMPTY;
        String name=fuel==IcfFuel.CARBON?"graphite":fuel.id();var choices=new JsonArray();
        choices.add(Ingredient.of(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","ingots/"+name))).toJson());
        if(fuel!=IcfFuel.CARBON)choices.add(Ingredient.of(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","dusts/"+name))).toJson());
        return Ingredient.fromJson(choices);
    }
}
