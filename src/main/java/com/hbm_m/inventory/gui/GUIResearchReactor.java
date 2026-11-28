package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.ResearchReactorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class GUIResearchReactor extends GuiInfoScreen<ResearchReactorMenu> {
    public GUIResearchReactor(ResearchReactorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title); imageWidth = 176; imageHeight = 239; inventoryLabelY = 146;
    }
    public boolean fitsViewport() { return imageHeight <= height; }
    @Override protected void init() {
        super.init();
        for (int i = 0; i < 3; i++) {
            int action = i;
            addRenderableWidget(Button.builder(Component.translatable("gui.hbm_m.research.control." + i),
                    b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action))
                    .bounds(leftPos + 8 + i * 54, topPos + 126, 52, 18).build());
        }
    }
    @Override protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF333333);
        g.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFFC6C6C6);
        for (var slot : menu.slots) {
            g.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, 0xFF555555);
            g.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xFF8B8B8B);
        }
    }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        var be = menu.reactor;
        g.drawString(font, title, 8, 4, 0x333333, false);
        g.drawString(font, Component.translatable("gui.hbm_m.research.status", be.heat, be.waterCells, (int) (be.rodLevel * 100)), 8, 16, 0x773333, false);
        g.drawString(font, "->", 136, 66, 0x333333, false);
        g.drawString(font, Component.translatable("gui.hbm_m.research.flux", be.totalFlux, (int) be.progress), 8, 114, 0x004477, false);
        g.drawString(font, Component.translatable("gui.hbm_m.research.gas", be.gas.getFill()), 100, 94, 0x333333, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0x333333, false);
    }
    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g); super.render(g, x, y, partial); renderTooltip(g, x, y);
    }
}
