package com.hbm_m.compat.jei;

import com.hbm_m.inventory.recipes.SolderingRecipes;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.List;

//? if forge {
public class SolderingStationJeiRecipe {

    private final List<List<ItemStack>> toppings;
    private final List<List<ItemStack>> pcb;
    private final List<List<ItemStack>> solder;
    private final ItemStack output;
    private final int duration;private final long power;
    private final @org.jetbrains.annotations.Nullable SolderingRecipes.FluidRequirement fluid;

    public SolderingStationJeiRecipe(SolderingRecipes.SolderingRecipe recipe) {
        this.toppings = Arrays.stream(recipe.toppings)
                .map(SolderingStationJeiRecipe::bound).toList();
        this.pcb = Arrays.stream(recipe.pcb)
                .map(SolderingStationJeiRecipe::bound).toList();
        this.solder = Arrays.stream(recipe.solder)
                .map(SolderingStationJeiRecipe::bound).toList();
        this.output = recipe.output.copy();
        this.fluid  = recipe.fluid;
        duration=recipe.duration;power=recipe.consumption;
    }
    private static List<ItemStack> bound(SolderingRecipes.SolderingIngredient input){return com.hbm_m.client.gui.PlasmaForgeGuiRendering.bound(input.ingredient()).stream().map(stack->{stack.setCount(input.count());return stack;}).toList();}
    public int getDuration(){return duration;}public long getPower(){return power;}

    public List<List<ItemStack>> getToppings() { return toppings; }
    public List<List<ItemStack>> getPcb()      { return pcb;      }
    public List<List<ItemStack>> getSolder()   { return solder;   }
    public ItemStack getOutput()               { return output.copy();   }
    public @org.jetbrains.annotations.Nullable SolderingRecipes.FluidRequirement getFluid() { return fluid; }

    public static List<SolderingStationJeiRecipe> fromRecipes() {
        return SolderingRecipes.recipes.stream()
                .map(SolderingStationJeiRecipe::new)
                .toList();
    }
}
//?} else {
/*public final class SolderingStationJeiRecipe { private SolderingStationJeiRecipe() {} }
*///?}
