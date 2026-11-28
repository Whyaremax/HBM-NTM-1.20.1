package com.hbm_m.compat.jei;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.util.TemplateCraftingCosts;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** A display of a Template Folder action, not a crafting-grid recipe. */
record TemplateFolderJeiRecipe(List<Ingredient> cost, ItemStack result) {
    static List<TemplateFolderJeiRecipe> collect(List<AssemblerRecipe> assemblerRecipes) {
        var rows = new ArrayList<TemplateFolderJeiRecipe>();
        for (var stamp : TemplateCraftingCosts.stampOutputs()) {
            var result = new ItemStack(stamp);
            rows.add(new TemplateFolderJeiRecipe(List.copyOf(TemplateCraftingCosts.getCostForStamp(result)), result));
        }

        // A template selects the output item and its tag, not the assembler's batch size.
        var seen = new HashSet<CompoundTag>();
        assemblerRecipes.stream().sorted(Comparator.comparing(AssemblerRecipe::getId)).forEach(recipe -> {
            ItemStack product = recipe.getResultItem(RegistryAccess.EMPTY);
            if (product.isEmpty() || !seen.add(product.copyWithCount(1).save(new CompoundTag()))) return;
            var result = new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get());
            ItemAssemblyTemplate.writeRecipeOutput(result, product);
            rows.add(new TemplateFolderJeiRecipe(List.copyOf(TemplateCraftingCosts.getCostForTemplate(product)), result));
        });
        return List.copyOf(rows);
    }

    boolean isStamp() {
        return TemplateCraftingCosts.isStamp(result);
    }
}
