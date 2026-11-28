package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.MachineCatalyticReformerBlock;
import com.hbm_m.blockentity.machines.MachineCatalyticReformerBlockEntity;
import com.hbm_m.client.render.FacilityMeshBatch;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public final class CatalyticReformerRenderer implements BlockEntityRenderer<MachineCatalyticReformerBlockEntity> {
    private static final FacilityMeshBatch MESH = FacilityMeshBatch.CATALYTIC_REFORMER;
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    public static boolean smokeRendered;

    public CatalyticReformerRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public void render(MachineCatalyticReformerBlockEntity be, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light, int overlay) {
        MESH.render(be, overlay, (model, pass) -> {
            pose.pushPose();
            try {
                pose.translate(.5, 0, .5);
                float angle = switch (be.getBlockState().getValue(MachineCatalyticReformerBlock.FACING)) {
                    case NORTH -> 90;
                    case WEST -> 180;
                    case SOUTH -> 270;
                    default -> 0;
                };
                pose.mulPose(Axis.YP.rotationDegrees(angle));
                if (MESH.draw(be, model, 0, pose, buffers, light, overlay, pass) && SMOKE) smokeRendered = true;
            } finally {
                pose.popPose();
            }
        });
    }

    @Override public boolean shouldRenderOffScreen(MachineCatalyticReformerBlockEntity be) { return true; }
    @Override public int getViewDistance() { return 256; }
}
