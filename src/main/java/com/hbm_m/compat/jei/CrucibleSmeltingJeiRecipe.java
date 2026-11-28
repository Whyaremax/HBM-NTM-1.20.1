package com.hbm_m.compat.jei;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * JEI display wrapper for a single crucible smelting recipe.
 *
 * Slot layout (matches legacy NEI CrucibleSmeltingHandler):
 *   input   @ x=48,  y=24   — single stack
 *   crucible@ x=75,  y=42   — catalyst
 *   outputs @ 3-wide grid: x=102+(col*18), y=6+(row*18) — up to 6 stacks
 */
public class CrucibleSmeltingJeiRecipe {

    private final ItemStack input;
    private final List<ItemStack> outputs;
    private final List<ItemStack> inputs;
    private final MoltenMaterialJeiIngredient molten;

    public CrucibleSmeltingJeiRecipe(ItemStack input, List<ItemStack> outputs) {
        this.input   = input;
        this.outputs = outputs;
        this.inputs = List.of(input);
        this.molten = null;
    }
    public CrucibleSmeltingJeiRecipe(List<ItemStack> inputs,MoltenMaterialJeiIngredient molten){this.inputs=List.copyOf(inputs);this.input=inputs.get(0);this.outputs=List.of();this.molten=molten;}
    public List<ItemStack> getInputs(){return inputs;}
    public MoltenMaterialJeiIngredient getMolten(){return molten;}

    public ItemStack getInput()         { return input; }
    public List<ItemStack> getOutputs() { return outputs; }
}
