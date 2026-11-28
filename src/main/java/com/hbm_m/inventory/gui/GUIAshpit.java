package com.hbm_m.inventory.gui;
import com.hbm_m.inventory.menu.AshpitLayout;
import com.hbm_m.inventory.menu.AshpitMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
/** Original176×168 ash drawer artwork, five take-only outputs and truthful stored residue tooltips. */
public final class GUIAshpit extends AbstractContainerScreen<AshpitMenu>{
 public static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/machine/gui_ashpit.png");
 public GUIAshpit(AshpitMenu menu,Inventory inv,Component title){super(menu,inv,title);imageWidth=AshpitLayout.WIDTH;imageHeight=AshpitLayout.HEIGHT;inventoryLabelY=AshpitLayout.INVENTORY_LABEL_Y;}
 @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){g.blit(TEXTURE,leftPos,topPos,0,0,imageWidth,imageHeight);}
 @Override protected void renderLabels(GuiGraphics g,int x,int y){String label=font.plainSubstrByWidth(title.getString(),128);g.drawString(font,label,(imageWidth-font.width(label))/2,6,0x404040,false);g.drawString(font,playerInventoryTitle,8,inventoryLabelY,0x404040,false);g.drawString(font,"i",26,48,0x404040,false);}
 @Override public void render(GuiGraphics g,int mx,int my,float partial){renderBackground(g);super.render(g,mx,my,partial);renderTooltip(g,mx,my);if(isHovering(23,46,130,10,mx,my))g.renderTooltip(font,java.util.List.of(Component.translatable("gui.hbm_m.ashpit.capture"),Component.translatable("gui.hbm_m.ashpit.fly",menu.getFlyRemainder(),com.hbm_m.blockentity.machines.MachineAshpitBlockEntity.FLY_THRESHOLD),Component.translatable("gui.hbm_m.ashpit.soot",menu.getSootRemainder(),com.hbm_m.blockentity.machines.MachineAshpitBlockEntity.SOOT_THRESHOLD)),java.util.Optional.empty(),mx,my);if(isHovering(20,0,136,16,mx,my))g.renderTooltip(font,title,mx,my);}
 public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;for(int i=0;i<5;i++){var s=menu.slots.get(i);if(s.x!=AshpitLayout.outputX(i)||s.y!=AshpitLayout.OUTPUT_Y)return false;}for(var s:menu.slots)if(s.x<1||s.y<1||s.x+17>imageWidth||s.y+17>imageHeight)return false;return true;}
}
