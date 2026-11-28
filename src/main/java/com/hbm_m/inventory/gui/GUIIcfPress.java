package com.hbm_m.inventory.gui;
import com.hbm_m.inventory.menu.IcfPressMenu;
import com.hbm_m.network.IcfRecoveryC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
/** Original176×179 ICF pellet press, two16k tanks and16-muon buffer; no invented FE meter. */
public final class GUIIcfPress extends AbstractContainerScreen<IcfPressMenu>{
    public static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/processing/gui_icf_press.png");private Button recovery;
    public GUIIcfPress(IcfPressMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=176;imageHeight=179;inventoryLabelY=85;}
    @Override protected void init(){super.init();recovery=addRenderableWidget(Button.builder(Component.empty(),button->IcfRecoveryC2SPacket.send(menu.getBlockEntity().getBlockPos(),!menu.getBlockEntity().isRecoveryPaused())).bounds(leftPos+78,topPos+54,14,14).build());updateControl();}
    private void updateControl(){boolean paused=menu.getBlockEntity().isRecoveryPaused();recovery.setMessage(Component.literal(paused?">":"R"));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.icf."+(paused?"resume":"recover"))));}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){g.blit(TEXTURE,leftPos,topPos,0,0,176,179);int amount=(int)Math.min(52,52D*menu.getMuon()/16);if(amount>0)g.blit(TEXTURE,leftPos+28,topPos+70-amount,176,52-amount,4,amount);var tanks=menu.getBlockEntity().getTanks();tanks[0].renderTank(g,leftPos+44,topPos+18,16,52);tanks[1].renderTank(g,leftPos+152,topPos+18,16,52);}
    @Override protected void renderLabels(GuiGraphics g,int x,int y){String label=font.plainSubstrByWidth(title.getString(),160);g.drawString(font,label,(176-font.width(label))/2,6,0x404040,false);g.drawString(font,playerInventoryTitle,8,85,0x404040,false);}
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){updateControl();renderBackground(g);super.render(g,mouseX,mouseY,partial);renderTooltip(g,mouseX,mouseY);var tanks=menu.getBlockEntity().getTanks();tanks[0].renderTankInfo(g,font,mouseX,mouseY,leftPos+44,topPos+18,16,52);tanks[1].renderTankInfo(g,font,mouseX,mouseY,leftPos+152,topPos+18,16,52);if(isHovering(28,18,4,52,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.icf.muon",menu.getMuon(),16),mouseX,mouseY);if(isHovering(62,54,16,16,mouseX,mouseY)&&!menu.slots.get(4).hasItem())g.renderTooltip(font,Component.translatable("gui.hbm_m.icf.press.top_bottom"),mouseX,mouseY);if(isHovering(134,54,16,16,mouseX,mouseY)&&!menu.slots.get(5).hasItem())g.renderTooltip(font,Component.translatable("gui.hbm_m.icf.press.sides"),mouseX,mouseY);if(isHovering(4,0,168,16,mouseX,mouseY))g.renderTooltip(font,title,mouseX,mouseY);}
    public int recoveryX(){return leftPos+85;}public int recoveryY(){return topPos+61;}public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;return true;}
}
