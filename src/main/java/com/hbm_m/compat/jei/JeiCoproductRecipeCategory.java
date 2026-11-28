package com.hbm_m.compat.jei;

import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** Extra rows of coproducts need a separate footer, not text over their bottom slots. */
public abstract class JeiCoproductRecipeCategory<R> extends JeiGenericRecipeCategory<R> {
    private final IDrawable expanded;
    protected JeiCoproductRecipeCategory(IGuiHelper helper, ItemStack[] machines) {
        super(helper, machines); expanded = helper.createBlankDrawable(JeiNeiTextures.RECIPE_WIDTH, 88);
    }
    protected abstract int duration(R recipe);
    protected abstract long power(R recipe);
    @Override public IDrawable getBackground() { return expanded; }
    @Override public int getHeight() { return 88; }
    @Override public void draw(R recipe, IRecipeSlotsView view, GuiGraphics graphics, double x, double y) {
        background.draw(graphics, 0, 0);
        graphics.fill(0, 65, JeiNeiTextures.RECIPE_WIDTH, 88, 0xffc6c6c6);
        super.draw(recipe, view, graphics, x, y);
    }
    @Override protected final void drawRecipeExtras(R recipe, GuiGraphics graphics) {
        var font = Minecraft.getInstance().font;
        String time = JeiNeiRendering.formatShortNumber(duration(recipe)) + " ticks";
        String energy = JeiNeiRendering.formatShortNumber(power(recipe)) + " HE/t";
        graphics.drawString(font, time, 164 - font.width(time), 65, 0x404040, false);
        graphics.drawString(font, energy, 164 - font.width(energy), 77, 0x404040, false);
    }
}
