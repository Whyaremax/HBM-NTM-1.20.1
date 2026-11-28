package com.hbm_m.recipe;

import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.inventory.fluid.ModFluids;
import java.util.List;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Original passive fractionation: every input batch is 100mB; both coproducts are mandatory. */
public final class FractionRecipes {
    public static final int INPUT_AMOUNT=100,DURATION=10,TANK_CAPACITY=4000;
    public record Entry(Fluid input,Fluid left,int leftAmount,Fluid right,int rightAmount) { }
    private FractionRecipes() {}
    private static final class Table {
        private static final List<Entry> ALL=List.of(
            new Entry(ModFluids.HEAVYOIL.getSource(),ModFluids.BITUMEN.getSource(),30,ModFluids.SMEAR.getSource(),70),
            new Entry(ModFluids.HEAVYOIL_VACUUM.getSource(),ModFluids.SMEAR.getSource(),40,ModFluids.HEATINGOIL_VACUUM.getSource(),60),
            new Entry(ModFluids.SMEAR.getSource(),ModFluids.HEATINGOIL.getSource(),60,ModFluids.LUBRICANT.getSource(),40),
            new Entry(ModFluids.NAPHTHA.getSource(),ModFluids.HEATINGOIL.getSource(),40,ModFluids.DIESEL.getSource(),60),
            new Entry(ModFluids.NAPHTHA_DS.getSource(),ModFluids.XYLENE.getSource(),60,ModFluids.DIESEL_REFORM.getSource(),40),
            new Entry(ModFluids.NAPHTHA_CRACK.getSource(),ModFluids.HEATINGOIL.getSource(),30,ModFluids.DIESEL_CRACK.getSource(),70),
            new Entry(ModFluids.LIGHTOIL.getSource(),ModFluids.DIESEL.getSource(),40,ModFluids.KEROSENE.getSource(),60),
            new Entry(ModFluids.LIGHTOIL_DS.getSource(),ModFluids.DIESEL_REFORM.getSource(),60,ModFluids.KEROSENE_REFORM.getSource(),40),
            new Entry(ModFluids.LIGHTOIL_CRACK.getSource(),ModFluids.KEROSENE.getSource(),70,ModFluids.PETROLEUM.getSource(),30),
            new Entry(ModFluids.COALOIL.getSource(),ModFluids.COALGAS.getSource(),30,ModFluids.CRUDE_OIL.getSource(),70),
            new Entry(ModFluids.COALCREOSOTE.getSource(),ModFluids.COALOIL.getSource(),10,ModFluids.BITUMEN.getSource(),90),
            new Entry(ModFluids.REFORMATE.getSource(),ModFluids.AROMATICS.getSource(),40,ModFluids.XYLENE.getSource(),60),
            new Entry(ModFluids.LIGHTOIL_VACUUM.getSource(),ModFluids.KEROSENE.getSource(),70,ModFluids.REFORMGAS.getSource(),30),
            new Entry(ModFluids.EGG.getSource(),ModFluids.CHOLESTEROL.getSource(),50,ModFluids.RADIOSOLVENT.getSource(),50),
            new Entry(ModFluids.OIL_COKER.getSource(),ModFluids.CRACKOIL.getSource(),30,ModFluids.HEATINGOIL.getSource(),70),
            new Entry(ModFluids.NAPHTHA_COKER.getSource(),ModFluids.NAPHTHA_CRACK.getSource(),75,ModFluids.LIGHTOIL_CRACK.getSource(),25),
            new Entry(ModFluids.GAS_COKER.getSource(),ModFluids.AROMATICS.getSource(),25,ModFluids.CARBONDIOXIDE.getSource(),75),
            new Entry(ModFluids.CHLOROCALCITE_MIX.getSource(),ModFluids.CHLOROCALCITE_CLEANED.getSource(),50,ModFluids.COLLOID.getSource(),50),
            new Entry(ModFluids.BAUXITE_SOLUTION.getSource(),ModFluids.REDMUD.getSource(),50,ModFluids.SODIUM_ALUMINATE.getSource(),50));
    }
    public static List<Entry> all(){return Table.ALL;}
    public static @Nullable Entry get(Fluid input){for(var recipe:all())if(VanillaFluidEquivalence.sameSubstance(recipe.input(),input))return recipe;return null;}
}
