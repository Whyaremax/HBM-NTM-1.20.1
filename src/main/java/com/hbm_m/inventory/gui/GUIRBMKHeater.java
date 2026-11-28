package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.RBMKHeaterMenu;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;

/** Retains the authored 176x186 source artwork and its one identifier/two gauges. */
public final class GUIRBMKHeater extends AbstractContainerScreen<RBMKHeaterMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/reactors/gui_rbmk_heater.png");
    private final FluidTank inputView = new FluidTank(RBMKHeaterMenu.TANK_CAPACITY);
    private final FluidTank outputView = new FluidTank(RBMKHeaterMenu.TANK_CAPACITY);
    private Button recovery;

    public GUIRBMKHeater(RBMKHeaterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176; imageHeight = 186; inventoryLabelY = 92;
    }
    @Override protected void init() {
        super.init();
        recovery = addRenderableWidget(Button.builder(recoveryText(), button -> {
            if (minecraft != null && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RBMKHeaterMenu.RECOVERY_BUTTON);
        }).bounds(leftPos + 8, topPos + 72, 52, 14).build());
        refreshButton();
    }
    private Component recoveryText() {
        return Component.translatable(menu.isRecoveryPaused() ? "gui.hbm_m.rbmk_heater.run" : "gui.hbm_m.rbmk_heater.recover");
    }
    private void refreshButton() {
        if (recovery != null) {
            recovery.setMessage(recoveryText());
            recovery.active = !menu.isStateQuarantined();
        }
    }
    @Override protected void containerTick() { super.containerTick(); refreshButton(); }
    private static void snapshot(FluidTank view, Fluid fluid, int amount) {
        if (view.getTankType() != fluid) view.conform(fluid);
        if (view.getFill() != amount) view.setFluid(fluid, amount);
    }
    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        snapshot(inputView, menu.getInputFluid(), menu.getInputAmount());
        snapshot(outputView, menu.getOutputFluid(), menu.getOutputAmount());
        inputView.renderTank(graphics, leftPos + 68, topPos + 24, 14, 58);
        outputView.renderTank(graphics, leftPos + 126, topPos + 24, 14, 58);
        graphics.blit(TEXTURE, leftPos + 72, topPos + 72, 176, 0, 10, 10);
        graphics.blit(TEXTURE, leftPos + 130, topPos + 72, 186, 0, 10, 10);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component heading = menu.isStateQuarantined() ? Component.translatable("gui.hbm_m.rbmk_heater.quarantined") : title;
        String text = font.plainSubstrByWidth(heading.getString(), 160);
        graphics.drawString(font, text, (imageWidth - font.width(text)) / 2, 6,
                menu.isStateQuarantined() ? 0xAA0000 : 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics); super.render(graphics, mouseX, mouseY, partial); renderTooltip(graphics, mouseX, mouseY);
        inputView.renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 68, topPos + 24, 16, 58);
        outputView.renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 126, topPos + 24, 16, 58);
        if (isHovering(8, 70, 52, 18, mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(Component.translatable("gui.hbm_m.rbmk_heater.recovery_help"),
                    Component.translatable("gui.hbm_m.rbmk_heater.retarget_help")), mouseX, mouseY);
        } else if (isHovering(88, 20, 34, 64, mouseX, mouseY)) {
            double heat = menu.getHeat();
            graphics.renderComponentTooltip(font, List.of(Component.translatable("gui.hbm_m.rbmk_heater.heat",
                            Double.isFinite(heat) ? String.format(Locale.ROOT, "%.2f", heat) : "--"),
                    Component.translatable("gui.hbm_m.rbmk_heater.operations", menu.getLastOperations()),
                    Component.translatable("gui.hbm_m.rbmk_heater.no_fe")), mouseX, mouseY);
        } else if (isHovering(8, 4, 160, 12, mouseX, mouseY)) {
            graphics.renderTooltip(font, menu.isStateQuarantined()
                    ? Component.translatable("gui.hbm_m.rbmk_heater.quarantined_help") : title, mouseX, mouseY);
        } else if (isHovering(40, 44, 18, 18, mouseX, mouseY) && menu.getSlot(0).getItem().isEmpty()) {
            graphics.renderTooltip(font, Component.translatable("gui.hbm_m.rbmk_heater.identifier"), mouseX, mouseY);
        }
    }
    public boolean fitsViewport() {
        if (leftPos < 0 || topPos < 0 || leftPos + imageWidth > width || topPos + imageHeight > height) return false;
        for (var slot : menu.slots)
            if (slot.x < 1 || slot.y < 1 || slot.x + 17 > imageWidth || slot.y + 17 > imageHeight) return false;
        return true;
    }
    public int inputTankX() { return leftPos + 76; }
    public int inputTankY() { return topPos + 52; }
    public int outputTankX() { return leftPos + 134; }
    public int outputTankY() { return topPos + 52; }
    public int recoveryButtonX() { return leftPos + 34; }
    public int recoveryButtonY() { return topPos + 79; }
}
