package com.hbm_m.client.render.implementations;
import com.hbm_m.block.machines.MachineLargeTurbineBlock;
import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.client.render.FacilityMeshBatch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
/** Exact original body/bright rotor and its offset shaft pivot. */
public final class LargeTurbineRenderer implements BlockEntityRenderer<MachineLargeTurbineBlockEntity> {
    private static final FacilityMeshBatch MESH = FacilityMeshBatch.LARGE_TURBINE;
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    public static final Set<String> smokeParts = new HashSet<>();
    public static boolean smokeMoved;
    private static float initialAngle = Float.NaN;
    public LargeTurbineRenderer(BlockEntityRendererProvider.Context context) {}
    public static void resetSmoke() { smokeParts.clear(); smokeMoved = false; initialAngle = Float.NaN; }
    @Override public void render(MachineLargeTurbineBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        MESH.render(be, overlay, (model, pass) -> {
            float angle = be.getAnim(partial);
            if (SMOKE) { if (Float.isNaN(initialAngle)) initialAngle = angle; else smokeMoved |= Math.abs(angle - initialAngle) > 1; }
            pose.pushPose();
            try {
                pose.translate(.5, 0, .5);
                pose.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(MachineLargeTurbineBlock.FACING).toYRot()));
                pose.translate(0, 0, -1);
                if (MESH.draw(be, model, 0, pose, buffers, light, overlay, pass) && SMOKE) smokeParts.add("Body");
                // Keep the original full-bright rotor. The shared mesh uses sampled world lighting.
                pose.translate(0, 1, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(angle));
                pose.translate(0, -1, 0);
                var quads = model.part("Blades");
                if (!quads.isEmpty()) {
                    var consumer = buffers.getBuffer(RenderType.cutout());
                    for (var quad : quads) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, 0xf000f0, overlay, true);
                    if (SMOKE) smokeParts.add("Blades");
                }
            } finally { pose.popPose(); }
        });
    }
    @Override public boolean shouldRenderOffScreen(MachineLargeTurbineBlockEntity be) { return true; }
}
