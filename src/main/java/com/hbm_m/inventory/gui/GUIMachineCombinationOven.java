package com.hbm_m.inventory.gui;

import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.inventory.menu.MachineCombinationOvenMenu;
import com.hbm_m.lib.RefStrings;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class GUIMachineCombinationOven extends GuiInfoScreen<MachineCombinationOvenMenu> {

    private static final ResourceLocation TEXTURE =
            //? if fabric && < 1.21.1 {
            /*new ResourceLocation(RefStrings.MODID, "textures/gui/processing/gui_furnace_combination.png");
            *///?} else {
                        ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "textures/gui/processing/gui_furnace_combination.png");
            //?}

    // Fluessigkeitstank - rechts im Panel (Koordinaten aus dem 1.7.10-Original, GUIFurnaceCombo:
    // renderTankInfo/renderTank bei guiLeft + 118, guiTop + 18/70, 16x52).
    private static final int TANK_X = 118;
    private static final int TANK_Y = 18;
    private static final int TANK_WIDTH = 16;
    private static final int TANK_HEIGHT = 52;

    // Fortschrittsbalken - Texturregion aus dem 1.7.10-Original (u=176,v=0, max 38x5), an
    // Position (guiLeft + 45, guiTop + 37).
    private static final int PROGRESS_X = 45;
    private static final int PROGRESS_Y = 37;
    private static final int PROGRESS_MAX_WIDTH = 38;
    private static final int PROGRESS_HEIGHT = 5;
    private static final int PROGRESS_TEX_U = 176;
    private static final int PROGRESS_TEX_V = 0;

    public GUIMachineCombinationOven(MachineCombinationOvenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);

        this.imageWidth = 176;
        this.imageHeight = 186;
        this.inventoryLabelY = 94;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShaderTexture(0, TEXTURE);

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        guiGraphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);

        renderProgress(guiGraphics, x, y);
        int heatWidth=(int)Math.min(37,Math.max(0,37L*menu.getBlockEntity().getHeat()/menu.getBlockEntity().getMaxHeat()));
        if(heatWidth>0)guiGraphics.blit(TEXTURE,x+45,y+46,176,5,heatWidth,5);
        renderTank(guiGraphics, x, y);
    }

    private void renderTank(GuiGraphics guiGraphics, int x, int y) {
        MachineCombinationOvenBlockEntity be = menu.getBlockEntity();
        be.getTank().renderTank(guiGraphics, x + TANK_X, y + TANK_Y, TANK_WIDTH, TANK_HEIGHT);
    }

    private void renderProgress(GuiGraphics guiGraphics, int x, int y) {
        MachineCombinationOvenBlockEntity be = menu.getBlockEntity();
        int maxProgress = be.getMaxProgress();
        if (maxProgress <= 0) return;
        int width = be.getProgressScaled(PROGRESS_MAX_WIDTH);
        if (width <= 0) return;

        RenderSystem.setShaderTexture(0, TEXTURE);
        guiGraphics.blit(TEXTURE, x + PROGRESS_X, y + PROGRESS_Y, PROGRESS_TEX_U, PROGRESS_TEX_V, width, PROGRESS_HEIGHT);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, delta);
        renderTooltip(guiGraphics, mouseX, mouseY);
        renderCustomTooltips(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 4210752, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 4210752, false);
        if(menu.getBlockEntity().isLegacyRecoveryMode())guiGraphics.drawString(font,"!",160,6,0xCC3300,false);
    }

    public boolean fitsViewport(){
        if(leftPos<0||topPos<0||leftPos+imageWidth>width||topPos+imageHeight>height)return false;
        for(var slot:menu.slots)if(slot.x<0||slot.y<0||slot.x+16>imageWidth||slot.y+16>imageHeight)return false;
        return true;
    }

    private void renderCustomTooltips(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        MachineCombinationOvenBlockEntity be = menu.getBlockEntity();
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        if (isPointInRect(TANK_X, TANK_Y, TANK_WIDTH, TANK_HEIGHT, mouseX, mouseY)) {
            var recipe=be.getCurrentRecipe();var tank=be.getTank();
            guiGraphics.renderComponentTooltip(font,java.util.List.of(
                    Component.translatable(recipe==null||recipe.isPyrolysis()?"gui.hbm_m.combination.fluid_output":"gui.hbm_m.combination.fluid_compat"),
                    com.hbm_m.inventory.fluid.FluidType.forFluid(tank.getTankType()).getLocalizedName(),
                    Component.literal(tank.getFill()+" / "+tank.getMaxFill()+" mB")),mouseX,mouseY);
        }
        if(isPointInRect(44,36,39,7,mouseX,mouseY)){
            var recipe=be.getCurrentRecipe();
            guiGraphics.renderComponentTooltip(font,java.util.List.of(Component.translatable(
                    recipe!=null&&recipe.isPyrolysis()?"gui.hbm_m.combination.work_heat":"gui.hbm_m.combination.work_ticks",be.getProgress(),be.getMaxProgress())),mouseX,mouseY);
        }
        if(isPointInRect(44,45,39,7,mouseX,mouseY))guiGraphics.renderComponentTooltip(font,java.util.List.of(
                Component.translatable("gui.hbm_m.combination.heat",be.getHeat(),be.getMaxHeat()),
                Component.translatable("gui.hbm_m.combination.heat_source")),mouseX,mouseY);
        if(be.isLegacyRecoveryMode()&&isPointInRect(150,0,23,16,mouseX,mouseY))guiGraphics.renderComponentTooltip(font,java.util.List.of(Component.translatable("container.hbm_m.combination_oven.rebuild_hint")),mouseX,mouseY);
    }
}
