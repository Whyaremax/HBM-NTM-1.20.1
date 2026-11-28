package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.MachinePurexBlock;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.client.model.MachinePurexBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Original Base/optional Frame, rotating side fan and reciprocating extraction pump. */
public final class MachinePurexRenderer implements BlockEntityRenderer<MachinePurexBlockEntity> {
    public static final Set<String> smokeDrawnParts = new HashSet<>();
    public static boolean smokeFanMoved, smokePumpMoved;
    private static float initialAngle = Float.NaN, initialPump = Float.NaN;
    public MachinePurexRenderer(BlockEntityRendererProvider.Context context) {}
    public static void resetSmoke() {
        smokeDrawnParts.clear(); smokeFanMoved = false; smokePumpMoved = false;
        initialAngle = Float.NaN; initialPump = Float.NaN;
    }
    @Override public void render(MachinePurexBlockEntity be, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        var raw = Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState());
        if (!(raw instanceof MachinePurexBakedModel model)) return;
        float anim = be.getAnim(partial), angle = anim * 45 % 360;
        float pump = (float) (Math.sin(Math.PI / 2 * Math.cos(anim * .25)) * .5);
        if (Boolean.getBoolean("hbm_m.clientSmoke") && be.isActive()) {
            if (Float.isNaN(initialAngle)) { initialAngle = angle; initialPump = pump; }
            else { smokeFanMoved |= Math.abs(angle - initialAngle) > 1; smokePumpMoved |= Math.abs(pump - initialPump) > .01; }
        }
        pose.pushPose(); pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(270 - be.getBlockState().getValue(MachinePurexBlock.FACING).toYRot()));
        draw(model, "Base", pose, buffers, light, overlay);
        if (be.isFrameVisible()) draw(model, "Frame", pose, buffers, light, overlay);
        pose.pushPose(); pose.translate(1.5, 1.25, 0); pose.mulPose(Axis.ZP.rotationDegrees(angle)); pose.translate(-1.5, -1.25, 0);
        draw(model, "Fan", pose, buffers, light, overlay); pose.popPose();
        pose.pushPose(); pose.translate(pump, 0, 0); draw(model, "Pump", pose, buffers, light, overlay); pose.popPose();
        pose.popPose();
    }
    private static void draw(MachinePurexBakedModel model, String name, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        var consumer = buffers.getBuffer(RenderType.cutout()); var quads = model.getPartQuads(name);
        for (var quad : quads) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
        if (!quads.isEmpty() && Boolean.getBoolean("hbm_m.clientSmoke")) smokeDrawnParts.add(name);
    }
    @Override public boolean shouldRenderOffScreen(MachinePurexBlockEntity be) { return true; }
}
