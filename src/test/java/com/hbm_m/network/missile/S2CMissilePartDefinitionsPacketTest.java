package com.hbm_m.network.missile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.hbm_m.missile.part.MissilePartDefinition;
import com.hbm_m.missile.part.MissilePartDefinition.FuelType;
import com.hbm_m.missile.part.MissilePartDefinition.PartRarity;
import com.hbm_m.missile.part.MissilePartDefinition.PartSize;
import com.hbm_m.missile.part.MissilePartDefinition.PartType;
import com.hbm_m.missile.part.MissilePartDefinition.PayloadType;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

class S2CMissilePartDefinitionsPacketTest {
    @Test
    void authoritativeSnapshotPreservesDescriptionsAndAssemblyStatistics() {
        ResourceLocation chipId = id("mp_c_5");
        ResourceLocation warheadId = id("mp_warhead_15_n2");
        Map<ResourceLocation, MissilePartDefinition> definitions = new LinkedHashMap<>();
        definitions.put(chipId, new MissilePartDefinition(
                chipId, PartType.CHIP, PartSize.ANY, PartSize.ANY,
                FuelType.NONE, PayloadType.NONE,
                0, 0, 0, 0, 0, 0.05, 1,
                PartRarity.COMMON, "mp_chip_5", "Long-range guidance", "HBM", "L5", false));
        definitions.put(warheadId, new MissilePartDefinition(
                warheadId, PartType.WARHEAD, PartSize.NONE, PartSize.SIZE_15,
                FuelType.NONE, PayloadType.N2,
                0, 0, 0, 5, 100, 0, 20,
                PartRarity.RARE, "mp_warhead_15_n2", "N2", "", "[screams geometrically]", false));

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new S2CMissilePartDefinitionsPacket(definitions).write(buffer);
            S2CMissilePartDefinitionsPacket decoded =
                    S2CMissilePartDefinitionsPacket.decode(buffer);

            assertEquals(definitions, decoded.definitions());
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("hbm_m", path);
    }
}
