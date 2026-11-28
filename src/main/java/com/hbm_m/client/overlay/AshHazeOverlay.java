package com.hbm_m.client.overlay;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Local optical ash only. This does not set player effects or modify deposits. */
@Mod.EventBusSubscriber(modid = MainRegistry.MOD_ID, value = Dist.CLIENT)
public final class AshHazeOverlay {
    private static final boolean VERIFY = Boolean.getBoolean("hbm_m.clientSmoke");
    private static final net.minecraft.resources.ResourceLocation TEXTURE =
            RefStrings.resourceLocation("textures/misc/overlay_ash.png");
    private static ClientLevel previous;
    private static float target, density;
    public static float smokeOpacity;
    private AshHazeOverlay() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (previous != level) {
            previous = level;
            target = density = 0;
        }
        if (level == null || mc.player == null) return;
        if ((level.getGameTime() & 3L) == 0) {
            var feet = mc.player.blockPosition();
            var pos = feet.mutable();
            int ash = 0;
            // Only the two cells at/under the feet in a five-block square.
            // This is at most 50 loaded-cell checks every four client ticks.
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                pos.setWithOffset(feet, x, -1, z);
                if (!level.hasChunkAt(pos)) continue;
                if (level.getBlockState(pos).is(ModBlocks.ASH_DIGAMMA.get())) ash++;
                pos.move(0, 1, 0);
                if (level.getBlockState(pos).is(ModBlocks.ASH_DIGAMMA.get())) ash++;
            }
            target = Math.min(.95F, ash / 20F);
        }
        density = Mth.approach(density, target, .04F);
    }

    public static final IGuiOverlay OVERLAY = (forgeGui, gui, partial, width, height) -> {
        if (VERIFY) smokeOpacity = 0;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || mc.options.hideGui || mc.player.isSpectator()
                || mc.getCameraEntity() != mc.player || !mc.options.getCameraType().isFirstPerson()) return;
        float visible = Math.min(density, RespiratorItem.ashHazeLimit(mc.player));
        if (visible <= 0) return;
        forgeGui.setupOverlayRenderState(true, false);
        gui.setColor(1, 1, 1, visible * .98F);
        gui.blit(TEXTURE, 0, 0, width, height, 0F, 0F, 256, 256, 256, 256);
        gui.setColor(1, 1, 1, 1);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        if (VERIFY) smokeOpacity = visible;
    };
}
