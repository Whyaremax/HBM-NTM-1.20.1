package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.StorageDrumDecay;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
/** Exact aging products, including both mandatory retained fluid coproducts. */
public final class StorageDrumDecayJeiCategory extends JeiCoproductRecipeCategory<StorageDrumDecay.Definition> {
    public static final RecipeType<StorageDrumDecay.Definition> RECIPE_TYPE = RecipeType.create("hbm_m", "storage_drum_decay", StorageDrumDecay.Definition.class);
    public StorageDrumDecayJeiCategory(IGuiHelper helper) { super(helper, new ItemStack[]{new ItemStack(ModBlocks.MACHINE_STORAGE_DRUM.get())}); }
    @Override public RecipeType<StorageDrumDecay.Definition> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.hbm_m.storage_drum_decay"); }
    @Override protected int getInputCount(StorageDrumDecay.Definition rule) { return 1; }
    @Override protected int getOutputCount(StorageDrumDecay.Definition rule) { return 1 + (rule.liquid() > 0 ? 1 : 0) + (rule.gas() > 0 ? 1 : 0); }
    @Override protected boolean hasBlueprintTemplate(StorageDrumDecay.Definition rule) { return false; }
    @Override protected void addInputSlots(IRecipeLayoutBuilder builder, StorageDrumDecay.Definition rule, int offset) { addItemSlot(builder, RecipeIngredientRole.INPUT, 48 + offset, 24).addItemStack(rule.input()); }
    @Override protected void addOutputSlots(IRecipeLayoutBuilder builder, StorageDrumDecay.Definition rule, int offset) {
        var positions = JeiNeiLayout.getGenericOutputSlotPositions(getOutputCount(rule)); int index = 0;
        addItemSlot(builder, RecipeIngredientRole.OUTPUT, positions[index][0] + offset, positions[index++][1]).addItemStack(rule.output());
        if (rule.liquid() > 0) fluid(builder, new FluidStack(ModFluids.WASTEFLUID.getSource(), rule.liquid()), positions[index][0] + offset, positions[index++][1]);
        if (rule.gas() > 0) fluid(builder, new FluidStack(ModFluids.WASTEGAS.getSource(), rule.gas()), positions[index][0] + offset, positions[index][1]);
    }
    private void fluid(IRecipeLayoutBuilder builder, FluidStack stack, int x, int y) {
        addItemSlot(builder, RecipeIngredientRole.OUTPUT, x, y).setFluidRenderer(16000, false, 16, 16)
                .setCustomRenderer(ForgeTypes.FLUID_STACK, new HbmFluidJeiRenderer(16, 16)).addIngredient(ForgeTypes.FLUID_STACK, stack);
    }
    @Override protected void addBlueprintSlot(IRecipeLayoutBuilder builder, StorageDrumDecay.Definition rule, int offset) {}
    @Override protected int duration(StorageDrumDecay.Definition rule) { return rule.durationTicks(); }
    @Override protected long power(StorageDrumDecay.Definition rule) { return 0; }
    public static java.util.List<StorageDrumDecay.Definition> recipes() {
        return StorageDrumDecay.all().stream().map(rule -> new StorageDrumDecay.Definition(rule.input(), rule.output(), rule.liquid(), rule.gas(), rule.longLived(), rule.divisor())).toList();
    }
}
