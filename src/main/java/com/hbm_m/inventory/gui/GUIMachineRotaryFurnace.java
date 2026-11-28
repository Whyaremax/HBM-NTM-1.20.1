package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.MachineRotaryFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Original fuel-fired furnace artwork and gauges. Molten metal is not an item output. */
public final class GUIMachineRotaryFurnace extends AbstractContainerScreen<MachineRotaryFurnaceMenu> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/processing/gui_rotary_furnace.png");
    public GUIMachineRotaryFurnace(MachineRotaryFurnaceMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=176;imageHeight=186;inventoryLabelY=92;}
    @Override protected void renderBg(GuiGraphics graphics,float partial,int mouseX,int mouseY){
        graphics.blit(TEXTURE,leftPos,topPos,0,0,imageWidth,imageHeight);
        int progress=(menu.getProgress()*33+9999)/10000;if(progress>0)graphics.blit(TEXTURE,leftPos+63,topPos+30,176,0,progress,10);
        int burn=menu.getMaxBurnTime()>0?(int)((long)menu.getBurnTime()*14/menu.getMaxBurnTime()):0;burn=Math.min(14,Math.max(0,burn));
        if(burn>0)graphics.blit(TEXTURE,leftPos+26,topPos+69-burn,176,24-burn,14,burn);
        var tanks=menu.getBlockEntity().getAllTanks();tanks[0].renderTank(graphics,leftPos+8,topPos+36,52,16);tanks[1].renderTank(graphics,leftPos+134,topPos+18,16,52);tanks[2].renderTank(graphics,leftPos+152,topPos+18,16,52);
        var material=menu.getOutputMaterial();int fill=(int)Math.min(52,(long)menu.getOutputAmount()*52/144000);
        if(material!=null&&fill>0)graphics.fill(leftPos+98,topPos+70-fill,leftPos+114,topPos+70,0xff000000|material.color);
    }
    @Override protected void renderLabels(GuiGraphics graphics,int mouseX,int mouseY){String text=font.plainSubstrByWidth(title.getString(),114);graphics.drawString(font,text,(122-font.width(text))/2,6,0x404040,false);graphics.drawString(font,playerInventoryTitle,8,92,0x404040,false);}
    @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partial){renderBackground(graphics);super.render(graphics,mouseX,mouseY,partial);renderTooltip(graphics,mouseX,mouseY);
        var tanks=menu.getBlockEntity().getAllTanks();tanks[0].renderTankInfo(graphics,font,mouseX,mouseY,leftPos+8,topPos+36,52,16);tanks[1].renderTankInfo(graphics,font,mouseX,mouseY,leftPos+134,topPos+18,16,52);tanks[2].renderTankInfo(graphics,font,mouseX,mouseY,leftPos+152,topPos+18,16,52);
        if(isHovering(98,18,16,52,mouseX,mouseY)){var mat=menu.getOutputMaterial();var icon=mat==null?net.minecraft.world.item.ItemStack.EMPTY:com.hbm_m.recipe.MoldCastingRecipes.getMaterialIcon(mat);graphics.renderTooltip(font,Component.translatable("gui.hbm_m.rotary.molten",mat==null?Component.translatable("gui.hbm_m.rotary.empty"):icon.isEmpty()?Component.literal(mat.name):icon.getHoverName(),menu.getOutputAmount(),144000),mouseX,mouseY);}
        if(isHovering(25,54,15,16,mouseX,mouseY))graphics.renderTooltip(font,Component.translatable("gui.hbm_m.rotary.fuel",menu.getBurnTime(),menu.getMaxBurnTime()),mouseX,mouseY);
        if(isHovering(0,0,122,16,mouseX,mouseY))graphics.renderTooltip(font,title,mouseX,mouseY);
    }
    public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;return true;}
}
