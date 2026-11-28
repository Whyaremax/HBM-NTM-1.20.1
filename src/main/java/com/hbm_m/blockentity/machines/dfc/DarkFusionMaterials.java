package com.hbm_m.blockentity.machines.dfc;

import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

public final class DarkFusionMaterials {
    private DarkFusionMaterials() {}

    public static int fuelEfficiency(Fluid fluid) {
        if (fluid.isSame(ModFluids.HYDROGEN.getSource())) return 10;
        if (fluid.isSame(ModFluids.OXYGEN.getSource())) return 12;
        if (fluid.isSame(ModFluids.PEROXIDE.getSource())) return 14;
        if (fluid.isSame(ModFluids.DEUTERIUM.getSource()) || fluid.isSame(ModFluids.XENON.getSource())) return 15;
        if (fluid.isSame(ModFluids.TRITIUM.getSource())) return 17;
        if (fluid.isSame(ModFluids.SAS3.getSource())) return 20;
        if (fluid.isSame(ModFluids.AMAT.getSource())) return 22;
        if (fluid.isSame(ModFluids.BALEFIRE.getSource())) return 25;
        if (fluid.isSame(ModFluids.ASCHRAB.getSource())) return 27;
        return 0;
    }

    public static int coreStrength(ItemStack stack) {
        if (stack.is(ModItems.AMS_CORE_SING.get())) return 500;
        if (stack.is(ModItems.AMS_CORE_WORMHOLE.get())) return 650;
        if (stack.is(ModItems.AMS_CORE_EYEOFHARMONY.get())) return 800;
        if (stack.is(ModItems.AMS_CORE_THINGY.get())) return 2500;
        return 0;
    }

    public static int catalystColor(ItemStack stack) {
        if (stack.is(ModItems.AMS_CATALYST_ALUMINIUM.get())) return 0xCCCCCC;
        if (stack.is(ModItems.AMS_CATALYST_BERYLLIUM.get())) return 0x97978B;
        if (stack.is(ModItems.AMS_CATALYST_CAESIUM.get())) return 0x6400FF;
        if (stack.is(ModItems.AMS_CATALYST_CERIUM.get())) return 0x1D3FFF;
        if (stack.is(ModItems.AMS_CATALYST_COBALT.get())) return 0x789BBE;
        if (stack.is(ModItems.AMS_CATALYST_COPPER.get())) return 0xAADE29;
        if (stack.is(ModItems.AMS_CATALYST_DINEUTRONIUM.get())) return 0x334077;
        if (stack.is(ModItems.AMS_CATALYST_EUPHEMIUM.get())) return 0xFF9CD2;
        if (stack.is(ModItems.AMS_CATALYST_IRON.get())) return 0xFF7E22;
        if (stack.is(ModItems.AMS_CATALYST_LITHIUM.get())) return 0xFF2727;
        if (stack.is(ModItems.AMS_CATALYST_NIOBIUM.get())) return 0x3BF1B6;
        if (stack.is(ModItems.AMS_CATALYST_SCHRABIDIUM.get())) return 0x32FFFF;
        if (stack.is(ModItems.AMS_CATALYST_STRONTIUM.get())) return 0xDD0D35;
        if (stack.is(ModItems.AMS_CATALYST_THORIUM.get())) return 0x653B22;
        if (stack.is(ModItems.AMS_CATALYST_TUNGSTEN.get())) return 0xF5FF48;
        return 0;
    }

    public static int combineColors(int a, int b) {
        // Average the channels independently, without a carry across channel boundaries.
        return ((a ^ b) & 0xFEFEFE) / 2 + (a & b);
    }
}
