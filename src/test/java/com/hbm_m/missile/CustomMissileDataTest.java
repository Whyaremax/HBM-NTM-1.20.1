package com.hbm_m.missile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hbm_m.missile.part.MissilePartDefinition;
import com.hbm_m.missile.part.MissilePartDefinition.FuelType;
import com.hbm_m.missile.part.MissilePartDefinition.PartRarity;
import com.hbm_m.missile.part.MissilePartDefinition.PartSize;
import com.hbm_m.missile.part.MissilePartDefinition.PartType;
import com.hbm_m.missile.part.MissilePartDefinition.PayloadType;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class CustomMissileDataTest {
    private static final ResourceLocation CHIP = id("chip");
    private static final ResourceLocation WARHEAD = id("warhead");
    private static final ResourceLocation FUSELAGE = id("fuselage");
    private static final ResourceLocation FINS = id("fins");
    private static final ResourceLocation THRUSTER = id("thruster");

    @Test
    void compatibleDefinitionsResolveLegacyStatistics() {
        CustomMissileData data = new CustomMissileData(CHIP, WARHEAD, FUSELAGE, FINS, THRUSTER);
        CustomMissileData.ValidationResult result = data.resolve(validDefinitions());

        assertTrue(result.valid());
        assertEquals(PayloadType.HE, result.resolved().payload());
        assertEquals(FuelType.KEROSENE, result.resolved().fuel());
        assertEquals(15.0D, result.resolved().strength(), 0.00001D);
        assertEquals(50, result.resolved().poweredFlightTicks());
        assertEquals(0.05D, result.resolved().inaccuracy(), 0.00001D);
        assertEquals(45.0D, result.resolved().health(), 0.00001D);
    }

    @Test
    void connectorFuelAndLiftFailuresAreRejectedIndependently() {
        Map<ResourceLocation, MissilePartDefinition> definitions = validDefinitions();
        definitions.put(THRUSTER, part(THRUSTER, PartType.THRUSTER, PartSize.SIZE_15, PartSize.NONE,
                FuelType.KEROSENE, PayloadType.NONE, 0, 2, 2, 0, 0, 0, 10));
        assertEquals(CustomMissileData.ValidationStatus.THRUSTER_CONNECTOR_MISMATCH,
                new CustomMissileData(CHIP, WARHEAD, FUSELAGE, FINS, THRUSTER)
                        .resolve(definitions).status());

        definitions = validDefinitions();
        definitions.put(THRUSTER, part(THRUSTER, PartType.THRUSTER, PartSize.SIZE_10, PartSize.NONE,
                FuelType.SOLID, PayloadType.NONE, 0, 2, 2, 0, 0, 0, 10));
        assertEquals(CustomMissileData.ValidationStatus.FUEL_MISMATCH,
                new CustomMissileData(CHIP, WARHEAD, FUSELAGE, FINS, THRUSTER)
                        .resolve(definitions).status());

        definitions = validDefinitions();
        definitions.put(THRUSTER, part(THRUSTER, PartType.THRUSTER, PartSize.SIZE_10, PartSize.NONE,
                FuelType.KEROSENE, PayloadType.NONE, 0, 2, 1, 0, 0, 0, 10));
        assertEquals(CustomMissileData.ValidationStatus.WARHEAD_TOO_HEAVY,
                new CustomMissileData(CHIP, WARHEAD, FUSELAGE, FINS, THRUSTER)
                        .resolve(definitions).status());
    }

    @Test
    void versionedNbtRoundTripsAndRejectsUnknownFormats() {
        CustomMissileData data = new CustomMissileData(CHIP, WARHEAD, FUSELAGE, null, THRUSTER);
        CompoundTag tag = data.toTag();
        assertEquals(data, CustomMissileData.fromTag(tag).orElseThrow());

        tag.putInt("format_version", CustomMissileData.FORMAT_VERSION + 1);
        assertFalse(CustomMissileData.fromTag(tag).isPresent());
    }

    private static Map<ResourceLocation, MissilePartDefinition> validDefinitions() {
        Map<ResourceLocation, MissilePartDefinition> definitions = new LinkedHashMap<>();
        definitions.put(CHIP, part(CHIP, PartType.CHIP, PartSize.ANY, PartSize.ANY,
                FuelType.NONE, PayloadType.NONE, 0, 0, 0, 0, 0, 0.1, 1));
        definitions.put(WARHEAD, part(WARHEAD, PartType.WARHEAD, PartSize.NONE, PartSize.SIZE_10,
                FuelType.NONE, PayloadType.HE, 0, 0, 0, 1.5, 15, 0, 5));
        definitions.put(FUSELAGE, part(FUSELAGE, PartType.FUSELAGE, PartSize.SIZE_10, PartSize.SIZE_10,
                FuelType.KEROSENE, PayloadType.NONE, 100, 0, 0, 0, 0, 0, 20));
        definitions.put(FINS, part(FINS, PartType.FINS, PartSize.SIZE_10, PartSize.SIZE_10,
                FuelType.NONE, PayloadType.NONE, 0, 0, 0, 0, 0, 0.5, 10));
        definitions.put(THRUSTER, part(THRUSTER, PartType.THRUSTER, PartSize.SIZE_10, PartSize.NONE,
                FuelType.KEROSENE, PayloadType.NONE, 0, 2, 2, 0, 0, 0, 10));
        return definitions;
    }

    private static MissilePartDefinition part(ResourceLocation id, PartType type, PartSize top,
                                                PartSize bottom, FuelType fuel, PayloadType payload,
                                                double capacity, double consumption, double lift,
                                                double weight, double strength, double inaccuracy,
                                                double health) {
        return new MissilePartDefinition(id, type, top, bottom, fuel, payload,
                capacity, consumption, lift, weight, strength, inaccuracy, health,
                PartRarity.COMMON, id.getPath(), "", "", "", false);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("hbm_m_test", path);
    }
}
