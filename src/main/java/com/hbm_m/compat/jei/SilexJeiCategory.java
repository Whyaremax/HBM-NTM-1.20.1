package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.SilexRecipe;
import com.hbm_m.recipe.SilexWavelength;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/** Weighted outcomes are alternatives, never simultaneous guaranteed coproducts. */
public final class SilexJeiCategory extends JeiGenericRecipeCategory<SilexRecipe> {
    public static final RecipeType<SilexRecipe> RECIPE_TYPE = RecipeType.create("hbm_m", "silex", SilexRecipe.class);
    private final IDrawable expanded;
    public SilexJeiCategory(IGuiHelper helper) {
        super(helper, new ItemStack[]{new ItemStack(ModBlocks.SILEX.get()), new ItemStack(ModBlocks.FEL.get())});
        expanded = helper.createBlankDrawable(JeiNeiTextures.RECIPE_WIDTH, 113);
    }
    @Override public RecipeType<SilexRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("container.hbm_m.silex"); }
    @Override public IDrawable getBackground() { return expanded; }
    @Override public int getHeight() { return 113; }
    @Override protected int getInputCount(SilexRecipe recipe) { return recipe.getFluidInput() == null ? 2 : 1; }
    @Override protected int getOutputCount(SilexRecipe recipe) { return recipe.getOutputs().size(); }
    @Override protected boolean hasBlueprintTemplate(SilexRecipe recipe) { return true; }
    private void fluid(IRecipeLayoutBuilder b, FluidStack fluid, int x, int y) {
        addItemSlot(b, RecipeIngredientRole.INPUT, x, y).setFluidRenderer(16000, false, 16, 16)
                .setCustomRenderer(ForgeTypes.FLUID_STACK, new HbmFluidJeiRenderer(16, 16)).addIngredient(ForgeTypes.FLUID_STACK, fluid);
    }
    @Override protected void addInputSlots(IRecipeLayoutBuilder b, SilexRecipe r, int offset) {
        if (r.getFluidInput() == null) {
            addItemSlot(b, RecipeIngredientRole.INPUT, 30 + offset, 24).addIngredients(r.getItemInput());
            fluid(b, new FluidStack(ModFluids.PEROXIDE.getSource(), r.getDissolvedAmount()), 48 + offset, 24);
        } else fluid(b, new FluidStack(BuiltInRegistries.FLUID.get(r.getFluidInput()), r.getConsumedAmount()), 48 + offset, 24);
    }
    @Override protected void addOutputSlots(IRecipeLayoutBuilder b, SilexRecipe r, int offset) {
        var positions = JeiNeiLayout.getGenericOutputSlotPositions(r.getOutputs().size());
        for (int i = 0; i < r.getOutputs().size(); i++) {
            var outcome = r.getOutputs().get(i);
            addItemSlot(b, RecipeIngredientRole.OUTPUT, positions[i][0] + offset, positions[i][1]).addItemStack(outcome.stack())
                    .addTooltipCallback((slot, tooltip) -> tooltip.add(Component.translatable("jei.hbm_m.silex.weight", outcome.weight(), r.getTotalWeight())));
        }
    }
    @Override protected void addBlueprintSlot(IRecipeLayoutBuilder b, SilexRecipe r, int offset) {
        var crystals = java.util.Arrays.stream(SilexWavelength.values()).filter(w -> w.ordinal() >= r.getWavelength().ordinal())
                .map(w -> new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("hbm_m", "laser_crystal_" + switch(w) {
                    case IR -> "co2"; case VISIBLE -> "bismuth"; case UV -> "cmb"; case GAMMA -> "dnt"; case DRX -> "digamma"; default -> throw new IllegalStateException();
                })))).toList();
        addUnframedSlot(b, RecipeIngredientRole.CATALYST, 75 + offset, 10).addItemStacks(crystals);
    }
    @Override public void draw(SilexRecipe r, IRecipeSlotsView slots, GuiGraphics g, double x, double y) {
        background.draw(g, 0, 0); g.fill(0, 65, getWidth(), getHeight(), 0xffc6c6c6); super.draw(r, slots, g, x, y);
    }
    @Override protected void drawRecipeExtras(SilexRecipe r, GuiGraphics g) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, Component.translatable("jei.hbm_m.silex.solution", r.getDissolvedAmount()), 3, 65, 0x404040, false);
        g.drawString(font, Component.translatable("jei.hbm_m.silex.draw", r.getConsumedAmount(), r.getDuration()), 3, 77, 0x404040, false);
        g.drawString(font, Component.translatable("jei.hbm_m.silex.laser", Component.translatable("wavelengths.name." + r.getWavelength().id()),
                JeiNeiRendering.formatShortNumber(r.getWavelength().energyPerTick())), 3, 89, 0x404040, false);
        g.drawString(font, Component.translatable("jei.hbm_m.silex.alternative"), 3, 101, 0x404040, false);
    }
}
