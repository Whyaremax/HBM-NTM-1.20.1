package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.SpentFuelPoolMenu;
import com.hbm_m.lib.RefStrings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class GUISpentFuelPool extends AbstractContainerScreen<SpentFuelPoolMenu> {
    private static final ResourceLocation TEXTURE = RefStrings.resourceLocation("textures/gui/gui_waste_drum.png");

    public GUISpentFuelPool(SpentFuelPoolMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 189;
        inventoryLabelY = 96;
    }

    @Override public void render(GuiGraphics graphics, int x, int y, float partial) {
        renderBackground(graphics);
        super.render(graphics, x, y, partial);
        renderTooltip(graphics, x, y);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int x, int y) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        var status = Component.translatable(menu.waterSides() > 0
                ? "gui.hbm_m.spent_fuel_pool.wet" : "gui.hbm_m.spent_fuel_pool.dry");
        graphics.drawString(font, status, imageWidth - font.width(status) - 8, inventoryLabelY,
                menu.waterSides() > 0 ? 0x175E9A : 0x873B1B, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }
}
