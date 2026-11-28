package com.hbm_m.client;

import com.hbm_m.armormod.item.NightVisionModItem;
import net.minecraft.client.Minecraft;

/** No potion is granted or removed; the ordinary vanilla lightmap remains the fallback. */
public final class HelmetNightVisionOptics {
    private static final boolean VERIFY = Boolean.getBoolean("hbm_m.clientSmoke");
    public static int smokeActiveUpdates;

    private HelmetNightVisionOptics() {}

    public static float brighten(float vanilla) {
        var client = Minecraft.getInstance();
        if (client.getCameraEntity() == client.player && NightVisionModItem.active(client.player)) {
            if (VERIFY) smokeActiveUpdates++;
            return 1F;
        }
        return vanilla;
    }
}
