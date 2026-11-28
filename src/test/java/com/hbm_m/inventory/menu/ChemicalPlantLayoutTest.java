package com.hbm_m.inventory.menu;

import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ChemicalPlantLayoutTest {
    @Test
    void recipeIconHasOnePixelPaddingInsideItsClickableFrame() {
        assertTrue(ChemicalPlantLayout.RECIPE_ICON_X == ChemicalPlantLayout.RECIPE_FRAME_X + 1);
        assertTrue(ChemicalPlantLayout.RECIPE_ICON_Y == ChemicalPlantLayout.RECIPE_FRAME_Y + 1);
        assertTrue(ChemicalPlantLayout.RECIPE_ICON_X + ChemicalPlantLayout.RECIPE_ICON_SIZE
                == ChemicalPlantLayout.RECIPE_FRAME_X + ChemicalPlantLayout.RECIPE_FRAME_SIZE - 1);
        assertTrue(ChemicalPlantLayout.RECIPE_ICON_Y + ChemicalPlantLayout.RECIPE_ICON_SIZE
                == ChemicalPlantLayout.RECIPE_FRAME_Y + ChemicalPlantLayout.RECIPE_FRAME_SIZE - 1);
        assertTrue(ChemicalPlantLayout.RECIPE_FRAME_Y + ChemicalPlantLayout.RECIPE_FRAME_SIZE
                < ChemicalPlantLayout.INVENTORY_LABEL_Y);
    }
    @Test
    void panelFitsMinecraftMinimumScaledViewport() {
        assertTrue(ChemicalPlantLayout.WIDTH <= 320);
        assertTrue(ChemicalPlantLayout.HEIGHT <= 240);
    }

    @Test
    void inventoryAndHotbarFramesFitWithoutOverlap() {
        int previousBottom = ChemicalPlantLayout.INVENTORY_LABEL_Y + 9;
        for (int row = 0; row < 3; row++) {
            int top = ChemicalPlantLayout.INVENTORY_Y + row * 18 - 1;
            assertTrue(top >= previousBottom);
            previousBottom = top + 18;
        }
        assertTrue(ChemicalPlantLayout.HOTBAR_Y - 1 >= previousBottom);
        assertTrue(ChemicalPlantLayout.HOTBAR_Y + 17 < ChemicalPlantLayout.HEIGHT);
        assertTrue(8 + 8 * 18 + 17 < ChemicalPlantLayout.WIDTH);
    }
}
