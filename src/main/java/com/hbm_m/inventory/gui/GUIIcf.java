package com.hbm_m.inventory.gui;
import com.hbm_m.blockentity.machines.icf.MachineIcfBlockEntity;
import com.hbm_m.client.gui.FusionGuiRendering;
import com.hbm_m.inventory.menu.IcfMenu;
import com.hbm_m.network.IcfRecoveryC2SPacket;
import com.hbm_m.util.EnergyFormatter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
/** Original 248×222 ICF console with electrical telemetry on the heat gauge. */
public final class GUIIcf extends AbstractContainerScreen<IcfMenu>{
    /** Authored solid header pixels x75..172; retain two-pixel inner padding. */
    public static final int TITLE_WIDTH=94;
    public static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/reactors/gui_icf.png");private Button recovery;
    public GUIIcf(IcfMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=248;imageHeight=222;inventoryLabelX=44;inventoryLabelY=129;}
    @Override protected void init(){super.init();recovery=addRenderableWidget(Button.builder(Component.empty(),button->IcfRecoveryC2SPacket.send(menu.getBlockEntity().getBlockPos(),!menu.getBlockEntity().isRecoveryPaused())).bounds(leftPos+8,topPos+94,14,14).build());updateControl();}
    private void updateControl(){boolean paused=menu.getBlockEntity().isRecoveryPaused();recovery.setMessage(Component.literal(paused?">":"R"));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.icf."+(paused?"resume":"recover"))));}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){g.blit(TEXTURE,leftPos,topPos,0,0,248,114);g.blit(TEXTURE,leftPos+36,topPos+122,36,122,176,100);int amount=menu.getMaxLaser()<=0?0:(int)Math.min(70,70D*menu.getLaser()/menu.getMaxLaser());if(amount>0)g.blit(TEXTURE,leftPos+8,topPos+88-amount,212,192-amount,16,amount);var tanks=menu.getBlockEntity().getTanks();int[] x={44,188,224};for(int i=0;i<3;i++)tanks[i].renderTank(g,leftPos+x[i],topPos+18,16,70);FusionGuiRendering.gauge(g,leftPos+196,topPos+98,(double)menu.getHeat()/menu.getBlockEntity().getMaxHeat());}
    @Override protected void renderLabels(GuiGraphics g,int mouseX,int mouseY){String label=Component.translatable("gui.hbm_m.icf.short_title").getString();g.drawString(font,label,(248-font.width(label))/2,6,0x404040,false);g.drawString(font,playerInventoryTitle,44,129,0x404040,false);}
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){updateControl();renderBackground(g);super.render(g,mouseX,mouseY,partial);renderTooltip(g,mouseX,mouseY);var tanks=menu.getBlockEntity().getTanks();int[] x={44,188,224};for(int i=0;i<3;i++)tanks[i].renderTankInfo(g,font,mouseX,mouseY,leftPos+x[i],topPos+18,16,70);if(isHovering(8,18,16,70,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.icf.laser",menu.getLaser(),menu.getMaxLaser()),mouseX,mouseY);if(isHovering(187,89,18,18,mouseX,mouseY))g.renderTooltip(font,java.util.List.of(Component.translatable("gui.hbm_m.icf.heat",menu.getHeat(),menu.getBlockEntity().getMaxHeat()),Component.translatable("gui.hbm_m.icf.heatup",menu.getHeatup()),Component.translatable("gui.hbm_m.icf.cooling",menu.getConsumption(),menu.getOutput()),
            Component.translatable("gui.hbm_m.icf.power", EnergyFormatter.format(menu.getGeneratedPower()),
                    EnergyFormatter.format(MachineIcfBlockEntity.RATED_OUTPUT)),
            Component.translatable("gui.hbm_m.icf.power_buffer", EnergyFormatter.format(menu.getStoredPower()),
                    EnergyFormatter.format(MachineIcfBlockEntity.ENERGY_CAPACITY))),java.util.Optional.empty(),mouseX,mouseY);if(isHovering(4,0,232,16,mouseX,mouseY))g.renderTooltip(font,title,mouseX,mouseY);}
    public int recoveryX(){return leftPos+15;}public int recoveryY(){return topPos+101;}public boolean fitsViewport(){if(font.width(Component.translatable("gui.hbm_m.icf.short_title"))>TITLE_WIDTH)return false;if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;return true;}
}
