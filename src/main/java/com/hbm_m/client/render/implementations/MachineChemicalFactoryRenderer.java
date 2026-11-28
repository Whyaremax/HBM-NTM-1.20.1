package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.MachineChemicalFactoryBlock;
import com.hbm_m.blockentity.machines.MachineChemicalFactoryBlockEntity;
import com.hbm_m.client.model.MachineChemicalFactoryBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;

/** Original body, optional cover frame, and independently pivoted counterclockwise fans. */
public final class MachineChemicalFactoryRenderer implements BlockEntityRenderer<MachineChemicalFactoryBlockEntity> {
    public static final Set<String> smokeDrawnParts = new HashSet<>();
    public static boolean smokeFanMoved;
    private static float firstSmokeAngle = Float.NaN;

    public MachineChemicalFactoryRenderer(BlockEntityRendererProvider.Context context) {}

    public static void resetSmoke() {
        smokeDrawnParts.clear(); smokeFanMoved = false; firstSmokeAngle = Float.NaN;
    }

    @Override public void render(MachineChemicalFactoryBlockEntity be, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        BakedModel raw = Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState());
        if (!(raw instanceof MachineChemicalFactoryBakedModel model)) return;
        float angle = -be.getAnim(partial) * 45 % 360;
        if (Boolean.getBoolean("hbm_m.clientSmoke") && be.isActive()) {
            if (Float.isNaN(firstSmokeAngle)) firstSmokeAngle = angle;
            else if (Math.abs(angle - firstSmokeAngle) > 1) smokeFanMoved = true;
        }
        pose.pushPose(); pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(270 - be.getBlockState().getValue(MachineChemicalFactoryBlock.FACING).toYRot()));
        draw(model, "Base", pose, buffers, light, overlay);
        if (be.isFrameVisible()) draw(model, "Frame", pose, buffers, light, overlay);
        fan(model, "Fan1", 1, angle, pose, buffers, light, overlay);
        fan(model, "Fan2", -1, angle, pose, buffers, light, overlay);
        pose.popPose();
    }

    private static void fan(MachineChemicalFactoryBakedModel model, String part, int pivot, float angle,
            PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose(); pose.translate(pivot, 0, 0); pose.mulPose(Axis.YP.rotationDegrees(angle));
        pose.translate(-pivot, 0, 0); draw(model, part, pose, buffers, light, overlay); pose.popPose();
    }

    private static void draw(MachineChemicalFactoryBakedModel model, String part, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        RenderType type = RenderType.cutout(); var consumer = buffers.getBuffer(type);
        int count = 0;
        for (var quad : model.getPartQuads(part)) {
            consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true); count++;
        }
        if (count > 0 && Boolean.getBoolean("hbm_m.clientSmoke")) smokeDrawnParts.add(part);
    }

    @Override public boolean shouldRenderOffScreen(MachineChemicalFactoryBlockEntity be) { return true; }
}
