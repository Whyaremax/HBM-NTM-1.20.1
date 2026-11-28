package com.hbm_m.datagen.recipes;

import java.util.function.Consumer;

import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.HazmatKitItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;

import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.crafting.StrictNBTIngredient;

public final class ProtectiveEquipmentRecipes {
    private ProtectiveEquipmentRecipes() {}

    static void generate(Consumer<FinishedRecipe> out) {
        Item fluorite = ModItems.FLUORITE.get();
        // Legacy fluorite is F.dust(); the input is fluorite, not a new fluorine item.
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, ModItems.PILL_IODINE.get(), 8)
                .pattern("IF").define('I', tag("dusts/iodine")).define('F', tag("dusts/fluorite")),
                ModItems.getPowder(ModIngots.IODINE).get());
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.RADX.get())
                .requires(tag("dusts/coal")).requires(tag("dusts/coal")).requires(tag("dusts/fluorite")), fluorite);
        generateRadaway(out);

        Item tape = ModItems.DUCTTAPE.get();
        var rubber = tag("ingots/rubber");
        var iron = tag("plates/iron");
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.ATTACHMENT_MASK.get())
                .pattern("TRT").pattern("RGR").pattern(" I ")
                .define('T', tape).define('R', rubber).define('G', Tags.Items.GLASS_PANES).define('I', iron), tape);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.ATTACHMENT_MASK_MONO.get())
                .pattern(" T ").pattern("TRT").pattern(" I ").define('T', tape).define('R', rubber).define('I', iron), tape);

        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.PAINT_CLADDING.get())
                .requires(tag("nuggets/lead")).requires(tag("nuggets/lead")).requires(tag("nuggets/lead")).requires(tag("nuggets/lead"))
                .requires(Items.CLAY_BALL).requires(Items.GLASS_BOTTLE), ModItems.NUGGET_LEAD.get());
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.RUBBER_CLADDING.get())
                .pattern("RCR").pattern("CTC").pattern("RCR").define('R', rubber).define('C', tag("dusts/coal")).define('T', tape), tape);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.DESH_CLADDING.get())
                .pattern("TPT").pattern("PBP").pattern("TPT")
                .define('T', tape).define('P', tag("plates/desh")).define('B', ModItems.LEAD_CLADDING.get()), ModItems.LEAD_CLADDING.get());
        // Four 9-nugget ingots in the source; six 6-nugget billets here avoid another material ID.
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.GHIORSIUM_CLADDING.get())
                .requires(ModItems.BILLET_GH336.get(), 6).requires(tape, 2).requires(ModItems.DESH_CLADDING.get()), ModItems.BILLET_GH336.get());

        for (Item item : new Item[]{ModItems.HAZMAT_KIT.get(), ModItems.HAZMAT_RED_KIT.get(), ModItems.HAZMAT_GREY_KIT.get()}) {
            var suit = ((HazmatKitItem) item).unpackedPieces();
            var packing = ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, item).requires(Items.PAPER);
            for (var piece : suit) packing.requires(StrictNBTIngredient.of(piece));
            save(out, packing, suit.get(0).getItem());
        }
    }

    private static void generateRadaway(Consumer<FinishedRecipe> out) {
        var emptyBag = ModItems.IV_EMPTY.get();
        var bloodBag = ModItems.IV_BLOOD.get();
        var regular = ModItems.RADAWAY.get();
        var strong = ModItems.RADAWAY_STRONG.get();
        var glowingMushroom = ModBlocks.MUSH.get();
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, emptyBag, 4).pattern("R").pattern("I").pattern("R")
                .define('R', tag("ingots/rubber")).define('I', tag("plates/iron")),
                ModItems.getIngot(ModIngots.RUBBER).get());
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, regular)
                .requires(bloodBag).requires(tag("dusts/coal")).requires(Items.PUMPKIN_SEEDS), bloodBag);
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, strong)
                .requires(regular).requires(glowingMushroom), regular);
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.RADAWAY_FLUSH.get())
                .requires(strong).requires(tag("dusts/iodine")), strong);
        // Legacy waste soil mutated planted mushrooms. Modern fallout is the supported substrate.
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, glowingMushroom)
                .requires(Ingredient.of(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM)).requires(ModItems.FALLOUT.get()),
                ModItems.FALLOUT.get());
    }

    private static TagKey<Item> tag(String name) {
        return ForgeMaterialCompat.itemTag(ResourceLocation.fromNamespaceAndPath("forge", name));
    }

    private static void save(Consumer<FinishedRecipe> out, RecipeBuilder recipe, ItemLike unlock) {
        var itemId = BuiltInRegistries.ITEM.getKey(recipe.getResult());
        recipe.unlockedBy("has_material", InventoryChangeTrigger.TriggerInstance.hasItems(unlock))
                .save(out, ResourceLocation.fromNamespaceAndPath(itemId.getNamespace(), "armor/" + itemId.getPath()));
    }
}
