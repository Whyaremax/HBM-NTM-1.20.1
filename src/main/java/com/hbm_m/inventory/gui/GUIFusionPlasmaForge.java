package com.hbm_m.inventory.gui;
import com.hbm_m.client.gui.FusionGuiRendering;
import com.hbm_m.client.gui.PlasmaForgeGuiRendering;
import com.hbm_m.inventory.menu.FusionPlasmaForgeMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.network.FusionPlasmaForgeControlC2SPacket;
import com.hbm_m.recipe.PlasmaForgeRecipes;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
/** Unchanged original176×244 PNG; four transparent pixels plus two unused inventory/hotbar-gap pixels are omitted. */
public final class GUIFusionPlasmaForge extends AbstractContainerScreen<FusionPlasmaForgeMenu>{
    public static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/reactors/gui_fusion_plasmaforge.png");
    private Button recovery;
    public GUIFusionPlasmaForge(FusionPlasmaForgeMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageWidth=176;imageHeight=238;inventoryLabelY=146;}
    @Override protected void init(){super.init();recovery=addRenderableWidget(Button.builder(Component.empty(),button->FusionPlasmaForgeControlC2SPacket.recovery(menu.getBlockEntity().getBlockPos(),!menu.getBlockEntity().isRecoveryPaused())).bounds(leftPos+128,topPos+116,14,14).build());updateControl();}
    private void updateControl(){recovery.setMessage(Component.literal(menu.getBlockEntity().isRecoveryPaused()?">":"R"));recovery.setTooltip(Tooltip.create(Component.translatable("gui.hbm_m.fusion."+(menu.getBlockEntity().isRecoveryPaused()?"resume":"recover"))));}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
        g.blit(TEXTURE,leftPos,topPos,0,0,176,140);g.blit(TEXTURE,leftPos,topPos+140,0,144,176,71);g.blit(TEXTURE,leftPos,topPos+211,0,217,176,27);
        int energy=menu.getMaxEnergyStored()<=0?0:(int)Math.min(62,62D*menu.getEnergyStored()/menu.getMaxEnergyStored());if(energy>0)g.blit(TEXTURE,leftPos+152,topPos+80-energy,176,62-energy,16,energy);
        int progress=(int)Math.min(70,Math.ceil(menu.getProgress()*70));if(progress>0)g.blit(TEXTURE,leftPos+62,topPos+81,176,62,progress,16);
        var be=menu.getBlockEntity();var recipe=be.getCurrentRecipe();be.getInputTank().renderTank(g,leftPos+80,topPos+18,16,52);
        g.renderItem(recipe==null?new ItemStack(ModItems.TEMPLATE_FOLDER.get()):recipe.getOutput(),leftPos+8,topPos+81);
        if(menu.isActive()||recipe!=null){g.blit(TEXTURE,leftPos+51,topPos+76,menu.isActive()?195:192,0,3,6);if(menu.isActive()||menu.getEnergyStored()>=recipe.getPowerConsumption())g.blit(TEXTURE,leftPos+56,topPos+76,menu.isActive()?195:192,0,3,6);}
        FusionGuiRendering.gauge(g,leftPos+34,topPos+124,recipe==null?0:Math.min(1.5,(double)menu.getPlasma()/recipe.getIgnitionPlasma())/1.5);
        FusionGuiRendering.gauge(g,leftPos+70,topPos+124,menu.getMaxBooster()<=0?0:(double)menu.getBooster()/menu.getMaxBooster());
        if(recipe!=null)for(int i=0;i<recipe.getItemInputs().size()&&i<12;i++){var slot=menu.slots.get(3+i);if(slot.hasItem())continue;var candidates=PlasmaForgeGuiRendering.bound(recipe.getItemInputs().get(i).ingredient());if(candidates.isEmpty())continue;var icon=candidates.get((int)((be.getLevel().getGameTime()/20)%candidates.size())).copy();icon.setCount(recipe.getItemInputs().get(i).count());g.renderItem(icon,leftPos+slot.x,topPos+slot.y);g.fill(leftPos+slot.x,topPos+slot.y,leftPos+slot.x+16,topPos+slot.y+16,0x88737373);}
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y){String label=font.plainSubstrByWidth(title.getString(),132);g.drawString(font,label,70-font.width(label)/2,6,0x404040,false);g.drawString(font,playerInventoryTitle,8,146,0x404040,false);}
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partial){updateControl();renderBackground(g);super.render(g,mouseX,mouseY,partial);renderTooltip(g,mouseX,mouseY);var be=menu.getBlockEntity();be.getInputTank().renderTankInfo(g,font,mouseX,mouseY,leftPos+80,topPos+18,16,52);
        if(isHovering(152,18,16,62,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.fusion.energy",menu.getEnergyStored(),menu.getMaxEnergyStored()),mouseX,mouseY);
        if(isHovering(4,0,132,16,mouseX,mouseY))g.renderTooltip(font,title,mouseX,mouseY);
        if(isHovering(7,80,18,18,mouseX,mouseY)){if(be.getCurrentRecipe()!=null)g.renderTooltip(font,PlasmaForgeGuiRendering.tooltip(be.getCurrentRecipe()),java.util.Optional.empty(),mouseX,mouseY);else g.renderTooltip(font,Component.translatable("gui.recipe.setRecipe"),mouseX,mouseY);}
        if(isHovering(25,115,18,18,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.plasma_forge.received",menu.getPlasma(),be.getCurrentRecipe()==null?0:be.getCurrentRecipe().getIgnitionPlasma()),mouseX,mouseY);
        if(isHovering(61,115,18,18,mouseX,mouseY))g.renderTooltip(font,Component.translatable("gui.hbm_m.plasma_forge.booster",menu.getBooster(),menu.getMaxBooster()),mouseX,mouseY);
        if(isHovering(98,116,16,16,mouseX,mouseY)&&!menu.slots.get(2).hasItem()){var lines=new java.util.ArrayList<Component>();lines.add(Component.translatable("gui.hbm_m.plasma_forge.booster_hint"));for(var booster:PlasmaForgeRecipes.boosters()){var items=PlasmaForgeGuiRendering.bound(booster.ingredient());if(!items.isEmpty())lines.add(Component.literal("• ").append(items.get(0).getHoverName()).append(Component.literal(" ("+booster.ticks()+")")));}g.renderTooltip(font,lines,java.util.Optional.empty(),mouseX,mouseY);}
    }
    @Override public boolean mouseClicked(double x,double y,int button){if(button==0&&isHovering(7,80,18,18,x,y)){minecraft.setScreen(new GUIPlasmaForgeRecipeSelector(this));return true;}return super.mouseClicked(x,y,button);}
    public boolean fitsViewport(){if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;for(var slot:menu.slots)if(slot.x<1||slot.y<1||slot.x+17>imageWidth||slot.y+17>imageHeight)return false;return true;}
    public int selectorX(){return leftPos+16;}public int selectorY(){return topPos+89;}public int recoveryX(){return leftPos+135;}public int recoveryY(){return topPos+123;}
}
