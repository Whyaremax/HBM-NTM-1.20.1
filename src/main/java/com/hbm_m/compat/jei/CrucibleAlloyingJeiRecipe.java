package com.hbm_m.compat.jei;

import com.hbm_m.recipe.MoltenAlloyRecipe;
import java.util.Arrays;

import java.util.List;

/**
 * JEI display wrapper for a single crucible alloying recipe.
 *
 * Slot layout (matches legacy NEI CrucibleAlloyingHandler):
 *   inputs  → 3-wide grid: x=12+(col*18), y=6+(row*18)   — up to 6 stacks
 *   crucible→ catalyst at x=75, y=42
 *   outputs → 3-wide grid: x=102+(col*18), y=6+(row*18)  — up to 6 stacks
 */
public class CrucibleAlloyingJeiRecipe {

    private final List<MoltenMaterialJeiIngredient> inputs;
    private final List<MoltenMaterialJeiIngredient> outputs;
    private final int reactions;

    public CrucibleAlloyingJeiRecipe(MoltenAlloyRecipe recipe) {
        this.inputs = Arrays.stream(recipe.displayInputs()).map(s -> new MoltenMaterialJeiIngredient(s.type,s.amount)).toList();
        this.outputs = Arrays.stream(recipe.displayOutputs()).map(s -> new MoltenMaterialJeiIngredient(s.type,s.amount)).toList();
        this.reactions = recipe.displayBatch();
    }

    public List<MoltenMaterialJeiIngredient> getInputs() { return inputs; }
    public List<MoltenMaterialJeiIngredient> getOutputs() { return outputs; }
    public int reactions() { return reactions; }
}
