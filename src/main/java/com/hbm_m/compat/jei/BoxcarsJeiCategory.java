package com.hbm_m.compat.jei;

import com.hbm_m.inventory.gui.GUIBoxcars;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.BoxcarsRecipe;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class BoxcarsJeiCategory implements IRecipeCategory<BoxcarsRecipe> {
    static final RecipeType<BoxcarsRecipe> TYPE = RecipeType.create(RefStrings.MODID, "boxcars", BoxcarsRecipe.class);
    private final IDrawable background, icon;

    BoxcarsJeiCategory(IGuiHelper helper) {
        background = helper.createDrawable(GUIBoxcars.TEXTURE, 29, 16, 114, 54);
        icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(ModItems.BOOK_OF_.get()));
    }

    @Override public RecipeType<BoxcarsRecipe> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.hbm_m.boxcars"); }
    @Override @SuppressWarnings("removal") public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return 114; }
    @Override public int getHeight() { return 54; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, BoxcarsRecipe recipe, IFocusGroup focuses) {
        var inputs = recipe.getIngredients();
        for (int i = 0; i < inputs.size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, 1 + i % 2 * 36, 1 + i / 2 * 36).addIngredients(inputs.get(i));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, 95, 19).addItemStack(recipe.getResultItem(RegistryAccess.EMPTY));
    }
}
