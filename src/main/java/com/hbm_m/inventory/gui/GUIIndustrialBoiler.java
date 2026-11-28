package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.IndustrialBoilerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class GUIIndustrialBoiler extends GuiInfoScreen<IndustrialBoilerMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/gui_boiler.png");
    public GUIIndustrialBoiler(IndustrialBoilerMenu menu, Inventory inv, Component title) { super(menu, inv, title); imageWidth = 176; imageHeight = 166; }
    public boolean fitsViewport() { return leftPos >= 0 && topPos >= 0 && leftPos + imageWidth <= width && topPos + imageHeight <= height; }
    @Override protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        // The obsolete combustion-fuel slots become the real FE buffer display.
        g.fill(leftPos + 7, topPos + 16, leftPos + 25, topPos + 70, 0xff555555);
        bar(g, 8, menu.getEnergy(), menu.getEnergyCapacity(), 0xff55bb22);
        bar(g, 62, menu.getWaterAmount(), menu.getWaterCapacity(), 0xff286eff);
        bar(g, 134, menu.getSteamAmount(), menu.getSteamCapacity(), 0xffdddddd);
    }
    private void bar(GuiGraphics g, int x, long amount, long capacity, int color) {
        int fill = capacity <= 0 ? 0 : (int) (52 * Math.max(0, Math.min(1, (double) amount / capacity)));
        g.fill(leftPos + x, topPos + 17, leftPos + x + 14, topPos + 69, 0xff333333);
        g.fill(leftPos + x, topPos + 69 - fill, leftPos + x + 14, topPos + 69, color);
    }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        g.drawString(font, title, 8, 5, 0x333333, false);
        g.drawString(font, playerInventoryTitle, 8, 73, 0x333333, false);
        g.drawString(font, Component.literal((menu.getHeat() / 1000) + "k TU"), 109, 73, 0x883300, false);
    }
    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g); super.render(g, x, y, partial); renderTooltip(g, x, y);
        if (y < topPos + 17 || y >= topPos + 70) return;
        if (x >= leftPos + 8 && x < leftPos + 24) g.renderTooltip(font, Component.literal(menu.getEnergy() + " / " + menu.getEnergyCapacity() + " HE"), x, y);
        else if (x >= leftPos + 62 && x < leftPos + 78) g.renderTooltip(font, Component.literal(menu.getWaterAmount() + " / " + menu.getWaterCapacity() + " mB"), x, y);
        else if (x >= leftPos + 134 && x < leftPos + 150) g.renderTooltip(font, Component.literal(menu.getSteamAmount() + " / " + menu.getSteamCapacity() + " mB"), x, y);
        else if (x >= leftPos + 85 && x < leftPos + 125) g.renderTooltip(font, Component.literal(menu.getHeat() + " TU"), x, y);
    }
}
