package com.hbm_m.compat.jei;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.special.HotForgingIngot;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import java.util.List;
import java.util.stream.StreamSupport;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** JEI link for a timed inventory action; deliberately not a crafting recipe or EMC conversion. */
final class HotIngotCoolingJeiCategory implements IRecipeCategory<HotForgingIngot> {
    static final RecipeType<HotForgingIngot> TYPE = RecipeType.create(RefStrings.MODID, "hot_ingot_cooling", HotForgingIngot.class);
    private static final int WIDTH = 142, HEIGHT = 43;
    private final IDrawable slot, arrow, icon, background;

    HotIngotCoolingJeiCategory(IGuiHelper helper) {
        slot = helper.getSlotDrawable();
        arrow = helper.createDrawable(new ResourceLocation("minecraft", "textures/gui/container/furnace.png"), 79, 35, 24, 17);
        icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(ModItems.getIngot(ModIngots.CHAINSTEEL_HOT).get()));
        background = helper.createBlankDrawable(WIDTH, HEIGHT);
    }

    static List<HotForgingIngot> rows() {
        return StreamSupport.stream(BuiltInRegistries.ITEM.spliterator(), false)
                .filter(HotForgingIngot.class::isInstance).map(HotForgingIngot.class::cast).toList();
    }

    @Override public RecipeType<HotForgingIngot> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.hbm_m.hot_ingot_cooling.title"); }
    @Override @SuppressWarnings("removal") public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, HotForgingIngot hot, IFocusGroup focus) {
        builder.addSlot(RecipeIngredientRole.INPUT, 32, 6).setBackground(slot, -1, -1).addItemStack(new ItemStack(hot));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 94, 6).setBackground(slot, -1, -1).addItemStack(new ItemStack(hot.getCooledItem()));
    }

    @Override
    public void draw(HotForgingIngot hot, IRecipeSlotsView view, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 59, 6);
        var label = Component.translatable("jei.hbm_m.hot_ingot_cooling.carry");
        var font = Minecraft.getInstance().font;
        graphics.drawString(font, label, (WIDTH - font.width(label)) / 2, 29, 0x333333, false);
    }
}
