package com.hbm_m.inventory.gui;
import com.hbm_m.inventory.menu.MachineFelMenu;
import com.hbm_m.inventory.menu.SilexFelLayout;
import com.hbm_m.network.LaserMachineControlPacket;
import com.hbm_m.recipe.SilexWavelength;
import com.hbm_m.util.EnergyFormatter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** Original203×169 FEL panel, crystal/battery controls,113px energy gauge and real beam state. */
public final class GUIMachineFel extends AbstractContainerScreen<MachineFelMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/machine/gui_fel.png");
    public GUIMachineFel(MachineFelMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); imageWidth = SilexFelLayout.FEL_WIDTH; imageHeight = SilexFelLayout.FEL_HEIGHT; }
    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.isOn()) graphics.blit(TEXTURE, leftPos + 142, topPos + 41, 203, 0, 29, 17);
        long capacity = menu.getMaxEnergyStored();
        int fill = capacity <= 0 ? 0 : (int) (113 * Math.max(0D, Math.min(1D, (double) menu.getEnergyStored() / capacity)));
        if (fill > 0) graphics.blit(TEXTURE, leftPos + 182, topPos + 140 - fill, 203, 130 - fill, 16, fill);
        if (menu.getBlockEntity().isActive() && menu.getMode() != SilexWavelength.NULL) {
            int color = modeColor(menu.getMode(), partial);
            graphics.fill(leftPos + 113, topPos + 30, leftPos + 135, topPos + 33, 0xff000000 | color);
            graphics.fill(leftPos + 2, topPos + 30, leftPos + 5, topPos + 33, 0xff000000 | color);
        }
    }
    private int modeColor(SilexWavelength mode, float partial) {
        return mode == SilexWavelength.VISIBLE && minecraft != null && minecraft.level != null
                ? Mth.hsvToRgb((minecraft.level.getGameTime() + partial) / 50F % 1, .5F, 1) : mode.color();
    }
    @Override protected void renderLabels(GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, font.plainSubstrByWidth(title.getString(), 128), 8, 7, 0xffffff, true);
        graphics.drawString(font, playerInventoryTitle, 8, 71, 0x404040, false);
        String status = !menu.isOn() ? "off" : menu.isMissingValidSilex() ? "error" : "live";
        int color = !menu.isOn() ? 0xaaaaaa : menu.isMissingValidSilex() ? 0xff3333 : 0x33ff33;
        graphics.drawCenteredString(font, Component.translatable("gui.hbm_m.fel." + status), 155, 8, color);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics); super.render(graphics, mouseX, mouseY, partial); renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(8, 6, 128, 12, mouseX, mouseY)) graphics.renderTooltip(font, title, mouseX, mouseY);
        if (isHovering(182, 27, 16, 113, mouseX, mouseY)) graphics.renderTooltip(font,
                Component.literal(EnergyFormatter.format(menu.getEnergyStored()) + " / " + EnergyFormatter.format(menu.getMaxEnergyStored()) + " HE"), mouseX, mouseY);
        if (isHovering(142, 41, 29, 17, mouseX, mouseY)) graphics.renderTooltip(font, Component.translatable("gui.hbm_m.fel.toggle"), mouseX, mouseY);
        if (isHovering(111, 24, 26, 16, mouseX, mouseY) && menu.getMode() != SilexWavelength.NULL) graphics.renderTooltip(font,
                Component.translatable("wavelengths.name." + menu.getMode().id()).append(" — " + menu.getMode().energyPerTick() + " HE/t"), mouseX, mouseY);
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && isHovering(142, 41, 29, 17, x, y)) {
            LaserMachineControlPacket.send(menu.getBlockEntity().getBlockPos(), LaserMachineControlPacket.FEL_POWER, !menu.isOn()); return true;
        }
        return super.mouseClicked(x, y, button);
    }
    public boolean fitsViewport() {
        if (leftPos < 0 || topPos < 0 || leftPos + imageWidth > width || topPos + imageHeight > height) return false;
        for (var slot : menu.slots) if (slot.x < 1 || slot.y < 1 || slot.x + 17 > imageWidth || slot.y + 17 > imageHeight) return false;
        return true;
    }
}
