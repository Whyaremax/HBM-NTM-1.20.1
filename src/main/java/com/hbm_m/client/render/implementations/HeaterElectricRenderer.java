package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.HeaterElectricBlock;
import com.hbm_m.blockentity.machines.HeaterElectricBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Original static mesh, raw pivot and N90/S270/E0/W180 orientation; no invented animation. */
public final class HeaterElectricRenderer implements BlockEntityRenderer<HeaterElectricBlockEntity> {
    public static BlockPos smokeCore;
    public static Direction smokeFacing;
    public static int smokeFrames;
    public static boolean smokeRecovery;
    public HeaterElectricRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(HeaterElectricBlockEntity be, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model)) return;
        var facing = be.getBlockState().getValue(HeaterElectricBlock.FACING);
        boolean recovery = be.isLegacyRecoveryMode() || !be.isProcessingStateValid();
        pose.pushPose(); applyBodyPose(pose, facing, recovery);
        var consumer = buffers.getBuffer(RenderType.cutout());
        for (var quad : model.part("Plane")) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
        pose.popPose();
        if (recovery) net.minecraft.client.renderer.LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()),
                .01, .01, .01, .99, .99, .99, 1F, .65F, .1F, 1F);
        if (Boolean.getBoolean("hbm_m.clientSmoke") && !model.part("Plane").isEmpty()) {
            smokeCore = be.getBlockPos().immutable(); smokeFacing = facing; smokeFrames++; smokeRecovery = recovery;
        }
    }
    /** A paused old/unknown controller occupies just one cell: show its original mesh as a warning preview.
     * The actual source facility transform is unchanged for all normal formed machines. */
    public static void applyBodyPose(PoseStack pose, Direction facing, boolean recovery) {
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(270 - facing.toYRot()));
        if (recovery) {
            pose.translate(0, .25, 0); pose.scale(.18F, .18F, .18F);
            pose.translate(-.4375, 0, 0); // Center the source's asymmetric -1.625..2.5 mesh without changing it.
        }
    }
    @Override public boolean shouldRenderOffScreen(HeaterElectricBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 256; }
}
