package com.hbm_m.inventory.gui;

import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.inventory.menu.HeatExMenu;
import com.hbm_m.network.HeatExControlPacket;
import com.hbm_m.network.ModPacketHandler;
import com.hbm_m.util.EnergyFormatter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Original compact heat-exchanger controls and tank panel. */
public final class GUIHeatEx extends AbstractContainerScreen<HeatExMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/machine/gui_heatex.png");
    private EditBox amount, delay;
    private boolean initialized, syncing, amountEdited, delayEdited;
    public GUIHeatEx(HeatExMenu menu, Inventory inv, Component title) { super(menu, inv, title); imageWidth = 176; imageHeight = 204; }
    @Override protected void init() {
        String previousAmount=amount==null?null:amount.getValue(),previousDelay=delay==null?null:delay.getValue();
        super.init(); initialized = false;
        amount = new EditBox(font, leftPos + 73, topPos + 31, 30, 10, Component.translatable("gui.hbm_m.heatex.amount"));
        delay = new EditBox(font, leftPos + 73, topPos + 49, 30, 10, Component.translatable("gui.hbm_m.heatex.delay"));
        for (EditBox box : new EditBox[]{amount, delay}) { box.setBordered(false); box.setTextColor(0x00ff00); box.setMaxLength(5); box.setFilter(value -> value.matches("[0-9]*")); addRenderableWidget(box); }
        amount.setResponder(value -> apply(HeatExMenu.AMOUNT_SETTING, value));
        delay.setResponder(value -> apply(HeatExMenu.DELAY_SETTING, value));
        // A resize may rebuild widgets while a settings acknowledgement is in
        // flight. Keep genuine edits; populating a field never sends a packet.
        syncing=true;
        try{if(amountEdited&&previousAmount!=null)amount.setValue(previousAmount);if(delayEdited&&previousDelay!=null)delay.setValue(previousDelay);}finally{syncing=false;}
    }
    @Override protected void containerTick() {
        super.containerTick();
        if (!initialized && menu.getAmountToCool() > 0 && menu.getTickDelay() > 0) {
            syncing=true;
            try{if(!amountEdited)amount.setValue(Integer.toString(menu.getAmountToCool()));if(!delayEdited)delay.setValue(Integer.toString(menu.getTickDelay()));}finally{syncing=false;}
            initialized = true;
        }
    }
    private void apply(int key, String text) {
        if(syncing)return;
        if(key==HeatExMenu.AMOUNT_SETTING)amountEdited=true;else if(key==HeatExMenu.DELAY_SETTING)delayEdited=true;
        // Settings packets modify exactly one server-side field. Waiting for
        // initial container-data synchronization is unnecessary and used to
        // silently discard legitimate early input on a slow client/server.
        if(Boolean.getBoolean("hbm_m.clientSmoke"))com.hbm_m.main.MainRegistry.LOGGER.info("HBM_HEATEX_EDIT key={} text={} initialSync={} amountData={} delayData={}",key,text,initialized,menu.getAmountToCool(),menu.getTickDelay());
        if (text.isEmpty() || minecraft == null || minecraft.gameMode == null) return;
        try {
            int value = Integer.parseInt(text), maximum = key == HeatExMenu.AMOUNT_SETTING ? HeatExBlockEntity.MAX_CYCLES : HeatExBlockEntity.MAX_DELAY;
            if (value >= 1 && value <= maximum) ModPacketHandler.sendToServer(HeatExControlPacket.ID,
                    new HeatExControlPacket(menu.getBlockEntity().getBlockPos(), key, value));
        } catch (NumberFormatException ignored) { }
    }
    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        var tanks = menu.getBlockEntity().getTanks();
        tanks[0].renderTank(graphics, leftPos + 44, topPos + 36, 16, 52); tanks[1].renderTank(graphics, leftPos + 116, topPos + 36, 16, 52);
        graphics.drawCenteredString(font, Component.literal(EnergyFormatter.format(menu.getHeatStored()) + " TU"), leftPos + 88, topPos + 18, 0x404040);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, 8, 110, 0x404040, false);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics); super.render(graphics, mouseX, mouseY, partial); renderTooltip(graphics, mouseX, mouseY);
        var tanks = menu.getBlockEntity().getTanks();
        tanks[0].renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 44, topPos + 36, 16, 52);
        tanks[1].renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 116, topPos + 36, 16, 52);
        if (isHovering(70, 26, 36, 18, mouseX, mouseY)) graphics.renderTooltip(font, Component.translatable("gui.hbm_m.heatex.amount"), mouseX, mouseY);
        if (isHovering(70, 44, 36, 18, mouseX, mouseY)) graphics.renderTooltip(font, Component.translatable("gui.hbm_m.heatex.delay"), mouseX, mouseY);
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key != 256 && (amount.isFocused() || delay.isFocused()) && minecraft.options.keyInventory.matches(key, scan)) return true;
        return super.keyPressed(key, scan, modifiers);
    }
    public boolean fitsViewport() { return leftPos >= 0 && topPos >= 0 && leftPos + imageWidth <= width && topPos + imageHeight <= height; }
    public EditBox getAmountField(){return amount;}public EditBox getDelayField(){return delay;}public boolean areControlsInitialized(){return initialized;}
}
