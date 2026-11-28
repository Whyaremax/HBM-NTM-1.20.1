package com.hbm_m.compat.jei;

import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.RBMKFuelCycleRecipe;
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

/** Actual crafting states, not a misleading one-size-fits-all spent rod output. */
public final class RBMKFuelCycleJeiCategory implements IRecipeCategory<RBMKFuelCycleJeiRecipe> {
    public static final RecipeType<RBMKFuelCycleJeiRecipe> RECIPE_TYPE = RecipeType.create("hbm_m", "rbmk_fuel_cycle", RBMKFuelCycleJeiRecipe.class);
    private final IDrawable background, icon, slot;
    public RBMKFuelCycleJeiCategory(IGuiHelper helper) {
        background = helper.createBlankDrawable(176, 100);
        icon = helper.createDrawableItemStack(new ItemStack(ModItems.RBMK_FUEL_EMPTY.get()));
        slot = JeiNeiTextures.createItemSlotBackground(helper);
    }
    @Override public RecipeType<RBMKFuelCycleJeiRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.hbm_m.rbmk_fuel_cycle"); }
    @Override public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public void setRecipe(IRecipeLayoutBuilder b, RBMKFuelCycleJeiRecipe r, IFocusGroup focuses) {
        if (!r.example().isEmpty()) b.addSlot(RecipeIngredientRole.INPUT, 30, 24).setBackground(slot, -1, -1).addItemStack(r.example());
        else for (int i = 0; i < r.ingredients().size(); i++) b.addSlot(RecipeIngredientRole.INPUT, 12 + i % 3 * 18, 6 + i / 3 * 18)
                .setBackground(slot, -1, -1).addIngredients(r.ingredients().get(i));
        b.addSlot(RecipeIngredientRole.OUTPUT, 130, r.remainder().isEmpty() ? 24 : 15).setBackground(slot, -1, -1).addItemStack(r.output());
        if (!r.remainder().isEmpty()) b.addSlot(RecipeIngredientRole.OUTPUT, 130, 36).setBackground(slot, -1, -1).addItemStack(r.remainder());
    }
    @Override public void draw(RBMKFuelCycleJeiRecipe r, IRecipeSlotsView slots, GuiGraphics g, double x, double y) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, "->", 88, 27, 0x404040, false);
        boolean recovery = r.source().mode == RBMKFuelCycleRecipe.Mode.DISASSEMBLE;
        String key = switch (r.source().mode) {
            case DISASSEMBLE -> "recovery";
            case UPGRADE -> "upgrade";
            case ASSEMBLE -> r.source().fuel == com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.BALEFIRE ? "shards" : "assembly";
            default -> "compatibility";
        };
        g.drawString(font, Component.translatable("jei.hbm_m.rbmk_cycle." + key), 3, 65, 0x404040, false);
        if (recovery) {
            g.drawString(font, Component.translatable("jei.hbm_m.rbmk_cycle.cold"), 3, 77, 0x404040, false);
            g.drawString(font, Component.translatable("jei.hbm_m.rbmk_cycle.burn"), 3, 89, 0x404040, false);
        }
    }
}
