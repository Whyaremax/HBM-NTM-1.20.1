package com.hbm_m.datagen.recipes;

import com.google.gson.JsonObject;
import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.ModRecipes;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.common.Tags;

final class ClassicArmorRecipes {
    private ClassicArmorRecipes() {}

    static void generate(Consumer<FinishedRecipe> writer, List<Item> titanium) {
        var t51 = List.of(ModItems.T51_HELMET.get(), ModItems.T51_CHESTPLATE.get(),
                ModItems.T51_LEGGINGS.get(), ModItems.T51_BOOTS.get());
        var ajr = List.of(ModItems.AJR_HELMET.get(), ModItems.AJR_CHESTPLATE.get(),
                ModItems.AJR_LEGGINGS.get(), ModItems.AJR_BOOTS.get());
        var ajro = List.of(ModItems.AJRO_HELMET.get(), ModItems.AJRO_CHESTPLATE.get(),
                ModItems.AJRO_LEGGINGS.get(), ModItems.AJRO_BOOTS.get());
        var plastic = Ingredient.merge(List.of(
                ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.POLYMER).get()),
                ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.BAKELITE).get())));
        armor(writer, titanium, t51, ModItems.PLATE_ARMOR_TITANIUM.get(), ModItems.MOTOR.get(),
                ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.RUBBER).get()));
        armor(writer, titanium, ajr, ModItems.PLATE_ARMOR_AJR.get(), ModItems.MOTOR_DESH.get(), plastic);
        for (int i = 0; i < ajr.size(); i++) {
            Item source = ajr.get(i);
            ShapelessRecipeBuilder.shapeless(RecipeCategory.COMBAT, ajro.get(i))
                    .requires(source).requires(Tags.Items.DYES_RED).requires(Tags.Items.DYES_BLACK)
                    .unlockedBy("has_armor", InventoryChangeTrigger.TriggerInstance.hasItems(source))
                    .save(data -> writer.accept(new RecolorData(data)), id(ajro.get(i)));
        }
    }

    private static void armor(Consumer<FinishedRecipe> writer, List<Item> titanium, List<Item> output,
            Item plate, Item motor, Ingredient liner) {
        for (int i = 0; i < output.size(); i++) {
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, output.get(i))
                    .define('P', plate).define('B', titanium.get(i));
            switch (i) {
                case 0 -> recipe.pattern("PPC").pattern("PBP").pattern("IXI")
                        .define('C', ForgeMaterialCompat.ingredient(ModItems.ANALOG_CIRCUIT.get()))
                        .define('I', liner).define('X', ModItems.GAS_MASK_M65.get());
                case 1 -> recipe.pattern("MPM").pattern("TBT").pattern("PPP")
                        .define('M', motor).define('T', ModItems.GAS_EMPTY.get());
                case 2 -> recipe.pattern("MPM").pattern("PBP").pattern("P P").define('M', motor);
                case 3 -> recipe.pattern("P P").pattern("PBP");
                default -> throw new IllegalArgumentException("Unexpected armor slot " + i);
            }
            recipe.unlockedBy("has_plating", InventoryChangeTrigger.TriggerInstance.hasItems(plate))
                    .save(writer, id(output.get(i)));
        }
    }

    private static ResourceLocation id(Item item) {
        return ResourceLocation.fromNamespaceAndPath("hbm_m", "armor/" + BuiltInRegistries.ITEM.getKey(item).getPath());
    }

    private record RecolorData(FinishedRecipe base) implements FinishedRecipe {
        @Override public void serializeRecipeData(JsonObject json) { base.serializeRecipeData(json); }
        @Override public ResourceLocation getId() { return base.getId(); }
        @Override public RecipeSerializer<?> getType() { return ModRecipes.AJRO_RECOLOR_SERIALIZER.get(); }
        @Override public JsonObject serializeAdvancement() { return base.serializeAdvancement(); }
        @Override public ResourceLocation getAdvancementId() { return base.getAdvancementId(); }
    }
}
