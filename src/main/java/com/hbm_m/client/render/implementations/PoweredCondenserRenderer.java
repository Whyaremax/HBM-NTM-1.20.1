package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.MachinePoweredCondenserBlock;
import com.hbm_m.blockentity.machines.MachinePoweredCondenserBlockEntity;
import com.hbm_m.client.render.FacilityMeshBatch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Original condenser and counter-rotating fans; the original has no invented loop sound. */
public final class PoweredCondenserRenderer implements BlockEntityRenderer<MachinePoweredCondenserBlockEntity> {
    private static final FacilityMeshBatch MESH = FacilityMeshBatch.POWERED_CONDENSER;
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    public static final Set<String> smokeParts = new HashSet<>();
    public static boolean smokeMoved;
    private static float firstAngle = Float.NaN;
    public PoweredCondenserRenderer(BlockEntityRendererProvider.Context context) {}
    public static void resetSmoke() { smokeParts.clear(); smokeMoved = false; firstAngle = Float.NaN; }
    @Override public void render(MachinePoweredCondenserBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        MESH.render(be, overlay, (model, pass) -> {
            float angle = be.getFanRotation(partial);
            if (SMOKE) { if (Float.isNaN(firstAngle)) firstAngle = angle; else smokeMoved |= Math.abs(angle - firstAngle) > 1; }
            pose.pushPose();
            try {
                pose.translate(.5, 0, .5);
                pose.mulPose(Axis.YP.rotationDegrees(270 - be.getBlockState().getValue(MachinePoweredCondenserBlock.FACING).toYRot()));
                if (MESH.draw(be, model, 0, pose, buffers, light, overlay, pass) && SMOKE) smokeParts.add("Condenser");
                for (int i = 1; i <= 2; i++) {
                    pose.pushPose();
                    try {
                        pose.translate(0, 1.5, 0);
                        pose.mulPose(Axis.XP.rotationDegrees(i == 1 ? angle : -angle));
                        pose.translate(0, -1.5, 0);
                        if (MESH.draw(be, model, i, pose, buffers, light, overlay, pass) && SMOKE) smokeParts.add("Fan" + i);
                    } finally { pose.popPose(); }
                }
            } finally { pose.popPose(); }
        });
    }
    @Override public boolean shouldRenderOffScreen(MachinePoweredCondenserBlockEntity be) { return true; }
}
