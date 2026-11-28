package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.BoxcarsMenu;
import com.hbm_m.lib.RefStrings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class GUIBoxcars extends AbstractContainerScreen<BoxcarsMenu> {
    public static final ResourceLocation TEXTURE = RefStrings.resourceLocation("textures/gui/processing/gui_book.png");

    public GUIBoxcars(BoxcarsMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        titleLabelX = 28;
        titleLabelY = 5;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.getSlot(0).hasItem()) {
            graphics.blit(TEXTURE, leftPos + 29, topPos + 16, 176, 0, 54, 54);
        }
    }
}
