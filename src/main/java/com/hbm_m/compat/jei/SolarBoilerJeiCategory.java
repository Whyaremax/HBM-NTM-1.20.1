package com.hbm_m.compat.jei;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineSolarBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSolarMirrorsBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import java.util.List;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
/** Solar heat is mandatory: an unlinked nearby mirror is never a process input. */
public final class SolarBoilerJeiCategory extends JeiGenericRecipeCategory<SolarBoilerJeiCategory.Process> {
    public record Process(int water, int steam, int heat, int mirrors) {}
    public static final RecipeType<Process> RECIPE_TYPE = RecipeType.create("hbm_m", "solar_boiler", Process.class);
    private final IDrawable expanded;
    public SolarBoilerJeiCategory(IGuiHelper helper) { super(helper, new ItemStack[]{new ItemStack(ModBlocks.SOLAR_BOILER.get())}); expanded = helper.createBlankDrawable(JeiNeiTextures.RECIPE_WIDTH, 102); }
    public static List<Process> recipes() { return List.of(new Process(1, MachineSolarBoilerBlockEntity.STEAM_PER_WATER, MachineSolarBoilerBlockEntity.HEAT_PER_WATER,
            (MachineSolarBoilerBlockEntity.HEAT_PER_WATER + MachineSolarMirrorsBlockEntity.MAX_HEAT - 1) / MachineSolarMirrorsBlockEntity.MAX_HEAT)); }
    @Override public RecipeType<Process> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("container.hbm_m.solar_boiler"); }
    @Override public IDrawable getBackground() { return expanded; }
    @Override public int getHeight() { return 102; }
    @Override protected int getInputCount(Process rule) { return 1; }
    @Override protected int getOutputCount(Process rule) { return 1; }
    @Override protected boolean hasBlueprintTemplate(Process rule) { return true; }
    @Override protected void addInputSlots(IRecipeLayoutBuilder builder, Process rule, int offset) {
        addItemSlot(builder, RecipeIngredientRole.INPUT, 48, 24).setFluidRenderer(1000, false, 16, 16).setCustomRenderer(ForgeTypes.FLUID_STACK, new HbmFluidJeiRenderer(16,16)).addIngredient(ForgeTypes.FLUID_STACK, new FluidStack(Fluids.WATER, rule.water()));
    }
    @Override protected void addOutputSlots(IRecipeLayoutBuilder builder, Process rule, int offset) {
        addItemSlot(builder, RecipeIngredientRole.OUTPUT, 120, 24).setFluidRenderer(1000, false, 16, 16).setCustomRenderer(ForgeTypes.FLUID_STACK, new HbmFluidJeiRenderer(16,16)).addIngredient(ForgeTypes.FLUID_STACK, new FluidStack(ModFluids.STEAM.getSource(), rule.steam()));
    }
    @Override protected void addBlueprintSlot(IRecipeLayoutBuilder builder, Process rule, int offset) {
        addUnframedSlot(builder, RecipeIngredientRole.CATALYST, 75, 10).addItemStacks(List.of(new ItemStack(ModBlocks.SOLAR_MIRRORS.get()), new ItemStack(ModItems.MIRROR_TOOL.get())));
    }
    @Override public void draw(Process rule, IRecipeSlotsView slots, GuiGraphics graphics, double x, double y) {
        background.draw(graphics, 0, 0); graphics.fill(0,65,getWidth(),getHeight(),0xffc6c6c6); super.draw(rule, slots, graphics, x, y);
    }
    @Override protected void drawRecipeExtras(Process rule, GuiGraphics graphics) {
        var font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable("jei.hbm_m.solar.heat", rule.heat()), 3,65,0x404040,false);
        graphics.drawString(font, Component.translatable("jei.hbm_m.solar.mirrors", rule.mirrors()), 3,77,0x404040,false);
        graphics.drawString(font, Component.translatable("jei.hbm_m.solar.sunlight"), 3,89,0x404040,false);
    }
}
