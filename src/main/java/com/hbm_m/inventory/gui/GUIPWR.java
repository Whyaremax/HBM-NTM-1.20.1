package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.PWRMenu;
import com.hbm_m.lib.RefStrings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Original PWR panel with real control, latch, safe-unload and assembly actions. */
public final class GUIPWR extends GuiInfoScreen<PWRMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "textures/gui/reactors/gui_pwr.png");
    private EditBox target;
    public GUIPWR(PWRMenu menu, Inventory inv, Component title) { super(menu, inv, title); imageWidth = 176; imageHeight = 188; }
    @Override protected void init() {
        super.init();
        target = new EditBox(font, leftPos + 54, topPos + 61, 34, 14, Component.translatable("gui.hbm_m.pwr.insertion"));
        target.setMaxLength(3); target.setFilter(s -> s.matches("[0-9]{0,3}"));
        target.setValue(Integer.toString((int) menu.reactor.rodTarget)); addRenderableWidget(target);
        addRenderableWidget(Button.builder(Component.translatable("gui.hbm_m.pwr.apply"), b -> {
            try { int value = Integer.parseInt(target.getValue()); if (value >= 0 && value <= 100) send(10 + value); }
            catch (NumberFormatException ignored) { /* An empty field is not a control request. */ }
        }).bounds(leftPos + 90, topPos + 61, 34, 14).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.hbm_m.pwr.drain"), b -> send(4))
                .bounds(leftPos + 126, topPos + 61, 46, 14).build());
        for (int action = 0; action < 4; action++) { int button = action;
            addRenderableWidget(Button.builder(Component.translatable("gui.hbm_m.pwr.control." + action), b -> send(button))
                    .bounds(leftPos + 4 + action * 43, topPos + 80, 41, 14).build());
        }
    }
    private void send(int action) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action); }
    public boolean fitsViewport() { return leftPos >= 0 && topPos >= 0 && leftPos + imageWidth <= width && topPos + imageHeight <= height; }
    @Override protected void renderBg(GuiGraphics g, float partial, int x, int y) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        var be = menu.reactor;
        be.getTanks()[0].renderTank(g, leftPos + 8, topPos + 5, 16, 52);
        be.getTanks()[1].renderTank(g, leftPos + 26, topPos + 5, 16, 52);
        if (be.getLoadedFuel() != null && be.amountLoaded > 0) {
            var display = com.hbm_m.item.industrial.PWRFuels.stack(be.getLoadedFuel(), com.hbm_m.item.industrial.PWRFuelItem.State.FRESH, 1);
            g.renderItem(display, leftPos + 89, topPos + 5);
        }
        int progress = be.processTime <= 0 ? 0 : (int) (33 * Math.max(0, Math.min(1, be.progress / be.processTime)));
        if (progress > 0) g.blit(TEXTURE, leftPos + 54, topPos + 33, 176, 0, progress, 14);
        int rods = (int) (52 * Math.max(0, Math.min(1, be.rodLevel / 100)));
        if (rods > 0) g.blit(TEXTURE, leftPos + 53, topPos + 54, 176, 40, rods, 2);
        gauge(g, 116, be.coreHeat, be.coreHeatCapacity); gauge(g, 152, be.hullHeat, 10_000_000L);
    }
    private void gauge(GuiGraphics g, int x, long value, long maximum) {
        int fill = maximum <= 0 ? 0 : (int) Math.round(16 * Math.max(0, Math.min(1, (double) value / maximum)));
        g.fill(leftPos + x, topPos + 32, leftPos + x + 16, topPos + 48, 0xff292929);
        g.fill(leftPos + x, topPos + 48 - fill, leftPos + x + 16, topPos + 48, 0xffdc4b22);
    }
    @Override protected void renderLabels(GuiGraphics g, int x, int y) {
        var be = menu.reactor;
        g.drawString(font, be.scramLatched ? "SCRAM" : be.assembled ? "PWR" : "!", 116, 7, be.scramLatched ? 0xaa0000 : 0x225522, false);
        String loaded = be.amountLoaded + "/" + be.rodCount;
        g.pose().pushPose(); g.pose().translate(97, 19, 200); g.pose().scale(.5F, .5F, 1);
        g.drawString(font, loaded, -font.width(loaded) / 2, 0, 0xffff00, true); g.pose().popPose();
        g.drawString(font, Component.translatable("gui.hbm_m.pwr.flux", (long) be.flux), 51, 21, 0x334433, false);
        g.drawString(font, playerInventoryTitle, 8, 96, 0x333333, false);
    }
    @Override public void render(GuiGraphics g, int x, int y, float partial) {
        renderBackground(g); super.render(g, x, y, partial); renderTooltip(g, x, y);
        var be = menu.reactor;
        for (int i = 0; i < 2; i++) be.getTanks()[i].renderTankInfo(g, font, x, y, leftPos + 8 + i * 18, topPos + 5, 16, 52);
        if (x >= leftPos + 116 && x < leftPos + 169 && y >= topPos + 31 && y < topPos + 49)
            g.renderTooltip(font, Component.translatable("gui.hbm_m.pwr.heat", be.coreHeat, be.coreHeatCapacity, be.hullHeat), x, y);
        if (!be.assembled && x >= leftPos + 4 && x < leftPos + 45 && y >= topPos + 81 && y < topPos + 97)
            g.renderTooltip(font, Component.literal(be.getAssemblyError()), x, y);
        if (x >= leftPos + 126 && x < leftPos + 172 && y >= topPos + 61 && y < topPos + 75)
            g.renderTooltip(font, Component.translatable("gui.hbm_m.pwr.drain_info", be.isMaintenanceDrainEnabled()), x, y);
        if (x >= leftPos + 53 && x < leftPos + 89 && y >= topPos + 61 && y < topPos + 75)
            g.renderTooltip(font, Component.translatable("gui.hbm_m.pwr.insertion_info"), x, y);
        if (be.getPendingHotCount() > 0 && x >= leftPos + 88 && x < leftPos + 107 && y >= topPos + 31 && y < topPos + 50) {
            var output = menu.slots.get(1).getItem();
            var tooltip = output.isEmpty() ? new java.util.ArrayList<Component>() : new java.util.ArrayList<>(output.getTooltipLines(minecraft.player, net.minecraft.world.item.TooltipFlag.Default.NORMAL));
            tooltip.add(Component.translatable("gui.hbm_m.pwr.pending_spent", be.getPendingHotCount()));
            g.renderComponentTooltip(font, tooltip, x, y);
        }
    }
}
