package com.hbm_m.inventory.menu;

import net.minecraft.world.inventory.ContainerData;

/** Vanilla container-data packets carry signed shorts, not full Java ints. */
public final class ContainerDataCodec {
    private ContainerDataCodec() {}

    public static int word(long value, int index) {
        if (index < 0 || index > 3) throw new IllegalArgumentException("Invalid 16-bit word index: " + index);
        return (int) ((value >>> (index * 16)) & 0xffffL);
    }

    public static int readInt(ContainerData data, int start) {
        return (data.get(start) & 0xffff) | ((data.get(start + 1) & 0xffff) << 16);
    }

    public static long readLong(ContainerData data, int start) {
        long value = 0;
        for (int i = 0; i < 4; i++) value |= (data.get(start + i) & 0xffffL) << (i * 16);
        return value;
    }
}
