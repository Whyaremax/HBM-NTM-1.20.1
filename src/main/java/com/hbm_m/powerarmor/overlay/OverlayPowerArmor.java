package com.hbm_m.powerarmor.overlay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
//? if forge {
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
//?}
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.hbm_m.powerarmor.ModPowerArmorItem;
import com.hbm_m.powerarmor.HEVArmor;
import com.hbm_m.powerarmor.SteamSuitArmor;
import com.hbm_m.powerarmor.FluidFueledArmor;
import com.mojang.blaze3d.systems.RenderSystem;
// рендер полосок энергии брони
public class OverlayPowerArmor {
    private static final EquipmentSlot[] FUEL_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    public static int smokeSteamFrames;
    public static int smokeDieselFrames;
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");

    public static void render(GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
    
        if (player == null || mc.options.hideGui) {
            return;
        }
        if (HEVArmor.wearsFullSuit(player)) {
            OverlayHev.render(guiGraphics, player);
            return;
        }
        if (FluidFueledArmor.wearsFluidSuit(player) && !player.isSpectator()
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof FluidFueledArmor suit) {
            int left = screenWidth / 2 - 90;
            int height = screenHeight - (player.isCreative() ? 26 : 39) - 9;
            for (EquipmentSlot slot : FUEL_SLOTS) {
                int fuel = FluidFueledArmor.getFuel(player.getItemBySlot(slot));
                int width = Math.round(fuel * 81f / FluidFueledArmor.CAPACITY);
                guiGraphics.fill(left - 1, height - 1, left + 82, height + 2, fuel > 0 ? 0xFF293C40 : 0xFF552822);
                if (width > 0) guiGraphics.fill(left, height, left + width, height + 1, 0xFF000000 | suit.fuelColor());
                height += 3;
            }
            if (SMOKE) {
                if (suit instanceof SteamSuitArmor) smokeSteamFrames++;
                else smokeDieselFrames++;
            }
            return;
        }
    
        if (!ModPowerArmorItem.hasFSBArmor(player)) {
            return;
        }
    
        ItemStack chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chestplate.getItem() instanceof ModPowerArmorItem armorItem)) {
            return;
        }
    
        ItemStack[] armorPieces = new ItemStack[] {
            player.getItemBySlot(EquipmentSlot.HEAD),
            player.getItemBySlot(EquipmentSlot.CHEST),
            player.getItemBySlot(EquipmentSlot.LEGS),
            player.getItemBySlot(EquipmentSlot.FEET)
        };
    
        boolean noHelmet = armorItem.getSpecs().noHelmetRequired;
        int piecesToShow = noHelmet ? 3 : 4;
    
        // Базовая позиция слева (центр - 91)
        int left = screenWidth / 2 - 91;
        int topAnchor;
        
        //ЛОГИКА ПОЗИЦИОНИРОВАНИЯ
        if (player.isCreative()) {
            // Креатив: фиксированная позиция над хотбаром
            left += 1; 
            topAnchor = screenHeight - 26;
        } else {
            // Выживание:
            // На Forge мы можем корректно стакаться по gui.leftHeight.
            // На Fabric этого поля нет, поэтому используем фиксированный якорь над хотбаром.
            left += 1;
            topAnchor = screenHeight - 39;
        }
        
        int height = topAnchor;
    
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    
        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = tessellator.getBuilder();
    
        buffer.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    
        for (int i = 0; i < piecesToShow; i++) {
            ItemStack stack = armorPieces[i];
            if (!(stack.getItem() instanceof ModPowerArmorItem pieceArmor)) {
                continue;
            }
    
            long currentEnergy = pieceArmor.getEnergy(stack);
            long maxEnergy = pieceArmor.getModifiedCapacity(stack); 
    
            if (maxEnergy <= 0) continue;
    
            float energyPercent = (float) currentEnergy / maxEnergy;
    
            int top = height - (piecesToShow - 1 - i) * 3;
    
            // Фон
            buffer.vertex(left - 0.5, top - 0.5, 0).color(0.25f, 0.25f, 0.25f, 1.0f).endVertex();
            buffer.vertex(left - 0.5, top + 1.5, 0).color(0.25f, 0.25f, 0.25f, 1.0f).endVertex();
            buffer.vertex(left + 81.5, top + 1.5, 0).color(0.25f, 0.25f, 0.25f, 1.0f).endVertex();
            buffer.vertex(left + 81.5, top - 0.5, 0).color(0.25f, 0.25f, 0.25f, 1.0f).endVertex();
    
            // Полоска
            if (energyPercent > 0) {
                float red = 1.0f - energyPercent;
                float green = energyPercent;
    
                buffer.vertex(left, top, 0).color(red, green, 0.0f, 1.0f).endVertex();
                buffer.vertex(left, top + 1, 0).color(red, green, 0.0f, 1.0f).endVertex();
                buffer.vertex(left + 81 * energyPercent, top + 1, 0).color(red, green, 0.0f, 1.0f).endVertex();
                buffer.vertex(left + 81 * energyPercent, top, 0).color(red, green, 0.0f, 1.0f).endVertex();
            }
        }
    
        tessellator.end();
        RenderSystem.disableBlend();
    }

    //? if forge {
    public static void onRenderOverlay(ForgeGui gui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
        render(guiGraphics, partialTick, screenWidth, screenHeight);
        // В выживании увеличиваем leftHeight, чтобы СЛЕДУЮЩИЕ элементы (например, воздух)
        // рисовались над нашими полосками.
        if (gui != null) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null && !player.isCreative() && !HEVArmor.wearsFullSuit(player)) {
                ItemStack chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
                if (chestplate.getItem() instanceof ModPowerArmorItem armorItem) {
                    boolean noHelmet = armorItem.getSpecs().noHelmetRequired;
                    int piecesToShow = noHelmet ? 3 : 4;
                    gui.leftHeight += (piecesToShow * 3) + 2;
                } else if (FluidFueledArmor.wearsFluidSuit(player) && !player.isSpectator()) {
                    gui.leftHeight += FUEL_SLOTS.length * 3 + 2;
                }
            }
        }
    }

    public static final IGuiOverlay POWER_ARMOR_OVERLAY = OverlayPowerArmor::onRenderOverlay;
    //?}
}
