package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.ExposureChamberProcess;
import com.hbm_m.recipe.ExposureChamberProcess.Reaction;
import java.util.Arrays;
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
import net.minecraft.world.item.crafting.Ingredient;

final class ExposureChamberJeiCategory implements IRecipeCategory<Reaction> {
    static final RecipeType<Reaction> TYPE = RecipeType.create(RefStrings.MODID, "exposure_chamber", Reaction.class);
    private final IDrawable background, icon, slot, arrow;

    ExposureChamberJeiCategory(IGuiHelper helper) {
        background = helper.createBlankDrawable(166, 62);
        icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(ModBlocks.EXPOSURE_CHAMBER.get()));
        slot = helper.getSlotDrawable();
        arrow = helper.createDrawable(ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/container/furnace.png"), 79, 35, 24, 17);
    }

    @Override public RecipeType<Reaction> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return ModBlocks.EXPOSURE_CHAMBER.get().getName(); }
    @Override @SuppressWarnings("removal") public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return 166; }
    @Override public int getHeight() { return 62; }
    @Override public ResourceLocation getRegistryName(Reaction row) { return RefStrings.resourceLocation("exposure_chamber/" + row.id()); }

    @Override public void setRecipe(IRecipeLayoutBuilder b, Reaction row, IFocusGroup focus) {
        var capsule = row.particle().capsule();
        b.addSlot(RecipeIngredientRole.INPUT, 14, 5).setBackground(slot, -1, -1).addItemStack(capsule);
        b.addSlot(RecipeIngredientRole.INPUT, 40, 5).setBackground(slot, -1, -1).addItemStacks(
                Arrays.stream(Ingredient.of(row.feedstock()).getItems()).map(s -> s.copyWithCount(ExposureChamberProcess.DOSES)).toList());
        b.addSlot(RecipeIngredientRole.OUTPUT, 109, 5).setBackground(slot, -1, -1).addItemStack(row.output().copyWithCount(ExposureChamberProcess.DOSES));
        b.addSlot(RecipeIngredientRole.OUTPUT, 135, 5).setBackground(slot, -1, -1).addItemStack(capsule.getCraftingRemainingItem());
    }

    @Override public void draw(Reaction row, IRecipeSlotsView view, GuiGraphics gui, double mouseX, double mouseY) {
        arrow.draw(gui, 70, 5);
        var font = Minecraft.getInstance().font;
        gui.drawString(font, Component.translatable("jei.hbm_m.exposure.batch"), 5, 29, 0x333333, false);
        var quote = ExposureChamberProcess.work(0, 0, 0);
        gui.drawWordWrap(font, Component.translatable("jei.hbm_m.exposure.cost", quote.ticks(), quote.energyPerTick()), 5, 42, 156, 0x333333);
        if (HbmJeiPlugin.verifyExposureDraw && row.id().equals("dineutronium")) HbmJeiPlugin.exposureDrawn = true;
    }
}
