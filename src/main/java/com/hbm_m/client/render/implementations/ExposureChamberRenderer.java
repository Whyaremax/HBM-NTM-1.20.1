package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.ExposureChamberBlock;
import com.hbm_m.blockentity.machines.ExposureChamberBlockEntity;
import com.hbm_m.client.render.mob.LegacyBossMesh;
import com.hbm_m.lib.RefStrings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public final class ExposureChamberRenderer implements BlockEntityRenderer<ExposureChamberBlockEntity> {
    private final LegacyBossMesh mesh;
    private final RenderType layer = RenderType.entityCutoutNoCull(RefStrings.resourceLocation("textures/block/machine/exposure_chamber.png"));

    public ExposureChamberRenderer(BlockEntityRendererProvider.Context context) {
        mesh = LegacyBossMesh.load(RefStrings.resourceLocation("models/block/machines/exposure_chamber.obj"));
    }

    @Override public void render(ExposureChamberBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var state = be.getBlockState();
        var out = buffers.getBuffer(layer);
        boolean active = state.getValue(ExposureChamberBlock.ACTIVE);
        float rotation = active && be.getLevel() != null ? (be.getLevel().getGameTime() % 72 + partial) * 10 : 0;
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(ExposureChamberBlock.FACING).toYRot()));
        mesh.draw("Chamber", pose, out, light, overlay);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(rotation));
        mesh.draw("Magnets", pose, out, light, overlay);
        pose.popPose();
        if (active) {
            pose.mulPose(Axis.YP.rotationDegrees(rotation / 2));
            mesh.draw("Core", pose, out, LightTexture.FULL_BRIGHT, overlay);
        }
        pose.popPose();
    }

    @Override public boolean shouldRenderOffScreen(ExposureChamberBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 96; }
}
