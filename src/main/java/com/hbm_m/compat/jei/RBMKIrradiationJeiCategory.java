package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.recipe.RBMKIrradiationRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class RBMKIrradiationJeiCategory implements IRecipeCategory<RBMKIrradiationRecipe> {
    public static final RecipeType<RBMKIrradiationRecipe> RECIPE_TYPE = RecipeType.create("hbm_m", "rbmk_irradiation", RBMKIrradiationRecipe.class);
    private final IDrawable background, icon;
    public RBMKIrradiationJeiCategory(IGuiHelper helper) {
        background = helper.createBlankDrawable(160, 70);
        icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.RBMK_OUTGASSER.get()));
    }
    @Override public RecipeType<RBMKIrradiationRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.hbm_m.neutron_irradiation"); }
    @Override public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public void setRecipe(IRecipeLayoutBuilder b, RBMKIrradiationRecipe r, IFocusGroup focuses) {
        b.addSlot(RecipeIngredientRole.INPUT, 12, 16).addIngredients(r.input());
        if (!r.output().isEmpty()) b.addSlot(RecipeIngredientRole.OUTPUT, 110, 16).addItemStack(r.output());
        if (!r.fluid().isEmpty()) b.addSlot(RecipeIngredientRole.OUTPUT, 138, 8)
                .addFluidStack(r.fluid().getFluid(), r.fluid().getAmount()).setFluidRenderer(1000, false, 16, 32);
    }
    @Override public void draw(RBMKIrradiationRecipe r, IRecipeSlotsView slots, GuiGraphics g, double x, double y) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, "Neutrons ->", 37, 20, 0x444444, false);
        g.drawString(font, (int) r.neutronCost() + " slow-neutron equivalents", 3, 48, 0x444444, false);
        g.drawString(font, "RBMK or Research Reactor", 3, 59, 0x444444, false);
    }
}
