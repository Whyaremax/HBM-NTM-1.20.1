package com.hbm_m.inventory.gui;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.MachineSilexMenu;
import com.hbm_m.inventory.menu.SilexFelLayout;
import com.hbm_m.network.LaserMachineControlPacket;
import com.hbm_m.recipe.SilexWavelength;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** Original176×222 SILEX process/solution/queue panel, powered only by the external laser. */
public final class GUIMachineSilex extends AbstractContainerScreen<MachineSilexMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/processing/gui_silex.png");
    private Button recovery;
    private boolean displayedRecovery;
    public GUIMachineSilex(MachineSilexMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); imageWidth = SilexFelLayout.SILEX_WIDTH; imageHeight = SilexFelLayout.SILEX_HEIGHT; }
    @Override protected void init() {
        super.init(); displayedRecovery = !menu.isRecoveryPaused();
        recovery = addRenderableWidget(Button.builder(Component.empty(), button ->
                LaserMachineControlPacket.send(menu.getBlockEntity().getBlockPos(), LaserMachineControlPacket.SILEX_RECOVERY, !menu.isRecoveryPaused()))
                .bounds(leftPos + 8, topPos + 92, 14, 12).build());
        recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.silex.recovery_info"))); updateControl();
    }
    private void updateControl() {
        if (displayedRecovery != menu.isRecoveryPaused()) { displayedRecovery = menu.isRecoveryPaused(); recovery.setMessage(Component.literal(displayedRecovery ? ">" : "||")); }
    }
    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int progress = Math.max(0, Math.min(69, menu.getProgress() * 69 / 100));
        if (progress > 0) graphics.blit(TEXTURE, leftPos + 45, topPos + 82, 176, 0, progress, 43);
        int solution = Math.max(0, Math.min(52, menu.getCurrentFill() * 52 / 16000));
        if (solution > 0) graphics.blit(TEXTURE, leftPos + 26, topPos + 124 - solution, 176, 109 - solution, 16, solution);
        var tank = menu.getBlockEntity().getTank();
        if (tank.getFill() > 0) {
            graphics.blit(TEXTURE, leftPos + 7, topPos + 41, 176, 118, 54, 9);
            int fluid = Math.max(0, Math.min(52, tank.getFill() * 52 / tank.getMaxFill()));
            if (fluid > 0) graphics.blit(TEXTURE, leftPos + 8, topPos + 42, 176,
                    tank.getTankType() == ModFluids.PEROXIDE.getSource() ? 43 : 50, fluid, 7);
        }
        if (menu.getMode() != SilexWavelength.NULL) {
            int color = menu.getMode() == SilexWavelength.VISIBLE && minecraft != null && minecraft.level != null
                    ? Mth.hsvToRgb((minecraft.level.getGameTime() + partial) / 50F % 1, .5F, 1) : menu.getMode().color();
            float frequency = .1F * (1 << menu.getMode().ordinal());
            double time = minecraft == null || minecraft.level == null ? 0 : (minecraft.level.getGameTime() + partial) % (4 * Math.PI / frequency);
            // Bounded84 samples; no old immediate-mode GL calls or state leakage.
            for (int x = 0; x < 84; x++) {
                int y = 46 + (int) (8 * Math.sin(frequency * (time + 81 + x)));
                graphics.fill(leftPos + 81 + x, topPos + y - 1, leftPos + 82 + x, topPos + y + 1, 0xff000000 | color);
            }
        }
    }
    @Override protected void renderLabels(GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, Component.translatable("gui.hbm_m.silex.short_title"), 8, 8, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, 8, 128, 0x404040, false);
        if (menu.getMode() != SilexWavelength.NULL) graphics.drawCenteredString(font,
                Component.translatable("wavelengths.name." + menu.getMode().id()), 132, 16, menu.getMode().color());
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        updateControl(); renderBackground(graphics); super.render(graphics, mouseX, mouseY, partial); renderTooltip(graphics, mouseX, mouseY);
        var be = menu.getBlockEntity(); be.getTank().renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 8, topPos + 42, 52, 7);
        if (isHovering(8, 6, 64, 12, mouseX, mouseY)) graphics.renderTooltip(font, title, mouseX, mouseY);
        if (isHovering(26, 72, 16, 52, mouseX, mouseY)) {
            var icon = be.getSolutionIcon();
            var source = icon.isEmpty() ? Component.translatable("gui.hbm_m.silex.no_solution") : icon.getHoverName();
            graphics.renderTooltip(font, List.of(source, Component.literal(menu.getCurrentFill() + " / 16000 mB"),
                    Component.translatable(menu.getCurrentFill() > 0 && !be.isRecipeCompatible() ? "gui.hbm_m.silex.recipe_changed"
                            : menu.isRecoveryPaused() ? "gui.hbm_m.silex.paused" : "gui.hbm_m.silex.external_laser")), Optional.empty(), mouseX, mouseY);
        }
    }
    public boolean fitsViewport() {
        if (leftPos < 0 || topPos < 0 || leftPos + imageWidth > width || topPos + imageHeight > height) return false;
        for (var slot : menu.slots) if (slot.x < 1 || slot.y < 1 || slot.x + 17 > imageWidth || slot.y + 17 > imageHeight) return false;
        return true;
    }
}
