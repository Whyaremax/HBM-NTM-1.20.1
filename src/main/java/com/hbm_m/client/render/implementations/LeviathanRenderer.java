package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.MachineChungusBlock;
import com.hbm_m.blockentity.machines.MachineChungusBlockEntity;
import com.hbm_m.client.render.FacilityMeshBatch;
import com.hbm_m.client.render.LightSampleCache;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** The supplied OBJ has separate Body, Lever, and Blades with the original pivots. */
public final class LeviathanRenderer implements BlockEntityRenderer<MachineChungusBlockEntity> {
    private static final FacilityMeshBatch MESH = FacilityMeshBatch.LEVIATHAN;
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    private static final float[] EXTERIOR_LIGHT = new float[2];
    public static final Set<String> smokeParts = new HashSet<>();
    public static boolean smokeRotorMoved;
    public static float smokeLeverAngle, smokeLastRotorAngle = Float.NaN;
    public static int smokeExteriorLight;

    public LeviathanRenderer(BlockEntityRendererProvider.Context ignored) {}
    public static void resetSmoke() {
        smokeParts.clear(); smokeRotorMoved = false; smokeLeverAngle = Float.NaN; smokeLastRotorAngle = Float.NaN;
    }

    @Override
    public void render(MachineChungusBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        MESH.render(be, overlay, (model, pass) -> {
            float rotor = be.getAnim(partial), lever = be.getPressureLeverAngle();
            // Never render the shell using the controller's interior light.
            // Use the same exterior samples for GPU, buffered and damage passes.
            int exterior = LightSampleCache.packExteriorLight(be, light, EXTERIOR_LIGHT, pass.batch());
            if (SMOKE) smokeExteriorLight = exterior;
            pose.pushPose();
            try {
                pose.translate(.5, 0, .5);
                pose.mulPose(Axis.YP.rotationDegrees(180F - be.getBlockState().getValue(MachineChungusBlock.FACING).toYRot()));
                pose.translate(0, 0, -3);
                if (MESH.draw(be, model, 0, pose, buffers, exterior, overlay, pass) && SMOKE) smokeParts.add("Body");
                pose.pushPose();
                try {
                    pose.translate(0, 0, 4.5);
                    pose.mulPose(Axis.XP.rotationDegrees(lever));
                    pose.translate(0, 0, -4.5);
                    if (MESH.draw(be, model, 1, pose, buffers, exterior, overlay, pass) && SMOKE) {
                        smokeParts.add("Lever"); smokeLeverAngle = lever;
                    }
                } finally { pose.popPose(); }
                pose.translate(0, 2.5, 0);
                pose.mulPose(Axis.ZN.rotationDegrees(rotor));
                pose.translate(0, -2.5, 0);
                if (MESH.draw(be, model, 2, pose, buffers, exterior, overlay, pass) && SMOKE) {
                    smokeParts.add("Blades");
                    smokeRotorMoved |= Math.abs(rotor - smokeLastRotorAngle) > 1;
                    smokeLastRotorAngle = rotor;
                }
            } finally { pose.popPose(); }
        });
    }

    @Override
    public boolean shouldRenderOffScreen(MachineChungusBlockEntity be) { return true; }
}
