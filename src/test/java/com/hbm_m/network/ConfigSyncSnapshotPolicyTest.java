package com.hbm_m.network;

import com.hbm_m.config.ModClothConfig;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Transport is covered by the actual client; these tests isolate snapshot authority. */
final class ConfigSyncSnapshotPolicyTest {
    private static final Map<String,String> OLDER = Map.of(
            "firebox.baseHeat", "123",
            "heatingOven.heatPullEfficiency", "0.37");

    @Test void localServerSettingsCannotBeOverwrittenByItsDelayedClientSnapshot() {
        var authoritative = new ModClothConfig();
        authoritative.firebox.baseHeat = 500;
        authoritative.heatingOven.heatPullEfficiency = 0.75;
        ConfigSyncS2CPacket.applyClientSnapshot(authoritative, OLDER, true);
        assertEquals(500, authoritative.firebox.baseHeat);
        assertEquals(0.75, authoritative.heatingOven.heatPullEfficiency);
    }

    @Test void remoteClientStillAppliesAuthoritativeServerValues() {
        var client = new ModClothConfig();
        ConfigSyncS2CPacket.applyClientSnapshot(client, OLDER, false);
        assertEquals(123, client.firebox.baseHeat);
        assertEquals(0.37, client.heatingOven.heatPullEfficiency);
    }

    @Test void onlyTheActualIntegratedServerPointerDisablesSnapshotApplication() {
        assertFalse(ConfigSyncS2CPacket.shouldApplyClientSnapshot(true));
        assertTrue(ConfigSyncS2CPacket.shouldApplyClientSnapshot(false));
    }
}
