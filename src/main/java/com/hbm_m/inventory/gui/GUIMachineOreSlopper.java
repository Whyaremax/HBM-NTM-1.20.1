package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.MachineOreSlopperMenu;
import com.hbm_m.network.SlopperRecoveryC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Original176x204 artwork, originalslot positions, paired water/slop gauges and truthful energy. */
public final class GUIMachineOreSlopper extends AbstractContainerScreen<MachineOreSlopperMenu> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/processing/gui_ore_slopper.png");
    private Button recovery;
    public GUIMachineOreSlopper(MachineOreSlopperMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=176;imageHeight=204;inventoryLabelY=110;}
    @Override protected void init(){super.init();recovery=addRenderableWidget(Button.builder(Component.empty(),button->SlopperRecoveryC2SPacket.send(menu.getBlockEntity().getBlockPos(),!menu.getBlockEntity().isRecoveryPaused())).bounds(leftPos+8,topPos+92,160,14).build());updateControl();}
    private void updateControl(){recovery.setMessage(Component.translatable("gui.hbm_m.slopper."+(menu.getBlockEntity().isRecoveryPaused()?"resume":"recover")));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.slopper.recovery_info")));}
    @Override protected void renderBg(GuiGraphics graphics,float partial,int mouseX,int mouseY){
        graphics.blit(TEXTURE,leftPos,topPos,0,0,imageWidth,imageHeight);
        int progress=menu.getMaxProgress()>0?(int)Math.min(35,(long)menu.getProgress()*35/menu.getMaxProgress()):0;
        if(progress>0)graphics.blit(TEXTURE,leftPos+62,topPos+52-progress,176,34-progress,34,progress);
        int energy=menu.getMaxEnergyStored()>0?(int)Math.min(52,menu.getEnergyStored()*52/menu.getMaxEnergyStored()):0;
        if(energy>0)graphics.blit(TEXTURE,leftPos+8,topPos+70-energy,176,86-energy,16,energy);
        if(menu.getEnergyStored()>=menu.getBlockEntity().getConsumption())graphics.blit(TEXTURE,leftPos+12,topPos+4,202,34,9,12);
        var tanks=menu.getBlockEntity().getTanks();tanks[0].renderTank(graphics,leftPos+26,topPos+18,16,52);tanks[1].renderTank(graphics,leftPos+116,topPos+18,16,52);
    }
    @Override protected void renderLabels(GuiGraphics graphics,int mouseX,int mouseY){var name=Component.translatable("gui.hbm_m.slopper.short_title");graphics.drawString(font,name,79-font.width(name)/2,6,0x404040,false);graphics.drawString(font,playerInventoryTitle,8,110,0x404040,false);}
    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partial){
        updateControl();renderBackground(graphics);super.render(graphics,mouseX,mouseY,partial);renderTooltip(graphics,mouseX,mouseY);
        var tanks=menu.getBlockEntity().getTanks();tanks[0].renderTankInfo(graphics,font,mouseX,mouseY,leftPos+26,topPos+18,16,52);tanks[1].renderTankInfo(graphics,font,mouseX,mouseY,leftPos+116,topPos+18,16,52);
        if(isHovering(8,18,16,52,mouseX,mouseY))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.slopper.energy",menu.getEnergyStored(),menu.getMaxEnergyStored(),menu.getBlockEntity().getConsumption()),mouseX,mouseY);
        if(isHovering(62,18,34,34,mouseX,mouseY))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.slopper.progress",menu.getProgress(),menu.getMaxProgress()),mouseX,mouseY);
        if(isHovering(56,0,46,16,mouseX,mouseY))graphics.renderTooltip(font,title,mouseX,mouseY);
        if(isHovering(12,4,9,12,mouseX,mouseY))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.slopper.blades_warning"),mouseX,mouseY);
    }
    public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;return recovery.getX()>=leftPos&&recovery.getY()>=topPos&&recovery.getX()+recovery.getWidth()<=leftPos+imageWidth&&recovery.getY()+recovery.getHeight()<=topPos+imageHeight;}
    public int recoveryButtonX(){return leftPos+16;}
    public int recoveryButtonY(){return topPos+98;}
    public boolean titleFitsPanel(){var name=Component.translatable("gui.hbm_m.slopper.short_title");return !name.getString().startsWith("gui.")&&font.width(name)<=44;}
}
