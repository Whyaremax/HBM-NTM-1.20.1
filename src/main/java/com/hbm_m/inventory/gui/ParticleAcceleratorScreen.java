package com.hbm_m.inventory.gui;

import com.hbm_m.block.machines.ParticleAcceleratorBlock.Kind;
import com.hbm_m.inventory.menu.ParticleAcceleratorMenu;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Status;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ParticleAcceleratorScreen extends AbstractContainerScreen<ParticleAcceleratorMenu> {
    private Button sourceToggle;
    private final Button[] routes = new Button[3];

    public ParticleAcceleratorScreen(ParticleAcceleratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 230;
        inventoryLabelY = 136;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.hbm_m.accelerator." + key, args);
    }

    @Override protected void init() {
        super.init();
        if (menu.kind() == Kind.SOURCE) sourceToggle = button(0, 8, 115, 100, Component.empty());
        if (menu.kind() == Kind.DIPOLE) {
            for (int i = 0; i < routes.length; i++) routes[i] = button(i + 1, 8 + 56 * i, 91, 53, Component.empty());
            button(6, 8, 114, 38, Component.literal("-1000"));
            button(4, 49, 114, 37, Component.literal("-100"));
            button(5, 90, 114, 37, Component.literal("+100"));
            button(7, 131, 114, 38, Component.literal("+1000"));
        }
    }

    private Button button(int id, int x, int y, int width, Component label) {
        return addRenderableWidget(Button.builder(label, button -> {
            if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }).bounds(leftPos + x, topPos + y, width, 18).build());
    }

    @Override public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        if (sourceToggle != null) sourceToggle.setMessage(text(menu.enabled() ? "stop" : "start"));
        if (menu.kind() == Kind.DIPOLE) {
            for (int i = 0; i < routes.length; i++) {
                String dir = menu.route(i).getName();
                routes[i].setMessage(text("route_" + i, text("direction." + dir)));
            }
        }
        renderBackground(gui);
        super.render(gui, mouseX, mouseY, partial);
        renderTooltip(gui, mouseX, mouseY);
    }

    @Override protected void renderBg(GuiGraphics gui, float partial, int mouseX, int mouseY) {
        gui.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff202a32);
        gui.renderOutline(leftPos, topPos, imageWidth, imageHeight, 0xff7ca7ab);
        gui.fill(leftPos + 5, topPos + 135, leftPos + 171, topPos + 225, 0xff28343c);
        menu.slots.stream().filter(slot -> slot.isActive()).forEach(slot -> {
            int x = leftPos + slot.x - 1, y = topPos + slot.y - 1;
            gui.fill(x, y, x + 18, y + 18, 0xff11181c);
            gui.renderOutline(x, y, 18, 18, 0xff536970);
        });
    }

    @Override protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        gui.drawString(font, title, titleLabelX, titleLabelY, 0xffe1fbfa, false);
        gui.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xffcad9df, false);
        draw(gui, text("power", menu.energy(), menu.kind().capacity), 20, 0xffecd89c);
        draw(gui, text("coolant", menu.cold(), menu.warm()), 32, 0xff98deec);
        draw(gui, text("temperature", menu.kelvin()), 44, 0xff98deec);
        switch (menu.kind()) {
            case SOURCE, DETECTOR -> {
                draw(gui, text("state." + menu.state().name().toLowerCase(Locale.ROOT)), 56, 0xffe1fbfa);
                if (menu.reason() == Status.OK) draw(gui, text("beam", menu.momentum(), menu.defocus()), 68, 0xffbdc7cb);
                else draw(gui, text("reason." + menu.reason().name().toLowerCase(Locale.ROOT)), 68, 0xfff0af7a);
                label(gui, text(menu.kind() == Kind.SOURCE ? "feed" : "shells"), 26, 85);
                label(gui, text("output"), 114, 85);
            }
            case DIPOLE -> {
                draw(gui, text("threshold", menu.threshold()), 56, 0xffe1fbfa);
                label(gui, text("coil"), 49, 75);
            }
            case QUADRUPOLE -> label(gui, text("coil"), 26, 85);
            default -> {}
        }
    }

    private void draw(GuiGraphics gui, Component message, int y, int color) {
        gui.drawString(font, font.plainSubstrByWidth(message.getString(), 159), 8, y, color, false);
    }

    private void label(GuiGraphics gui, Component message, int x, int y) {
        gui.drawString(font, message, x, y, 0xffbdc7cb, false);
    }
}
