package com.hbm_m.compat.jei;

import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import mezz.jei.api.constants.VanillaTypes;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** A world interaction with two visible outputs, not a crafting table recipe. */
final class DemonCoreDropJeiCategory implements IRecipeCategory<DemonCoreDropJeiCategory.Row> {
    enum Row { LANDING }
    static final RecipeType<Row> TYPE = RecipeType.create(RefStrings.MODID, "demon_core_drop", Row.class);
    private static final int WIDTH = 146, HEIGHT = 43;
    private final IDrawable background, slot, arrow, icon;

    DemonCoreDropJeiCategory(IGuiHelper helper) {
        background = helper.createBlankDrawable(WIDTH, HEIGHT);
        slot = helper.getSlotDrawable();
        arrow = helper.createDrawable(ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/container/furnace.png"), 79, 35, 24, 17);
        icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(ModItems.DEMON_CORE_CLOSED.get()));
    }

    @Override public RecipeType<Row> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.hbm_m.demon_core_drop.title"); }
    @Override @SuppressWarnings("removal") public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Row recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 14, 6).setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(ModItems.DEMON_CORE_OPEN.get()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 76, 6).setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(ModItems.DEMON_CORE_CLOSED.get()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 107, 6).setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(ModItems.SCREWDRIVER.get()));
    }

    @Override
    public void draw(Row recipe, IRecipeSlotsView view, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 42, 6);
        var font = Minecraft.getInstance().font;
        var text = Component.translatable("jei.hbm_m.demon_core_drop.land");
        graphics.drawString(font, text, 6, 29, 0x333333, false);
        if (HbmJeiPlugin.verifyDemonCoreDraw) {
            var input = view.getSlotViews(RecipeIngredientRole.INPUT).stream().flatMap(slot -> slot.getItemStacks()).toList();
            var outputs = view.getSlotViews(RecipeIngredientRole.OUTPUT).stream().flatMap(slot -> slot.getItemStacks()).toList();
            if (input.size() != 1 || !ItemStack.matches(input.get(0), new ItemStack(ModItems.DEMON_CORE_OPEN.get()))
                    || outputs.size() != 2 || outputs.stream().noneMatch(s -> ItemStack.matches(s, new ItemStack(ModItems.DEMON_CORE_CLOSED.get())))
                    || outputs.stream().noneMatch(s -> ItemStack.matches(s, new ItemStack(ModItems.SCREWDRIVER.get())))
                    || font.width(text) > WIDTH - 12) {
                throw new AssertionError("Rendered core landing recipe misstates inputs or outputs");
            }
            HbmJeiPlugin.demonCoreDrawn = true;
        }
    }
}
