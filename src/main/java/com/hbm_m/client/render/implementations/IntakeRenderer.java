package com.hbm_m.client.render.implementations;
import com.hbm_m.block.machines.MachineIntakeBlock;
import com.hbm_m.blockentity.machines.MachineIntakeBlockEntity;
import com.hbm_m.client.model.IntakeBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
/** Exact original corner-anchored2×1×2 base and rotating vertical fan. */
public final class IntakeRenderer implements BlockEntityRenderer<MachineIntakeBlockEntity> {
    public static final Set<String> smokeDrawnParts = new HashSet<>();
    public static boolean smokeFanMoved;
    private static float initialAngle = Float.NaN;
    public IntakeRenderer(BlockEntityRendererProvider.Context context) {}
    public static void resetSmoke() { smokeDrawnParts.clear(); smokeFanMoved = false; initialAngle = Float.NaN; }
    @Override public void render(MachineIntakeBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var raw = Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState());
        if (!(raw instanceof IntakeBakedModel model)) return;
        float angle = -be.getFanRotation(partial);
        if (be.isActive() && Boolean.getBoolean("hbm_m.clientSmoke")) { if (Float.isNaN(initialAngle)) initialAngle = angle; else smokeFanMoved |= Math.abs(angle - initialAngle) > 1; }
        pose.pushPose(); pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(270 - be.getBlockState().getValue(MachineIntakeBlock.FACING).toYRot()));
        pose.translate(-.5, 0, .5); draw(model, "Base", pose, buffers, light, overlay);
        pose.pushPose(); pose.mulPose(Axis.YP.rotationDegrees(angle)); draw(model, "Fan", pose, buffers, light, overlay); pose.popPose(); pose.popPose();
    }
    private static void draw(IntakeBakedModel model, String part, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var consumer = buffers.getBuffer(RenderType.cutout()); var quads = model.getPartQuads(part);
        for (var quad : quads) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
        if (!quads.isEmpty() && Boolean.getBoolean("hbm_m.clientSmoke")) smokeDrawnParts.add(part);
    }
    @Override public boolean shouldRenderOffScreen(MachineIntakeBlockEntity be) { return true; }
}
