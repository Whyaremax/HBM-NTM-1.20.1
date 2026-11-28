package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.MachineCatalyticReformerMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.network.CatalyticReformerControlC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Byte-identical original176x238 GUI and all47 source slot positions; safe controls occupy only the blank inventory gap. */
public final class GUIMachineCatalyticReformer extends AbstractContainerScreen<MachineCatalyticReformerMenu>{
    public static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/processing/gui_catalytic_reformer.png");
    public static final int[] TANK_X={35,107,125,143};private Button recovery;
    public GUIMachineCatalyticReformer(MachineCatalyticReformerMenu menu,Inventory inv,Component title){super(menu,inv,title);imageWidth=176;imageHeight=238;inventoryLabelY=144;}
    @Override protected void init(){super.init();addRenderableWidget(Button.builder(Component.literal("S"),b->minecraft.setScreen(new GUIScreenCatalyticReformerFluidSelector(this))).bounds(leftPos+62,topPos+128,14,11).tooltip(Tooltip.create(Component.translatable("gui.hbm_m.catalytic_reformer.select"))).build());recovery=addRenderableWidget(Button.builder(Component.empty(),b->CatalyticReformerControlC2SPacket.sendRecovery(menu.getBlockEntity().getBlockPos(),!menu.getBlockEntity().isRecoveryPaused())).bounds(leftPos+82,topPos+128,14,11).build());update();}
    private void update(){boolean paused=menu.getBlockEntity().isRecoveryPaused();recovery.setMessage(Component.literal(paused?">":"R"));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.catalytic_reformer."+(paused?"resume":"recover"))));}
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){g.blit(TEXTURE,leftPos,topPos,0,0,imageWidth,imageHeight);int energy=menu.getMaxEnergyLong()<=0?0:(int)Math.max(0,Math.min(52,52D*menu.getEnergyLong()/menu.getMaxEnergyLong()));if(energy>0)g.blit(TEXTURE,leftPos+17,topPos+70-energy,176,52-energy,16,energy);var tanks=menu.getBlockEntity().getAllTanks();for(int i=0;i<4;i++)tanks[i].renderTank(g,leftPos+TANK_X[i],topPos+18,16,52);}
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){var text=Component.translatable("gui.hbm_m.catalytic_reformer.short_title");g.drawString(font,text,(imageWidth-font.width(text))/2,5,0xffffff,false);g.drawString(font,playerInventoryTitle,8,144,0x404040,false);}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){update();renderBackground(g);super.render(g,mx,my,partial);renderTooltip(g,mx,my);var tanks=menu.getBlockEntity().getAllTanks();for(int i=0;i<4;i++)tanks[i].renderTankInfo(g,font,mx,my,leftPos+TANK_X[i],topPos+18,16,52);if(isHovering(17,18,16,52,mx,my))g.renderTooltip(font,Component.translatable("gui.hbm_m.catalytic_reformer.energy",menu.getEnergyLong(),menu.getMaxEnergyLong()),mx,my);if(isHovering(34,0,108,14,mx,my))g.renderTooltip(font,title,mx,my);if(isHovering(71,36,16,16,mx,my)&&!menu.slots.get(10).hasItem())g.renderTooltip(font,new net.minecraft.world.item.ItemStack(ModItems.CATALYTIC_CONVERTER.get()),mx,my);}
    public int selectX(){return leftPos+69;}public int controlY(){return topPos+133;}public int recoveryX(){return leftPos+89;}
    public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;for(int x:TANK_X)if(x<1||x+17>imageWidth)return false;return true;}
}
