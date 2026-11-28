package com.hbm_m.inventory.gui;
import com.hbm_m.inventory.menu.MachineCokerMenu;
import com.hbm_m.network.CokerControlC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
/** Unchanged source176x204 panel, thermal work(notFE), and exactly38slots. */
public final class GUIMachineCoker extends AbstractContainerScreen<MachineCokerMenu>{
    public static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/processing/gui_coker.png");private Button recovery;
    public GUIMachineCoker(MachineCokerMenu m,Inventory inv,Component title){super(m,inv,title);imageWidth=176;imageHeight=204;inventoryLabelY=110;}
    @Override protected void init(){super.init();addRenderableWidget(Button.builder(Component.literal("S"),b->minecraft.setScreen(new GUIScreenCokerFluidSelector(this))).bounds(leftPos+68,topPos+76,14,14).tooltip(Tooltip.create(Component.translatable("gui.hbm_m.coker.select"))).build());recovery=addRenderableWidget(Button.builder(Component.empty(),b->CokerControlC2SPacket.sendRecovery(menu.getBlockEntity().getBlockPos(),!menu.getBlockEntity().isRecoveryPaused())).bounds(leftPos+88,topPos+76,14,14).build());update();}
    private void update(){boolean paused=menu.getBlockEntity().isRecoveryPaused();recovery.setMessage(Component.literal(paused?">":"R"));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.coker."+(paused?"resume":"recover"))));}
    @Override protected void renderBg(GuiGraphics g,float p,int mx,int my){g.blit(TEXTURE,leftPos,topPos,0,0,imageWidth,imageHeight);int work=menu.getMaxProgress()<=0?0:(int)Math.max(0,Math.min(53,53L*menu.getProgress()/menu.getMaxProgress()));if(work>0)g.blit(TEXTURE,leftPos+61,topPos+46,176,0,work,5);int heat=(int)Math.max(0,Math.min(52,52L*menu.getHeat()/Math.max(1,menu.getBlockEntity().getMaxHeat())));if(heat>0)g.blit(TEXTURE,leftPos+61,topPos+55,176,5,heat,5);var t=menu.getBlockEntity().getAllTanks();t[0].renderTank(g,leftPos+35,topPos+18,16,52);t[1].renderTank(g,leftPos+125,topPos+18,16,52);}
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){g.drawString(font,title,(imageWidth-font.width(title))/2,6,0xc7c1a3,false);g.drawString(font,playerInventoryTitle,8,110,0x404040,false);}
    @Override public void render(GuiGraphics g,int x,int y,float p){update();renderBackground(g);super.render(g,x,y,p);renderTooltip(g,x,y);var t=menu.getBlockEntity().getAllTanks();t[0].renderTankInfo(g,font,x,y,leftPos+35,topPos+18,16,52);t[1].renderTankInfo(g,font,x,y,leftPos+125,topPos+18,16,52);if(isHovering(60,45,54,7,x,y))g.renderTooltip(font,Component.translatable("gui.hbm_m.coker.work",menu.getProgress(),menu.getMaxProgress()),x,y);if(isHovering(60,54,54,7,x,y))g.renderTooltip(font,Component.translatable("gui.hbm_m.coker.heat",menu.getHeat(),menu.getBlockEntity().getMaxHeat()),x,y);}
    public int selectX(){return leftPos+75;}public int recoveryX(){return leftPos+95;}public int controlY(){return topPos+83;}public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;for(var s:menu.slots)if(s.x<1||s.y<1||s.x+17>imageWidth||s.y+17>imageHeight)return false;return true;}
}
