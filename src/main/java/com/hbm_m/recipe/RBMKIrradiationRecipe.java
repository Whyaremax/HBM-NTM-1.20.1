package com.hbm_m.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;

/** Neutron-driven material processing using interchangeable recipe ingredients. */
public record RBMKIrradiationRecipe(ResourceLocation id, Ingredient input, ItemStack output,
                                    FluidStack fluid, double neutronCost) implements Recipe<Container> {
    public RBMKIrradiationRecipe {
        if (!Double.isFinite(neutronCost) || neutronCost <= 0 || (output.isEmpty() && fluid.isEmpty()))
            throw new IllegalArgumentException("Irradiation requires a positive neutron cost and an output");
    }
    @Override public boolean matches(Container inv, Level level) { return input.test(inv.getItem(0)); }
    @Override public ItemStack assemble(Container inv, RegistryAccess access) { return output.copy(); }
    @Override public ItemStack getResultItem(RegistryAccess access) { return output.copy(); }
    @Override public ResourceLocation getId() { return id; }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public boolean isSpecial() { return true; }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, input); }
    @Override public RecipeSerializer<?> getSerializer() { return Serializer.INSTANCE; }
    @Override public RecipeType<?> getType() { return Type.INSTANCE; }
    public static final class Type implements RecipeType<RBMKIrradiationRecipe> { public static final Type INSTANCE = new Type(); }
    public static final class Serializer implements RecipeSerializer<RBMKIrradiationRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public RBMKIrradiationRecipe fromJson(ResourceLocation id, JsonObject json) {
            ItemStack item = json.has("result") ? ShapedRecipe.itemStackFromJson(json.getAsJsonObject("result")) : ItemStack.EMPTY;
            FluidStack fluid = json.has("fluid") ? new FluidStack(
                    net.minecraft.core.registries.BuiltInRegistries.FLUID.get(new ResourceLocation(GsonHelper.getAsString(json.getAsJsonObject("fluid"), "fluid"))),
                    GsonHelper.getAsInt(json.getAsJsonObject("fluid"), "amount")) : FluidStack.EMPTY;
            return new RBMKIrradiationRecipe(id, Ingredient.fromJson(json.get("ingredient")), item, fluid,
                    GsonHelper.getAsDouble(json, "neutrons", 10000));
        }
        @Override public RBMKIrradiationRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new RBMKIrradiationRecipe(id, Ingredient.fromNetwork(buf), buf.readItem(), buf.readFluidStack(), buf.readDouble());
        }
        @Override public void toNetwork(FriendlyByteBuf buf, RBMKIrradiationRecipe recipe) {
            recipe.input.toNetwork(buf); buf.writeItem(recipe.output); buf.writeFluidStack(recipe.fluid); buf.writeDouble(recipe.neutronCost);
        }
    }
}
