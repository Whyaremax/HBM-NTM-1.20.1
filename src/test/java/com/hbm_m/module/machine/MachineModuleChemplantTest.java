package com.hbm_m.module.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.hbm_m.inventory.fluid.tank.FluidTank;

class MachineModuleChemplantTest {

    @Test
    void longRecipesDoNotRequireTheirEntireCycleCostInTheEnergyBuffer() {
        MachineModuleChemplant module = new MachineModuleChemplant(
                null,
                null,
                new int[0],
                new int[0],
                FluidTank.EMPTY_ARRAY,
                FluidTank.EMPTY_ARRAY,
                null);

        assertFalse(module.requiresFullEnergyBufferToStart());
        assertFalse(MachineModuleBase.hasEnoughEnergyToStartCraft(0.0, 250_000L, 2_500L, 300));
        assertTrue(MachineModuleBase.hasEnoughEnergyForTick(250_000L, 2_500L));
    }
}
