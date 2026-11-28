package com.hbm_m.client.render.implementations;

import com.hbm_m.blockentity.machines.MachineHydrotreaterBlockEntity;
import com.hbm_m.client.render.FacilityMeshBatch;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public final class HydrotreaterRenderer implements BlockEntityRenderer<MachineHydrotreaterBlockEntity> {
    private static final FacilityMeshBatch MESH = FacilityMeshBatch.HYDROTREATER;
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    public static boolean smokeRendered;

    public HydrotreaterRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public void render(MachineHydrotreaterBlockEntity be, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light, int overlay) {
        MESH.render(be, overlay, (model, pass) -> {
            pose.pushPose();
            try {
                pose.translate(.5, 0, .5);
                if (MESH.draw(be, model, 0, pose, buffers, light, overlay, pass) && SMOKE) smokeRendered = true;
            } finally {
                pose.popPose();
            }
        });
    }

    @Override public boolean shouldRenderOffScreen(MachineHydrotreaterBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 256; }
}

