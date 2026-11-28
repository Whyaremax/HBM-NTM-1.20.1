package com.hbm_m.datagen.recipes;

import java.util.function.Consumer;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.Tags;

/** Original feedstock recipes for the DNT Xen and Particle Accelerator branches. */
public final class AcceleratorFeedstockRecipes {
    private AcceleratorFeedstockRecipes() {}

    public static void generate(Consumer<FinishedRecipe> writer) {
        var powerPowder = ModItems.POWDER_POWER.get();
        var euphemium = ModItems.getIngot(ModIngots.EUPHEMIUM).get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, powerPowder, 3)
                .requires(Items.GLOWSTONE_DUST)
                .requires(ForgeMaterialCompat.ingredient(ModItems.DIAMOND_POWDER.get()))
                .requires(ForgeMaterialCompat.ingredient(ModItems.getPowder(ModIngots.MAGNETIZED_TUNGSTEN).get()))
                .unlockedBy("has_diamond_powder", criterion(ModItems.DIAMOND_POWDER.get()))
                .save(writer, RefStrings.resourceLocation("accelerator/energy_powder"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.CRYSTAL_XEN.get())
                .pattern("EEE").pattern("EIE").pattern("EEE")
                .define('E', powerPowder).define('I', ForgeMaterialCompat.ingredient(euphemium))
                .unlockedBy("has_energy_powder", criterion(powerPowder))
                .save(writer, RefStrings.resourceLocation("accelerator/crystal_xen"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.PARTICLE_EMPTY.get(), 2)
                .pattern("STS").pattern("G G").pattern("STS")
                .define('S', ModItems.PLATE_CAST_LEAD.get()).define('T', ModItems.COIL_GOLD.get())
                .define('G', Tags.Items.GLASS_PANES)
                .unlockedBy("has_cast_lead", criterion(ModItems.PLATE_CAST_LEAD.get()))
                .save(writer, RefStrings.resourceLocation("accelerator/particle_empty"));
        encapsulate(writer, "copper", ModItems.PARTICLE_COPPER.get(), ModItems.COPPER_POWDER.get());
        encapsulate(writer, "lead", ModItems.PARTICLE_LEAD.get(), ModItems.getPowder(ModIngots.LEAD).get());
        generateSingularities(writer);
    }

    private static void generateSingularities(Consumer<FinishedRecipe> writer) {
        var cell = ModItems.CELL_ANTI_SCHRABIDIUM.get();
        var raw = ModItems.SINGULARITY.get();
        var counter = ModItems.SINGULARITY_COUNTER_RESONANT.get();
        var heated = ModItems.SINGULARITY_SUPER_HEATED.get();
        var hole = ModItems.BLACK_HOLE.get();
        var dnt = ModItems.PLATE_DINEUTRONIUM.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, raw).pattern("ESE").pattern("SBS").pattern("ESE")
                .define('E', ForgeMaterialCompat.ingredient(ModItems.NUGGET_EUPHEMIUM.get()))
                .define('S', cell).define('B', ModBlocks.getIngotBlock(ModIngots.SCHRABIDIUM).get())
                .unlockedBy("has_antischrabidium", criterion(cell)).save(writer, RefStrings.resourceLocation("accelerator/singularity"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, counter).pattern("CTC").pattern("TST").pattern("CTC")
                .define('C', ForgeMaterialCompat.ingredient(ModItems.PLATE_COMBINE_STEEL.get()))
                .define('T', ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.MAGNETIZED_TUNGSTEN).get()))
                .define('S', raw).unlockedBy("has_singularity", criterion(raw))
                .save(writer, RefStrings.resourceLocation("accelerator/singularity_counter_resonant"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, heated).pattern("CTC").pattern("TST").pattern("CTC")
                .define('C', ForgeMaterialCompat.ingredient(ModItems.PLATE_SATURNITE.get()))
                .define('T', ModItems.POWDER_POWER.get())
                .define('S', raw).unlockedBy("has_singularity", criterion(raw))
                .save(writer, RefStrings.resourceLocation("accelerator/singularity_super_heated"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, hole).pattern("XXX").pattern("XSX").pattern("XXX")
                .define('X', ModItems.CRYSTAL_XEN.get()).define('S', raw)
                .unlockedBy("has_singularity", criterion(raw)).save(writer, RefStrings.resourceLocation("accelerator/black_hole"));
        for (boolean reverse : new boolean[]{false, true}) {
            ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SINGULARITY_SPARK.get())
                    .pattern(reverse ? "XBX" : "XAX").pattern(reverse ? "ACA" : "BCB").pattern(reverse ? "XBX" : "XAX")
                    .define('X', dnt).define('A', counter).define('B', heated).define('C', hole)
                    .unlockedBy("has_singularity", criterion(raw))
                    .save(writer, RefStrings.resourceLocation("accelerator/singularity_spark" + (reverse ? "_reversed" : "")));
        }
    }

    private static void encapsulate(Consumer<FinishedRecipe> writer, String id, Item capsule, Item powder) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, capsule)
                .requires(ModItems.PARTICLE_EMPTY.get()).requires(ForgeMaterialCompat.ingredient(powder))
                .requires(ModItems.PELLET_CHARGED.get())
                .unlockedBy("has_empty_capsule", criterion(ModItems.PARTICLE_EMPTY.get()))
                .save(writer, RefStrings.resourceLocation("accelerator/particle_" + id));
    }

    private static InventoryChangeTrigger.TriggerInstance criterion(Item item) {
        return InventoryChangeTrigger.TriggerInstance.hasItems(item);
    }
}
