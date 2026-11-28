package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.network.OilProcessingControlC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.material.Fluid;

/** Original238px panel and positions; two usability controls occupy verified transparent left margin. */
public abstract class GUIOilProcessing<M extends AbstractContainerMenu> extends AbstractContainerScreen<M>{
 private final boolean vacuum;private final ResourceLocation texture;private final int powerX;private final int[] tankX;private Button recovery;
 protected GUIOilProcessing(M menu,Inventory inv,Component title,boolean vacuum){super(menu,inv,title);this.vacuum=vacuum;texture=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/processing/gui_"+(vacuum?"vacuum_distill":"hydrotreater")+".png");powerX=vacuum?26:17;tankX=vacuum?new int[]{44,80,98,116,134}:new int[]{35,53,125,143};imageWidth=176;imageHeight=238;inventoryLabelY=144;}
 public abstract FluidTank[] tanks();public abstract BlockPos machinePos();public abstract boolean paused();public abstract long energy();public abstract long capacity();public abstract Fluid selected();public abstract java.util.List<Fluid> feeds();
 public final void sendFeed(ResourceLocation id){OilProcessingControlC2SPacket.sendFeed(vacuum,machinePos(),id);}
 @Override protected void init(){super.init();addRenderableWidget(Button.builder(Component.literal("S"),b->minecraft.setScreen(new GUIScreenOilProcessingSelector(this))).bounds(leftPos,topPos+74,12,12).tooltip(Tooltip.create(Component.translatable("gui.hbm_m.oil_processing.select"))).build());recovery=addRenderableWidget(Button.builder(Component.empty(),b->OilProcessingControlC2SPacket.sendRecovery(vacuum,machinePos(),!paused())).bounds(leftPos,topPos+92,12,12).build());update();}
 private void update(){recovery.setMessage(Component.literal(paused()?">":"R"));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.oil_processing."+(paused()?"resume":"recover"))));}
 @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){g.blit(texture,leftPos,topPos,0,0,imageWidth,imageHeight);int fill=(int)Math.max(0,Math.min(52,52D*energy()/Math.max(1,capacity())));if(fill>0)g.blit(texture,leftPos+powerX,topPos+70-fill,176,52-fill,16,fill);var tanks=tanks();for(int i=0;i<tankX.length;i++)tanks[i].renderTank(g,leftPos+tankX[i],topPos+18,16,52);}
 @Override protected void renderLabels(GuiGraphics g,int mx,int my){g.drawString(font,title,(176-font.width(title))/2,5,0xffffff,false);g.drawString(font,playerInventoryTitle,8,144,0x404040,false);}
 @Override public void render(GuiGraphics g,int mx,int my,float partial){update();renderBackground(g);super.render(g,mx,my,partial);renderTooltip(g,mx,my);var tanks=tanks();for(int i=0;i<tankX.length;i++)if(isHovering(tankX[i],18,16,52,mx,my))g.renderComponentTooltip(font,java.util.List.of(tanks[i].getTankType().getFluidType().getDescription(),Component.translatable("gui.hbm_m.oil_processing.fluid",tanks[i].getFill(),tanks[i].getMaxFill(),tanks[i].getPressure())),mx,my);if(isHovering(powerX,18,16,52,mx,my))g.renderTooltip(font,Component.translatable("gui.hbm_m.oil_processing.energy",energy(),capacity()),mx,my);int retiredX=vacuum?44:53;if(isHovering(retiredX,90,16,34,mx,my))g.renderTooltip(font,font.split(Component.translatable("gui.hbm_m.oil_processing.deprecated",vacuum?2:1),180),mx,my);}
 public final boolean isVacuum(){return vacuum;}public int selectX(){return leftPos+6;}public int selectY(){return topPos+80;}public int recoveryX(){return leftPos+6;}public int recoveryY(){return topPos+98;}
 public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+176>width||topPos+238>height)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>176||slot.y+17>238)return false;return true;}
}
