package com.hbm_m.inventory.gui;

import com.hbm_m.block.machines.crates.CrateType;
import com.hbm_m.blockentity.crates.TungstenCrateBlockEntity;
import com.hbm_m.inventory.menu.TungstenCrateMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GUITungstenCrate extends GUICrateBase<TungstenCrateMenu> {
    private static final int GAUGE_X = 130, GAUGE_Y = 6, GAUGE_WIDTH = 38, GAUGE_HEIGHT = 8;

    public GUITungstenCrate(TungstenCrateMenu menu, Inventory inventory, Component component) {
        super(menu, inventory, component, CrateType.TUNGSTEN);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        int x = leftPos + GAUGE_X, y = topPos + GAUGE_Y;
        int width = (int) ((long) menu.getBeamExposure() * (GAUGE_WIDTH - 2) / TungstenCrateBlockEntity.YHARONITE_EXPOSURE);
        graphics.fill(x, y, x + GAUGE_WIDTH, y + GAUGE_HEIGHT, 0xff221a25);
        if (width > 0) graphics.fill(x + 1, y + 1, x + 1 + width, y + GAUGE_HEIGHT - 1, 0xffbc60d9);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (isHovering(GAUGE_X, GAUGE_Y, GAUGE_WIDTH, GAUGE_HEIGHT, mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, java.util.List.of(
                    Component.translatable("gui.hbm_m.tungsten_crate.beam_progress", menu.getBeamExposure(),
                            TungstenCrateBlockEntity.YHARONITE_EXPOSURE),
                    Component.translatable("tooltip.hbm_m.tungsten_crate.transmutation")
            ), mouseX, mouseY);
        }
    }
}
