package com.hbm_m.inventory.gui;

import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity.RBMKFunction;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlBlockEntity;
import com.hbm_m.inventory.menu.RBMKControlMenu;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.network.ModPacketHandler;
import com.hbm_m.network.RBMKControlCurvePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

/** 1.7.10 control faceplates without the legacy inventory grid. */
public class GUIRBMKControl extends GuiInfoScreen<RBMKControlMenu> {

    private static final ResourceLocation MANUAL_TEXTURE = texture("gui_rbmk_control.png");
    private static final ResourceLocation AUTO_TEXTURE = texture("gui_rbmk_control_auto.png");
    private static final String AUTO = "gui.hbm_m.rbmk_auto.";
    private static final String CONTROL = "gui.hbm_m.rbmk_control.";
    private static final int[] FIELD_ORDER = {1, 0, 3, 2}; // Original faceplate: hot above cold for each pair.
    private final RBMKControlBlockEntity rod;
    private final RBMKControlAutoBlockEntity automatic;
    private final EditBox[] settings = new EditBox[4];
    private boolean invalidCurve;
    private int requestedCurve = -1;

    public GUIRBMKControl(RBMKControlMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        rod = menu.getBlockEntity();
        automatic = rod instanceof RBMKControlAutoBlockEntity controller ? controller : null;
        imageWidth = 176;
        imageHeight = automatic == null ? 111 : 132;
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "textures/gui/reactors/" + name);
    }

    public boolean fitsViewport() {
        return imageWidth <= width && imageHeight <= height && menu.slots.isEmpty();
    }

    @Override protected void init() {
        super.init();
        if (automatic == null) {
            for (int row = 0; row < 5; row++) {
                int group = row;
                int preset = 4 - row;
                dial(118, 26 + row * 11, 30, 10, Component.translatable(CONTROL + "target", preset * 25),
                        () -> send(RBMKControlMenu.FIRST_PRESET + preset));
                dial(28, 26 + row * 11, 12, 10, Component.translatable("gui.hbm_m.rbmk.group." + group),
                        () -> send(RBMKControlMenu.FIRST_COLOR + group));
            }
            Button clear = Button.builder(Component.literal("×"), button -> send(RBMKControlMenu.CLEAR_COLOR))
                    .bounds(leftPos + 150, topPos + 91, 17, 14).build();
            clear.setTooltip(Tooltip.create(Component.translatable(CONTROL + "clear_group")));
            addRenderableWidget(clear);
            return;
        }

        int[] snapshot = {(int) automatic.levelLower, (int) automatic.levelUpper,
                (int) automatic.heatLower, (int) automatic.heatUpper};
        for (int row = 0; row < FIELD_ORDER.length; row++) {
            int id = FIELD_ORDER[row];
            String value = settings[id] == null ? Integer.toString(snapshot[id]) : settings[id].getValue();
            EditBox field = new EditBox(font, leftPos + 30, topPos + 27 + row * 11, 26, 9,
                    Component.translatable(AUTO + "field." + id));
            field.setBordered(false);
            field.setMaxLength(id < 2 ? 3 : 4);
            field.setFilter(s -> s.chars().allMatch(c -> c >= '0' && c <= '9'));
            field.setTooltip(Tooltip.create(Component.translatable(AUTO + "field." + id)));
            field.setValue(value);
            field.setResponder(s -> invalidCurve = false);
            settings[id] = addRenderableWidget(field);
        }
        for (int i = 0; i < RBMKFunction.values().length; i++) {
            int id = i;
            dial(61, 48 + 11 * i, 22, 10, curveName(RBMKFunction.values()[i]),
                    () -> { requestedCurve = id; send(RBMKControlAutoBlockEntity.FIRST_CURVE_BUTTON + id); });
        }
        dial(28, 70, 30, 10, Component.translatable(AUTO + "apply"), this::apply);
        button(8, Component.translatable(AUTO + "scram"), RBMKControlAutoBlockEntity.SCRAM);
        button(90, Component.translatable(AUTO + "resume"), RBMKControlAutoBlockEntity.RESUME);
    }

    private void button(int x, Component title, int id) {
        addRenderableWidget(Button.builder(title, btn -> send(id)).bounds(leftPos + x, topPos + 107, 78, 17).build());
    }

    private void dial(int x, int y, int w, int h, Component tip, Runnable action) {
        addRenderableWidget(new FaceplateButton(leftPos + x, topPos + y, w, h, tip, action));
    }

    private void send(int button) {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private void apply() {
        int[] values = new int[4];
        try {
            for (int i = 0; i < values.length; i++) values[i] = Integer.parseInt(settings[i].getValue());
        } catch (NumberFormatException invalid) {
            invalidCurve = true;
            return;
        }
        if (values[0] > 100 || values[1] > 100 || values[2] >= values[3]
                || values[3] > RBMKControlAutoBlockEntity.MAX_CONFIG_HEAT) {
            invalidCurve = true;
            return;
        }
        int curve = requestedCurve == -1 ? automatic.function.ordinal() : requestedCurve;
        ModPacketHandler.sendToServer(RBMKControlCurvePacket.ID,
                new RBMKControlCurvePacket(menu.containerId, curve, values[0], values[1], values[2], values[3]));
        invalidCurve = false;
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        ResourceLocation atlas = automatic == null ? MANUAL_TEXTURE : AUTO_TEXTURE;
        g.blit(atlas, leftPos, topPos, 0, 0, imageWidth, 90);
        // Extend the faceplate using the atlas' blank rail and end cap, not the player inventory.
        g.blit(atlas, leftPos, topPos + 90, imageWidth, imageHeight - 96, 0f, 92f, imageWidth, 1, 256, 256);
        g.blit(atlas, leftPos, topPos + imageHeight - 6, 0, 180, imageWidth, 6);

        int inserted = (int) (56 * (1 - Mth.clamp(rod.level, 0, 1)));
        if (inserted > 0) g.blit(atlas, leftPos + (automatic == null ? 75 : 124), topPos + 29,
                176, 56 - inserted, 8, inserted);

        if (automatic == null) {
            if (rod.color >= 0 && rod.color < 5)
                g.blit(atlas, leftPos + 28, topPos + 26 + 11 * rod.color, 184, 10 * rod.color, 12, 10);
            int preset = 4 - Mth.clamp((int) Math.round(rod.targetLevel * 4), 0, 4);
            if (Math.abs(rod.targetLevel - (4 - preset) * .25) < .001)
                g.renderOutline(leftPos + 118, topPos + 26 + 11 * preset, 30, 10, 0xff88de98);
        } else {
            g.blit(atlas, leftPos + 59, topPos + 27, 184, automatic.function.ordinal() * 19, 26, 19);
        }
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        int x = leftPos + (automatic == null ? 71 : 121);
        if (mx >= x && mx < x + 16 && my >= topPos + 29 && my < topPos + 85)
            g.renderTooltip(font, Component.translatable(CONTROL + "level", percent(rod.level)), mx, my);
        if (automatic != null && mx >= leftPos + 58 && mx < leftPos + 86 && my >= topPos + 26 && my < topPos + 46)
            g.renderTooltip(font, curveName(automatic.function), mx, my);
        renderTooltip(g, mx, my);
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        String name = font.plainSubstrByWidth(title.getString(), 160);
        g.drawString(font, name, (imageWidth - font.width(name)) / 2, 6, 0x404040, false);
        if (automatic == null) {
            String status = Component.translatable(CONTROL + "short_status", percent(rod.level), percent(rod.targetLevel)).getString();
            g.drawString(font, font.plainSubstrByWidth(status, 138), 8, 94, 0x404040, false);
        } else {
            Component mode = Component.translatable(AUTO + (automatic.isAutomaticEnabled() ? "automatic" : "manual"));
            Component status = invalidCurve ? Component.translatable(AUTO + "invalid_curve")
                    : Component.translatable(AUTO + "status", (int) automatic.heat, mode, (int) (rod.level * 100));
            g.drawString(font, font.plainSubstrByWidth(status.getString(), 160), 8, 94,
                    invalidCurve ? 0xa52424 : 0x404040, false);
        }
    }

    private static Component curveName(RBMKFunction curve) {
        return Component.translatable(AUTO + "function." + curve.name().toLowerCase(Locale.ROOT));
    }

    private static String percent(double fraction) { return String.format(Locale.ROOT, "%.1f", fraction * 100); }

    /** The baked lettering and colors remain visible; focus works with both mouse and keyboard. */
    private static final class FaceplateButton extends Button {
        FaceplateButton(int x, int y, int w, int h, Component tip, Runnable action) {
            super(x, y, w, h, tip, button -> action.run(), DEFAULT_NARRATION);
            setTooltip(Tooltip.create(tip));
        }

        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            if (isHoveredOrFocused()) g.renderOutline(getX(), getY(), getWidth(), getHeight(), 0xfffff0ae);
        }
    }
}
