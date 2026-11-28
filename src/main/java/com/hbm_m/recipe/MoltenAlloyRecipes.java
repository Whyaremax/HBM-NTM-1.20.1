package com.hbm_m.recipe;

import com.hbm_m.inventory.material.MaterialStack;
import com.hbm_m.inventory.material.MaterialType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registry of crucible alloying reactions (molten material → molten material[]).
 * Port of the alloying half of legacy {@code CrucibleRecipes.registerDefaults()}.
 *
 * Exact source nugget quantities are retained in ninth-mB units. The full
 * legacy alloy catalog is not yet implemented; a material registry entry
 * alone does not establish its alloy, casting or survival route.
 */
public class MoltenAlloyRecipes {

    private static final List<MoltenAlloyRecipe> RECIPES = new ArrayList<>();
    private static boolean defaultsRegistered = false;

    public static void register(MoltenAlloyRecipe recipe) {
        RECIPES.add(recipe);
    }

    public static List<MoltenAlloyRecipe> getRecipes() {
        return Collections.unmodifiableList(RECIPES);
    }

    public static void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;

        int n = 1;
        int i = 9;

        // crucible.steel — 2 iron + 3 carbon -> 2 steel (flux omitted, no flux material in this port)
        register(MoltenAlloyRecipe.nuggets("crucible.steel", 20,
                new MaterialStack[] { new MaterialStack(MaterialType.IRON, n * 2), new MaterialStack(MaterialType.CARBON, n * 3) },
                new MaterialStack[] { new MaterialStack(MaterialType.STEEL, n * 2) }));

        // crucible.hss — 5 steel + 3 tungsten + 1 cobalt -> 9 dura steel
        register(MoltenAlloyRecipe.nuggets("crucible.hss", 9,
                new MaterialStack[] { new MaterialStack(MaterialType.STEEL, n * 5), new MaterialStack(MaterialType.TUNGSTEN, n * 3), new MaterialStack(MaterialType.COBALT, n) },
                new MaterialStack[] { new MaterialStack(MaterialType.DURA_STEEL, n * 9) }));

        // crucible.tcalloy — 8 steel + 1 technetium -> 1 tcalloy ingot
        register(MoltenAlloyRecipe.nuggets("crucible.tcalloy", 9,
                new MaterialStack[] { new MaterialStack(MaterialType.STEEL, n * 8), new MaterialStack(MaterialType.TECHNETIUM, n) },
                new MaterialStack[] { new MaterialStack(MaterialType.TCALLOY, i) }));

        // crucible.bbronze — 8 copper + 1 bismuth -> 1 bismuth bronze ingot (flux/slag omitted)
        register(MoltenAlloyRecipe.nuggets("crucible.bbronze", 9,
                new MaterialStack[] { new MaterialStack(MaterialType.COPPER, n * 8), new MaterialStack(MaterialType.BISMUTH, n) },
                new MaterialStack[] { new MaterialStack(MaterialType.BBRONZE, i) }));

        // crucible.abronze — 8 copper + 1 arsenic -> 1 arsenic bronze ingot (flux/slag omitted)
        register(MoltenAlloyRecipe.nuggets("crucible.abronze", 9,
                new MaterialStack[] { new MaterialStack(MaterialType.COPPER, n * 8), new MaterialStack(MaterialType.ARSENIC, n) },
                new MaterialStack[] { new MaterialStack(MaterialType.ABRONZE, i) }));

        // crucible.redcopper — 1 copper + 1 redstone -> 2 mingrade (mass conserving, matches original 1:1:2 ratio)
        register(MoltenAlloyRecipe.nuggets("crucible.redcopper", 2,
                new MaterialStack[] { new MaterialStack(MaterialType.COPPER, n), new MaterialStack(MaterialType.REDSTONE, n) },
                new MaterialStack[] { new MaterialStack(MaterialType.MINGRADE, n * 2) }));

        register(MoltenAlloyRecipe.nuggets("crucible.bscco",3,
                new MaterialStack[]{new MaterialStack(MaterialType.BISMUTH,2),new MaterialStack(MaterialType.STRONTIUM,2),new MaterialStack(MaterialType.CALCIUM,2),new MaterialStack(MaterialType.COPPER,3)},
                new MaterialStack[]{new MaterialStack(MaterialType.BSCCO,9)}));
        // Original CrucibleRecipes115–117: WATZ-derived solid mud is a
        // distinct material, not dirt, pollution or a Durasteel substitute.
        register(MoltenAlloyRecipe.nuggets("crucible.cmb",3,
                new MaterialStack[]{new MaterialStack(MaterialType.MAGNETIZED_TUNGSTEN,6),new MaterialStack(MaterialType.MUD,3)},
                new MaterialStack[]{new MaterialStack(MaterialType.CMB,9)}));
    }
}
