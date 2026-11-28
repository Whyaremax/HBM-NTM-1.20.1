package com.hbm_m.inventory.gui;

import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity.Stage;
import com.hbm_m.blockentity.machines.rbmk.IRBMKLoadable;
import com.hbm_m.inventory.menu.RBMKCraneMenu;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

public final class GUIRBMKCrane extends AbstractContainerScreen<RBMKCraneMenu> {
    private static final String PREFIX = "gui.hbm_m.rbmk_crane.";
    private static final int GRID_X = 10, GRID_Y = 25, STEP = 10, SIZE = RBMKCraneConsoleBlockEntity.SIZE;
    private final boolean[] columns = new boolean[RBMKCraneConsoleBlockEntity.CELLS];
    private final Button[] travel = new Button[4];
    private Button hoist;
    private int ticks;

    public GUIRBMKCrane(RBMKCraneMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 246;
        imageHeight = 183;
    }
    @Override protected void init() {
        super.init();
        travel[0] = addRenderableWidget(button(Component.literal("↑"), RBMKCraneMenu.UP, 193, 86, 22));
        travel[1] = addRenderableWidget(button(Component.literal("←"), RBMKCraneMenu.LEFT, 169, 108, 22));
        travel[2] = addRenderableWidget(button(Component.literal("↓"), RBMKCraneMenu.DOWN, 193, 108, 22));
        travel[3] = addRenderableWidget(button(Component.literal("→"), RBMKCraneMenu.RIGHT, 217, 108, 22));
        hoist = addRenderableWidget(button(tr("hoist"), RBMKCraneMenu.HOIST, 169, 141, 70));
        updateWidgets();
    }
    private Button button(Component title, int action, int x, int y, int width) {
        return Button.builder(title, ignored -> send(action)).bounds(leftPos + x, topPos + y, width, 20).build();
    }
    private static Component tr(String key, Object... args) { return Component.translatable(PREFIX + key, args); }
    private void send(int action) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
    }
    @Override protected void containerTick() {
        super.containerTick();
        updateWidgets();
        if (++ticks % 10 != 1) return;
        Arrays.fill(columns, false);
        var crane = menu.crane();
        if (crane.center() == null || minecraft == null || minecraft.level == null) return;
        for (int i = 0; i < columns.length; i++) {
            var pos = crane.position(i);
            columns[i] = minecraft.level.hasChunkAt(pos) && minecraft.level.getBlockEntity(pos) instanceof IRBMKLoadable;
        }
    }
    private void updateWidgets() {
        var crane = menu.crane();
        boolean idle = crane.center() != null && crane.stage() == Stage.IDLE;
        int x = RBMKCraneConsoleBlockEntity.x(crane.cell()), z = RBMKCraneConsoleBlockEntity.z(crane.cell());
        int r = RBMKCraneConsoleBlockEntity.RADIUS;
        travel[0].active = idle && z > -r;
        travel[1].active = idle && x > -r;
        travel[2].active = idle && z < r;
        travel[3].active = idle && x < r;
        hoist.active = idle && RBMKCraneConsoleBlockEntity.transferable(menu.target());
    }
    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        int hovered = gridCell(mouseX, mouseY);
        if (hovered >= 0 && menu.crane().center() != null)
            g.renderTooltip(font, Component.literal(menu.crane().position(hovered).toShortString()), mouseX, mouseY);
    }
    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 10, 8, 0xfffcdf9a, false);
    }
    @Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff272e28);
        g.renderOutline(leftPos, topPos, imageWidth, imageHeight, 0xff79886f);
        var crane = menu.crane();
        for (int i = 0; i < columns.length; i++) {
            int x = leftPos + GRID_X + i % SIZE * STEP, y = topPos + GRID_Y + i / SIZE * STEP;
            int color = crane.center() == null ? 0xff131711 : columns[i] ? 0xff577562 : 0xff1a231c;
            g.fill(x, y, x + STEP - 1, y + STEP - 1, color);
            if (crane.center() != null && i == crane.destination() && crane.stage() == Stage.TRAVEL)
                g.renderOutline(x, y, STEP - 1, STEP - 1, 0xffe0a75e);
        }
        if (crane.center() != null) {
            int px = leftPos + GRID_X + Math.round((crane.visualX(partial) + RBMKCraneConsoleBlockEntity.RADIUS) * STEP);
            int py = topPos + GRID_Y + Math.round((crane.visualZ(partial) + RBMKCraneConsoleBlockEntity.RADIUS) * STEP);
            g.renderOutline(px, py, STEP - 1, STEP - 1, 0xffbdffc7);
        }
        int x = leftPos + 168;
        var status = crane.stage() != Stage.IDLE ? tr("stage." + crane.stage().name().toLowerCase(Locale.ROOT))
                : tr("target." + menu.target().name().toLowerCase(Locale.ROOT));
        g.drawWordWrap(font, status, x, topPos + 26, 70, 0xfff0d989);
        g.drawWordWrap(font, tr(crane.hasCargo() ? "loaded" : "no_cargo"), x, topPos + 55, 70, 0xffd6edd7);
        if (crane.hasCargo()) g.drawString(font, Math.round(crane.displayHeat()) + "°C", x, topPos + 68, 0xffd6edd7, false);
    }
    private int gridCell(double mx, double my) {
        double x = mx - leftPos - GRID_X, z = my - topPos - GRID_Y;
        return x >= 0 && z >= 0 && x < SIZE * STEP && z < SIZE * STEP ? (int)(z / STEP) * SIZE + (int)(x / STEP) : -1;
    }
    @Override public boolean mouseClicked(double mx, double my, int button) {
        updateWidgets();
        int clicked = gridCell(mx, my);
        if (button == 0 && clicked >= 0 && menu.crane().center() != null && menu.crane().stage() == Stage.IDLE) {
            send(clicked);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        // Menu properties can arrive between screen ticks and input.
        updateWidgets();
        if (key == GLFW.GLFW_KEY_UP) { if (travel[0].active) send(RBMKCraneMenu.UP); return true; }
        if (key == GLFW.GLFW_KEY_LEFT) { if (travel[1].active) send(RBMKCraneMenu.LEFT); return true; }
        if (key == GLFW.GLFW_KEY_DOWN) { if (travel[2].active) send(RBMKCraneMenu.DOWN); return true; }
        if (key == GLFW.GLFW_KEY_RIGHT) { if (travel[3].active) send(RBMKCraneMenu.RIGHT); return true; }
        if (key == GLFW.GLFW_KEY_SPACE) { if (hoist.active) send(RBMKCraneMenu.HOIST); return true; }
        return super.keyPressed(key, scan, modifiers);
    }
}
