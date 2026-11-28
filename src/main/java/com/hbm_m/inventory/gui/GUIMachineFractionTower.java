package com.hbm_m.inventory.gui;

import com.hbm_m.api.fluids.FluidLocalization;
import com.hbm_m.inventory.menu.MachineFractionTowerMenu;
import com.hbm_m.network.FractionTowerControlPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Accurate passive fractionator: input and two coproduct gauges, selection and explicit recovery. */
public final class GUIMachineFractionTower extends AbstractContainerScreen<MachineFractionTowerMenu> {
    private static final ResourceLocation INVENTORY = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/processing/gui_cracking_tower.png");
    private static final int[] TANK_X = {24, 92, 136};
    private Button select, recovery;
    public GUIMachineFractionTower(MachineFractionTowerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title); imageWidth = 176; imageHeight = 204;
    }
    @Override protected void init() {
        super.init();
        select = addRenderableWidget(Button.builder(Component.empty(), button -> {
            if (minecraft != null) minecraft.setScreen(new GUIScreenFractionTowerFluidSelector(this));
        }).bounds(leftPos + 8, topPos + 78, 160, 14).build());
        recovery = addRenderableWidget(Button.builder(Component.empty(), button ->
                FractionTowerControlPacket.sendRecovery(menu.getBlockEntity().getBlockPos(), !menu.getBlockEntity().isRecoveryPaused()))
                .bounds(leftPos + 8, topPos + 94, 160, 14).build());
        updateControls();
    }
    private void updateControls() {
        var tower = menu.getBlockEntity(); boolean bottom = tower.isBottomSegment();
        select.active = bottom; recovery.active = bottom;
        select.setMessage(FluidLocalization.nameFromFluidId(BuiltInRegistries.FLUID.getKey(tower.getSelectedFluid())));
        select.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.fraction_tower." + (bottom ? "select" : "bottom_only"))));
        recovery.setMessage(Component.translatable("gui.hbm_m.fraction_tower." + (tower.isRecoveryPaused() ? "resume" : "recover")));
        recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.fraction_tower.recovery_info")));
    }
    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xffc6c6c6);
        graphics.fill(leftPos, topPos, leftPos + imageWidth - 2, topPos + 2, 0xffffffff);
        graphics.fill(leftPos, topPos, leftPos + 2, topPos + imageHeight - 2, 0xffffffff);
        graphics.fill(leftPos + imageWidth - 2, topPos + 2, leftPos + imageWidth, topPos + imageHeight, 0xff555555);
        graphics.fill(leftPos + 2, topPos + imageHeight - 2, leftPos + imageWidth - 2, topPos + imageHeight, 0xff555555);
        // Reuse the original inventory panel, not the unrelated cracking-tower power/heat artwork.
        graphics.blit(INVENTORY, leftPos, topPos + 104, 0, 104, imageWidth, 100);
        var tanks = menu.getBlockEntity().getAllTanks();
        for (int i = 0; i < 3; i++) {
            int x = leftPos + TANK_X[i], y = topPos + 24;
            graphics.fill(x - 1, y - 1, x + 17, y + 53, 0xff373737);
            graphics.fill(x, y, x + 16, y + 52, 0xff777777);
            tanks[i].renderTank(graphics, x, y, 16, 52);
        }
        graphics.drawCenteredString(font, Component.literal("→"), leftPos + 64, topPos + 43, 0xdddddd);
        int progress = menu.getProgressScaled(24);
        graphics.fill(leftPos + 52, topPos + 57, leftPos + 76, topPos + 60, 0xff555555);
        if (progress > 0) graphics.fill(leftPos + 52, topPos + 57, leftPos + 52 + progress, topPos + 60, 0xff669933);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("gui.recipe.input"), 15, 15, 0x404040, false);
        graphics.drawString(font, Component.translatable("gui.recipe.output"), 92, 15, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, 8, 110, 0x404040, false);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        updateControls(); renderBackground(graphics); super.render(graphics, mouseX, mouseY, partial); renderTooltip(graphics, mouseX, mouseY);
        var tanks = menu.getBlockEntity().getAllTanks();
        for (int i = 0; i < 3; i++) tanks[i].renderTankInfo(graphics, font, mouseX, mouseY, leftPos + TANK_X[i], topPos + 24, 16, 52);
        if (isHovering(48, 24, 32, 52, mouseX, mouseY)) graphics.renderTooltip(font, Component.translatable("gui.hbm_m.fraction_tower.passive"), mouseX, mouseY);
    }
    public boolean fitsViewport() {
        if (leftPos < 0 || topPos < 0 || leftPos + imageWidth > width || topPos + imageHeight > height) return false;
        for (var slot : menu.slots) if (slot.x < 1 || slot.y < 1 || slot.x + 17 > imageWidth || slot.y + 17 > imageHeight) return false;
        return true;
    }
}
