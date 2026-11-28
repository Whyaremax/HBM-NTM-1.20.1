package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemBlueprintFolder;
import com.hbm_m.recipe.PurexRecipe;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/** Original generic NEI layout, with all six solid coproduct slots retained. */
public final class PurexJeiCategory extends JeiCoproductRecipeCategory<PurexRecipe> {
    public static final RecipeType<PurexRecipe> RECIPE_TYPE = RecipeType.create("hbm_m", "purex", PurexRecipe.class);
    public PurexJeiCategory(IGuiHelper helper) { super(helper, new ItemStack[]{new ItemStack(ModBlocks.MACHINE_PUREX.get())}); }
    @Override public RecipeType<PurexRecipe> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("container.hbm_m.purex"); }
    @Override protected int getInputCount(PurexRecipe r) { return r.getItemInputs().size() + r.getFluidInputs().size(); }
    @Override protected int getOutputCount(PurexRecipe r) { return r.getItemOutputs().size() + r.getFluidOutputs().size(); }
    @Override protected boolean hasBlueprintTemplate(PurexRecipe r) { return r.requiresBlueprint(); }
    @Override protected void addInputSlots(IRecipeLayoutBuilder builder, PurexRecipe r, int offset) {
        int[][] positions = JeiNeiLayout.getGenericInputSlotPositions(getInputCount(r)); int index = 0;
        for (var input : r.getItemInputs()) {
            var slot = addItemSlot(builder, RecipeIngredientRole.INPUT, positions[index][0] + offset, positions[index++][1]);
            JeiIngredientSlots.addCountedIngredient(slot, input.ingredient(), input.count());
        }
        for (var input : r.getFluidInputs()) {
            var stack = new FluidStack(BuiltInRegistries.FLUID.get(input.fluidId()), input.amount());
            addItemSlot(builder, RecipeIngredientRole.INPUT, positions[index][0] + offset, positions[index++][1])
                    .setFluidRenderer(24_000, false, 16, 16).setCustomRenderer(ForgeTypes.FLUID_STACK, new HbmFluidJeiRenderer(16, 16))
                    .addIngredient(ForgeTypes.FLUID_STACK, stack);
        }
    }
    @Override protected void addOutputSlots(IRecipeLayoutBuilder builder, PurexRecipe r, int offset) {
        int[][] positions = JeiNeiLayout.getGenericOutputSlotPositions(getOutputCount(r)); int index = 0;
        for (var output : r.getItemOutputs()) addItemSlot(builder, RecipeIngredientRole.OUTPUT,
                positions[index][0] + offset, positions[index++][1]).addItemStack(output);
        for (var output : r.getFluidOutputs()) addItemSlot(builder, RecipeIngredientRole.OUTPUT,
                positions[index][0] + offset, positions[index++][1]).setFluidRenderer(24_000, false, 16, 16)
                .setCustomRenderer(ForgeTypes.FLUID_STACK, new HbmFluidJeiRenderer(16, 16))
                .addIngredient(ForgeTypes.FLUID_STACK, new FluidStack(output.getFluid(), (int) output.getAmount()));
    }
    @Override protected void addBlueprintSlot(IRecipeLayoutBuilder builder, PurexRecipe r, int offset) {
        if (!r.requiresBlueprint()) return;
        var folder = new ItemStack(ModItems.BLUEPRINT_FOLDER.get()); ItemBlueprintFolder.writeBlueprintPool(folder, r.getBlueprintPool());
        addUnframedSlot(builder, RecipeIngredientRole.RENDER_ONLY, 75 + offset, 10).addItemStack(folder);
    }
    @Override protected int duration(PurexRecipe r) { return r.getDuration(); }
    @Override protected long power(PurexRecipe r) { return r.getPowerConsumption(); }
}
