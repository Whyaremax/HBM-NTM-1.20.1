package com.hbm_m.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;

/** Reuse an icon already present in the client effect atlas. */
record VanillaEffectIcon(MobEffect effect) implements IClientMobEffectExtensions {
    private TextureAtlasSprite icon() {
        return Minecraft.getInstance().getMobEffectTextures().get(effect);
    }

    @Override
    public boolean renderInventoryIcon(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen,
            GuiGraphics graphics, int x, int y, int z) {
        graphics.blit(x, y + 7, z, 18, 18, icon());
        return true;
    }

    @Override
    public boolean renderGuiIcon(MobEffectInstance instance, Gui gui,
            GuiGraphics graphics, int x, int y, float z, float alpha) {
        graphics.blit(x + 3, y + 3, (int) z, 18, 18, icon(), 1, 1, 1, alpha);
        return true;
    }
}
