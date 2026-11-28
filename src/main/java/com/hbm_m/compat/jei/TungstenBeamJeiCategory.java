package com.hbm_m.compat.jei;

import com.hbm_m.blockentity.crates.TungstenCrateBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.SilexWavelength;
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
import net.minecraft.world.item.ItemStack;

final class TungstenBeamJeiCategory implements IRecipeCategory<TungstenBeamJeiCategory.Row> {
    record Row(int exposure) {}

    static final Row YHARONITE = new Row(TungstenCrateBlockEntity.YHARONITE_EXPOSURE);
    static final RecipeType<Row> TYPE = RecipeType.create(RefStrings.MODID, "tungsten_beam_transmutation", Row.class);
    private static final int WIDTH = 156, HEIGHT = 53;
    private final IDrawable background, icon, slot, arrow;

    TungstenBeamJeiCategory(IGuiHelper helper) {
        background = helper.createBlankDrawable(WIDTH, HEIGHT);
        icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(ModItems.CRATE_TUNGSTEN.get()));
        slot = helper.getSlotDrawable();
        arrow = helper.createDrawable(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("minecraft",
                "textures/gui/container/furnace.png"), 79, 35, 24, 17);
    }

    @Override public RecipeType<Row> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.hbm_m.tungsten_beam.title"); }
    @Override @SuppressWarnings("removal") public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder b, Row recipe, IFocusGroup focuses) {
        b.addSlot(RecipeIngredientRole.CATALYST, 12, 5).setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(ModItems.LASER_CRYSTAL_DNT.get()));
        b.addSlot(RecipeIngredientRole.INPUT, 51, 5).setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(ModItems.BILLET_POLONIUM.get()));
        b.addSlot(RecipeIngredientRole.OUTPUT, 105, 5).setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(ModItems.BILLET_YHARONITE.get()));
    }

    @Override
    public void draw(Row row, IRecipeSlotsView view, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 72, 5);
        var font = Minecraft.getInstance().font;
        int rate = (int) SilexWavelength.GAMMA.energyPerTick();
        var pulses = Component.translatable("jei.hbm_m.tungsten_beam.pulses", (row.exposure() + rate - 1) / rate);
        var alignment = Component.translatable("jei.hbm_m.tungsten_beam.align");
        graphics.drawString(font, pulses, 6, 28, 0x333333, false);
        graphics.drawString(font, alignment, 6, 40, 0x333333, false);
        if (HbmJeiPlugin.verifyTungstenBeamDraw) {
            if (font.width(pulses) > WIDTH - 12 || font.width(alignment) > WIDTH - 12
                    || !isExact(view, RecipeIngredientRole.CATALYST, ModItems.LASER_CRYSTAL_DNT.get())
                    || !isExact(view, RecipeIngredientRole.INPUT, ModItems.BILLET_POLONIUM.get())
                    || !isExact(view, RecipeIngredientRole.OUTPUT, ModItems.BILLET_YHARONITE.get())) {
                throw new AssertionError("Rendered Tungsten Beam JEI row has clipped text or wrong quantities");
            }
            HbmJeiPlugin.tungstenBeamDrawn = true;
        }
    }

    private static boolean isExact(IRecipeSlotsView view, RecipeIngredientRole role, net.minecraft.world.item.Item item) {
        var stacks = view.getSlotViews(role).stream().flatMap(slot -> slot.getItemStacks()).toList();
        return stacks.size() == 1 && ItemStack.matches(stacks.get(0), new ItemStack(item));
    }
}
