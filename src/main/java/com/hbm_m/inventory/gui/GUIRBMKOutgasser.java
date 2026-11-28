package com.hbm_m.inventory.gui;

import com.hbm_m.blockentity.machines.rbmk.RBMKOutgasserBlockEntity;
import com.hbm_m.inventory.menu.RBMKOutgasserMenu;
import com.hbm_m.item.rbmk.RBMKRodItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class GUIRBMKOutgasser extends GuiInfoScreen<RBMKOutgasserMenu> {

    private final RBMKOutgasserBlockEntity be;

    public GUIRBMKOutgasser(RBMKOutgasserMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.be = menu.getBlockEntity();
        this.imageWidth  = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF2B2B2B);
        g.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFFC6C6C6);
        for (var slot : menu.slots) {
            g.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, 0xFF555555);
            g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xFF8B8B8B);
        }
        g.fill(leftPos + 43, topPos + 47, leftPos + 61, topPos + 65, 0xFF555555);
        g.fill(leftPos + 115, topPos + 47, leftPos + 133, topPos + 65, 0xFF555555);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);

        int x = leftPos + 8, y = topPos + 8;
        g.drawString(font, "RBMK Irradiation Channel", x, y, 0x333333, false);
        g.drawString(font, String.format("Heat:        %.1f°C", be.heat), x, y + 12, 0x990000, false);
        g.drawString(font, String.format("Neutrons: %.0f", be.progress), x, y + 22, 0x004499, false);
        g.drawString(font, "->", leftPos + 80, topPos + 52, 0x333333, false);
        g.drawString(font, "Gas: " + be.gas.getFill() + " / 64000 mB", x, y + 60, 0x333333, false);

        renderTooltip(g, mx, my);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {}
}
