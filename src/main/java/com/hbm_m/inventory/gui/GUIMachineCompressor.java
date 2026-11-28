package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.MachineCompressorMenu;
import com.hbm_m.network.CompressorControlC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Original176x204 panel, five actual source pressure switches and pressure-aware fluid labels. */
public final class GUIMachineCompressor extends AbstractContainerScreen<MachineCompressorMenu> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/processing/gui_compressor.png");
    private Button recovery;
    public GUIMachineCompressor(MachineCompressorMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=176;imageHeight=204;inventoryLabelY=110;}
    @Override protected void init(){super.init();recovery=addRenderableWidget(Button.builder(Component.empty(),button->CompressorControlC2SPacket.send(menu.getBlockEntity().getBlockPos(),CompressorControlC2SPacket.RECOVERY,menu.getBlockEntity().isRecoveryPaused()?0:1)).bounds(leftPos+8,topPos+92,160,14).build());updateControl();}
    private void updateControl(){recovery.setMessage(Component.translatable("gui.hbm_m.compressor."+(menu.getBlockEntity().isRecoveryPaused()?"resume":"recover")));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.compressor.recovery_info")));}
    @Override protected void renderBg(GuiGraphics graphics,float partial,int mouseX,int mouseY){
        graphics.blit(TEXTURE,leftPos,topPos,0,0,imageWidth,imageHeight);var be=menu.getBlockEntity();
        if(menu.getEnergyStored()>=be.getConsumption())graphics.blit(TEXTURE,leftPos+156,topPos+4,176,52,9,12);
        graphics.blit(TEXTURE,leftPos+43+be.getTanks()[0].getPressure()*11,topPos+46,193,18,8,14);
        int progress=menu.getMaxProgress()>0?(int)Math.min(55,(long)menu.getProgress()*55/menu.getMaxProgress()):0;
        if(progress>0)graphics.blit(TEXTURE,leftPos+42,topPos+26,192,0,progress,17);
        int energy=menu.getMaxEnergyStored()>0?(int)Math.min(52,menu.getEnergyStored()*52/menu.getMaxEnergyStored()):0;
        if(energy>0)graphics.blit(TEXTURE,leftPos+152,topPos+70-energy,176,52-energy,16,energy);
        be.getTanks()[0].renderTank(graphics,leftPos+17,topPos+18,16,52);be.getTanks()[1].renderTank(graphics,leftPos+107,topPos+18,16,52);
    }
    @Override protected void renderLabels(GuiGraphics graphics,int mouseX,int mouseY){var name=Component.translatable("gui.hbm_m.compressor.short_title");graphics.drawString(font,name,70-font.width(name)/2,6,0xc7c1a3,false);var pressure=Component.translatable("gui.hbm_m.compressor.actual_stage",menu.getBlockEntity().getTanks()[0].getPressure(),menu.getBlockEntity().getTanks()[1].getPressure());graphics.drawString(font,pressure,70-font.width(pressure)/2,61,0xc7c1a3,false);graphics.drawString(font,playerInventoryTitle,8,110,0x404040,false);}
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button==0)for(int pressure=0;pressure<=4;pressure++)if(x>=leftPos+43+pressure*11&&x<leftPos+51+pressure*11&&y>=topPos+46&&y<topPos+60){CompressorControlC2SPacket.send(menu.getBlockEntity().getBlockPos(),CompressorControlC2SPacket.PRESSURE,pressure);net.minecraft.client.Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1));return true;}
        return super.mouseClicked(x,y,button);
    }
    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partial){
        updateControl();renderBackground(graphics);super.render(graphics,mouseX,mouseY,partial);renderTooltip(graphics,mouseX,mouseY);var be=menu.getBlockEntity();
        for(int i=0;i<2;i++)if(isHovering(i==0?17:107,18,16,52,mouseX,mouseY)){var tank=be.getTanks()[i];graphics.renderTooltip(font,java.util.List.of(com.hbm_m.inventory.fluid.FluidType.forFluid(tank.getTankType()).getLocalizedName(),Component.translatable("gui.hbm_m.compressor.pressure",tank.getPressure()),Component.literal(tank.getFill()+" / "+tank.getMaxFill()+" mB")),java.util.Optional.empty(),mouseX,mouseY);}
        for(int pressure=0;pressure<=4;pressure++)if(isHovering(43+pressure*11,46,8,14,mouseX,mouseY))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.compressor.stage",pressure,pressure+1),mouseX,mouseY);
        if(isHovering(152,18,16,52,mouseX,mouseY))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.compressor.energy",menu.getEnergyStored(),menu.getMaxEnergyStored(),be.getConsumption()),mouseX,mouseY);
        if(isHovering(42,26,55,17,mouseX,mouseY))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.compressor.progress",menu.getProgress(),menu.getMaxProgress()),mouseX,mouseY);
        if(isHovering(5,0,130,16,mouseX,mouseY))graphics.renderTooltip(font,title,mouseX,mouseY);
    }
    public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height||font.width(Component.translatable("gui.hbm_m.compressor.short_title"))>124)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;return recovery.getY()+recovery.getHeight()<=topPos+imageHeight;}
    public int pressureButtonX(int pressure){return leftPos+46+pressure*11;}
    public int pressureButtonY(){return topPos+52;}
    public int recoveryButtonX(){return leftPos+20;}
    public int recoveryButtonY(){return topPos+98;}
}
