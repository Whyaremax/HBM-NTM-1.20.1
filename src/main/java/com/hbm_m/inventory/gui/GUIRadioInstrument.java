package com.hbm_m.inventory.gui;

import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioGaugeState;
import com.hbm_m.blockentity.machines.rbmk.RadioControlState;
import com.hbm_m.blockentity.machines.rbmk.RadioReadoutState;
import com.hbm_m.blockentity.machines.rbmk.RadioTorchBlockEntity;
import com.hbm_m.inventory.menu.RadioInstrumentMenu;
import com.hbm_m.network.ModPacketHandler;
import com.hbm_m.network.RadioInstrumentPacket;
import com.hbm_m.radio.RadioBus;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Original 256px control-room faceplates; all configuration menus are slotless. */
public final class GUIRadioInstrument extends AbstractContainerScreen<RadioInstrumentMenu> {
    private static final String KEY = "gui.hbm_m.radio.";
    private final RadioTorchBlockEntity torch;
    private final RBMKPanelBlockEntity panel;
    private final RadioControlState controls;
    private final RadioReadoutState readouts;
    private final ResourceLocation texture;
    private final EditBox[][] fields;
    private final int[] flags;
    private final int[] digits;
    private int page;
    private boolean polling, remap, invalid;

    public GUIRadioInstrument(RadioInstrumentMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        torch = menu.instrument() instanceof RadioTorchBlockEntity radio ? radio : null;
        panel = torch == null ? (RBMKPanelBlockEntity) menu.instrument() : null;
        controls = panel == null ? null : panel.controls();
        readouts = panel == null ? null : panel.readouts();
        imageWidth = 256;
        imageHeight = readouts != null || controls != null && controls.isLever() ? 150 : 204;
        texture = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/machine/" +
                (readouts != null ? "gui_rbmk_" + readouts.kind().name().toLowerCase(Locale.ROOT) :
                controls != null ? controls.isLever() ? "gui_rbmk_lever" : "gui_rbmk_keypad" :
                panel != null ? "gui_rbmk_gauge" : torch.isReader() ? "gui_rtty_reader" : torch.isSender() ? "gui_rtty_sender" : "gui_rtty_receiver") + ".png");
        fields = panel != null ? new EditBox[readouts != null ? readouts.size() : controls == null ? 4 : controls.size()][5]
                : new EditBox[torch.isReader() ? 8 : 17][2];
        flags = new int[fields.length];
        digits = readouts != null ? new int[readouts.size()] : null;
        if (torch != null) { polling = torch.polling(); remap = torch.customMap(); }
        else if (readouts != null) for (int i = 0; i < flags.length; i++) {
            flags[i] = readouts.get(i).flags();
            digits[i] = readouts.get(i).mask();
        }
        else if (controls != null) for (int i = 0; i < flags.length; i++) {
            var unit = controls.get(i);
            flags[i] = (unit.active() ? 1 : 0) | (unit.polling() ? 2 : 0);
        }
        else for (int i = 0; i < flags.length; i++) {
            var dial = panel.gauges().get(i);
            flags[i] = (dial.active() ? 1 : 0) | (dial.polling() ? 2 : 0);
        }
    }

    @Override protected void init() {
        super.init();
        hit(209, indicator() ? 8 : 17, 18, 18, "apply", this::save);
        if (readouts != null) {
            if (indicator()) {
                addRenderableWidget(Button.builder(Component.literal("<"), b -> switchPage(0)).bounds(leftPos + 9, topPos + 15, 15, 15)
                        .tooltip(Tooltip.create(Component.translatable(KEY + "lamps_first"))).build());
                addRenderableWidget(Button.builder(Component.literal(">"), b -> switchPage(1)).bounds(leftPos + 62, topPos + 15, 15, 15)
                        .tooltip(Tooltip.create(Component.translatable(KEY + "lamps_last"))).build());
            }
            for (int i = firstReadout(); i < endReadout(); i++) {
                final int row = i;
                var unit = readouts.get(row);
                int y = readoutY(i);
                field(i, 0, 31, indicator() ? y + 18 : y, numitron() ? 77 : 64, RadioBus.CHANNEL_LENGTH, unit.channel(), "channel");
                field(i, 1, indicator() ? 179 : 31, indicator() ? y : y + 18, numitron() ? 77 : 64, 15, unit.label(), "label");
                if (indicator()) field(i, 4, 31, y, 64, 6, String.format(Locale.ROOT, "%06x", unit.color()), "color");
                if (!numitron()) {
                    field(i, 2, indicator() ? 125 : 179, indicator() ? y + 18 : y, indicator() ? 45 : 64, 20,
                            unit.minText(), indicator() ? "min" : "graph_min");
                    field(i, 3, indicator() ? 199 : 179, y + 18, indicator() ? 45 : 64, 20,
                            unit.maxText(), indicator() ? "max" : "graph_max");
                }
                hit(numitron() ? 124 : 111, y - 5, 16, 16, "active", () -> flags[row] ^= RadioReadoutState.ACTIVE);
                hit(numitron() ? 159 : 128, y - 6, 18, 18, "dial_poll", () -> flags[row] ^= RadioReadoutState.POLL);
                if (numitron()) {
                    hit(195, y - 6, 18, 18, "shorten", () -> flags[row] ^= RadioReadoutState.SHORTEN);
                    hit(231, y - 6, 18, 18, "zero_pad", () -> flags[row] ^= RadioReadoutState.PAD);
                    for (int j = 0; j < RadioReadoutState.DIGITS; j++) {
                        final int bit = 64 >> j;
                        hit(125 + j * 18, y + 17, 14, 12, "digit", () -> digits[row] ^= bit);
                    }
                }
            }
        } else if (controls != null) {
            boolean lever = controls.isLever();
            for (int i = 0; i < controls.size(); i++) {
                var unit = controls.get(i);
                int y = 59 + (lever ? 54 : 36) * i;
                field(i, 0, 31, y + (lever ? 0 : 18), 64, RadioBus.CHANNEL_LENGTH, unit.channel(), "channel");
                field(i, 1, 179, y, 64, 15, unit.label(), "label");
                field(i, 2, lever ? 49 : 125, y + 18, lever ? 73 : 117, RadioBus.SIGNAL_LENGTH, unit.on(), "on_signal");
                if (lever) field(i, 3, 170, y + 18, 73, RadioBus.SIGNAL_LENGTH, unit.off(), "off_signal");
                else field(i, 4, 31, y, 64, 6, String.format(Locale.ROOT, "%06x", unit.color()), "color");
                int index = i;
                hit(111, y - 5, 16, 16, "control_active", () -> flags[index] ^= 1);
                hit(128, y - 6, 18, 18, "control_poll", () -> flags[index] ^= 2);
            }
        } else if (panel != null) {
            for (int i = 0; i < RadioGaugeState.COUNT; i++) {
                var dial = panel.gauges().get(i);
                int y = 59 + 36 * i;
                field(i, 4, 31, y, 64, 6, String.format(Locale.ROOT, "%06x", dial.color()), "color");
                field(i, 1, 179, y, 64, 15, dial.label(), "label");
                field(i, 0, 31, y + 18, 64, RadioBus.CHANNEL_LENGTH, dial.channel(), "channel");
                field(i, 2, 125, y + 18, 45, 20, Long.toString(dial.min()), "min");
                field(i, 3, 199, y + 18, 45, 20, Long.toString(dial.max()), "max");
                int index = i;
                hit(111, y - 5, 16, 16, "active", () -> flags[index] ^= 1);
                hit(128, y - 6, 18, 18, "dial_poll", () -> flags[index] ^= 2);
            }
        } else {
            hit(173, 17, 18, 18, "poll", () -> polling = !polling);
            if (torch.isReader()) {
                hit(29, 17, 18, 18, "names", () -> {});
                for (int i = 0; i < RadioTorchBlockEntity.LANES; i++) {
                    field(i, 0, 29, 57 + i * 18, 68, RadioBus.CHANNEL_LENGTH, torch.channel(i), "channel");
                    field(i, 1, 123, 57 + i * 18, 119, 24, torch.name(i), "metric");
                }
            } else {
                hit(137, 17, 18, 18, "remap", () -> {
                    remap = !remap;
                    for (int i = 1; i < fields.length; i++) fields[i][0].setEditable(remap);
                });
                field(0, 0, 29, 21, 85, RadioBus.CHANNEL_LENGTH, torch.channel(0), "channel");
                for (int i = 0; i < RadioTorchBlockEntity.SIGNALS; i++)
                    field(i + 1, 0, 11 + 130 * (i / 8), 57 + 18 * (i % 8), 84,
                            RadioBus.CHANNEL_LENGTH, torch.mapping(i), "remap_value").setEditable(remap);
            }
        }
    }

    private void switchPage(int page) {
        if (this.page == page) return;
        this.page = page;
        invalid = false;
        rebuildWidgets();
    }
    private boolean indicator() { return readouts != null && readouts.kind() == RadioReadoutState.Kind.INDICATOR; }
    private boolean numitron() { return readouts != null && readouts.kind() == RadioReadoutState.Kind.NUMITRON; }
    private int firstReadout() { return indicator() ? page * 3 : 0; }
    private int endReadout() { return indicator() ? firstReadout() + 3 : readouts.size(); }
    private int readoutY(int i) { return indicator() ? 41 + (i % 3) * 36 : 59 + i * 54; }

    private EditBox field(int row, int column, int x, int y, int width, int limit, String text, String title) {
        var last = fields[row][column];
        var field = new EditBox(font, leftPos + x, topPos + y, width, 12, Component.translatable(KEY + title));
        field.setBordered(false);
        field.setTextColor(0xffc1ffc1);
        field.setMaxLength(limit);
        field.setValue(last == null ? text : last.getValue());
        field.setTooltip(Tooltip.create(Component.translatable(KEY + title)));
        field.setResponder(value -> invalid = false);
        return fields[row][column] = addRenderableWidget(field);
    }

    private void hit(int x, int y, int width, int height, String key, Runnable action) {
        addRenderableWidget(new FaceplateButton(leftPos + x, topPos + y, width, height,
                Component.translatable(KEY + key), action));
    }

    private String get(int row, int col) { return fields[row][col].getValue(); }

    private void save() {
        invalid = false;
        if (readouts != null) {
            // Validate the visible page before sending any of its rows. Other pages keep their drafts.
            for (int i = firstReadout(); i < endReadout(); i++) {
                if (numitron()) continue;
                try {
                    var min = RadioReadoutState.parseBound(get(i, 2));
                    var max = RadioReadoutState.parseBound(get(i, 3));
                    if (indicator() ? !get(i, 4).matches("[0-9a-fA-F]{6}") : min != null && max != null && min > max)
                        throw new NumberFormatException();
                } catch (NumberFormatException bad) { invalid = true; return; }
            }
            for (int i = firstReadout(); i < endReadout(); i++) {
                send(i, get(i, 0), get(i, 1), numitron() ? Integer.toString(digits[i]) : get(i, 2),
                        numitron() ? "" : get(i, 3), indicator() ? get(i, 4) : "", flags[i]);
            }
        } else if (controls != null) {
            boolean lever = controls.isLever();
            if (!lever) for (int i = 0; i < fields.length; i++) {
                if (!get(i, 4).matches("[0-9a-fA-F]{6}")) { invalid = true; return; }
            }
            for (int i = 0; i < fields.length; i++)
                send(i, get(i, 0), get(i, 1), get(i, 2), lever ? get(i, 3) : "", lever ? "" : get(i, 4), flags[i]);
        } else if (panel != null) {
            for (int i = 0; i < fields.length; i++) {
                try {
                    if (Long.parseLong(get(i, 2)) == Long.parseLong(get(i, 3)) || !get(i, 4).matches("[0-9a-fA-F]{6}"))
                        throw new NumberFormatException();
                } catch (NumberFormatException bad) { invalid = true; return; }
            }
            for (int i = 0; i < fields.length; i++) send(i, get(i, 0), get(i, 1), get(i, 2), get(i, 3), get(i, 4), flags[i]);
        } else if (torch.isReader()) {
            for (int i = 0; i < fields.length; i++) send(i, get(i, 0), get(i, 1), "", "", "", 0);
            send(fields.length, "", "", "", "", "", polling ? 1 : 0);
        } else {
            for (int i = 1; i < fields.length; i++) send(i, get(i, 0), "", "", "", "", 0);
            send(0, get(0, 0), "", "", "", "", (polling ? 1 : 0) | (remap ? 2 : 0));
        }
    }
    private void send(int row, String a, String b, String c, String d, String e, int flags) {
        ModPacketHandler.sendToServer(RadioInstrumentPacket.ID, new RadioInstrumentPacket(menu.containerId, row, a, b, c, d, e, flags));
    }

    @Override public void render(GuiGraphics graphics, int mx, int my, float partial) {
        renderBackground(graphics);
        super.render(graphics, mx, my, partial);
        renderTooltip(graphics, mx, my);
    }
    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (readouts != null) for (int i = firstReadout(); i < endReadout(); i++) {
            int y = readoutY(i);
            if (indicator()) g.blit(texture, leftPos + 102, topPos + y - 3, 34 + 8 * i, 150, 8, 8);
            if ((flags[i] & RadioReadoutState.ACTIVE) != 0)
                g.blit(texture, leftPos + (numitron() ? 124 : 111), topPos + y - 5, 18, 150, 16, 16);
            if ((flags[i] & RadioReadoutState.POLL) != 0)
                g.blit(texture, leftPos + (numitron() ? 159 : 128), topPos + y - 6, 0, 150, 18, 18);
            if (numitron()) {
                if ((flags[i] & RadioReadoutState.SHORTEN) != 0) g.blit(texture, leftPos + 195, topPos + y - 6, 34, 150, 18, 18);
                if ((flags[i] & RadioReadoutState.PAD) != 0) g.blit(texture, leftPos + 231, topPos + y - 6, 52, 150, 18, 18);
                for (int j = 0; j < RadioReadoutState.DIGITS; j++) {
                    int x = leftPos + 125 + 18 * j;
                    int top = topPos + y + 17;
                    boolean on = (digits[i] & (64 >> j)) != 0;
                    g.fill(x, top, x + 14, top + 12, 0xff263028);
                    g.drawCenteredString(font, Integer.toString(j + 1), x + 7, top + 2, on ? 0xffb0f5b0 : 0xff748178);
                }
            }
        } else if (panel != null) for (int i = 0; i < flags.length; i++) {
            int row = (controls != null && controls.isLever() ? 54 : 36) * i;
            if ((flags[i] & 1) != 0) g.blit(texture, leftPos + 111, topPos + 54 + row, 18, imageHeight, 16, 16);
            if ((flags[i] & 2) != 0) g.blit(texture, leftPos + 128, topPos + 53 + row, 0, imageHeight, 18, 18);
        }
        else if (torch.isReader()) {
            if (polling) g.blit(texture, leftPos + 173, topPos + 17, 0, 204, 18, 18);
        } else {
            if (remap) g.blit(texture, leftPos + 137, topPos + 17, 0, 204, 18, 18);
            if (polling) g.blit(texture, leftPos + 173, topPos + 17, 0, 222, 18, 18);
        }
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        var label = invalid ? Component.translatable(KEY + "invalid") : title;
        g.drawString(font, label, (imageWidth - font.width(label)) / 2, 6, invalid ? 0x881717 : 0x404040, false);
        if (indicator()) g.drawString(font, page == 0 ? "1–3" : "4–6", 34, 19, 0x404040, false);
        if (torch != null && !torch.isReader())
            g.drawString(font, Component.translatable(KEY + (torch.isSender() ? "input" : "output"), torch.strength()), 9, 38, 0x242c21, false);
    }

    private static final class FaceplateButton extends Button {
        FaceplateButton(int x, int y, int w, int h, Component title, Runnable action) {
            super(x, y, w, h, title, btn -> action.run(), DEFAULT_NARRATION);
            setTooltip(Tooltip.create(title));
        }
        @Override protected void renderWidget(GuiGraphics graphics, int mx, int my, float partial) {
            if (isHoveredOrFocused()) graphics.renderOutline(getX(), getY(), getWidth(), getHeight(), 0xfffff0ae);
        }
    }
}
