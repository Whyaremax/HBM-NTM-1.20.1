package com.hbm_m.inventory.gui;

import com.hbm_m.api.fluids.FluidLocalization;
import com.hbm_m.inventory.menu.MachineCrackingTowerMenu;
import com.hbm_m.network.CrackingTowerControlC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Usability adaptation: original five tanks, no fictional power bar; retained inventory-panel artwork. */
public final class GUIMachineCrackingTower extends AbstractContainerScreen<MachineCrackingTowerMenu> {
    private static final ResourceLocation INVENTORY = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/processing/gui_cracking_tower.png");
    public static final int[] TANK_X = {12, 40, 88, 116, 144};
    private Button select, recovery;
    public GUIMachineCrackingTower(MachineCrackingTowerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title); imageWidth = 176; imageHeight = 204;
    }
    @Override protected void init() {
        super.init();
        select = addRenderableWidget(Button.builder(Component.empty(), button -> {
            if (minecraft != null) minecraft.setScreen(new GUIScreenCrackingTowerFluidSelector(this));
        }).bounds(leftPos + 8, topPos + 78, 160, 14).build());
        recovery = addRenderableWidget(Button.builder(Component.empty(), button ->
                CrackingTowerControlC2SPacket.sendRecovery(menu.getBlockEntity().getBlockPos(), !menu.getBlockEntity().isRecoveryPaused()))
                .bounds(leftPos + 8, topPos + 94, 160, 14).build());
        updateControls();
    }
    private void updateControls() {
        var tower = menu.getBlockEntity();
        select.setMessage(FluidLocalization.nameFromFluidId(BuiltInRegistries.FLUID.getKey(tower.getSelectedFluid())));
        select.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.cracking_tower.select")));
        recovery.setMessage(Component.translatable("gui.hbm_m.cracking_tower." + (tower.isRecoveryPaused() ? "resume" : "recover")));
        recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.cracking_tower.recovery_info")));
    }
    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffc6c6c6);
        graphics.fill(leftPos, topPos, leftPos + imageWidth - 2, topPos + 2, 0xffffffff);
        graphics.fill(leftPos, topPos, leftPos + 2, topPos + imageHeight - 2, 0xffffffff);
        graphics.fill(leftPos + imageWidth - 2, topPos + 2, leftPos + imageWidth, topPos + imageHeight, 0xff555555);
        graphics.fill(leftPos + 2, topPos + imageHeight - 2, leftPos + imageWidth - 2, topPos + imageHeight, 0xff555555);
        // Reuse only the retained modern inventory panel; the original cracker had no inventory GUI.
        graphics.blit(INVENTORY, leftPos, topPos + 104, 0, 104, imageWidth, 100);
        var tanks = menu.getBlockEntity().getAllTanks();
        for (int i = 0; i < 5; i++) {
            int x = leftPos + TANK_X[i], y = topPos + 24;
            graphics.fill(x - 1, y - 1, x + 17, y + 53, 0xff373737);
            graphics.fill(x, y, x + 16, y + 52, 0xff777777);
            tanks[i].renderTank(graphics, x, y, 16, 52);
        }
        graphics.drawCenteredString(font, Component.literal("→"), leftPos + 71, topPos + 43, 0xdddddd);
        int progress = menu.getProgressScaled(20);
        graphics.fill(leftPos + 62, topPos + 57, leftPos + 82, topPos + 60, 0xff555555);
        if (progress > 0) graphics.fill(leftPos + 62, topPos + 57, leftPos + 62 + progress, topPos + 60, 0xff669933);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int x, int y) {
        var shortTitle=Component.translatable("gui.hbm_m.cracking_tower.short_title"); graphics.drawString(font, shortTitle, (imageWidth - font.width(shortTitle)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("gui.recipe.input"), 12, 15, 0x404040, false);
        graphics.drawString(font, Component.translatable("gui.recipe.output"), 88, 15, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, 8, 110, 0x404040, false);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        updateControls(); renderBackground(graphics); super.render(graphics, mouseX, mouseY, partial); renderTooltip(graphics, mouseX, mouseY);
        var tanks = menu.getBlockEntity().getAllTanks();
        for (int i = 0; i < 5; i++) tanks[i].renderTankInfo(graphics, font, mouseX, mouseY, leftPos + TANK_X[i], topPos + 24, 16, 52);
        if (isHovering(6, 4, 164, 11, mouseX, mouseY)) graphics.renderTooltip(font, title, mouseX, mouseY);
        if (isHovering(60, 24, 24, 52, mouseX, mouseY)) graphics.renderTooltip(font, Component.translatable("gui.hbm_m.cracking_tower.passive"), mouseX, mouseY);
    }
    public boolean fitsViewport() {
        if (leftPos < 0 || topPos < 0 || leftPos + imageWidth > width || topPos + imageHeight > height) return false;
        for (var slot : menu.slots) if (slot.x < 1 || slot.y < 1 || slot.x + 17 > imageWidth || slot.y + 17 > imageHeight) return false;
        return true;
    }
}
