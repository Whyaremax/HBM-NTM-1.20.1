package com.hbm_m.inventory.gui;

import com.hbm_m.inventory.menu.MachineChemicalFactoryMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.util.EnergyFormatter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Four recipe lanes on the original 248x216 factory panel. */
public final class GUIMachineChemicalFactory extends AbstractContainerScreen<MachineChemicalFactoryMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(RefStrings.MODID,
            "textures/gui/processing/gui_chemical_factory.png");

    public GUIMachineChemicalFactory(MachineChemicalFactoryMenu menu, Inventory inv, Component title) {
        super(menu, inv, title); imageWidth = 248; imageHeight = 216;
    }

    @Nullable private ChemicalPlantRecipe recipe(int lane) {
        if (minecraft == null || minecraft.level == null) return null;
        var id = menu.getBlockEntity().getSelectedRecipeId(lane);
        if (id == null) return null;
        return minecraft.level.getRecipeManager().byKey(id).filter(ChemicalPlantRecipe.class::isInstance)
                .map(ChemicalPlantRecipe.class::cast).orElse(null);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, 248, 116);
        graphics.blit(TEXTURE, leftPos + 18, topPos + 116, 18, 116, 230, 100);
        long maxEnergy = menu.getMaxEnergyStored();
        int charge = maxEnergy <= 0 ? 0 : (int) (68D * Math.max(0D, Math.min(1D, (double) menu.getEnergyStored() / maxEnergy)));
        if (charge > 0) graphics.blit(TEXTURE, leftPos + 224, topPos + 86 - charge, 0, 184 - charge, 16, charge);
        var be = menu.getBlockEntity();
        for (int lane = 0; lane < 4; lane++) {
            int y = 20 + lane * 22;
            var selected = recipe(lane);
            int maximum = menu.getMaxProgress(lane);
            int progress = maximum <= 0 ? 0 : (int) Math.ceil(22D * Math.max(0D,
                    Math.min(1D, (double) menu.getProgress(lane) / maximum)));
            if (progress > 0) graphics.blit(TEXTURE, leftPos + 113, topPos + 29 + lane * 22, 0, 216, progress, 6);
            if (selected != null) {
                int ledU = menu.getDidProcess(lane) ? 4 : 0;
                graphics.blit(TEXTURE, leftPos + 113, topPos + 21 + lane * 22, ledU, 222, 4, 4);
                graphics.blit(TEXTURE, leftPos + 121, topPos + 21 + lane * 22, ledU, 222, 4, 4);
            }
            ItemStack icon = selected == null ? ItemStack.EMPTY : selected.getResultItem(minecraft.level.registryAccess());
            graphics.renderItem(icon.isEmpty() ? new ItemStack(ModItems.TEMPLATE_FOLDER.get()) : icon, leftPos + 75, topPos + y);
            if (selected != null) for (int input = 0; input < selected.getItemInputs().size() && input < 3; input++) {
                var slot = menu.getSlot(5 + lane * 7 + input);
                if (slot.hasItem()) continue;
                var counted = selected.getItemInputs().get(input);
                var variants = counted.ingredient().getItems();
                if (variants.length == 0) continue;
                var ghost = variants[(int) ((minecraft.level.getGameTime() / 20) % variants.length)].copyWithCount(counted.count());
                GhostItemRenderUtil.renderTranslucent(graphics, ghost, leftPos + slot.x, topPos + slot.y, 0.5F);
                if (ghost.getCount() > 1) graphics.renderItemDecorations(font, ghost, leftPos + slot.x, topPos + slot.y);
            }
            for (int tank = 0; tank < 3; tank++) {
                be.getInputTanks()[lane * 3 + tank].renderTank(graphics, leftPos + 60 + tank * 5, topPos + y, 3, 16);
                be.getOutputTanks()[lane * 3 + tank].renderTank(graphics, leftPos + 189 + tank * 5, topPos + y, 3, 16);
            }
        }
        be.getCoolingWater().renderTank(graphics, leftPos + 224, topPos + 125, 7, 52);
        be.getSpentSteam().renderTank(graphics, leftPos + 233, topPos + 125, 7, 52);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        String name = title.getString();
        graphics.drawString(font, name, 106 - font.width(name) / 2, 6, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, 26, 122, 0x404040, false);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics); super.render(graphics, mouseX, mouseY, partial); renderTooltip(graphics, mouseX, mouseY);
        var be = menu.getBlockEntity();
        for (int lane = 0; lane < 4; lane++) {
            int y = 20 + lane * 22;
            for (int tank = 0; tank < 3; tank++) {
                be.getInputTanks()[lane * 3 + tank].renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 60 + tank * 5, topPos + y, 3, 16);
                be.getOutputTanks()[lane * 3 + tank].renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 189 + tank * 5, topPos + y, 3, 16);
            }
            if (hover(mouseX, mouseY, 74, y - 1, 18, 18)) {
                List<Component> tooltip = new ArrayList<>();
                tooltip.add(Component.translatable("gui.hbm_m.factory.lane", lane + 1));
                var selected = recipe(lane);
                if (selected == null) tooltip.add(Component.translatable("gui.recipe.setRecipe"));
                else GUIScreenRecipeSelector.appendRecipeTooltipLines(selected, tooltip);
                tooltip.add(Component.translatable("gui.hbm_m.factory.recovery"));
                graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
            }
        }
        be.getCoolingWater().renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 224, topPos + 125, 7, 52);
        be.getSpentSteam().renderTankInfo(graphics, font, mouseX, mouseY, leftPos + 233, topPos + 125, 7, 52);
        if (hover(mouseX, mouseY, 224, 18, 16, 68)) graphics.renderTooltip(font,
                Component.literal(EnergyFormatter.format(menu.getEnergyStored()) + " / " + EnergyFormatter.format(menu.getMaxEnergyStored()) + " HE"), mouseX, mouseY);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) for (int lane = 0; lane < 4; lane++) if (hover(x, y, 74, 19 + lane * 22, 18, 18)) {
            minecraft.setScreen(new GUIScreenRecipeSelector(menu.getBlockEntity().getBlockPos(),
                    menu.getBlockEntity().getSelectedRecipeId(lane), this, lane));
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    private boolean hover(double x, double y, int rx, int ry, int w, int h) {
        return x >= leftPos + rx && x < leftPos + rx + w && y >= topPos + ry && y < topPos + ry + h;
    }

    public boolean fitsViewport() {
        return leftPos >= 0 && topPos >= 0 && leftPos + imageWidth <= width && topPos + imageHeight <= height
                && menu.slots.stream().allMatch(slot -> slot.x >= 0 && slot.y >= 0 && slot.x + 16 <= imageWidth && slot.y + 16 <= imageHeight);
    }
}
