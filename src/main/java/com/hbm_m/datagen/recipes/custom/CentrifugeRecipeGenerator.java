package com.hbm_m.datagen.recipes.custom;
//? if forge {
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.lib.RefStrings;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.function.Consumer;

/**
 * Generates centrifuge ore/crystal recipes previously stored under {@code data/hbm_m/recipes/centrifuge/}.
 */
public final class CentrifugeRecipeGenerator {

    private CentrifugeRecipeGenerator() {
    }

    public static void generate(Consumer<FinishedRecipe> writer) {
        registerOreRecipes(writer);
        registerCrystalRecipes(writer);
        registerBombMaterialSeparation(writer);
        var meteorite = ModItems.getTinyPowder(ModIngots.METEORITE).orElseThrow().get();
        CentrifugeRecipeBuilder.itemRecipe(ModItems.POWDER_TEKTITE.get(), stack(meteorite, 1),
                stack(ModItems.PALEOGENITE_POWDER_TINY.get(), 1), stack(meteorite, 1), stack(ModItems.DUST.get(), 6))
                .save(writer, recipeId("tektite"));
    }

    private static void registerOreRecipes(Consumer<FinishedRecipe> writer) {
        tagRecipe(writer, "aluminum_ore", "forge:ores/aluminum",
                ingotPowder(ModIngots.ALUMINUM), ingotPowder(ModIngots.ALUMINUM),
                ingotPowder(ModIngots.TITANIUM), gravel());

        tagRecipe(writer, "asbestos_ore", "forge:ores/asbestos",
                ingotPowder(ModIngots.ASBESTOS), ingotPowder(ModIngots.ASBESTOS),
                ingotPowder(ModIngots.ASBESTOS), gravel());

        tagRecipe(writer, "beryllium_ore", "forge:ores/beryllium",
                ingotPowder(ModIngots.BERYLLIUM), ingotPowder(ModIngots.BERYLLIUM),
                new ItemStack(Items.EMERALD), gravel());

        tagRecipe(writer, "cinnabar_ore", "forge:ores/cinnabar",
                stack(ModItems.CINNABAR.get(), 2), stack(ModItems.CINNABAR.get(), 2),
                stack(ModItems.SULFUR.get(), 1), gravel());

        tagRecipe(writer, "coal_ore", "forge:ores/coal",
                modPowderCount(ModPowders.COAL, 2), modPowderCount(ModPowders.COAL, 2),
                modPowderCount(ModPowders.COAL, 2), gravel());

        tagRecipe(writer, "fluorite_ore", "forge:ores/fluorite",
                stack(ModItems.FLUORITE.get(), 3), stack(ModItems.FLUORITE.get(), 3),
                stack(ModItems.RAREGROUND_ORE_CHUNK.get(), 1), gravel());

        CentrifugeRecipeBuilder.tagRecipe("forge:ores/gold",
                modPowder(ModPowders.GOLD), modPowder(ModPowders.GOLD), modPowder(ModPowders.GOLD), gravel())
                .simpleByproducts(modPowder(ModPowders.GOLD).copyWithCount(2), modPowder(ModPowders.GOLD),
                        stack(ModItems.NUGGET_BISMUTH.get(), 1), gravel())
                .save(writer, recipeId("gold_ore"));

        tagRecipe(writer, "iron_ore", "forge:ores/iron",
                modPowder(ModPowders.IRON), modPowder(ModPowders.IRON), modPowder(ModPowders.IRON), gravel());

        CentrifugeRecipeBuilder.tagRecipe("forge:ores/lead",
                ingotPowder(ModIngots.LEAD), ingotPowder(ModIngots.LEAD),
                modPowder(ModPowders.GOLD), gravel())
                .simpleByproducts(ingotPowder(ModIngots.LEAD).copyWithCount(2), stack(ModItems.NUGGET_BISMUTH.get(), 1),
                        modPowder(ModPowders.GOLD), gravel())
                .save(writer, recipeId("lead_ore"));

        tagRecipe(writer, "lignite_ore", "forge:ores/lignite",
                stack(ModItems.LIGNITE_POWDER.get(), 2), stack(ModItems.LIGNITE_POWDER.get(), 2),
                stack(ModItems.LIGNITE_POWDER.get(), 2), gravel());

        tagRecipe(writer, "rareground_ore", "forge:ores/rareground",
                stack(ModItems.POWDER_DESH_MIX.get(), 1), stack(ModItems.NUGGET_ZIRCONIUM.get(), 1),
                stack(ModItems.NUGGET_ZIRCONIUM.get(), 1), gravel());

        tagRecipe(writer, "sulfur_ore", "forge:ores/sulfur",
                stack(ModItems.SULFUR.get(), 4), stack(ModItems.SULFUR.get(), 4),
                stack(ModItems.SULFUR.get(), 4), gravel());

        tagRecipe(writer, "thorium_ore", "forge:ores/thorium",
                ingotPowder(ModIngots.THORIUM), ingotPowder(ModIngots.THORIUM),
                ingotPowder(ModIngots.URANIUM), gravel());

        tagRecipe(writer, "titanium_ore", "forge:ores/titanium",
                ingotPowder(ModIngots.TITANIUM), ingotPowder(ModIngots.TITANIUM),
                modPowder(ModPowders.IRON), gravel());

        tagRecipe(writer, "tungsten_ore", "forge:ores/tungsten",
                ingotPowder(ModIngots.TUNGSTEN), ingotPowder(ModIngots.TUNGSTEN),
                modPowder(ModPowders.IRON), gravel());

        tagRecipe(writer, "uranium_ore", "forge:ores/uranium",
                ingotPowder(ModIngots.URANIUM), ingotPowder(ModIngots.URANIUM),
                stack(ModItems.getIngot(ModIngots.RA226).get(), 1), gravel());
    }

    private static void registerCrystalRecipes(Consumer<FinishedRecipe> writer) {
        CentrifugeRecipeBuilder.itemRecipe(ModItems.CRYSTAL_GOLD.get(),
                        modPowderCount(ModPowders.GOLD, 2),
                        modPowderCount(ModPowders.GOLD, 2),
                        modPowderCount(ModPowders.GOLD, 2),
                        gravel())
                .save(writer, recipeId("gold_crystal"));

        crystal(writer, ModItems.CRYSTAL_PLUTONIUM.get(), ingotPowder(ModIngots.PLUTONIUM).copyWithCount(4));
        crystal(writer, ModItems.CRYSTAL_URANIUM.get(), ingotPowder(ModIngots.URANIUM).copyWithCount(4),
                stack(ModItems.getIngot(ModIngots.RA226).get(), 2));
        crystal(writer, ModItems.CRYSTAL_THORIUM.get(), ingotPowder(ModIngots.THORIUM).copyWithCount(4),
                ingotPowder(ModIngots.URANIUM), stack(ModItems.getIngot(ModIngots.RA226).get(), 1));
        crystal(writer, ModItems.CRYSTAL_SCHRABIDIUM.get(), ingotPowder(ModIngots.SCHRABIDIUM).copyWithCount(4),
                ingotPowder(ModIngots.PLUTONIUM));
        crystal(writer, ModItems.CRYSTAL_BERYLLIUM.get(), ingotPowder(ModIngots.BERYLLIUM).copyWithCount(4),
                stack(ModItems.QUARTZ_POWDER.get(), 1));
        crystal(writer, ModItems.CRYSTAL_TUNGSTEN.get(), ingotPowder(ModIngots.TUNGSTEN).copyWithCount(4), modPowder(ModPowders.IRON));
        crystal(writer, ModItems.CRYSTAL_TITANIUM.get(), ingotPowder(ModIngots.TITANIUM).copyWithCount(4), modPowder(ModPowders.IRON));
        crystal(writer, ModItems.CRYSTAL_LEAD.get(), ingotPowder(ModIngots.LEAD).copyWithCount(4), modPowder(ModPowders.GOLD));
        crystal(writer, ModItems.CRYSTAL_ALUMINIUM.get(), ingotPowder(ModIngots.ALUMINUM).copyWithCount(2),
                ingotPowder(ModIngots.TITANIUM), modPowder(ModPowders.IRON));
        crystal(writer, ModItems.CRYSTAL_IRON.get(), modPowderCount(ModPowders.IRON, 4), ingotPowder(ModIngots.TITANIUM));
        crystal(writer, ModItems.CRYSTAL_COPPER.get(), stack(ModItems.COPPER_POWDER.get(), 4), stack(ModItems.SULFUR.get(), 1));
        crystal(writer, ModItems.CRYSTAL_COAL.get(), modPowderCount(ModPowders.COAL, 9));
        crystal(writer, ModItems.CRYSTAL_COBALT.get(), ingotPowder(ModIngots.COBALT).copyWithCount(2),
                modPowderCount(ModPowders.IRON, 3), stack(ModItems.COPPER_POWDER.get(), 3));
        crystal(writer, ModItems.CRYSTAL_LITHIUM.get(), stack(ModItems.LITHIUM_POWDER.get(), 4),
                stack(ModItems.QUARTZ_POWDER.get(), 1), stack(ModItems.FLUORITE.get(), 1));
        crystal(writer, ModItems.CRYSTAL_RARE.get(), stack(ModItems.POWDER_DESH_MIX.get(), 2), stack(ModItems.NUGGET_ZIRCONIUM.get(), 4));
        crystal(writer, ModItems.CRYSTAL_CINNEBAR.get(), stack(ModItems.CINNABAR.get(), 3));
        crystal(writer, ModItems.CRYSTAL_SULFUR.get(), stack(ModItems.SULFUR.get(), 8), modPowder(ModPowders.IRON));
        crystal(writer, ModItems.CRYSTAL_REDSTONE.get(), stack(Items.REDSTONE, 9), stack(ModItems.CINNABAR.get(), 3));
        crystal(writer, ModItems.CRYSTAL_LAPIS.get(), stack(Items.LAPIS_LAZULI, 8), ingotPowder(ModIngots.COBALT),
                stack(ModItems.GEM_SODALITE.get(), 2));
        crystal(writer, ModItems.CRYSTAL_DIAMOND.get(), stack(Items.DIAMOND, 4));
        crystal(writer, ModItems.CRYSTAL_FLUORITE.get(), stack(ModItems.FLUORITE.get(), 8), stack(ModItems.GEM_SODALITE.get(), 2));
        crystal(writer, ModItems.CRYSTAL_PHOSPHORUS.get(), stack(ModItems.POWDER_FIRE.get(), 3),
                stack(ModItems.POWDER_FIRE.get(), 3), stack(ModItems.getIngot(ModIngots.PHOSPHORUS).get(), 2),
                stack(Items.BLAZE_POWDER, 2));
    }

    private static void crystal(Consumer<FinishedRecipe> writer, ItemLike input, ItemStack... outputs) {
        String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(input.asItem()).getPath();
        CentrifugeRecipeBuilder.itemRecipe(input.asItem(), outputs).save(writer, recipeId(name));
    }

    /**
     * Deterministic survival fallbacks for the isotope-separation machines that
     * are not yet available as their own 1.20.1 processing lines. Every recipe
     * conserves its input's nugget-sized units and remains visible to JEI/ProjectE.
     */
    private static void registerBombMaterialSeparation(Consumer<FinishedRecipe> writer) {
        // One salvaged billet contains six nuggets, not a whole nine-nugget
        // ingot. The less efficient direct recovery route conserves that mass.
        CentrifugeRecipeBuilder.itemRecipe(ModItems.BILLET_PLUTONIUM.get(),
                        stack(ModItems.NUGGET_PU239.get(), 5), stack(ModItems.NUGGET_PU240.get(), 1))
                .save(writer, recipeId("salvaged_plutonium_billet"));

        CentrifugeRecipeBuilder.tagRecipe("forge:ingots/uranium",
                        stack(ModItems.NUGGET_U238.get(), 8),
                        stack(ModItems.NUGGET_U235.get(), 1))
                .save(writer, recipeId("bomb_uranium_isotopes"));

        CentrifugeRecipeBuilder.tagRecipe("forge:ingots/plutonium",
                        stack(ModItems.NUGGET_PU239.get(), 8),
                        stack(ModItems.NUGGET_PU240.get(), 1))
                .save(writer, recipeId("bomb_plutonium_isotopes"));

        // Legacy centrifuging of schrabidium ore yielded solinium as the rare
        // fraction. The ore currently has no active world-generation path, so
        // the cyclotron-produced ingot is the lossless input here.
        CentrifugeRecipeBuilder.tagRecipe("forge:ingots/schrabidium",
                        stack(ModItems.NUGGET_SCHRABIDIUM.get(), 8),
                        stack(ModItems.NUGGET_SOLINIUM.get(), 1))
                .save(writer, recipeId("bomb_schrabidium_solinium"));
    }

    private static void tagRecipe(Consumer<FinishedRecipe> writer, String name, String tag, ItemStack... outputs) {
        CentrifugeRecipeBuilder.tagRecipe(tag, outputs)
                .save(writer, recipeId(name));
    }

    private static ResourceLocation recipeId(String name) {
        return ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "centrifuge/" + name);
    }

    private static ItemStack gravel() {
        return new ItemStack(Items.GRAVEL);
    }

    private static ItemStack stack(ItemLike item, int count) {
        return new ItemStack(item, count);
    }

    private static ItemStack modPowder(ModPowders powder) {
        return new ItemStack(ModItems.getPowders(powder).get(), 1);
    }

    private static ItemStack modPowderCount(ModPowders powder, int count) {
        return new ItemStack(ModItems.getPowders(powder).get(), count);
    }

    private static ItemStack ingotPowder(ModIngots ingot) {
        return new ItemStack(ModItems.getPowder(ingot).get(), 1);
    }
}
//?}
