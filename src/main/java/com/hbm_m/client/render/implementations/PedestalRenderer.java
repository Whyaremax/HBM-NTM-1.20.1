package com.hbm_m.client.render.implementations;

import com.hbm_m.blockentity.PedestalBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;

public final class PedestalRenderer implements BlockEntityRenderer<PedestalBlockEntity> {
    private final ItemRenderer items;

    public PedestalRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override public void render(PedestalBlockEntity pedestal, float partialTick, PoseStack pose,
                                 MultiBufferSource buffers, int light, int overlay) {
        var level = pedestal.getLevel();
        if (!pedestal.hasItem() || level == null) return;
        var stack = pedestal.displayedItem();
        int seed = (int) pedestal.getBlockPos().asLong();
        float time = (level.getGameTime() % 3600) + partialTick;
        pose.pushPose();
        pose.translate(.5, 1.29 + .06 * Math.sin(time * .1), .5);
        // Like the original pedestal, show the front of flat items rather than their edge.
        if (!items.getModel(stack, level, null, seed).isGui3d()) {
            float cameraYaw = Minecraft.getInstance().gameRenderer.getMainCamera().getYRot();
            pose.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
        }
        pose.scale(1.3F, 1.3F, 1.3F);
        items.renderStatic(stack, ItemDisplayContext.GROUND, light, overlay, pose, buffers, level, seed);
        pose.popPose();
    }
}
