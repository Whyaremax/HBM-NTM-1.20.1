package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.util.TemplateCraftingCosts;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.stream.Collectors;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Verifies discoverability and pixels from the real recipe UI, not a replacement screen. */
final class TemplateFolderJeiClientSmoke {
    private static TemplateFolderJeiRecipe stamp, template, selected;
    private static int ticks, frames, screenshot, stampCount, templateCount;

    private TemplateFolderJeiClientSmoke() {}

    static void drawn(TemplateFolderJeiRecipe recipe, IRecipeSlotsView slots, int instructionBottom) {
        if (selected == null || selected != recipe) return;
        if (instructionBottom > TemplateFolderJeiCategory.HEIGHT - 4)
            throw new AssertionError("Template Folder JEI instructions overflow the recipe panel");
        var catalysts = slots.getSlotViews(RecipeIngredientRole.CATALYST);
        var inputs = slots.getSlotViews(RecipeIngredientRole.INPUT);
        var outputs = slots.getSlotViews(RecipeIngredientRole.OUTPUT);
        if (catalysts.size() != 1 || !catalysts.get(0).getItemStacks().anyMatch(stack -> stack.is(ModItems.TEMPLATE_FOLDER.get()))
                || inputs.size() != recipe.cost().size() || outputs.size() != 1
                || !outputs.get(0).getItemStacks().anyMatch(stack -> ItemStack.matches(stack, recipe.result()))) {
            throw new AssertionError("Template Folder JEI layout has incorrect input, catalyst or output slots");
        }
        for (int i = 0; i < inputs.size(); i++)
            if (inputs.get(i).getItemStacks().noneMatch(recipe.cost().get(i))) {
                throw new AssertionError("Visible recipe slot differs from the actual Template Folder cost");
            }
        frames++;
    }

    static boolean verify(Minecraft client, IJeiRuntime jei) {
        // Initial multiplayer/login screens can still replace setScreen after JEI's runtime callback.
        if (++ticks > 400) throw new AssertionError("Template Folder did not render in JEI: screen="
                + client.screen + " page=" + screenshot + " frames=" + frames + " recipe=" + selected);
        if (jei == null) return false;
        if (selected == null) {
            if (ticks < 20) return false;
            var type = TemplateFolderJeiCategory.RECIPE_TYPE;
            var manager = jei.getRecipeManager();
            var rows = manager.createRecipeLookup(type).get().toList();
            var stamps = rows.stream().filter(TemplateFolderJeiRecipe::isStamp).toList();
            if (stamps.size() != TemplateCraftingCosts.stampOutputs().size()
                    || !stamps.stream().map(row -> row.result().getItem()).collect(Collectors.toSet())
                            .equals(java.util.Set.copyOf(TemplateCraftingCosts.stampOutputs()))) {
                throw new AssertionError("JEI did not publish every real stamp exactly once");
            }
            if (manager.createRecipeCatalystLookup(type).getItemStack().noneMatch(stack -> stack.is(ModItems.TEMPLATE_FOLDER.get())))
                throw new AssertionError("The Template Folder is not a JEI catalyst");
            stamp = stamps.stream().filter(row -> row.result().is(ModItems.STAMP_IRON_PLATE.get())).findFirst().orElseThrow();
            var blank = new ItemStack(ModItems.STAMP_IRON_FLAT.get());
            if (stamp.cost().size() != 1 || !stamp.cost().get(0).test(blank)
                    || manager.createRecipeLookup(type).limitFocus(List.of(focus(jei, RecipeIngredientRole.INPUT, blank)))
                            .get().noneMatch(row -> row == stamp)) {
                throw new AssertionError("Using the blank iron stamp does not find its real Template Folder recipe");
            }
            var loaded = client.level.getRecipeManager().getAllRecipesFor(AssemblerRecipe.Type.INSTANCE);
            var actual = rows.stream().filter(row -> !row.isStamp()).toList();
            var expected = TemplateFolderJeiRecipe.collect(loaded).stream().filter(row -> !row.isStamp()).toList();
            if (actual.isEmpty() || actual.size() != expected.size() || !actual.stream().map(TemplateFolderJeiClientSmoke::key)
                    .collect(Collectors.toSet()).equals(expected.stream().map(TemplateFolderJeiClientSmoke::key).collect(Collectors.toSet())))
                throw new AssertionError("JEI assembly templates did not match the world's assembler outputs");
            verifyFinishedProducts(jei);
            verifyRecipeProducts(jei);
            verifyWorldItems(jei);
            template = actual.get(0);
            if (template.cost().size() != 2 || !template.cost().get(0).test(new ItemStack(Items.PAPER))
                    || !template.cost().get(1).test(new ItemStack(Items.RED_DYE))) {
                throw new AssertionError("Folder template does not use actual paper plus Forge dye");
            }
            stampCount = stamps.size();
            templateCount = actual.size();
            show(jei, stamp);
            return false;
        }
        if (frames < 4) return false;
        String name = screenshot == 0 ? "hbm-template-folder-stamp-jei.png" : "hbm-template-folder-assembly-jei.png";
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            var path = client.gameDirectory.toPath().resolve("screenshots").resolve(name);
            Files.createDirectories(path.getParent());
            image.writeToFile(path);
        } catch (IOException error) {
            throw new AssertionError("Could not save actual Template Folder JEI screenshot", error);
        }
        if (++screenshot == 1) {
            show(jei, template);
            return false;
        }
        MainRegistry.LOGGER.info("HBM_TEMPLATE_FOLDER_JEI_PASS stamps={} templates={} inputAndOutputFocus=true",
                stampCount, templateCount);
        return true;
    }

    private static void verifyFinishedProducts(IJeiRuntime jei) {
        var filter = jei.getIngredientFilter();
        String previous = filter.getFilterText();
        var recipes = jei.getRecipeManager();
        try {
            for (var block : List.of(ModBlocks.BEAMLINE, ModBlocks.SOURCE, ModBlocks.RFC, ModBlocks.QUADRUPOLE,
                    ModBlocks.DIPOLE, ModBlocks.DETECTOR, ModBlocks.EXPOSURE_CHAMBER)) {
                var stack = new ItemStack(block.get());
                filter.setFilterText(stack.getHoverName().getString());
                if (filter.getFilteredItemStacks().stream().noneMatch(result -> result.is(stack.getItem()))) {
                    throw new AssertionError("JEI search is missing the finished item " + block.getId());
                }
                if (recipes.createRecipeLookup(AssemblerJeiCategory.RECIPE_TYPE)
                        .limitFocus(List.of(focus(jei, RecipeIngredientRole.OUTPUT, stack))).get().findAny().isEmpty()) {
                    throw new AssertionError("JEI cannot find the Assembler recipe for " + block.getId());
                }
            }
        } finally {
            filter.setFilterText(previous);
        }
        MainRegistry.LOGGER.info("HBM_JEI_ACCELERATOR_PRODUCTS_PASS sevenFinishedItems=true assemblerOutputFocus=true");
    }

    private static void verifyRecipeProducts(IJeiRuntime jei) {
        var filter = jei.getIngredientFilter();
        String previous = filter.getFilterText();
        try {
            verifySearchableProduct(jei, RecipeTypes.CRAFTING, new ItemStack(ModBlocks.ARC_FURNACE.get()));
            verifySearchableProduct(jei, CrucibleCastingJeiCategory.RECIPE_TYPE, new ItemStack(ModItems.WIRE_STEEL.get()));
            var pellet = IcfPressJeiCategory.recipes().get(0).output();
            verifySearchableProduct(jei, IcfPressJeiCategory.RECIPE_TYPE, pellet);
            verifySearchableProduct(jei, IcfJeiCategory.RECIPE_TYPE, new ItemStack(ModItems.ICF_PELLET_DEPLETED.get()));
        } finally {
            filter.setFilterText(previous);
        }
        MainRegistry.LOGGER.info("HBM_JEI_RECIPE_PRODUCTS_PASS crafting=true casting=true icfPress=true icfReactor=true");
    }

    private static void verifySearchableProduct(IJeiRuntime jei, RecipeType<?> type, ItemStack stack) {
        verifySearchable(jei, stack);
        if (jei.getRecipeManager().createRecipeLookup(type)
                .limitFocus(List.of(focus(jei, RecipeIngredientRole.OUTPUT, stack))).get().findAny().isEmpty()) {
            throw new AssertionError("JEI cannot find the " + type.getUid() + " recipe for " + stack);
        }
    }

    private static void verifyWorldItems(IJeiRuntime jei) {
        var filter = jei.getIngredientFilter();
        String previous = filter.getFilterText();
        try {
            for (var block : List.of(ModBlocks.GEM_RICH_BASALT, ModBlocks.OSMIRIDIUM_TEKTITE, ModBlocks.ANCIENT_SCRAP,
                    ModBlocks.ASH_DIGAMMA, ModBlocks.BLOCK_SLAG, ModBlocks.TEKTITE, ModBlocks.BROADCASTER_PC)) {
                verifySearchable(jei, new ItemStack(block.get()));
            }
            verifySearchable(jei, new ItemStack(ModItems.WATZ_MUD_BUCKET.get()));
        } finally {
            filter.setFilterText(previous);
        }
        MainRegistry.LOGGER.info("HBM_JEI_WORLD_ITEMS_PASS items=8");
    }

    private static void verifySearchable(IJeiRuntime jei, ItemStack stack) {
        var filter = jei.getIngredientFilter();
        filter.setFilterText(stack.getHoverName().getString());
        if (filter.getFilteredItemStacks().stream().noneMatch(result -> ItemStack.isSameItemSameTags(result, stack))) {
            throw new AssertionError("JEI search is missing " + stack);
        }
    }

    private static void show(IJeiRuntime jei, TemplateFolderJeiRecipe row) {
        var output = focus(jei, RecipeIngredientRole.OUTPUT, row.result());
        var type = TemplateFolderJeiCategory.RECIPE_TYPE;
        var manager = jei.getRecipeManager();
        if (manager.createRecipeLookup(type).limitFocus(List.of(output)).get().noneMatch(candidate -> candidate == row)
                || manager.createRecipeCategoryLookup().limitFocus(List.of(output)).get()
                        .noneMatch(category -> category.getRecipeType().equals(type)))
            throw new AssertionError("JEI output recipe lookup did not find " + row.result());
        selected = row;
        frames = 0;
        // Open the discovered category explicitly, as if its tab were selected.
        jei.getRecipesGui().showRecipes(manager.getRecipeCategory(type), List.of(row), List.of(output));
    }

    private static IFocus<ItemStack> focus(IJeiRuntime jei, RecipeIngredientRole role, ItemStack stack) {
        return jei.getJeiHelpers().getFocusFactory().createFocus(role, VanillaTypes.ITEM_STACK, stack);
    }

    private static net.minecraft.nbt.CompoundTag key(TemplateFolderJeiRecipe row) {
        return ItemAssemblyTemplate.getRecipeOutput(row.result()).copyWithCount(1).save(new net.minecraft.nbt.CompoundTag());
    }
}
