package com.hbm_m.client.overlay;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.SuitDash;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class SuitDashOverlay {
    private static final ResourceLocation ART = RefStrings.resourceLocation("textures/misc/overlay_suit_dash.png");
    private static LocalPlayer owner;
    private static int charges, stamina;

    public static final IGuiOverlay OVERLAY = (gui, graphics, partial, w, h) -> {
        int shown = activeCharges();
        if (shown == 0 || Minecraft.getInstance().options.hideGui) return;
        graphics.blit(ART, 6, h - 42, 107, 18, 7, 10);
        for (int index = 0; index < shown; index++) {
            int x = 16 + (index % 3) * 32;
            int y = h - 42 - index / 3 * 12;
            int fill = Mth.clamp(stamina - index * SuitDash.STAMINA_PER_DASH, 0, SuitDash.STAMINA_PER_DASH);
            graphics.blit(ART, x, y, 76, 48, 30, 10);
            if (fill > 0) graphics.blit(ART, x, y, 76, fill == 30 ? 28 : (index == 0 ? 18 : 38), fill, 10);
        }
    };

    private SuitDashOverlay() {}

    public static void sync(int maximum, int remaining) {
        owner = Minecraft.getInstance().player;
        charges = Mth.clamp(maximum, 0, SuitDash.MAX_CHARGES);
        stamina = Mth.clamp(remaining, 0, charges * SuitDash.STAMINA_PER_DASH);
    }

    public static int activeCharges() {
        var player = Minecraft.getInstance().player;
        return owner == player ? Math.min(charges, SuitDash.charges(player)) : 0;
    }

    public static int stamina() { return activeCharges() == 0 ? 0 : stamina; }
}
