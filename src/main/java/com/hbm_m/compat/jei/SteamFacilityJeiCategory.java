package com.hbm_m.compat.jei;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachinePoweredCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineTurbineBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.SteamTurbineProcess;
import java.util.ArrayList;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;

/** Exact whole-operation ratios and energy, sourced from the generator trait processor. */
public final class SteamFacilityJeiCategory extends JeiGenericRecipeCategory<SteamFacilityJeiCategory.Process> {
    public record Process(Block machine, Fluid input, int inputAmount, Fluid output, int outputAmount, long energy, boolean generates) {}
    public static final RecipeType<Process> RECIPE_TYPE = RecipeType.create("hbm_m", "steam_facility", Process.class);
    private final IDrawable expanded;
    public SteamFacilityJeiCategory(IGuiHelper helper) { super(helper, new ItemStack[]{new ItemStack(ModBlocks.INDUSTRIAL_TURBINE.get())}); expanded = helper.createBlankDrawable(JeiNeiTextures.RECIPE_WIDTH, 90); }
    @Override public RecipeType<Process> getRecipeType() { return RECIPE_TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.hbm_m.steam_facility"); }
    @Override public IDrawable getBackground() { return expanded; }
    @Override public int getHeight() { return 90; }
    @Override protected int getInputCount(Process rule) { return 1; }
    @Override protected int getOutputCount(Process rule) { return 1; }
    @Override protected boolean hasBlueprintTemplate(Process rule) { return false; }
    @Override protected ItemStack[] getMachines(Process rule) { return new ItemStack[]{new ItemStack(rule.machine())}; }
    @Override protected void addInputSlots(IRecipeLayoutBuilder builder, Process rule, int offset) { fluid(builder, RecipeIngredientRole.INPUT, rule.input(), rule.inputAmount(), 48 + offset, 24); }
    @Override protected void addOutputSlots(IRecipeLayoutBuilder builder, Process rule, int offset) { fluid(builder, RecipeIngredientRole.OUTPUT, rule.output(), rule.outputAmount(), 120 + offset, 24); }
    private void fluid(IRecipeLayoutBuilder builder, RecipeIngredientRole role, Fluid fluid, int amount, int x, int y) {
        addItemSlot(builder, role, x, y).setFluidRenderer(Math.max(1000, amount), false, 16, 16)
                .setCustomRenderer(ForgeTypes.FLUID_STACK, new HbmFluidJeiRenderer(16, 16)).addIngredient(ForgeTypes.FLUID_STACK, new FluidStack(fluid, amount));
    }
    @Override protected void addBlueprintSlot(IRecipeLayoutBuilder builder, Process rule, int offset) {}
    @Override public void draw(Process rule, IRecipeSlotsView slots, GuiGraphics graphics, double x, double y) {
        background.draw(graphics, 0, 0); graphics.fill(0, 65, JeiNeiTextures.RECIPE_WIDTH, 90, 0xffc6c6c6); super.draw(rule, slots, graphics, x, y);
    }
    @Override protected void drawRecipeExtras(Process rule, GuiGraphics graphics) {
        var font = Minecraft.getInstance().font;
        graphics.drawString(font, Component.translatable(rule.generates() ? "jei.hbm_m.steam_facility.generates" : "jei.hbm_m.steam_facility.consumes", rule.energy()), 4, 66, 0x404040, false);
        graphics.drawString(font, Component.translatable("jei.hbm_m.steam_facility.operation"), 4, 78, 0x404040, false);
    }
    public static List<Process> recipes() {
        var result = new ArrayList<Process>();
        turbines(result, ModBlocks.STEAM_TURBINE.get(), MachineSteamTurbineBlockEntity.SMALL_EFFICIENCY);
        turbines(result, ModBlocks.TURBINE.get(), MachineTurbineBlockEntity.REGULAR_EFFICIENCY);
        turbines(result, ModBlocks.INDUSTRIAL_TURBINE.get(), MachineIndustrialTurbineBlockEntity.INDUSTRIAL_EFFICIENCY);
        turbines(result, ModBlocks.MACHINE_LARGE_TURBINE.get(), MachineLargeTurbineBlockEntity.LARGE_EFFICIENCY);
        result.add(new Process(ModBlocks.STEAM_CONDENSER.get(), ModFluids.SPENTSTEAM.getSource(), 1, Fluids.WATER, 1, MachineSteamCondenserBlockEntity.POWER_PER_MB, false));
        result.add(new Process(ModBlocks.CONDENSER_POWERED.get(), ModFluids.SPENTSTEAM.getSource(), 1, Fluids.WATER, 1, MachinePoweredCondenserBlockEntity.POWER_PER_MB, false));
        return List.copyOf(result);
    }
    private static void turbines(List<Process> result, Block machine, double efficiency) {
        for (var stage : SteamTurbineProcess.all()) {
            var rule = SteamTurbineProcess.resolve(stage.input(), efficiency);
            if (rule == null) throw new IllegalStateException("Published turbine stage is not processable");
            result.add(new Process(machine, rule.input(), rule.inputAmount(), rule.output(), rule.outputAmount(), rule.energyForOperations(1), true));
        }
    }
}
