package com.hbm_m.client.overlay;

import com.hbm_m.armormod.item.LifeExtenderItem;
import com.hbm_m.lib.RefStrings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class LifeExtenderOverlay {
    private static final ResourceLocation ART = RefStrings.resourceLocation("textures/misc/overlay_misc.png");
    private static LocalPlayer owner;
    private static int shield = -1;

    private LifeExtenderOverlay() {}

    public static final IGuiOverlay OVERLAY = (gui, graphics, partial, width, height) -> {
        int value = tenths();
        if (value < 0 || Minecraft.getInstance().options.hideGui) return;
        int x = width / 2 - 91;
        int y = height - gui.leftHeight;
        int filled = (int) Math.ceil(value * 79D / (LifeExtenderItem.CAPACITY * 10));
        graphics.blit(ART, x, y, 146, 0, 81, 9);
        if (filled > 0) graphics.blit(ART, x + 1, y, 147, 9, filled, 9);
        graphics.drawCenteredString(Minecraft.getInstance().font, value / 10 + "." + value % 10, x + 40, y + 1, 0xFFFF80);
        gui.leftHeight += 10;
    };

    public static void sync(int value) {
        owner = Minecraft.getInstance().player;
        shield = Mth.clamp(value, -1, LifeExtenderItem.CAPACITY * 10);
    }

    public static int tenths() {
        LocalPlayer current = Minecraft.getInstance().player;
        return current != null && current == owner && LifeExtenderItem.isFitted(current) ? shield : -1;
    }
}
