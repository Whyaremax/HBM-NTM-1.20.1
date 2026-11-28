package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.RBMKCoolerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.Locale;

/** Two bounded, server-synchronized coolant gauges; no imaginary machine item slots. */
public final class GUIRBMKCooler extends AbstractContainerScreen<RBMKCoolerMenu> {
    private static final int TANK_Y = 28;
    private static final int TANK_WIDTH = 18;
    private static final int TANK_HEIGHT = 40;

    public GUIRBMKCooler(RBMKCoolerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = 74;
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF373737);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFFC6C6C6);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF555555);
            graphics.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
        }
        drawTank(graphics, 16, menu.getColdAmount(), 0xFF30BFE6);
        drawTank(graphics, 142, menu.getWarmAmount(), 0xFF858BC8);
    }

    private void drawTank(GuiGraphics graphics, int x, int amount, int color) {
        int left = leftPos + x;
        int top = topPos + TANK_Y;
        int fill = (int) ((long) amount * TANK_HEIGHT / RBMKCoolerMenu.TANK_CAPACITY);
        graphics.fill(left - 1, top - 1, left + TANK_WIDTH + 1, top + TANK_HEIGHT + 1, 0xFF404040);
        graphics.fill(left, top, left + TANK_WIDTH, top + TANK_HEIGHT, 0xFF181E24);
        if (fill > 0) graphics.fill(left, top + TANK_HEIGHT - fill, left + TANK_WIDTH, top + TANK_HEIGHT, color);
    }

    private Component heatLabel() {
        double heat = menu.getHeat();
        return Component.translatable("gui.hbm_m.rbmk_cooler.heat", Double.isFinite(heat)
                ? String.format(Locale.ROOT, "%.1f", heat) : "--");
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        drawCentered(graphics, title, imageWidth / 2, 6, 160);
        drawCentered(graphics, Component.translatable("gui.hbm_m.rbmk_cooler.cold"), 25, 18, 40);
        drawCentered(graphics, Component.translatable("gui.hbm_m.rbmk_cooler.warm"), 151, 18, 40);
        drawCentered(graphics, Component.translatable("gui.hbm_m.rbmk_cooler.rate"), 88, 28, 98);
        drawCentered(graphics, Component.translatable("gui.hbm_m.rbmk_cooler.area"), 88, 41, 98);
        drawCentered(graphics, heatLabel(), 88, 54, 98);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }

    private void drawCentered(GuiGraphics graphics, Component component, int center, int y, int maxWidth) {
        String text = font.plainSubstrByWidth(component.getString(), maxWidth);
        graphics.drawString(font, text, center - font.width(text) / 2, y, 0x404040, false);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partial);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(15, 27, 20, 42, mouseX, mouseY)) {
            tankTooltip(graphics, mouseX, mouseY, "gui.hbm_m.rbmk_cooler.cold_full", menu.getColdAmount());
        } else if (isHovering(141, 27, 20, 42, mouseX, mouseY)) {
            tankTooltip(graphics, mouseX, mouseY, "gui.hbm_m.rbmk_cooler.warm_full", menu.getWarmAmount());
        } else if (isHovering(39, 25, 98, 40, mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(Component.translatable("gui.hbm_m.rbmk_cooler.process"),
                    Component.translatable("gui.hbm_m.rbmk_cooler.cooling"), heatLabel()), mouseX, mouseY);
        } else if (isHovering(8, 4, 160, 12, mouseX, mouseY)) {
            graphics.renderTooltip(font, title, mouseX, mouseY);
        }
    }

    private void tankTooltip(GuiGraphics graphics, int mouseX, int mouseY, String key, int amount) {
        graphics.renderComponentTooltip(font, List.of(Component.translatable(key),
                Component.translatable("gui.hbm_m.rbmk_cooler.amount", amount, RBMKCoolerMenu.TANK_CAPACITY)), mouseX, mouseY);
    }

    /** Used by the actual-client smoke harness after rendering this screen. */
    public boolean fitsViewport() {
        if (leftPos < 0 || topPos < 0 || leftPos + imageWidth > width || topPos + imageHeight > height) return false;
        for (var slot : menu.slots) {
            if (slot.x < 1 || slot.y < 1 || slot.x + 17 > imageWidth || slot.y + 17 > imageHeight) return false;
        }
        return true;
    }

    public int coldTankX() { return leftPos + 25; }
    public int coldTankY() { return topPos + 48; }
    public int warmTankX() { return leftPos + 151; }
    public int warmTankY() { return topPos + 48; }
}
