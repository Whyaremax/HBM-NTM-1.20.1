package com.hbm_m.inventory.gui;
import com.hbm_m.inventory.menu.MachineMixerMenu;
import com.hbm_m.inventory.menu.MixerLayout;
import com.hbm_m.network.MachineMixerRecoveryC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
/** Source machine functions drawn against the retained modernized176×204 artwork's measured frames. */
public final class GUIMachineMixer extends AbstractContainerScreen<MachineMixerMenu>{
 public static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/processing/gui_mixer.png");
 private Button recovery;
 public GUIMachineMixer(MachineMixerMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=MixerLayout.WIDTH;imageHeight=MixerLayout.HEIGHT;inventoryLabelY=110;}
 @Override protected void init(){super.init();var r=MixerLayout.RECOVERY;recovery=addRenderableWidget(Button.builder(Component.empty(),button->MachineMixerRecoveryC2SPacket.send(menu.getBlockEntity().getBlockPos(),!menu.getBlockEntity().isRecoveryPaused())).bounds(leftPos+r.x(),topPos+r.y(),r.width(),r.height()).build());updateControl();}
 private void updateControl(){boolean paused=menu.getBlockEntity().isRecoveryPaused();recovery.setMessage(Component.literal(paused?">":"R"));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.icf."+(paused?"resume":"recover"))));}
 @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
  g.blit(TEXTURE,leftPos,topPos,0,0,imageWidth,imageHeight);
  var power=MixerLayout.POWER;int filled=menu.getMaxEnergyLong()<=0?0:(int)Math.min(power.height(),power.height()*(double)menu.getEnergyLong()/menu.getMaxEnergyLong());
  if(filled>0)g.blit(TEXTURE,leftPos+power.x(),topPos+power.y()+power.height()-filled,176,52-filled,power.width(),filled);
  var p=MixerLayout.PROGRESS;int progress=menu.getScaledProgress(p.width());if(progress>0)g.blit(TEXTURE,leftPos+p.x(),topPos+p.y(),192,0,progress,p.height());
  var tanks=menu.getBlockEntity().getTanks();for(int i=0;i<3;i++){var r=MixerLayout.TANKS.get(i);tanks[i].renderTank(g,leftPos+r.x(),topPos+r.y(),r.width(),r.height());}
 }
 @Override protected void renderLabels(GuiGraphics g,int x,int y){String label=font.plainSubstrByWidth(title.getString(),MixerLayout.HEADER_WIDTH);g.drawString(font,label,MixerLayout.HEADER_CENTER-font.width(label)/2,6,0x404040,false);g.drawString(font,playerInventoryTitle,8,110,0x404040,false);}
 private boolean over(MixerLayout.Rect r,int x,int y){return isHovering(r.x(),r.y(),r.width(),r.height(),x,y);}
 @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){
  updateControl();renderBackground(g);super.render(g,mouseX,mouseY,partial);renderTooltip(g,mouseX,mouseY);
  var tanks=menu.getBlockEntity().getTanks();for(int i=0;i<3;i++){var r=MixerLayout.TANKS.get(i);tanks[i].renderTankInfo(g,font,mouseX,mouseY,leftPos+r.x(),topPos+r.y(),r.width(),r.height());}
  if(over(MixerLayout.POWER,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.fusion.energy",menu.getEnergyLong(),menu.getMaxEnergyLong()),mouseX,mouseY);
  if(isHovering(137,23,16,34,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.solderer.reserved"),mouseX,mouseY);
  if(over(MixerLayout.AUTOMATIC,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.mixer.automatic"),mouseX,mouseY);
  if(over(MixerLayout.PROGRESS,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.solderer.progress",menu.getProgress(),menu.getMaxProgress()),mouseX,mouseY);
  if(isHovering(16,0,144,16,mouseX,mouseY))g.renderTooltip(font,title,mouseX,mouseY);
 }
 public int recoveryX(){return leftPos+MixerLayout.RECOVERY.x()+7;}public int recoveryY(){return topPos+MixerLayout.RECOVERY.y()+7;}
 public boolean fitsViewport(){if(!MixerLayout.contained()||leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;for(int i=0;i<5;i++){var r=MixerLayout.SLOTS.get(i);var slot=menu.slots.get(i);if(slot.x!=r.x()||slot.y!=r.y())return false;}for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;return true;}
}
