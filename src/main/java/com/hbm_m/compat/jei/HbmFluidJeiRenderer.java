package com.hbm_m.compat.jei;

import java.util.List;

import com.hbm_m.client.gui.FluidGuiRendering;

import mezz.jei.api.ingredients.IIngredientRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.fluids.FluidStack;

/** Uses the same fluid swatches as HBM's machine screens, including pressurized ingredients. */
public class HbmFluidJeiRenderer implements IIngredientRenderer<FluidStack> {

    private final int width;
    private final int height;

    public HbmFluidJeiRenderer(int width, int height) {
        this.width = width;
        this.height = height;
    }

    @Override
    public void render(GuiGraphics guiGraphics, FluidStack ingredient) {
        if (ingredient != null) FluidGuiRendering.renderFluid(guiGraphics, ingredient, 0, 0, width, height);
    }

    @Override
    @SuppressWarnings("removal")
    public List<Component> getTooltip(FluidStack ingredient, TooltipFlag flag) {
        if (ingredient == null || ingredient.isEmpty()) return List.of();
        return List.of(ingredient.getDisplayName(), Component.literal(ingredient.getAmount() + " mB"));
    }
}
