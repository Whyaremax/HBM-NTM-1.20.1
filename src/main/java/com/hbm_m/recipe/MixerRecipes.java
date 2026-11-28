package com.hbm_m.recipe;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Recipe table for the Industrial Mixer.
 *
 * <p>Port of the relevant subset of {@code com.hbm.inventory.recipes.MixerRecipes} from 1.7.10:
 * the Mixer combines two input fluids into a single output fluid over time while consuming
 * energy. Recipes are populated via a static initializer so this class doesn't need to be
 * touched/called from {@code MainRegistry} - simply referencing {@link #getAll()} or
 * {@link #findRecipe(Fluid, Fluid)} triggers class loading and population.</p>
 */
public final class MixerRecipes {

    private static final List<MixerRecipe> RECIPES = new ArrayList<>();

    private MixerRecipes() {}

    /**
     * Single mixer recipe: two input fluids (in any tank order) combine into one output fluid.
     */
    public record MixerRecipe(
            Fluid inputA, int amountA,
            Fluid inputB, int amountB,
            Fluid output, int outputAmount,
            int duration,
            long energyPerTick,
            @Nullable Ingredient solidInput,int solidCount) {

        public MixerRecipe(Fluid inputA,int amountA,Fluid inputB,int amountB,Fluid output,int outputAmount,int duration,long energyPerTick){
            this(inputA,amountA,inputB,amountB,output,outputAmount,duration,energyPerTick,null,0);
        }
        public MixerRecipe {
            if(amountA<0||amountB<0||amountA+amountB<=0&&solidCount<=0||amountA>16_000||amountB>16_000
                    ||amountA>0&&!CompressorRecipes.validFluid(inputA)||amountB>0&&!CompressorRecipes.validFluid(inputB)
                    ||!CompressorRecipes.validFluid(output)||outputAmount<1||outputAmount>24_000
                    ||duration<1||duration>1_000_000||energyPerTick<1||energyPerTick>1_000_000
                    ||(solidInput==null)!=(solidCount==0)||solidCount<0||solidCount>64)
                throw new IllegalArgumentException("Invalid bounded mixer recipe");
        }
        public boolean matchesSolid(ItemStack solid){return solidInput==null||!solid.isEmpty()
                &&solid.getCount()>=solidCount&&solidInput.test(solid);}

        /** Returns true if the given pair of fluids matches this recipe in either tank order. */
        public boolean matches(Fluid tankA, Fluid tankB) {
            boolean direct = (amountA==0||VanillaFluidEquivalence.sameSubstance(tankA, inputA))
                    && (amountB==0||VanillaFluidEquivalence.sameSubstance(tankB, inputB));
            boolean swapped = (amountB==0||VanillaFluidEquivalence.sameSubstance(tankA, inputB))
                    && (amountA==0||VanillaFluidEquivalence.sameSubstance(tankB, inputA));
            return direct || swapped;
        }

        /**
         * Returns true if {@code tankA} corresponds to {@link #inputA} (i.e. tanks are NOT
         * swapped relative to this recipe's declaration order). Used to determine which tank
         * to drain by which amount.
         */
        public boolean isDirectOrder(Fluid tankA) {
            return VanillaFluidEquivalence.sameSubstance(tankA, inputA);
        }
    }

    /**
     * Finds a recipe matching the two given input fluids (order-independent).
     * Returns {@code null} if either fluid is empty/none or no recipe matches.
     */
    @Nullable
    public static MixerRecipe findRecipe(Fluid tankA, Fluid tankB) {
        return findRecipe(tankA,tankB,ItemStack.EMPTY);
    }
    @Nullable
    public static MixerRecipe findRecipe(Fluid tankA,Fluid tankB,ItemStack solid){
        if(tankA==null||tankB==null)return null;

        for (MixerRecipe recipe : RECIPES) {
            if (recipe.matches(tankA, tankB)&&recipe.matchesSolid(solid)) {
                return recipe;
            }
        }
        return null;
    }

    public static List<MixerRecipe> getAll() {
        return List.copyOf(RECIPES);
    }

    private static void add(Fluid inputA, int amountA, Fluid inputB, int amountB,
                             Fluid output, int outputAmount, int duration, long energyPerTick) {
        RECIPES.add(new MixerRecipe(inputA, amountA, inputB, amountB, output, outputAmount, duration, energyPerTick));
    }

    static {
        RECIPES.add(new MixerRecipe(Fluids.WATER, 1_800, Fluids.EMPTY, 0,
                ModFluids.COOLANT.getSource(), 2_000, 50, 50, Ingredient.of(ModItems.SALTPETER.get()), 1));
        RECIPES.add(new MixerRecipe(ModFluids.COOLANT.getSource(), 1_800, Fluids.EMPTY, 0,
                ModFluids.CRYOGEL.getSource(), 2_000, 50, 50, Ingredient.of(ModItems.POWDER_ICE.get()), 1));
        // Original MixerRecipes51-53, TileEntityMachineMixer base50HE/t.
        RECIPES.add(new MixerRecipe(ModFluids.RADIOSOLVENT.getSource(),500,Fluids.EMPTY,0,ModFluids.EGG.getSource(),1000,50,50,Ingredient.of(net.minecraft.world.item.Items.EGG),1));
        // Original Items.fish wildcard is the four RAW variants, not cooked fish.
        RECIPES.add(new MixerRecipe(Fluids.EMPTY,0,Fluids.EMPTY,0,ModFluids.FISHOIL.getSource(),100,50,50,
                Ingredient.of(net.minecraft.world.item.Items.COD,net.minecraft.world.item.Items.SALMON,net.minecraft.world.item.Items.TROPICAL_FISH,net.minecraft.world.item.Items.PUFFERFISH),1));
        RECIPES.add(new MixerRecipe(Fluids.EMPTY,0,Fluids.EMPTY,0,ModFluids.SUNFLOWEROIL.getSource(),100,50,50,Ingredient.of(net.minecraft.world.item.Items.SUNFLOWER),1));
        // Original MixerRecipes89-90: ordinary paid fuel blending, not a
        // Hydrotreater shortcut or a different isotope/material identity.
        add(ModFluids.DIESEL.getSource(),900,ModFluids.REFORMATE.getSource(),100,
                ModFluids.DIESEL_REFORM.getSource(),1000,50,50);
        add(ModFluids.DIESEL_CRACK.getSource(),900,ModFluids.REFORMATE.getSource(),100,
                ModFluids.DIESEL_CRACK_REFORM.getSource(),1000,50,50);
        // Original MixerRecipes98; actual wood ash, not soot/fly ash or coal.
        RECIPES.add(new MixerRecipe(Fluids.WATER,100,Fluids.EMPTY,0,ModFluids.LYE.getSource(),100,100,50,
                Ingredient.of(ModItems.WOOD_ASH_POWDER.get()),1));
        // Original MixerRecipes104: one ANY_TAR, no input fluid, produces50mB in20paid ticks.
        RECIPES.add(new MixerRecipe(Fluids.EMPTY,0,Fluids.EMPTY,0,ModFluids.BITUMEN.getSource(),50,20,50,
                Ingredient.of(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("forge","tar"))),1));
        // Original MixerRecipes54, TileEntityMachineMixer base consumption50HE/t.
        // The other published modern fluid-only rows below remain compatibility recipes.
        RECIPES.add(new MixerRecipe(ModFluids.RADIOSOLVENT.getSource(),500,Fluids.EMPTY,0,
                ModFluids.FULLERENE.getSource(),250,50,50,Ingredient.of(ModItems.SOOT_POWDER.get()),1));
        // Sulfuric Acid: Vitriol + Water -> Sulfuric Acid
        // Direct port of the original HBM vitriol-process recipe.
        add(ModFluids.VITRIOL.getSource(), 1000,
            Fluids.WATER, 1000,
            ModFluids.SULFURIC_ACID.getSource(), 2000,
            100, 50L);

        // Biofuel: Ethanol + Sunflower Oil -> Biofuel
        // Transesterification of plant oil with ethanol yields biodiesel/biofuel.
        add(ModFluids.ETHANOL.getSource(), 1000,
            ModFluids.SUNFLOWEROIL.getSource(), 1000,
            ModFluids.BIOFUEL.getSource(), 2000,
            100, 50L);

        // Nitroglycerin: Nitric Acid + Peroxide -> Nitroglycerin
        // Simplified nitration step using fluids available in this codebase.
        add(ModFluids.NITRIC_ACID.getSource(), 1000,
            ModFluids.PEROXIDE.getSource(), 1000,
            ModFluids.NITROGLYCERIN.getSource(), 1000,
            200, 100L);

        // Chlorocalcite Mix: Calcium Solution + Chlorocalcite Solution -> Chlorocalcite Mix
        // Part of the calcium chloride / lithium extraction processing chain.
        add(ModFluids.CALCIUM_SOLUTION.getSource(), 1000,
            ModFluids.CHLOROCALCITE_SOLUTION.getSource(), 1000,
            ModFluids.CHLOROCALCITE_MIX.getSource(), 2000,
            150, 75L);
    }
}
