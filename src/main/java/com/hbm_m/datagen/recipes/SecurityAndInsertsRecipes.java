package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.Tags;

import java.util.function.Consumer;

final class SecurityAndInsertsRecipes {
    private SecurityAndInsertsRecipes() {}

    static void generate(Consumer<FinishedRecipe> out) {
        var kevlar = ModItems.PLATE_KEVLAR.get();
        var steel = ModItems.PLATE_STEEL.get();
        var tape = ModItems.DUCTTAPE.get();
        var rubber = forge("ingots/rubber");
        var plastic = forge("ingots/plastic");
        save(out, gear(ModItems.SECURITY_HELMET.get(), "SSS", "IGI").define('S', forge("plates/steel"))
                .define('I', rubber).define('G', Tags.Items.GLASS_PANES), steel);
        save(out, gear(ModItems.SECURITY_CHESTPLATE.get(), "KWK", "IKI", "WKW").define('K', kevlar)
                .define('I', plastic).define('W', ItemTags.WOOL), kevlar);
        save(out, gear(ModItems.SECURITY_LEGGINGS.get(), "IWI", "K K", "W W").define('K', kevlar)
                .define('I', plastic).define('W', ItemTags.WOOL), kevlar);
        save(out, gear(ModItems.SECURITY_BOOTS.get(), "P P", "I I").define('P', forge("plates/steel"))
                .define('I', rubber), steel);

        var du = ModItems.getIngot(ModIngots.URANIUM238).get();
        var duBlock = ModBlocks.getIngotBlock(ModIngots.URANIUM238).get();
        var po = ModItems.getIngot(ModIngots.POLONIUM).get();
        var poBlock = ModBlocks.POLONIUM210_BLOCK.get();
        var ghiorsium = ModItems.INGOT_GH336.get();
        var ghNugget = ModItems.NUGGET_GH336.get();
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, poBlock).pattern("PPP").pattern("PPP").pattern("PPP")
                .define('P', po), po);
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, po, 9).requires(poBlock), poBlock, "polonium_unpacked");
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ghiorsium).pattern("GGG").pattern("GGG").pattern("GGG")
                .define('G', ghNugget), ghNugget);
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ghNugget, 9).requires(ghiorsium), ghiorsium, "ghiorsium_unpacked");

        save(out, insert(ModItems.INSERT_STEEL.get(), "DPD", "PSP", "DPD").define('D', tape)
                .define('P', forge("plates/iron")).define('S', forge("storage_blocks/steel")), steel);
        save(out, insert(ModItems.INSERT_DU.get(), "DPD", "PSP", "DPD").define('D', tape)
                .define('P', forge("plates/iron")).define('S', duBlock), duBlock);
        save(out, insert(ModItems.INSERT_POLONIUM.get(), "DPD", "PSP", "DPD").define('D', tape)
                .define('P', forge("plates/iron")).define('S', poBlock), poBlock);
        save(out, insert(ModItems.INSERT_GHIORSIUM.get(), "DPD", "PSP", "DPD").define('D', tape)
                .define('P', ghiorsium).define('S', du), ghiorsium);
        // Existing C-4 production is the Forge-port fallback when Semtex is not installed/produced.
        save(out, insert(ModItems.INSERT_ERA.get(), "DPD", "PSP", "DPD").define('D', tape)
                .define('P', forge("plates/iron")).define('S', forge("ingots/plastic_explosive")), tape);
        save(out, insert(ModItems.INSERT_KEVLAR.get(), "KIK", "IDI", "KIK").define('K', kevlar)
                .define('I', rubber).define('D', tape), kevlar);
        save(out, insert(ModItems.INSERT_SAPI.get(), "PKP", "DPD", "PKP").define('K', ModItems.INSERT_KEVLAR.get())
                .define('D', tape).define('P', plastic), ModItems.INSERT_KEVLAR.get());
        // Weapon Steel is not yet ported as a separate material; current Gunsteel fills that slot.
        save(out, insert(ModItems.INSERT_ESAPI.get(), "PKP", "DSD", "PKP").define('K', ModItems.INSERT_SAPI.get())
                .define('D', tape).define('P', plastic).define('S', forge("plates/gunsteel")), ModItems.INSERT_SAPI.get());
        save(out, insert(ModItems.INSERT_XSAPI.get(), "PKP", "DSD", "PKP").define('K', ModItems.INSERT_ESAPI.get())
                .define('D', tape).define('P', ModItems.getIngot(ModIngots.ASBESTOS).get()).define('S', forge("plates/saturnite")), ModItems.INSERT_ESAPI.get());
        save(out, insert(ModItems.INSERT_YHARONITE.get(), "YIY", "IYI", "YIY").define('Y', ModItems.BILLET_YHARONITE.get())
                .define('I', ModItems.INSERT_DU.get()), ModItems.BILLET_YHARONITE.get());
        // Doxium never had a normal survival source. Do not invent a survival shortcut for the joke insert.
    }

    private static TagKey<Item> forge(String name) { return ForgeMaterialCompat.itemTag(ResourceLocation.fromNamespaceAndPath("forge", name)); }
    private static ShapedRecipeBuilder gear(Item output, String... rows) {
        var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, output);
        for (String row : rows) recipe.pattern(row);
        return recipe;
    }
    private static ShapedRecipeBuilder insert(Item output, String... rows) {
        var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.MISC, output);
        for (String row : rows) recipe.pattern(row);
        return recipe;
    }
    private static void save(Consumer<FinishedRecipe> out, RecipeBuilder recipe, ItemLike unlock) {
        save(out, recipe, unlock, BuiltInRegistries.ITEM.getKey(recipe.getResult()).getPath());
    }
    private static void save(Consumer<FinishedRecipe> out, RecipeBuilder recipe, ItemLike unlock, String name) {
        recipe.unlockedBy("has_material", InventoryChangeTrigger.TriggerInstance.hasItems(unlock))
                .save(out, RefStrings.resourceLocation("armor/" + name));
    }
}
