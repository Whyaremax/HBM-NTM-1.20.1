package com.hbm_m.inventory.gui;

import com.hbm_m.api.fluids.FluidLocalization;
import com.hbm_m.inventory.menu.MachinePurexMenu;
import com.hbm_m.inventory.menu.PurexLayout;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.PurexRecipe;
import com.hbm_m.util.EnergyFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Original PUREX controls, three input gauges, six output slots and recipe selector. */
public final class GUIMachinePurex extends AbstractContainerScreen<MachinePurexMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/gui/processing/gui_purex.png");
    public GUIMachinePurex(MachinePurexMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title); imageWidth = PurexLayout.WIDTH; imageHeight = PurexLayout.HEIGHT;
    }
    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, 145);
        // Only the blank spacer is removed; preserve unscaled original inventory sprites.
        graphics.fill(leftPos, topPos + 145, leftPos + imageWidth, topPos + imageHeight, 0xffc6c6c6);
        graphics.fill(leftPos, topPos + 145, leftPos + 2, topPos + imageHeight - 2, 0xffffffff);
        graphics.fill(leftPos + imageWidth - 2, topPos + 145, leftPos + imageWidth, topPos + imageHeight, 0xff555555);
        graphics.fill(leftPos + 2, topPos + imageHeight - 2, leftPos + imageWidth - 2, topPos + imageHeight, 0xff555555);
        for (int index = PurexLayout.MACHINE_SLOTS; index < menu.slots.size(); index++) {
            var slot = menu.slots.get(index); graphics.blit(TEXTURE, leftPos + slot.x - 1, topPos + slot.y - 1, 7, 173, 18, 18);
        }
        // The legacy gear art is a slot background; give upgrades the same visible bevel as other slots.
        graphics.blit(TEXTURE, leftPos + 151, topPos + 107, 7, 173, 18, 18);
        graphics.blit(TEXTURE, leftPos + 151, topPos + 125, 7, 173, 18, 18);
        long capacity = menu.getMaxEnergyStored();
        int power = capacity <= 0 ? 0 : (int) (61 * Math.max(0D, Math.min(1D, (double) menu.getEnergyStored() / capacity)));
        if (power > 0) graphics.blit(TEXTURE, leftPos + 152, topPos + 79 - power, 176, 61 - power, 16, power);
        int progress = menu.getProgressScaled(70);
        if (progress > 0) graphics.blit(TEXTURE, leftPos + 62, topPos + 126, 176, 61, progress, 16);
        var recipe = menu.getBlockEntity().getCurrentRecipe();
        if (menu.getDidProcess()) {
            graphics.blit(TEXTURE, leftPos + 51, topPos + 121, 195, 0, 3, 6);
            graphics.blit(TEXTURE, leftPos + 56, topPos + 121, 195, 0, 3, 6);
        } else if (recipe != null) {
            graphics.blit(TEXTURE, leftPos + 51, topPos + 121, 192, 0, 3, 6);
            if (menu.getEnergyStored() >= recipe.getPowerConsumption()) graphics.blit(TEXTURE, leftPos + 56, topPos + 121, 192, 0, 3, 6);
        }
        var icon = recipe == null || minecraft == null || minecraft.level == null ? new ItemStack(ModItems.TEMPLATE_FOLDER.get())
                : recipe.getResultItem(minecraft.level.registryAccess());
        graphics.renderItem(icon, leftPos + 8, topPos + 126);
        if (recipe != null) for (int index = 0; index < recipe.getItemInputs().size(); index++) {
            var slot = menu.slots.get(4 + index); var input = recipe.getItemInputs().get(index);
            if (slot.hasItem()) continue;
            var variants = input.ingredient().getItems();
            if (variants.length == 0) continue;
            int cycle = (int) ((System.currentTimeMillis() / 1000) % variants.length);
            var ghost = variants[cycle].copyWithCount(input.count());
            GhostItemRenderUtil.renderTranslucent(graphics, ghost, leftPos + slot.x, topPos + slot.y, .5f);
            if (ghost.getCount() > 1) graphics.renderItemDecorations(font, ghost, leftPos + slot.x, topPos + slot.y);
        }
        var be = menu.getBlockEntity();
        for (int index = 0; index < 3; index++) be.getInputTanks()[index].renderTank(graphics, leftPos + 8 + index * 18, topPos + 18, 16, 52);
        be.getOutputTanks()[0].renderTank(graphics, leftPos + 116, topPos + 36, 16, 52);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int x, int y) {
        graphics.drawString(font, title, 70 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, 8, PurexLayout.INVENTORY_LABEL_Y, 0x404040, false);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics); super.render(graphics, mouseX, mouseY, partial); renderTooltip(graphics, mouseX, mouseY);
        var be = menu.getBlockEntity();
        for (int index = 0; index < 3; index++) be.getInputTanks()[index].renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 8 + index * 18, topPos + 18, 16, 52);
        be.getOutputTanks()[0].renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 116, topPos + 36, 16, 52);
        if (isHovering(152, 18, 16, 61, mouseX, mouseY)) graphics.renderTooltip(font,
                Component.literal(EnergyFormatter.format(menu.getEnergyStored()) + " / " + EnergyFormatter.format(menu.getMaxEnergyStored()) + " HE"), mouseX, mouseY);
        if (isHovering(7, 125, 18, 18, mouseX, mouseY)) {
            var recipe = be.getCurrentRecipe();
            if (recipe != null) graphics.renderTooltip(font, recipeTooltip(recipe), Optional.empty(), mouseX, mouseY);
            else graphics.renderTooltip(font, Component.translatable(be.isRecoveryPaused() ? "gui.hbm_m.purex.paused" : "gui.recipe.setRecipe"), mouseX, mouseY);
        }
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && isHovering(7, 125, 18, 18, x, y) && minecraft != null) {
            minecraft.setScreen(new GUIScreenPurexRecipeSelector(this)); return true;
        }
        return super.mouseClicked(x, y, button);
    }
    public boolean fitsViewport() {
        if (leftPos < 0 || topPos < 0 || leftPos + imageWidth > width || topPos + imageHeight > height) return false;
        for (var slot : menu.slots) if (slot.x < 1 || slot.y < 1 || slot.x + 17 > imageWidth || slot.y + 17 > imageHeight) return false;
        return true;
    }
    public static List<Component> recipeTooltip(PurexRecipe recipe) {
        var lines = new ArrayList<Component>(); var client = Minecraft.getInstance();
        lines.add(recipe.getResultItem(client.level.registryAccess()).getHoverName().copy().withStyle(ChatFormatting.YELLOW));
        lines.add(Component.translatable("gui.recipe.duration").append(": " + String.format(java.util.Locale.ROOT, "%.1fs", recipe.getDuration() / 20D)));
        lines.add(Component.translatable("gui.recipe.consumption").append(": " + recipe.getPowerConsumption() + " HE/t"));
        lines.add(Component.translatable("gui.recipe.input").withStyle(ChatFormatting.BOLD));
        for (var input : recipe.getItemInputs()) {
            var variants = input.ingredient().getItems();
            lines.add(Component.literal("  " + input.count() + "x ").append(variants.length == 0
                    ? Component.translatable("gui.hbm_m.purex.empty_ingredient") : variants[0].getHoverName()));
        }
        for (var input : recipe.getFluidInputs()) lines.add(Component.literal("  " + input.amount() + " mB ").append(FluidLocalization.nameFromFluidId(input.fluidId())));
        lines.add(Component.translatable("gui.recipe.output").withStyle(ChatFormatting.BOLD));
        for (var output : recipe.getItemOutputs()) lines.add(Component.literal("  " + output.getCount() + "x ").append(output.getHoverName()));
        for (var output : recipe.getFluidOutputs()) lines.add(Component.literal("  " + output.getAmount() + " mB ").append(dev.architectury.hooks.fluid.FluidStackHooks.getName(output)));
        return lines;
    }
}
