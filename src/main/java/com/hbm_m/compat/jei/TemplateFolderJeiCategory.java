package com.hbm_m.compat.jei;

import com.hbm_m.item.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class TemplateFolderJeiCategory implements IRecipeCategory<TemplateFolderJeiRecipe> {
    static final RecipeType<TemplateFolderJeiRecipe> RECIPE_TYPE =
            RecipeType.create("hbm_m", "template_folder", TemplateFolderJeiRecipe.class);
    private static final int WIDTH = 166;
    static final int HEIGHT = 76;
    private final IDrawable background, icon, slot;

    TemplateFolderJeiCategory(IGuiHelper helper) {
        background = helper.createBlankDrawable(WIDTH, HEIGHT);
        icon = helper.createDrawableItemStack(new ItemStack(ModItems.TEMPLATE_FOLDER.get()));
        slot = JeiNeiTextures.createItemSlotBackground(helper);
    }

    @Override public RecipeType<TemplateFolderJeiRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.hbm_m.template_folder.title"); }
    @Override public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, TemplateFolderJeiRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, 10, 8).setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(ModItems.TEMPLATE_FOLDER.get()));
        for (int i = 0; i < recipe.cost().size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, 40 + i * 19, 8).setBackground(slot, -1, -1)
                    .addIngredients(recipe.cost().get(i));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, 132, 8).setBackground(slot, -1, -1).addItemStack(recipe.result());
    }

    @Override
    public void draw(TemplateFolderJeiRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        graphics.drawString(font, "→", 102, 12, 0x404040, false);
        var instruction = Component.translatable(recipe.isStamp()
                ? "jei.hbm_m.template_folder.select_stamp" : "jei.hbm_m.template_folder.select_product");
        int y = 32;
        for (var line : font.split(instruction, WIDTH - 8)) {
            graphics.drawString(font, line, 4, y, 0x404040, false);
            y += 10;
        }
        TemplateFolderJeiClientSmoke.drawn(recipe, slots, y - 10 + font.lineHeight);
    }
}
