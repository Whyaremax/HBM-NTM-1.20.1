package com.hbm_m.inventory.gui;
import com.hbm_m.inventory.menu.WatzMenu;
import com.hbm_m.network.WatzLockC2SPacket;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
/** Original176×229 canvas, logarithmic heat tint, flux readout and pellet IO-lock control. */
public final class GUIWatz extends AbstractContainerScreen<WatzMenu> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/reactors/gui_watz.png");
    public GUIWatz(WatzMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=176;imageHeight=229;}
    @Override protected void renderBg(GuiGraphics graphics,float partial,int x,int y){
        float color=(float)Math.max(0,Math.min(1,1-Math.log(Math.max(0,menu.getHeat())/100000D+1)*.4));
        graphics.setColor(1,color,color,1);graphics.blit(TEXTURE,leftPos,topPos,0,0,131,122);graphics.setColor(1,1,1,1);
        graphics.blit(TEXTURE,leftPos+131,topPos,131,0,36,122);graphics.blit(TEXTURE,leftPos,topPos+130,0,130,176,99);
        graphics.blit(TEXTURE,leftPos+126,topPos+31,176,31,9,60);graphics.blit(TEXTURE,leftPos+105,topPos+96,185,26,30,26);graphics.blit(TEXTURE,leftPos+9,topPos+96,184,0,26,26);
        if(menu.isOn())graphics.blit(TEXTURE,leftPos+147,topPos+8,176,0,8,8);if(menu.isLocked())graphics.blit(TEXTURE,leftPos+142,topPos+70,210,0,18,18);
        // The original instrument has a five-pixel-radius needle, not a new energy bar.
        double angle=Math.toRadians(225-(1-color)*270);int dx=(int)Math.round(Math.cos(angle)*5),dy=(int)Math.round(Math.sin(angle)*5);
        graphics.fill(leftPos+22,topPos+109,leftPos+23,topPos+110,0xff7f0000);graphics.fill(leftPos+22+Math.min(0,dx),topPos+109+Math.min(0,dy),leftPos+23+Math.max(0,dx),topPos+110+Math.max(0,dy),0xff7f0000);
        var tanks=menu.getBlockEntity().getSharedTanks();for(int i=0;i<3;i++)tanks[i].renderTank(graphics,leftPos+143+i*6,topPos+69,4,43);
    }
    @Override protected void renderLabels(GuiGraphics graphics,int x,int y){
        graphics.drawString(font,playerInventoryTitle,8,136,0x404040,false);String flux=String.format(Locale.US,"%,.1f",menu.getFlux());if(font.width(flux)*.8>56)flux=String.format(Locale.US,"%.2e",menu.getFlux());
        graphics.pose().pushPose();graphics.pose().scale(.8F,.8F,1);graphics.drawString(font,flux,(int)(161*1.25-font.width(flux)),(int)(107*1.25),0x00ff00,false);graphics.pose().popPose();
    }
    @Override public void render(GuiGraphics graphics,int x,int y,float partial){renderBackground(graphics);super.render(graphics,x,y,partial);renderTooltip(graphics,x,y);
        if(inside(x,y,13,100,18,18))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.watz.heat",menu.getHeat()),x,y);
        if(inside(x,y,142,70,18,18))graphics.renderTooltip(font,Component.translatable(menu.isLocked()?"gui.hbm_m.watz.unlock":"gui.hbm_m.watz.lock"),x,y);
        if(inside(x,y,103,96,59,25))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.watz.flux",String.format(Locale.US,"%,.3f",menu.getFlux())),x,y);
        if(inside(x,y,146,7,10,10))graphics.renderTooltip(font,Component.translatable(menu.isOn()?"gui.hbm_m.watz.pump_on":"gui.hbm_m.watz.pump_off"),x,y);
        var tanks=menu.getBlockEntity().getSharedTanks();for(int i=0;i<3;i++)tanks[i].renderTankInfo(graphics,font,x,y,leftPos+142+i*6,topPos+23,6,45);
    }
    @Override public boolean mouseClicked(double x,double y,int button){if(button==0&&inside(x,y,142,70,18,18)){WatzLockC2SPacket.send(menu.getBlockEntity().getBlockPos(),!menu.isLocked());minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1));return true;}return super.mouseClicked(x,y,button);}
    private boolean inside(double x,double y,int px,int py,int width,int height){return x>=leftPos+px&&x<leftPos+px+width&&y>=topPos+py&&y<topPos+py+height;}
    public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;return true;}
    public int lockButtonX(){return leftPos+150;}public int lockButtonY(){return topPos+78;}
}
