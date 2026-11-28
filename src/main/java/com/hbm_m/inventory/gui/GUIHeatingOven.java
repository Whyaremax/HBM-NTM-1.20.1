package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.HeatingOvenMenu;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Original GUIFirebox, shared by the Firebox and Heating Oven without swapped heat/burn bars. */
public class GUIHeatingOven extends GuiInfoScreen<HeatingOvenMenu> {
    public static final ResourceLocation FIREBOX = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/machine/gui_firebox.png");
    public static final ResourceLocation OVEN = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/machine/gui_heating_oven.png");
    public GUIHeatingOven(HeatingOvenMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); imageWidth = 176; imageHeight = 168; }
    public ResourceLocation getTexture() { return menu.blockEntity.isHeatingOven() ? OVEN : FIREBOX; }
    public int getGuiLeft() { return leftPos; }
    public int getGuiTop() { return topPos; }
    public boolean fitsViewport() { return leftPos >= 0 && topPos >= 0 && leftPos + imageWidth <= width && topPos + imageHeight <= height; }
    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        var texture = getTexture(); graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int heat = menu.getHeatScaled(69), burn = menu.getBurnTimeScaled(70);
        if (heat > 0) graphics.blit(texture, leftPos + 81, topPos + 28, 176, 0, heat, 5);
        if (burn > 0) graphics.blit(texture, leftPos + 81, topPos + 37, 176, 5, burn, 5);
        if (menu.isOn()) graphics.blit(texture, leftPos + 25, topPos + 26, 176, 10, 18, 18);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, menu.blockEntity.isHeatingOven() ? 0xffffff : 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, 8, imageHeight - 96 + 2, 0x404040, false);
    }
    @Override protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        drawCustomInfoStat(graphics, mouseX, mouseY, 80, 27, 71, 7, mouseX, mouseY,
                Component.translatable("gui.hbm_m.solid_heater.heat", String.format(Locale.US, "%,d", menu.getHeatStored()), String.format(Locale.US, "%,d", menu.getMaxHeat())));
        drawCustomInfoStat(graphics, mouseX, mouseY, 80, 36, 71, 7, mouseX, mouseY,
                Component.translatable("gui.hbm_m.solid_heater.burn", menu.getBurnHeat(), menu.getBurnTime() / 20));
        for (int slot = 0; slot < 2; slot++) if (menu.getCarried().isEmpty() && !menu.slots.get(slot).hasItem()
                && isHovering(menu.slots.get(slot).x, menu.slots.get(slot).y, 16, 16, mouseX, mouseY)) {
            graphics.renderComponentTooltip(font, List.of(Component.translatable("gui.hbm_m.solid_heater.fuels"),
                    Component.translatable("gui.hbm_m.solid_heater.coal_bonus"), Component.translatable("gui.hbm_m.solid_heater.special_bonus")), mouseX, mouseY);
        }
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics); super.render(graphics, mouseX, mouseY, partial); renderTooltip(graphics, mouseX, mouseY);
    }
}
