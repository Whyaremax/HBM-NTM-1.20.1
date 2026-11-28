package com.hbm_m.recipe.index;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ModRecipeIndexTest {

    @Test
    void cacheInvalidationAdvancesTheMachineRecipeGeneration() {
        long before = ModRecipeIndex.generation();
        ModRecipeIndex.invalidateAll();
        assertTrue(ModRecipeIndex.generation() > before);
    }
}
