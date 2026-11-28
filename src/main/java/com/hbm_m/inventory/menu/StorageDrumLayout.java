package com.hbm_m.inventory.menu;
/** Original drum's clipped-corner6×6 layout contains exactly24 single-item slots. */
public final class StorageDrumLayout {
    public static final int WIDTH = 176, HEIGHT = 234, MACHINE_SLOTS = 24, DATA_COUNT = 48;
    private StorageDrumLayout() {}
    public static boolean isMachineSlot(int x, int y) { return x + y > 1 && x + y < 9 && 5 - x + y > 1 && x + 5 - y > 1; }
}
