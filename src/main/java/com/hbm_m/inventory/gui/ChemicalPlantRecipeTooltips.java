package com.hbm_m.inventory.gui;

import com.hbm_m.recipe.ChemicalPlantRecipe;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Explain the validated owned electrical-heating bridge without affecting ordinary chemistry. */
public final class ChemicalPlantRecipeTooltips {
    private ChemicalPlantRecipeTooltips() {}
    public static void appendElectricalHeating(List<Component> lines, ChemicalPlantRecipe recipe) {
        if (!recipe.isElectricalHeating()) return;
        lines.add(Component.translatable("gui.hbm_m.chemical_heating.batch", (long) recipe.getDuration() * recipe.getPowerConsumption()).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("gui.hbm_m.chemical_heating.speed").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gui.hbm_m.chemical_heating.power").withStyle(ChatFormatting.GRAY));
    }
}
