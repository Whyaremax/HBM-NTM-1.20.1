package com.hbm_m.client;

import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.powerarmor.RemnantArmor;
import net.minecraft.client.Minecraft;

/** Night vision is visual, not a refreshable potion that can linger or erase other effects. */
public final class RangerSuitOptics {
    private static final boolean VERIFY = Boolean.getBoolean("hbm_m.clientSmoke");
    public static int smokeLitUpdates, smokeUnlitUpdates;

    private RangerSuitOptics() {}

    public static float brighten(float vanilla) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (player != null && client.getCameraEntity() == player && PowerArmorClientState.isVATSActive()
                && RemnantArmor.hasRangerOptics(player)) {
            if (VERIFY) smokeLitUpdates++;
            return 1F;
        }
        if (VERIFY) smokeUnlitUpdates++;
        return vanilla;
    }
}
