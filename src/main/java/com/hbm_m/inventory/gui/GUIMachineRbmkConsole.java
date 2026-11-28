package com.hbm_m.inventory.gui;

import com.hbm_m.blockentity.machines.MachineRbmkConsoleBlockEntity;
import com.hbm_m.blockentity.machines.MachineRbmkConsoleBlockEntity.RBMKColumnData;
import com.hbm_m.blockentity.machines.rbmk.RBMKColumnBlockEntity.ColumnType;
import com.hbm_m.blockentity.machines.rbmk.RBMKConsoleTelemetry;
import com.hbm_m.blockentity.machines.rbmk.RBMKConsoleTelemetry.Metric;
import com.hbm_m.inventory.menu.MachineRbmkConsoleMenu;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.network.RBMKConsoleControlPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

public class GUIMachineRbmkConsole extends AbstractContainerScreen<MachineRbmkConsoleMenu> {

    // ─── Resources ───────────────────────────────────────────────────────────

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "textures/gui/reactors/gui_rbmk_console.png");
    private static final ResourceLocation METRIC_ICONS =
            ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "textures/gui/reactors/gui_rbmk_console_extended.png");
    private static final String TELEMETRY = "gui.hbm_m.rbmk.telemetry.";

    // ─── Grid layout ─────────────────────────────────────────────────────────

    private static final int GRID_X    = 86;   // column grid left edge (GUI-relative)
    private static final int GRID_Y    = 11;   // column grid top edge
    private static final int CELL      = 10;   // each column cell size in pixels
    private static final int GRID      = 15;   // 15×15 columns

    // ─── Type → texture UV offset (10-px column icons at y=172) ──────────────

    private static int typeOffset10(ColumnType t) {
        return switch (t) {
            case BLANK     -> 0;
            case FUEL      -> 10;
            case CONTROL   -> 20;
            case MODERATOR -> 30;
            case ABSORBER  -> 40;
            case REFLECTOR -> 50;
            case COOLER    -> 60;
            case BOILER    -> 70;
            case HEATER    -> 80;
            case OUTGASSER -> 90;
            case STORAGE   -> 100;
        };
    }

    // ─── State ───────────────────────────────────────────────────────────────

    private final MachineRbmkConsoleBlockEntity console;
    private final boolean[] selection = new boolean[GRID * GRID];
    private boolean az5Lid    = true;
    private long    lastAz5   = 0;
    private EditBox rodLevelField;

    // ─── Constructor ─────────────────────────────────────────────────────────

    public GUIMachineRbmkConsole(MachineRbmkConsoleMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.console   = menu.getBlockEntity();
        this.imageWidth  = 244;
        this.imageHeight = 172;
    }

    // ─── Init ─────────────────────────────────────────────────────────────────

    @Override
    protected void init() {
        super.init();
        rodLevelField = new EditBox(this.font, this.leftPos + 9, this.topPos + 84, 35, 9,
                Component.empty());
        rodLevelField.setTextColor(0x00ff00);
        rodLevelField.setBordered(false);
        rodLevelField.setMaxLength(3);
        rodLevelField.setValue("100");
        addWidget(rodLevelField);
    }

    // ─── Rendering ────────────────────────────────────────────────────────────

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        super.render(g, mx, my, pt);
        renderColumnTooltip(g, mx, my);
        renderButtonTooltips(g, mx, my);
        this.renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);

        // Background
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        // AZ-5 lid
        if (az5Lid)
            g.blit(TEXTURE, leftPos + 30, topPos + 138, 228, 172, 28, 28);

        // Screen type icons (6 mini screens, 3 rows × 2 columns, 40 px apart, 18×18)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                int id = row * 2 + col;
                if (id < MachineRbmkConsoleBlockEntity.SCREENS) {
                    int x = leftPos + 6 + 40 * col, y = topPos + 8 + 21 * row;
                    var metric = console.telemetry.panelMetric(id);
                    g.blit(METRIC_ICONS, x, y, metric.icon * 18, 238, 18, 18);
                    int reading = console.telemetry.panelReading(id);
                    if (console.telemetry.panelColumnCount(id) > 0) {
                        g.fill(x + 18, y, x + 36, y + 18, 0xff102016);
                        drawScaled(g, readingText(reading), x + 19, y + 6, 16, 0xffa9ffb3);
                    }
                }
            }
        }

        // Column grid
        renderColumnGrid(g);

        int graphMode = console.telemetry.graphMetric().icon;
        g.blit(METRIC_ICONS, leftPos + 60, topPos + 83, graphMode * 10, 228, 10, 10);
        renderHistory(g);

        // Level input field
        rodLevelField.render(g, 0, 0, pt);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        // No labels — the console fills the full width
    }

    // ─── Column grid ──────────────────────────────────────────────────────────

    private void renderColumnGrid(GuiGraphics g) {
        for (int i = 0; i < MachineRbmkConsoleBlockEntity.AREA; i++) {
            RBMKColumnData col = console.columns[i];
            if (col == null) continue;

            int cx = leftPos + GRID_X + CELL * (i % GRID);
            int cy = topPos  + GRID_Y + CELL * (i / GRID);

            // Column type tile
            g.blit(TEXTURE, cx, cy, typeOffset10(col.type), 172, CELL, CELL);

            // Heat bar (column heat → height 0-10)
            double heat    = col.data.getDouble("heat");
            double maxHeat = col.data.getDouble("maxHeat");
            if (maxHeat > 0) {
                int h = Mth.clamp((int) Math.ceil((heat - 20) * CELL / maxHeat), 0, CELL);
                if (h > 0) g.blit(TEXTURE, cx, cy + CELL - h, 0, 192 - h, CELL, h);
            }

            // Type-specific overlays
            renderColumnOverlay(g, col, cx, cy);

            // Selection highlight
            if (selection[i])
                g.blit(TEXTURE, cx, cy, 0, 192, CELL, CELL);
        }
    }

    private void renderColumnOverlay(GuiGraphics g, RBMKColumnData col, int cx, int cy) {
        switch (col.type) {
            case CONTROL -> {
                int color = col.data.getShort("color");
                if (color >= 0 && color < 5)
                    g.blit(TEXTURE, cx, cy, color * CELL, 202, CELL, CELL);
                int fr = 8 - (int) Math.ceil(col.data.getDouble("level") * 8);
                g.blit(TEXTURE, cx + 4, cy + 1, 24, 183, 2, Math.max(0, fr));
            }
            case FUEL -> {
                if (col.data.contains("c_heat")) {
                    double cHeat   = col.data.getDouble("c_heat");
                    double cMax    = col.data.getDouble("c_maxHeat");
                    double enrich  = col.data.getDouble("enrichment");
                    double xenon   = col.data.getDouble("xenon");

                    int fh = cMax > 0 ? Mth.clamp((int) Math.ceil((cHeat - 20) * 8 / cMax), 0, 8) : 0;
                    int fe = Mth.clamp((int) Math.ceil(enrich * 8), 0, 8);
                    int fx = Mth.clamp((int) Math.ceil(xenon  * 8 / 100), 0, 8);

                    if (fh > 0) g.blit(TEXTURE, cx + 1, cy + CELL - fh - 1, 11, 191 - fh, 2, fh);
                    if (fe > 0) g.blit(TEXTURE, cx + 4, cy + CELL - fe - 1, 14, 191 - fe, 2, fe);
                    if (fx > 0) g.blit(TEXTURE, cx + 7, cy + CELL - fx - 1, 17, 191 - fx, 2, fx);
                }
            }
            case BOILER -> {
                int maxWater = col.data.getInt("maxWater");
                int maxSteam = col.data.getInt("maxSteam");
                int fw = maxWater > 0 ? Mth.clamp((int) Math.ceil((float) col.data.getInt("water") * 8 / maxWater), 0, 8) : 0;
                int fs = maxSteam > 0 ? Mth.clamp((int) Math.ceil((float) col.data.getInt("steam") * 8 / maxSteam), 0, 8) : 0;
                if (fw > 0) g.blit(TEXTURE, cx + 1, cy + CELL - fw - 1, 41, 191 - fw, 3, fw);
                if (fs > 0) g.blit(TEXTURE, cx + 6, cy + CELL - fs - 1, 46, 191 - fs, 3, fs);
                // Steam grade indicator
                int grade = col.data.getShort("steamGrade");
                if (grade >= 0 && grade < 4)
                    g.blit(TEXTURE, cx + 4, cy + 1 + grade * 2, 44, 183 + grade * 2, 2, 2);
            }
            default -> {}
        }
    }

    // ─── History graph ───────────────────────────────────────────────────────

    private void renderHistory(GuiGraphics g) {
        int highest = -1, lowest = Integer.MAX_VALUE;
        for (int i = 0; i < RBMKConsoleTelemetry.WINDOW; i++) {
            int value = console.telemetry.historyAt(i);
            if (value >= 0) { highest = Math.max(highest, value); lowest = Math.min(lowest, value); }
        }
        if (highest < 0) {
            drawScaled(g, Component.translatable(TELEMETRY + "no_data").getString(), leftPos + 8, topPos + 111, 74, 0xffa9ffb3);
            return;
        }
        if (highest == lowest) lowest = 0;
        int range = Math.max(highest - lowest, 1);
        int gx0 = leftPos + 7;
        int gy0 = topPos + 103;
        int gH  = 24;
        int gW  = 74;
        for (int i = 0; i < RBMKConsoleTelemetry.WINDOW; i++) {
            int value = console.telemetry.historyAt(i);
            if (value < 0) continue;
            int barH = Math.max(1, (int) ((value - lowest) * (float) gH / range));
            int bx = gx0 + i * gW / RBMKConsoleTelemetry.WINDOW;
            int next = gx0 + (i + 1) * gW / RBMKConsoleTelemetry.WINDOW;
            g.fill(bx, gy0 + gH - barH, next, gy0 + gH, 0xff37d75b);
        }
        var unit = console.telemetry.graphMetric().unit;
        drawScaled(g, readingText(highest) + unit, gx0, topPos + 98, 74, 0xffa9ffb3);
        drawScaled(g, readingText(lowest) + unit, gx0, topPos + 127, 74, 0xffa9ffb3);
    }

    private void drawScaled(GuiGraphics g, String text, int x, int y, int maxWidth, int color) {
        float scale = Math.min(.65f, maxWidth / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private static String readingText(int tenths) {
        if (tenths < 0) return "—";
        return tenths % 10 == 0 ? Integer.toString(tenths / 10) : (tenths / 10) + "." + (tenths % 10);
    }

    private static Component reading(Metric metric, int tenths) {
        return Component.translatable(TELEMETRY + metric.id).append(": ")
                .append(tenths < 0 ? Component.translatable(TELEMETRY + "no_data")
                        : Component.literal(readingText(tenths) + metric.unit));
    }

    // ─── Tooltips ─────────────────────────────────────────────────────────────

    private void renderColumnTooltip(GuiGraphics g, int mx, int my) {
        if (mx < leftPos + GRID_X || mx >= leftPos + GRID_X + GRID * CELL) return;
        if (my < topPos  + GRID_Y || my >= topPos  + GRID_Y + GRID * CELL) return;

        int idx = ((mx - GRID_X - leftPos) / CELL) + ((my - GRID_Y - topPos) / CELL) * GRID;
        if (idx < 0 || idx >= MachineRbmkConsoleBlockEntity.AREA) return;
        RBMKColumnData col = console.columns[idx];
        if (col == null) return;

        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(col.type.name()));
        double heat = col.data.getDouble("heat");
        lines.add(Component.literal(String.format("Heat: %.1f / %.0f°C", heat, col.data.getDouble("maxHeat"))));
        if (col.type == ColumnType.FUEL && col.data.contains("enrichment")) {
            lines.add(Component.literal(String.format("Enrich: %.1f%%", col.data.getDouble("enrichment") * 100)));
            lines.add(Component.literal(String.format("Xenon:  %.1f%%", col.data.getDouble("xenon"))));
        }
        if (col.type == ColumnType.CONTROL)
            lines.add(Component.literal(String.format("Level: %.1f%%", col.data.getDouble("level") * 100)));

        g.renderTooltip(this.font, lines, java.util.Optional.empty(), mx, my);
    }

    private void renderButtonTooltips(GuiGraphics g, int mx, int my) {
        int relX = mx - leftPos;
        if (inBtn(mx, my, 60, 83, 10, 10) || inBtn(mx, my, 6, 96, 76, 37)) {
            var graph = console.telemetry;
            int count = graph.graphColumnCount();
            g.renderTooltip(font, List.of(reading(graph.graphMetric(), graph.historyAt(RBMKConsoleTelemetry.WINDOW - 1)),
                    count == 0 ? Component.translatable(TELEMETRY + "all_columns") : Component.translatable(TELEMETRY + "columns", count),
                    Component.translatable(TELEMETRY + "history_controls")), java.util.Optional.empty(), mx, my);
            return;
        }
        for (int panel = 0; panel < MachineRbmkConsoleBlockEntity.SCREENS; panel++) {
            int x = 6 + 40 * (panel % 2), y = 8 + 21 * (panel / 2);
            if (!inBtn(mx, my, x, y, 36, 18)) continue;
            var stats = console.telemetry;
            g.renderTooltip(font, List.of(reading(stats.panelMetric(panel), stats.panelReading(panel)),
                    Component.translatable(TELEMETRY + "columns", stats.panelColumnCount(panel)),
                    Component.translatable(TELEMETRY + (relX < x + 18 ? "cycle_metric" : "assign_panel"))),
                    java.util.Optional.empty(), mx, my);
            return;
        }
        tooltip(g, mx, my, leftPos + 61, topPos + 70, 10, 10, "Select all control rods");
        tooltip(g, mx, my, leftPos + 72, topPos + 70, 10, 10, "Deselect all");
        tooltip(g, mx, my, leftPos + 70, topPos + 82, 12, 12, "Cycle selected boilers (empty steam outputs only)");
        tooltip(g, mx, my, leftPos + 48, topPos + 82, 12, 12, "Apply control rod level");
        tooltip(g, mx, my, leftPos + 30, topPos + 138, 28, 28, az5Lid ? "AZ-5 (lift cover)" : "AZ-5 emergency shutdown");

        String[] colorNames = { "Red", "Yellow", "Green", "Blue", "Purple" };
        for (int k = 0; k < 5; k++)
            tooltip(g, mx, my, leftPos + 6 + k * 11, topPos + 70, 10, 10,
                    "Left: select " + colorNames[k] + " group  Right: assign " + colorNames[k] + " group");
    }

    private void tooltip(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String text) {
        if (mx >= x && mx < x + w && my > y && my <= y + h)
            g.renderTooltip(this.font, Component.literal(text), mx, my);
    }

    // ─── Mouse input ──────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        rodLevelField.mouseClicked(mx, my, btn);

        int imx = (int) mx, imy = (int) my;

        // Column grid — toggle selection
        if (imx >= leftPos + GRID_X && imx < leftPos + GRID_X + GRID * CELL
                && imy >= topPos + GRID_Y && imy < topPos + GRID_Y + GRID * CELL) {
            int idx = ((imx - GRID_X - leftPos) / CELL) + ((imy - GRID_Y - topPos) / CELL) * GRID;
            if (idx >= 0 && idx < selection.length && console.columns[idx] != null) {
                selection[idx] = !selection[idx];
                playClick(0.75f + (selection[idx] ? 0.25f : 0f));
                return true;
            }
        }

        // Select all control rods
        if (inBtn(imx, imy, 61, 70, 10, 10)) {
            java.util.Arrays.fill(selection, false);
            for (int j = 0; j < MachineRbmkConsoleBlockEntity.AREA; j++)
                if (console.columns[j] != null && console.columns[j].type == ColumnType.CONTROL)
                    selection[j] = true;
            playClick(1.5f); return true;
        }

        // Deselect all
        if (inBtn(imx, imy, 72, 70, 10, 10)) {
            java.util.Arrays.fill(selection, false);
            playClick(0.5f); return true;
        }

        // Color group buttons
        for (int k = 0; k < 5; k++) {
            if (inBtn(imx, imy, 6 + k * 11, 70, 10, 10)) {
                if (btn == 0) { // left: select group
                    java.util.Arrays.fill(selection, false);
                    for (int j = 0; j < MachineRbmkConsoleBlockEntity.AREA; j++)
                        if (console.columns[j] != null && console.columns[j].type == ColumnType.CONTROL
                                && console.columns[j].data.getShort("color") == k)
                            selection[j] = true;
                } else if (btn == 1) { // right: assign group
                    RBMKConsoleControlPacket.sendAssignColor(console.getBlockPos(), k, selectedIndices());
                }
                playClick(0.8f + k * 0.1f); return true;
            }
        }

        // Apply control rod level
        if (inBtn(imx, imy, 48, 82, 12, 12)) {
            String txt = rodLevelField.getValue();
            try {
                int pct = Mth.clamp(Integer.parseInt(txt.trim()), 0, 100);
                rodLevelField.setValue(String.valueOf(pct));
                RBMKConsoleControlPacket.sendSetLevel(console.getBlockPos(), pct / 100.0, selectedIndices());
                playClick(1f);
            } catch (NumberFormatException ignored) {}
            return true;
        }

        // Cycle boiler steam grade (for selected boiler columns)
        if (inBtn(imx, imy, 70, 82, 12, 12)) {
            if (btn != 0) return false;
            RBMKConsoleControlPacket.sendCycleSteamGrade(console.getBlockPos(), selectedIndices());
            playClick(1f); return true;
        }

        if (inBtn(imx, imy, 60, 83, 10, 10)) {
            if (btn == 0) RBMKConsoleControlPacket.sendCycleHistory(console.getBlockPos());
            else if (btn == 1) RBMKConsoleControlPacket.sendAssignHistory(console.getBlockPos(), selectedIndices());
            else return false;
            playClick(0.75f); return true;
        }

        // Screen type cycle buttons (left column of each mini-screen pair)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                int id = row * 2 + col;
                if (inBtn(imx, imy, 6 + 40 * col, 8 + 21 * row, 18, 18)) {
                    if (btn != 0) return false;
                    RBMKConsoleControlPacket.sendCycleScreen(console.getBlockPos(), id);
                    playClick(0.5f); return true;
                }
                // Screen assign buttons (right of each pair)
                if (inBtn(imx, imy, 24 + 40 * col, 8 + 21 * row, 18, 18)) {
                    if (btn != 0) return false;
                    RBMKConsoleControlPacket.sendAssignScreen(console.getBlockPos(), id, selectedIndices());
                    playClick(0.75f); return true;
                }
            }
        }

        // AZ-5
        if (inBtn(imx, imy, 30, 138, 28, 28)) {
            if (az5Lid) {
                az5Lid = false;
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.IRON_TRAPDOOR_OPEN, 0.5f));
            } else if (System.currentTimeMillis() - lastAz5 > 3000) {
                lastAz5 = System.currentTimeMillis();
                RBMKConsoleControlPacket.sendAZ5(console.getBlockPos());
                Minecraft.getInstance().getSoundManager().play(
                        SimpleSoundInstance.forUI(SoundEvents.BEACON_DEACTIVATE, 1f));
            }
            return true;
        }

        return super.mouseClicked(mx, my, btn);
    }

    // ─── Keyboard ─────────────────────────────────────────────────────────────

    @Override
    public boolean keyPressed(int key, int scanCode, int mods) {
        if (rodLevelField.isFocused()) {
            if (rodLevelField.keyPressed(key, scanCode, mods)) return true;
            if (key == 256) { rodLevelField.setFocused(false); return true; }
        }
        return super.keyPressed(key, scanCode, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (rodLevelField.isFocused()) return rodLevelField.charTyped(c, mods);
        return super.charTyped(c, mods);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private boolean inBtn(int mx, int my, int rx, int ry, int w, int h) {
        return mx >= leftPos + rx && mx < leftPos + rx + w
            && my >= topPos + ry && my < topPos + ry + h;
    }

    private int[] selectedIndices() {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < selection.length; i++) if (selection[i]) list.add(i);
        return list.stream().mapToInt(Integer::intValue).toArray();
    }

    private void playClick(float pitch) {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }
}
