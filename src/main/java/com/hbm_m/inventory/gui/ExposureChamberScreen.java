package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.ExposureChamberMenu;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.ExposureChamberProcess;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ExposureChamberScreen extends AbstractContainerScreen<ExposureChamberMenu> {
    private static final net.minecraft.resources.ResourceLocation TEXTURE =
            RefStrings.resourceLocation("textures/gui/processing/gui_exposure_chamber.png");

    public ExposureChamberScreen(ExposureChamberMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 186;
        titleLabelX = 70 - fontWidth(title) / 2;
        inventoryLabelY = 92;
    }

    private static int fontWidth(Component title) { return net.minecraft.client.Minecraft.getInstance().font.width(title); }

    @Override protected void renderBg(GuiGraphics gui, float partial, int mouseX, int mouseY) {
        gui.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int progress = menu.progress() * 42 / Math.max(1, menu.duration());
        int doses = menu.doses() * 16 / ExposureChamberProcess.DOSES;
        int power = menu.energy() * 34 / ExposureChamberProcess.CAPACITY;
        gui.blit(TEXTURE, leftPos + 36, topPos + 39, 192, 0, progress, 10);
        gui.blit(TEXTURE, leftPos + 26, topPos + 52 - doses, 192, 26 - doses, 9, doses);
        gui.blit(TEXTURE, leftPos + 152, topPos + 52 - power, 176, 34 - power, 16, power);
        if (menu.cost() > 0 && menu.energy() >= menu.cost()) gui.blit(TEXTURE, leftPos + 156, topPos + 4, 176, 34, 9, 12);
    }

    @Override public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        renderBackground(gui);
        super.render(gui, mouseX, mouseY, partial);
        if (isHovering(152, 18, 16, 34, mouseX, mouseY))
            gui.renderTooltip(font, Component.translatable("gui.hbm_m.exposure.energy", menu.energy(), ExposureChamberProcess.CAPACITY, menu.cost()), mouseX, mouseY);
        else if (isHovering(26, 36, 9, 16, mouseX, mouseY))
            gui.renderTooltip(font, Component.translatable("gui.hbm_m.exposure.doses", menu.doses(), ExposureChamberProcess.DOSES), mouseX, mouseY);
        else if (isHovering(36, 39, 42, 10, mouseX, mouseY))
            gui.renderTooltip(font, Component.translatable("gui.hbm_m.exposure." + menu.status().name().toLowerCase(Locale.ROOT)), mouseX, mouseY);
        else renderTooltip(gui, mouseX, mouseY);
    }
}
