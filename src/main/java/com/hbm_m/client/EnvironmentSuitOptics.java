package com.hbm_m.client;

import com.hbm_m.powerarmor.EnvironmentSuitArmor;
import net.minecraft.client.Minecraft;

/** Visual night vision provided by the suit, independent of potion ownership. */
public final class EnvironmentSuitOptics {
    private static final boolean VERIFY = Boolean.getBoolean("hbm_m.clientSmoke");
    public static int smokeLitUpdates, smokeUnlitUpdates;

    private EnvironmentSuitOptics() {}

    public static float brightenUnderwater(float vanilla) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (player != null && client.getCameraEntity() == player && EnvironmentSuitArmor.underwaterOptics(player)) {
            if (VERIFY) smokeLitUpdates++;
            return 1F;
        }
        if (VERIFY) smokeUnlitUpdates++;
        return vanilla;
    }
}
