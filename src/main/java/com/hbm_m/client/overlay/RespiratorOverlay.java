package com.hbm_m.client.overlay;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.lib.RefStrings;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Original helmet art; never draws over the player's hotbar or alters protection. */
public final class RespiratorOverlay {
    private static final ResourceLocation[] MASK = stages("gasmask"), GOGGLES = stages("goggles");
    private static final ResourceLocation HAZMAT = texture("hazmat"), LIQUIDATOR = texture("dark"), ASBESTOS = texture("asbestos");
    private static final boolean VERIFY = Boolean.getBoolean("hbm_m.clientSmoke");
    public static int smokeFrames;
    public static int smokePasses;
    public static ResourceLocation smokeTexture;

    private RespiratorOverlay() {}

    public static final IGuiOverlay OVERLAY = (forgeGui, graphics, partial, width, height) -> {
        if (VERIFY) {
            smokeTexture = null;
            smokePasses++;
        }
        var client = Minecraft.getInstance();
        var player = client.player;
        int opacity = Mth.clamp(ModClothConfig.get().respiratorOverlayOpacity, 0, 100);
        if (opacity == 0 || player == null || player.isSpectator() || client.screen != null || client.options.hideGui
                || !client.options.getCameraType().isFirstPerson() || client.getCameraEntity() != player) return;
        var texture = textureFor(player.getItemBySlot(EquipmentSlot.HEAD));
        if (texture == null) return;

        forgeGui.setupOverlayRenderState(true, false);
        graphics.setColor(1F, 1F, 1F, opacity / 100F);
        graphics.blit(texture, 0, 0, width, height, 0F, 0F, 256, 256, 256, 256);
        graphics.setColor(1F, 1F, 1F, 1F);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();

        if (VERIFY) {
            smokeTexture = texture;
            smokeFrames++;
        }
    };

    private static ResourceLocation textureFor(ItemStack helmet) {
        if (helmet.is(ModItems.ASBESTOS_HELMET.get())) return ASBESTOS;
        if (!(helmet.getItem() instanceof RespiratorItem mask)) return null;
        return switch (mask.respiratorStyle()) {
            case STANDARD -> MASK[wearStage(helmet)];
            case M65, GOGGLES -> GOGGLES[wearStage(helmet)];
            case HOOD, PAA_HOOD -> HAZMAT;
            case LIQUIDATOR -> LIQUIDATOR;
            // Mono, Old, rag, and red/grey helmets did not draw this legacy HUD pass.
            default -> null;
        };
    }

    private static int wearStage(ItemStack stack) {
        return stack.getMaxDamage() <= 0 ? 0
                : (int) Math.max(0L, Math.min(5L, 6L * stack.getDamageValue() / stack.getMaxDamage()));
    }

    private static ResourceLocation texture(String type) {
        return RefStrings.resourceLocation("textures/misc/overlay_" + type + ".png");
    }

    private static ResourceLocation[] stages(String type) {
        var frames = new ResourceLocation[6];
        for (int i = 0; i < frames.length; i++) frames[i] = texture(type + "_" + i);
        return frames;
    }
}
