package com.hbm_m.inventory.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import net.minecraft.world.inventory.SimpleContainerData;
import org.junit.jupiter.api.Test;

class ContainerDataCodecTest {
    @Test void signedShortPacketsPreserveLongEnergyValues() {
        for (long value : new long[]{0, 32767, 32768, 65535, 65536, 250000, 0x1234abcdffffL, Long.MAX_VALUE}) {
            var wire = new SimpleContainerData(4);
            for (int word = 0; word < 4; word++) wire.set(word, (short) ContainerDataCodec.word(value, word));
            assertEquals(value, ContainerDataCodec.readLong(wire, 0));
        }
    }

    @Test void signedShortPacketsPreserveLongRecipeDurations() {
        for (int value : new int[]{0, 32767, 32768, 65535, 65536, 250000, Integer.MAX_VALUE}) {
            var wire = new SimpleContainerData(2);
            for (int word = 0; word < 2; word++) wire.set(word, (short) ContainerDataCodec.word(value, word));
            assertEquals(value, ContainerDataCodec.readInt(wire, 0));
        }
    }
}
