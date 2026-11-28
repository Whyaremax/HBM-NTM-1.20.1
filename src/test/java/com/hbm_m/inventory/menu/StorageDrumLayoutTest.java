package com.hbm_m.inventory.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import net.minecraft.world.inventory.SimpleContainerData;
import org.junit.jupiter.api.Test;

class StorageDrumLayoutTest {
    @Test void originalSinglePortionSlotsFitInsideThePanelAndAboveInventory() {
        assertTrue(StorageDrumLayout.WIDTH <= 320 && StorageDrumLayout.HEIGHT <= 240);
        int slots = 0;
        for (int y = 0; y < 6; y++) for (int x = 0; x < 6; x++) if (StorageDrumLayout.isMachineSlot(x, y)) {
            slots++;
            assertTrue(35 + x * 18 - 1 > 0 && 35 + x * 18 + 17 < StorageDrumLayout.WIDTH);
            assertTrue(24 + y * 18 - 1 > 0 && 24 + y * 18 + 17 < 140);
        }
        assertEquals(StorageDrumLayout.MACHINE_SLOTS, slots);
        assertTrue(210 + 17 < StorageDrumLayout.HEIGHT);
    }

    @Test void allTwentyFourIndependentAgesSurviveSignedShortTransport() {
        assertEquals(StorageDrumLayout.MACHINE_SLOTS * 2, StorageDrumLayout.DATA_COUNT);
        var wire = new SimpleContainerData(StorageDrumLayout.DATA_COUNT);
        for (int slot = 0; slot < StorageDrumLayout.MACHINE_SLOTS; slot++) {
            int age = slot % 2 == 0 ? 216_000 + slot : 2_000_000_000 - slot;
            for (int word = 0; word < 2; word++) wire.set(slot * 2 + word, (short) ContainerDataCodec.word(age, word));
        }
        for (int slot = 0; slot < StorageDrumLayout.MACHINE_SLOTS; slot++)
            assertEquals(slot % 2 == 0 ? 216_000 + slot : 2_000_000_000 - slot, ContainerDataCodec.readInt(wire, slot * 2));
    }
}
