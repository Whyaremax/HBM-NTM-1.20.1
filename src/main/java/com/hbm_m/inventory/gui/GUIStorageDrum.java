package com.hbm_m.inventory.gui;
import com.hbm_m.inventory.menu.MachineStorageDrumMenu;
import com.hbm_m.inventory.menu.StorageDrumLayout;
import com.hbm_m.recipe.StorageDrumDecay;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
/** Original234px drum canvas,24 single-item slots and both106px output gauges. */
public final class GUIStorageDrum extends AbstractContainerScreen<MachineStorageDrumMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/processing/gui_drum.png");
    public GUIStorageDrum(MachineStorageDrumMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); imageWidth = StorageDrumLayout.WIDTH; imageHeight = StorageDrumLayout.HEIGHT; }
    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight); var tanks = menu.getBlockEntity().getOutputTanks();
        for (int i = 0; i < 2; i++) { int fill = Math.max(0, Math.min(106, (int) (((long) tanks[i].getFill() * 106 + tanks[i].getMaxFill() - 1) / tanks[i].getMaxFill())));
            if (fill > 0) graphics.blit(TEXTURE, leftPos + (i == 0 ? 17 : 152), topPos + 130 - fill, 176 + i * 7, 106 - fill, 7, fill); }
        for (int i = 0; i < StorageDrumLayout.MACHINE_SLOTS; i++) {
            int duration = menu.getDuration(i), progress = menu.getProgress(i); if (duration <= 0 || progress <= 0) continue;
            var slot = menu.slots.get(i); int width = (int) Math.max(0, Math.min(16, (long) progress * 16 / duration));
            graphics.fill(leftPos + slot.x, topPos + slot.y + 14, leftPos + slot.x + width, topPos + slot.y + 16, 0xff669933);
        }
    }
    @Override protected void renderLabels(GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, font.plainSubstrByWidth(title.getString(), 160), 8, 6, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, 8, 140, 0x404040, false);
    }
    @Override protected void renderTooltip(GuiGraphics graphics, int x, int y) {
        if (minecraft != null && hoveredSlot != null && hoveredSlot.index < StorageDrumLayout.MACHINE_SLOTS && hoveredSlot.hasItem()) {
            var rule = StorageDrumDecay.find(hoveredSlot.getItem());
            if (rule != null) { var lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, hoveredSlot.getItem()));
                lines.add(Component.translatable("gui.hbm_m.storage_drum.progress", menu.getProgress(hoveredSlot.index), rule.durationTicks()));
                lines.add(Component.translatable("gui.hbm_m.storage_drum.products", rule.liquid(), rule.gas()));
                graphics.renderTooltip(font, lines, Optional.empty(), x, y); return; }
        }
        super.renderTooltip(graphics, x, y);
    }
    @Override public void render(GuiGraphics graphics, int x, int y, float partial) {
        renderBackground(graphics); super.render(graphics, x, y, partial); renderTooltip(graphics, x, y);
        var tanks = menu.getBlockEntity().getOutputTanks();
        tanks[0].renderTankInfo(graphics, font, x, y, leftPos + 16, topPos + 23, 9, 108);
        tanks[1].renderTankInfo(graphics, font, x, y, leftPos + 151, topPos + 23, 9, 108);
    }
    public boolean fitsViewport() {
        if (leftPos < 0 || topPos < 0 || leftPos + imageWidth > width || topPos + imageHeight > height) return false;
        for (var slot : menu.slots) if (slot.x < 1 || slot.y < 1 || slot.x + 17 > imageWidth || slot.y + 17 > imageHeight) return false; return true;
    }
}
