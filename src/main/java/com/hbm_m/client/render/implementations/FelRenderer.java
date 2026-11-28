package com.hbm_m.client.render.implementations;
import com.hbm_m.block.machines.MachineFelBlock;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.client.model.SilexFelBakedModel;
import com.hbm_m.recipe.SilexWavelength;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;

/** Original 7-block FEL and bounded full-bright core/spiral beam, driven by server beam state. */
public final class FelRenderer implements BlockEntityRenderer<MachineFelBlockEntity> {
    public static boolean smokeRendered, smokeBeamRendered;
    public FelRenderer(BlockEntityRendererProvider.Context context) {}
    public static void resetSmoke() { smokeRendered = false; smokeBeamRendered = false; SilexRenderer.smokeRendered = false; }
    @Override public void render(MachineFelBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var raw = Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState());
        if (!(raw instanceof SilexFelBakedModel model) || !model.isFel()) return;
        pose.pushPose(); pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - be.getBlockState().getValue(MachineFelBlock.FACING).toYRot()));
        var consumer = buffers.getBuffer(RenderType.cutout());
        for (var quad : model.geometry()) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
        if (!model.geometry().isEmpty() && Boolean.getBoolean("hbm_m.clientSmoke")) smokeRendered = true;
        if (be.isActive() && be.getMode() != SilexWavelength.NULL && be.getDistance() > 2) {
            int color = be.getMode() == SilexWavelength.VISIBLE ? Mth.hsvToRgb((be.getLevel().getGameTime() + partial) / 50F % 1, .5F, 1) : be.getMode().color();
            pose.translate(0, 1.5, -1.5); beam(pose, buffers.getBuffer(RenderType.lightning()), Math.min(24, be.getDistance()) - 2, color, be.getLevel().getGameTime() + partial);
            if (Boolean.getBoolean("hbm_m.clientSmoke")) smokeBeamRendered = true;
        }
        pose.popPose();
    }
    private static void vertex(VertexConsumer out, PoseStack pose, float x, float y, float z, int color, float alpha) {
        out.vertex(pose.last().pose(), x, y, z).color((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, alpha).endVertex();
    }
    private static void beam(PoseStack pose, VertexConsumer out, float length, int color, float time) {
        float width = .025F;
        for (int axis = 0; axis < 2; axis++) {
            float x = axis == 0 ? width : 0, y = axis == 1 ? width : 0;
            vertex(out, pose, -x, -y, 0, 0xffffff, .95F); vertex(out, pose, x, y, 0, 0xffffff, .95F);
            vertex(out, pose, x, y, -length, 0xffffff, .95F); vertex(out, pose, -x, -y, -length, 0xffffff, .95F);
        }
        // Fixed 48-segment helix: no per-block raycasts or unbounded visual allocations.
        for (int i = 0; i < 48; i++) {
            float a = time * .2F + i * .6F, b = a + .6F, z = -length * i / 48, nextZ = -length * (i + 1) / 48;
            float x = Mth.cos(a) * .075F, y = Mth.sin(a) * .075F, nx = Mth.cos(b) * .075F, ny = Mth.sin(b) * .075F;
            vertex(out, pose, x - .013F, y, z, color, .85F); vertex(out, pose, x + .013F, y, z, color, .85F);
            vertex(out, pose, nx + .013F, ny, nextZ, color, .85F); vertex(out, pose, nx - .013F, ny, nextZ, color, .85F);
        }
    }
    @Override public boolean shouldRenderOffScreen(MachineFelBlockEntity be) { return true; }
}
