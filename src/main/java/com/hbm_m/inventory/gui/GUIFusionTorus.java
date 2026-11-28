package com.hbm_m.inventory.gui;
import com.hbm_m.blockentity.machines.fusion.MachineFusionTorusBlockEntity;
import com.hbm_m.client.gui.FusionGuiRendering;
import com.hbm_m.inventory.menu.FusionTorusMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.network.FusionControlC2SPacket;
import com.hbm_m.util.EnergyFormatter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
/** Original230px panel, exactly six blank pixels removed before its untouched player inventory. */
public final class GUIFusionTorus extends AbstractContainerScreen<FusionTorusMenu>{
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/reactors/gui_fusion_torus.png");
    private Button recovery;
    public GUIFusionTorus(FusionTorusMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=230;imageHeight=238;inventoryLabelY=145;}
    @Override protected void init(){super.init();recovery=addRenderableWidget(Button.builder(Component.empty(),button->FusionControlC2SPacket.send(menu.getBlockEntity().getBlockPos(),FusionControlC2SPacket.TORUS_RECOVERY,menu.getBlockEntity().isRecoveryPaused()?0:1,null)).bounds(leftPos+206,topPos+115,14,14).build());updateControl();}
    private void updateControl(){recovery.setMessage(Component.literal(menu.getBlockEntity().isRecoveryPaused()?">":"R"));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.fusion."+(menu.getBlockEntity().isRecoveryPaused()?"resume":"recover"))));}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
        g.blit(TEXTURE,leftPos,topPos,0,0,230,140);g.blit(TEXTURE,leftPos,topPos+140,0,146,230,98);
        int energy=menu.getMaxEnergyStored()<=0?0:(int)Math.min(62,62D*menu.getEnergyStored()/menu.getMaxEnergyStored());if(energy>0)g.blit(TEXTURE,leftPos+8,topPos+80-energy,230,62-energy,16,energy);
        int progress=(int)Math.min(70,Math.ceil(menu.getProgress()*70)),bonus=(int)Math.min(70,Math.ceil(menu.getBonus()*70));if(progress>0)g.blit(TEXTURE,leftPos+98,topPos+81,0,244,progress,6);if(bonus>0)g.blit(TEXTURE,leftPos+98,topPos+91,0,250,bonus,6);
        var be=menu.getBlockEntity();var recipe=be.getCurrentRecipe();var process=be.getProcessTanks();int[] x={44,62,80,152};for(int i=0;i<4;i++)process[i].renderTank(g,leftPos+x[i],topPos+18,16,52);for(int i=0;i<2;i++)be.getCoolantTanks()[i].renderTank(g,leftPos+188+i*18,topPos+46,16,52);
        var icon=recipe==null?new ItemStack(ModItems.TEMPLATE_FOLDER.get()):FusionGuiRendering.icon(recipe);g.renderItem(icon,leftPos+44,topPos+81);
        if(recipe!=null&&menu.getEnergyStored()>=(menu.isActive()?recipe.magnetPower():MachineFusionTorusBlockEntity.STARTUP_ENERGY))g.blit(TEXTURE,leftPos+160,topPos+115,246,14,8,8);if(be.getTemperature()<=123)g.blit(TEXTURE,leftPos+170,topPos+115,246,14,8,8);if(menu.isActive())g.blit(TEXTURE,leftPos+180,topPos+115,246,14,8,8);
        if(menu.isActive()||recipe!=null){int u=menu.isActive()?249:246;g.blit(TEXTURE,leftPos+87,topPos+76,u,0,3,6);if(menu.isActive()||menu.getEnergyStored()>0)g.blit(TEXTURE,leftPos+92,topPos+76,u,0,3,6);}
        FusionGuiRendering.gauge(g,leftPos+52,topPos+124,recipe==null?0:Math.min(1.5,(double)be.getKlystronEnergy()/recipe.ignitionEnergy())/1.5);FusionGuiRendering.gauge(g,leftPos+88,topPos+124,recipe==null?0:(double)be.getPlasmaEnergy()/recipe.thermalOutput());FusionGuiRendering.gauge(g,leftPos+124,topPos+124,menu.getFuelConsumption());
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y){String label=font.plainSubstrByWidth(title.getString(),138);g.drawString(font,label,106-font.width(label)/2,6,0x404040,false);g.drawString(font,playerInventoryTitle,35,145,0x404040,false);String temperature=(int)Math.ceil(menu.getBlockEntity().getTemperature())+" K";g.drawString(font,temperature,220-font.width(temperature),22,menu.getBlockEntity().getTemperature()>123?0xff5555:0x55ffff,false);g.drawString(font,"/123 K",190,32,0x55ffff,false);}
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){updateControl();renderBackground(g);super.render(g,mouseX,mouseY,partial);renderTooltip(g,mouseX,mouseY);var be=menu.getBlockEntity();int[] x={44,62,80,152};for(int i=0;i<4;i++)be.getProcessTanks()[i].renderTankInfo(g,font,mouseX,mouseY,leftPos+x[i],topPos+18,16,52);for(int i=0;i<2;i++)be.getCoolantTanks()[i].renderTankInfo(g,font,mouseX,mouseY,leftPos+188+i*18,topPos+46,16,52);
        if(isHovering(8,18,16,62,mouseX,mouseY))g.renderTooltip(font,java.util.List.of(Component.translatable("gui.hbm_m.fusion.energy",menu.getEnergyStored(),menu.getMaxEnergyStored()),
                Component.translatable("gui.hbm_m.fusion.startup",EnergyFormatter.format(MachineFusionTorusBlockEntity.STARTUP_ENERGY))),java.util.Optional.empty(),mouseX,mouseY);if(isHovering(37,0,138,16,mouseX,mouseY))g.renderTooltip(font,title,mouseX,mouseY);
        if(isHovering(43,80,18,18,mouseX,mouseY)){if(be.getCurrentRecipe()!=null)g.renderTooltip(font,FusionGuiRendering.tooltip(be.getCurrentRecipe()),java.util.Optional.empty(),mouseX,mouseY);else g.renderTooltip(font,Component.translatable("gui.recipe.setRecipe"),mouseX,mouseY);}
        if(isHovering(43,115,18,18,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.fusion.received",be.getKlystronEnergy()),mouseX,mouseY);if(isHovering(79,115,18,18,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.fusion.thermal",be.getPlasmaEnergy()),mouseX,mouseY);if(isHovering(115,115,18,18,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.fusion.fraction",(int)Math.round(menu.getFuelConsumption()*100)),mouseX,mouseY);
    }
    @Override public boolean mouseClicked(double x,double y,int button){if(button==0&&isHovering(43,80,18,18,x,y)){minecraft.setScreen(new GUIFusionRecipeSelector(this));return true;}return super.mouseClicked(x,y,button);}
    public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height||font.width(title)>138)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;return true;}
    public int selectorX(){return leftPos+52;}public int selectorY(){return topPos+89;}public int recoveryX(){return leftPos+213;}public int recoveryY(){return topPos+122;}
}
