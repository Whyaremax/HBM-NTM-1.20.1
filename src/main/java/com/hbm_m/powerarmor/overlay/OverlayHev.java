package com.hbm_m.powerarmor.overlay;

import java.util.Locale;

import com.hbm_m.client.overlay.OverlayGeiger;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.powerarmor.HEVArmor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Orange HEV instrument readout; does not replace vanilla or First Aid limb displays. */
public final class OverlayHev {
    public static int smokeFrames;
    private static final boolean VERIFY = Boolean.getBoolean("hbm_m.clientSmoke");

    private OverlayHev() {}

    static void render(GuiGraphics graphics, LocalPlayer player) {
        if (player.isSpectator()) return;
        var options = ModClothConfig.get();
        float capacity = 0;
        for (var stack : player.getArmorSlots()) {
            if (stack.getItem() instanceof HEVArmor piece) {
                capacity += (float) piece.getCharge(stack) / Math.max(1, piece.getMaxCharge(stack));
            }
        }
        int charge = Math.round(capacity * 25);
        int health = Math.round(player.getHealth() * 5);
        int safety = health <= 15 || charge <= 15 ? 0xff4040 : 0xff8000;
        float dose = Math.max(0, OverlayGeiger.clientPlayerRadiation);
        float rate = Math.max(0, OverlayGeiger.clientTotalEnvironmentRadiation);
        var font = Minecraft.getInstance().font;
        var vitals = Component.translatable("overlay.hbm_m.hev.vitals", health, charge);
        var rad = Component.translatable("overlay.hbm_m.hev.dose", Math.round(dose));
        var ambient = Component.translatable("overlay.hbm_m.hev.rate", String.format(Locale.ROOT, "%.1f", rate));
        int textWidth = Math.max(font.width(vitals), options.enableRadiation ? Math.max(font.width(rad), font.width(ambient)) : 0);
        // Dock clear of chat, the hotbar, health and armor.
        int x = 8, y = 8;
        graphics.fill(x - 3, y - 3, x + textWidth + 3, y + (options.enableRadiation ? 42 : 11), 0x90000000);
        graphics.drawString(font, vitals, x, y, safety);
        if (options.enableRadiation) {
            float fraction = Mth.clamp(dose / Math.max(1, options.maxPlayerRad), 0, 1);
            int color = fraction >= 0.8f ? 0xff4040 : 0xff8000;
            graphics.drawString(font, rad, x, y + 12, color);
            graphics.drawString(font, ambient, x, y + 23, color);
            graphics.fill(x, y + 35, x + textWidth, y + 37, 0x80442818);
            graphics.fill(x, y + 35, x + Math.round(textWidth * fraction), y + 37, 0xff000000 | color);
        }
        if (VERIFY) smokeFrames++;
    }
}
