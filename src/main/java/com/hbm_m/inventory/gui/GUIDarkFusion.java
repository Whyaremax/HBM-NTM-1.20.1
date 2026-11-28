package com.hbm_m.inventory.gui;

import com.hbm_m.block.machines.dfc.DarkFusionBlock.Role;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity;
import com.hbm_m.client.gui.FluidGuiRendering;
import com.hbm_m.inventory.menu.DarkFusionMenu;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.util.EnergyFormatter;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;

public final class GUIDarkFusion extends AbstractContainerScreen<DarkFusionMenu> {
    private static final int PANEL_Y = 73;
    private static final int PANEL_HEIGHT = DarkFusionMenu.PANEL_EXTENSION;
    private static final int GAUGE_Y = 17;
    private static final int GAUGE_HEIGHT = 52;
    private static final int TEXT = 0x404040;
    private final ResourceLocation texture;
    private EditBox powerSetting;
    private Button coreToggle;
    private final Button[] purgeButtons = new Button[2];
    private int displayedSetting = -1;
    private int confirmPurge = -1;

    public GUIDarkFusion(DarkFusionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        texture = RefStrings.resourceLocation("textures/gui/dfc/gui_" + menu.role().name().toLowerCase(Locale.ROOT) + ".png");
        imageWidth = 176;
        imageHeight = 166 + PANEL_HEIGHT;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        displayedSetting = -1;
        switch (menu.role()) {
            case CORE -> {
                coreToggle = addRenderableWidget(Button.builder(toggleLabel(), b -> send(DarkFusionMenu.TOGGLE))
                        .bounds(leftPos + 122, topPos + 86, 46, 15).build());
                coreToggle.setTooltip(Tooltip.create(text("core_toggle_help")));
                addPurgeButton(0, 45, 39, 41, 12, true);
                addPurgeButton(1, 90, 39, 41, 12, true);
            }
            case EMITTER, STABILIZER -> {
                int x = menu.role() == Role.EMITTER ? 54 : 72;
                powerSetting = new EditBox(font, leftPos + x + 2, topPos + 56, 30, 12, text("setting"));
                powerSetting.setMaxLength(3);
                powerSetting.setBordered(false);
                powerSetting.setTextColor(0x322A1D);
                powerSetting.setFilter(input -> input.chars().allMatch(c -> c >= '0' && c <= '9'));
                addRenderableWidget(powerSetting);
                addRenderableWidget(new PanelButton(menu.role() == Role.EMITTER ? 97 : 124, text("apply_setting"),
                        this::applySetting, false));
                if (menu.role() == Role.EMITTER) {
                    addRenderableWidget(new PanelButton(133, text("emitter_toggle_help"),
                            () -> send(DarkFusionMenu.TOGGLE), true));
                }
            }
            case INJECTOR -> {
                addPurgeButton(0, 10, 86, 73, 15, false);
                addPurgeButton(1, 93, 86, 73, 15, false);
            }
            case RECEIVER -> {
                // Cooling and energy output are visible here. Receiver conversion is automatic.
            }
        }
        updateControls();
    }

    private void addPurgeButton(int tank, int x, int y, int width, int height, boolean core) {
        var purge = addRenderableWidget(Button.builder(purgeLabel(tank, core), button -> {
            if (confirmPurge == tank) {
                send(DarkFusionMenu.PURGE_FIRST_TANK + tank);
                confirmPurge = -1;
            } else {
                confirmPurge = tank;
            }
            updateControls();
        }).bounds(leftPos + x, topPos + y, width, height).build());
        purgeButtons[tank] = purge;
        purge.setTooltip(Tooltip.create(text(core ? "purge_core_help" : "purge_help")));
    }

    private Component purgeLabel(int tank, boolean core) {
        if (confirmPurge == tank) return text(core ? "purge_short_confirm" : "purge_confirm");
        if (core) return text(tank == 0 ? "purge_short_a" : "purge_short_b");
        return text(tank == 0 ? "purge_a" : "purge_b");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateControls();
    }

    private void updateControls() {
        if (coreToggle != null) coreToggle.setMessage(toggleLabel());
        boolean core = menu.role() == Role.CORE;
        for (int index = 0; index < purgeButtons.length; index++) {
            Button button = purgeButtons[index];
            if (button == null) continue;
            button.active = menu.tankFluid(index) != Fluids.EMPTY && !(core && menu.armed());
            if (!button.active && confirmPurge == index) confirmPurge = -1;
            button.setMessage(purgeLabel(index, core));
        }
        if (powerSetting != null && menu.synced() && displayedSetting != menu.setting()) {
            displayedSetting = menu.setting();
            if (!powerSetting.isFocused() || powerSetting.getValue().isEmpty()) {
                powerSetting.setValue(Integer.toString(displayedSetting));
            }
        }
    }

    private Component toggleLabel() {
        return text(menu.armed() ? "stop" : "arm");
    }

    private void applySetting() {
        String input = powerSetting.getValue();
        if (input.isEmpty()) return;
        int percent = Mth.clamp(Integer.parseInt(input), 1, 100);
        powerSetting.setValue(Integer.toString(percent));
        powerSetting.setFocused(false);
        send(DarkFusionMenu.SETTING_BASE + percent);
    }

    private void send(int button) {
        if (menu.synced() && minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (powerSetting != null && powerSetting.isFocused()) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || key == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) {
                applySetting();
                return true;
            }
            if (key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
                powerSetting.keyPressed(key, scanCode, modifiers);
                return true;
            }
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, PANEL_Y);
        graphics.blit(texture, leftPos, topPos + PANEL_Y + PANEL_HEIGHT, 0, PANEL_Y, imageWidth, 166 - PANEL_Y);
        // Continue the original panel's bevel around the added modern energy/status row.
        graphics.fill(leftPos, topPos + PANEL_Y, leftPos + imageWidth, topPos + PANEL_Y + PANEL_HEIGHT, 0xFF000000);
        graphics.fill(leftPos + 1, topPos + PANEL_Y, leftPos + 3, topPos + PANEL_Y + PANEL_HEIGHT, 0xFFFFFFFF);
        graphics.fill(leftPos + 3, topPos + PANEL_Y, leftPos + imageWidth - 3, topPos + PANEL_Y + PANEL_HEIGHT, 0xFFC6C6C6);
        graphics.fill(leftPos + imageWidth - 3, topPos + PANEL_Y, leftPos + imageWidth - 1, topPos + PANEL_Y + PANEL_HEIGHT, 0xFF555555);

        switch (menu.role()) {
            case CORE -> {
                gauge(graphics, 8, menu.field(), 100, 176);
                gauge(graphics, 152, menu.heat(), 100, 192);
                tank(graphics, 0, 26);
                tank(graphics, 1, 134);
            }
            case EMITTER -> {
                gauge(graphics, 26, menu.stored(), menu.capacity(), 176);
                settingBar(graphics, 53, 210);
                tank(graphics, 0, 8);
            }
            case INJECTOR -> {
                tank(graphics, 0, 44);
                tank(graphics, 1, 116);
            }
            case RECEIVER -> tank(graphics, 0, 8);
            case STABILIZER -> {
                gauge(graphics, 35, menu.stored(), menu.capacity(), 176);
                settingBar(graphics, 71, 192);
            }
        }
    }

    private void gauge(GuiGraphics graphics, int x, long current, long capacity, int u) {
        int fill = fractionPixels(current, capacity);
        if (fill > 0) graphics.blit(texture, leftPos + x, topPos + GAUGE_Y + GAUGE_HEIGHT - fill,
                u, GAUGE_HEIGHT - fill, 16, fill);
    }

    private void settingBar(GuiGraphics graphics, int x, int u) {
        int fill = Mth.clamp(menu.setting(), 0, 100) * 34 / 100;
        if (fill > 0) graphics.blit(texture, leftPos + x, topPos + 45, u, 0, fill, 4);
    }

    private void tank(GuiGraphics graphics, int tank, int x) {
        var fluid = menu.tank(tank);
        int fill = fractionPixels(fluid.getAmount(), menu.tankCapacity(tank));
        FluidGuiRendering.renderFluid(graphics, fluid, leftPos + x, topPos + GAUGE_Y + GAUGE_HEIGHT - fill, 16, fill);
    }

    private static int fractionPixels(long fill, long capacity) {
        return capacity <= 0 ? 0 : Mth.clamp((int) ((double) fill * GAUGE_HEIGHT / capacity), 0, GAUGE_HEIGHT);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, font.plainSubstrByWidth(title.getString(), imageWidth - 16),
                Math.max(8, (imageWidth - font.width(title)) / 2), 6, TEXT, false);
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, TEXT, false);

        Component status = text("status." + menu.status().name().toLowerCase(Locale.ROOT));
        switch (menu.role()) {
            case CORE -> {
                label(graphics, text("field", menu.field()), 46, 18, 84);
                label(graphics, text("heat", menu.heat()), 46, 28, 84);
                label(graphics, text("gross", shortRate(menu.output())), 8, 75, 160);
                label(graphics, status, 8, 90, 111);
            }
            case EMITTER -> {
                label(graphics, text("beam", menu.beamLength()), 52, 25, 116);
                label(graphics, text("charge", shortEnergy(menu.stored()), shortEnergy(menu.capacity())), 8, 75, 160);
                label(graphics, menu.armed() ? text("emitter_armed") : text("emitter_offline"), 8, 90, 160);
            }
            case STABILIZER -> {
                label(graphics, text("beam", menu.beamLength()), 8, 75, 160);
                label(graphics, text("charge", shortEnergy(menu.stored()), shortEnergy(menu.capacity())), 8, 90, 160);
            }
            case INJECTOR -> label(graphics, text("fuel_beam", menu.beamLength()), 8, 75, 160);
            case RECEIVER -> {
                label(graphics, text("gross", shortRate(menu.output())), 36, 27, 132);
                label(graphics, text("beam", menu.beamLength()), 36, 45, 132);
                label(graphics, text("charge", shortEnergy(menu.stored()), shortEnergy(menu.capacity())), 8, 75, 160);
            }
        }
    }

    private void label(GuiGraphics graphics, Component text, int x, int y, int width) {
        graphics.drawString(font, font.plainSubstrByWidth(text.getString(), width), x, y, TEXT, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partial);
        renderTooltip(graphics, mouseX, mouseY);
        switch (menu.role()) {
            case CORE -> {
                gaugeTooltip(graphics, 8, text("field", menu.field()), mouseX, mouseY);
                gaugeTooltip(graphics, 152, text("heat", menu.heat()), mouseX, mouseY);
                tankTooltip(graphics, 0, 26, mouseX, mouseY);
                tankTooltip(graphics, 1, 134, mouseX, mouseY);
                if (isHovering(8, 74, 160, 10, mouseX, mouseY)) {
                    graphics.renderTooltip(font, List.of(
                            text("gross", fullRate(menu.output())),
                            text("balance", shortEnergy(DarkFusionBlockEntity.STARTUP_ENERGY),
                                    shortRate(DarkFusionBlockEntity.SUSTAIN_ENERGY),
                                    shortRate(DarkFusionBlockEntity.OUTPUT_PER_TICK))), java.util.Optional.empty(), mouseX, mouseY);
                }
                if (isHovering(8, 87, 111, 14, mouseX, mouseY)) {
                    graphics.renderTooltip(font, text("detail." + menu.status().name().toLowerCase(Locale.ROOT)), mouseX, mouseY);
                }
            }
            case EMITTER -> {
                tankTooltip(graphics, 0, 8, mouseX, mouseY);
                powerTooltip(graphics, 26, mouseX, mouseY);
            }
            case INJECTOR -> {
                tankTooltip(graphics, 0, 44, mouseX, mouseY);
                tankTooltip(graphics, 1, 116, mouseX, mouseY);
            }
            case RECEIVER -> {
                tankTooltip(graphics, 0, 8, mouseX, mouseY);
                if (isHovering(36, 23, 132, 15, mouseX, mouseY)) {
                    graphics.renderTooltip(font, text("gross", fullRate(menu.output())), mouseX, mouseY);
                }
                if (isHovering(8, 74, 160, 12, mouseX, mouseY)) {
                    graphics.renderTooltip(font, text("charge", fullEnergy(menu.stored()), fullEnergy(menu.capacity())), mouseX, mouseY);
                }
            }
            case STABILIZER -> powerTooltip(graphics, 35, mouseX, mouseY);
        }
    }

    private void powerTooltip(GuiGraphics graphics, int x, int mouseX, int mouseY) {
        gaugeTooltip(graphics, x, text("charge", fullEnergy(menu.stored()), fullEnergy(menu.capacity())), mouseX, mouseY);
    }

    private void gaugeTooltip(GuiGraphics graphics, int x, Component line, int mouseX, int mouseY) {
        if (isHovering(x, GAUGE_Y, 16, GAUGE_HEIGHT, mouseX, mouseY)) graphics.renderTooltip(font, line, mouseX, mouseY);
    }

    private void tankTooltip(GuiGraphics graphics, int tank, int x, int mouseX, int mouseY) {
        if (!isHovering(x, GAUGE_Y, 16, GAUGE_HEIGHT, mouseX, mouseY)) return;
        var fluid = menu.tank(tank);
        var selected = menu.tankFluid(tank);
        Component name = selected == Fluids.EMPTY ? text("empty_tank") : new FluidStack(selected, 1).getDisplayName();
        graphics.renderTooltip(font, List.of(name,
                text("tank", formatNumber(fluid.getAmount()), formatNumber(menu.tankCapacity(tank)))),
                java.util.Optional.empty(), mouseX, mouseY);
    }

    public int panelLeft() { return leftPos; }
    public int panelTop() { return topPos; }

    public boolean fitsViewport() {
        return leftPos >= 0 && topPos >= 0 && leftPos + imageWidth <= width && topPos + imageHeight <= height;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.hbm_m.dfc." + key, args);
    }

    private static String shortEnergy(long value) {
        return EnergyFormatter.formatWithUnit(value, "FE");
    }

    private static String shortRate(long value) {
        return EnergyFormatter.formatWithUnit(value, "FE/t");
    }

    private static String fullEnergy(long value) {
        return formatNumber(value) + " FE";
    }

    private static String fullRate(long value) {
        return formatNumber(value) + " FE/t";
    }

    private static String formatNumber(long value) {
        return NumberFormat.getIntegerInstance(Locale.ROOT).format(value);
    }

    private final class PanelButton extends AbstractButton {
        private final int spriteX;
        private final Runnable action;
        private final boolean toggle;

        private PanelButton(int x, Component label, Runnable action, boolean toggle) {
            super(leftPos + x, topPos + 52, 18, 18, label);
            this.spriteX = x;
            this.action = action;
            this.toggle = toggle;
            setTooltip(Tooltip.create(label));
        }

        @Override
        public void onPress() {
            action.run();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
            int u = toggle && menu.armed() ? 192 : spriteX;
            int v = toggle && menu.armed() ? 0 : 52;
            graphics.blit(texture, getX(), getY(), u, v, 18, 18);
            if (isHoveredOrFocused()) graphics.renderOutline(getX(), getY(), 18, 18, 0xFFFFFFFF);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
