package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/** Separate passive-fractionation and powered-refinery categories, using real simultaneous outputs. */
public final class OilProcessingJeiCategory extends JeiCoproductRecipeCategory<OilProcessingJeiRecipe> {
    public static final RecipeType<OilProcessingJeiRecipe> FRACTIONATION = RecipeType.create("hbm_m", "fractionation", OilProcessingJeiRecipe.class);
    public static final RecipeType<OilProcessingJeiRecipe> REFINERY = RecipeType.create("hbm_m", "refinery", OilProcessingJeiRecipe.class);
    private final boolean fractionation;
    public OilProcessingJeiCategory(IGuiHelper helper, boolean fractionation) {
        super(helper, new ItemStack[]{new ItemStack((fractionation ? ModBlocks.FRACTION_TOWER : ModBlocks.REFINERY).get())}); this.fractionation = fractionation;
    }
    @Override public RecipeType<OilProcessingJeiRecipe> getRecipeType() { return fractionation ? FRACTIONATION : REFINERY; }
    @Override public Component getTitle() { return Component.translatable(fractionation ? "container.hbm_m.fraction_tower" : "container.hbm_m.refinery"); }
    @Override protected int getInputCount(OilProcessingJeiRecipe r) { return 1; }
    @Override protected int getOutputCount(OilProcessingJeiRecipe r) { return r.outputs().size() + (r.solid().isEmpty() ? 0 : 1); }
    @Override protected boolean hasBlueprintTemplate(OilProcessingJeiRecipe r) { return false; }
    private void fluid(IRecipeLayoutBuilder builder, RecipeIngredientRole role, FluidStack stack, int x, int y) {
        addItemSlot(builder, role, x, y).setFluidRenderer(fractionation ? 4000 : 24000, false, 16, 16)
                .setCustomRenderer(ForgeTypes.FLUID_STACK, new HbmFluidJeiRenderer(16, 16)).addIngredient(ForgeTypes.FLUID_STACK, stack);
    }
    @Override protected void addInputSlots(IRecipeLayoutBuilder builder, OilProcessingJeiRecipe r, int offset) { fluid(builder, RecipeIngredientRole.INPUT, r.input(), 48 + offset, 24); }
    @Override protected void addOutputSlots(IRecipeLayoutBuilder builder, OilProcessingJeiRecipe r, int offset) {
        var positions = JeiNeiLayout.getGenericOutputSlotPositions(getOutputCount(r)); int i = 0;
        for (var output : r.outputs()) { fluid(builder, RecipeIngredientRole.OUTPUT, output, positions[i][0] + offset, positions[i][1]); i++; }
        if (!r.solid().isEmpty()) addItemSlot(builder, RecipeIngredientRole.OUTPUT, positions[i][0] + offset, positions[i][1]).addItemStack(r.solid());
    }
    @Override protected void addBlueprintSlot(IRecipeLayoutBuilder builder, OilProcessingJeiRecipe r, int offset) { }
    @Override protected int duration(OilProcessingJeiRecipe r) { return r.duration(); }
    @Override protected long power(OilProcessingJeiRecipe r) { return r.power(); }
}
