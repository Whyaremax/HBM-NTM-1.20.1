package com.hbm_m.inventory.gui;
import com.hbm_m.client.gui.FusionGuiRendering;
import com.hbm_m.inventory.menu.FusionBreederMenu;
import com.hbm_m.network.FusionBreederControlC2SPacket;
import com.hbm_m.util.EnergyFormatter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
/** Unmodified original176x200 breeder artwork and source flux gauge. */
public final class GUIFusionBreeder extends AbstractContainerScreen<FusionBreederMenu>{
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/reactors/gui_fusion_breeder.png");
    private Button recovery;
    public GUIFusionBreeder(FusionBreederMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=176;imageHeight=200;inventoryLabelX=35;inventoryLabelY=107;}
    @Override protected void init(){super.init();recovery=addRenderableWidget(Button.builder(Component.empty(),button->FusionBreederControlC2SPacket.send(menu.getBlockEntity().getBlockPos(),!menu.isRecoveryPaused())).bounds(leftPos+158,topPos+80,14,14).build());updateControl();}
    private void updateControl(){recovery.setMessage(Component.literal(menu.isRecoveryPaused()?">":"R"));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.fusion."+(menu.isRecoveryPaused()?"resume":"recover"))));}
    @Override protected void renderBg(GuiGraphics graphics,float partial,int mouseX,int mouseY){graphics.blit(TEXTURE,leftPos,topPos,0,0,imageWidth,imageHeight);double cap=menu.getCapacity(),progress=menu.getProgress();int width=cap<=0?0:(int)Math.min(42,Math.ceil(progress*42/cap));if(width>0)graphics.blit(TEXTURE,leftPos+67,topPos+48,176,0,width,10);double gauge=cap<=0?0:1-Math.exp(-menu.getNeutronEnergy()*10/cap);FusionGuiRendering.gauge(graphics,leftPos+88,topPos+32,gauge);var tanks=menu.getBlockEntity().getTanks();tanks[0].renderTank(graphics,leftPos+26,topPos+18,16,52);tanks[1].renderTank(graphics,leftPos+134,topPos+18,16,52);}
    @Override protected void renderLabels(GuiGraphics graphics,int mouseX,int mouseY){String label=font.plainSubstrByWidth(title.getString(),128);graphics.drawString(font,label,88-font.width(label)/2,6,0x404040,false);graphics.drawString(font,playerInventoryTitle,35,107,0x404040,false);}
    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partial){updateControl();renderBackground(graphics);super.render(graphics,mouseX,mouseY,partial);renderTooltip(graphics,mouseX,mouseY);var tanks=menu.getBlockEntity().getTanks();tanks[0].renderTankInfo(graphics,font,mouseX,mouseY,leftPos+26,topPos+18,16,52);tanks[1].renderTankInfo(graphics,font,mouseX,mouseY,leftPos+134,topPos+18,16,52);if(isHovering(79,23,18,18,mouseX,mouseY))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.fusion_breeder.flux",EnergyFormatter.formatTooltipNumber(menu.getNeutronEnergy())),mouseX,mouseY);if(isHovering(67,46,42,14,mouseX,mouseY))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.fusion_breeder.progress",EnergyFormatter.formatTooltipNumber(menu.getProgress()),EnergyFormatter.formatTooltipNumber(menu.getCapacity())),mouseX,mouseY);if(isHovering(24,0,128,16,mouseX,mouseY))graphics.renderTooltip(font,title,mouseX,mouseY);}
    public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height||font.width(title)>128)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;return true;}
    public int recoveryX(){return leftPos+165;}public int recoveryY(){return topPos+87;}
}
