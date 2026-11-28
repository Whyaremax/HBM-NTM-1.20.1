package com.hbm_m.recipe.index;

import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Stable fingerprint for restart-safe in-progress machine recipes. */
public final class RecipeFingerprint {
    private RecipeFingerprint() {}

    public static String of(Recipe<?> recipe) {
        StringBuilder value = new StringBuilder(recipe.getId().toString());
        appendStack(value, recipe.getResultItem(null));
        for (Ingredient ingredient : recipe.getIngredients()) {
            value.append("|in[");
            for (ItemStack match : ingredient.getItems()) appendStack(value, match);
            value.append(']');
        }
        if (recipe instanceof AssemblerRecipe assembler) {
            value.append("|assembler:").append(assembler.getDuration()).append(':')
                    .append(assembler.getPowerConsumption()).append(':').append(assembler.getBlueprintPool());
        } else if (recipe instanceof com.hbm_m.recipe.PurexRecipe purex) {
            value.append("|purex:").append(purex.getDuration()).append(':')
                    .append(purex.getPowerConsumption()).append(':').append(purex.getBlueprintPool());
            purex.getItemInputs().forEach(input -> value.append("|count:").append(input.count()));
            purex.getFluidInputs().forEach(input -> value.append("|fi:").append(input.fluidId()).append(':').append(input.amount()));
            purex.getItemOutputs().forEach(output -> appendStack(value.append("|io:"), output));
            purex.getFluidOutputs().forEach(output -> value.append("|fo:")
                    .append(BuiltInRegistries.FLUID.getKey(output.getFluid())).append(':').append(output.getAmount()));
        } else if (recipe instanceof com.hbm_m.recipe.SilexRecipe silex) {
            value.append("|silex:").append(silex.getFluidInput()).append(':')
                    .append(silex.getDissolvedAmount()).append(':').append(silex.getConsumedAmount())
                    .append(':').append(silex.getWavelength().name()).append(':').append(silex.getDuration());
            silex.getOutputs().forEach(outcome -> {
                appendStack(value.append("|out:"), outcome.stack());
                value.append("|weight:").append(outcome.weight());
            });
        } else if (recipe instanceof ChemicalPlantRecipe chemical) {
            value.append("|chemical:").append(chemical.getDuration()).append(':')
                    .append(chemical.getPowerConsumption()).append(':').append(chemical.getBlueprintPool());
            chemical.getFluidInputs().forEach(input -> value.append("|fi:").append(input.fluidId()).append(':').append(input.amount()));
            chemical.getItemOutputs().forEach(output -> appendStack(value.append("|io:"), output));
            chemical.getFluidOutputs().forEach(output -> value.append("|fo:")
                    .append(BuiltInRegistries.FLUID.getKey(output.getFluid())).append(':').append(output.getAmount()));
        }
        return sha256(value.toString());
    }

    private static void appendStack(StringBuilder value, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            value.append("empty");
            return;
        }
        value.append(BuiltInRegistries.ITEM.getKey(stack.getItem())).append('*').append(stack.getCount());
        if (stack.hasTag()) value.append(stack.getTag());
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }
}
