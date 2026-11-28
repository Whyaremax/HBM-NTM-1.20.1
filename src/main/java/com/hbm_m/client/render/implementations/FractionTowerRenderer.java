package com.hbm_m.client.render.implementations;

import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.client.model.FractionTowerBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;

/** Exact legacy center/height: no arbitrary front offset or stretched tower geometry. */
public final class FractionTowerRenderer implements BlockEntityRenderer<MachineFractionTowerBlockEntity> {
    public static final Set<BlockPos> smokeRenderedPositions = new HashSet<>();
    public FractionTowerRenderer(BlockEntityRendererProvider.Context context) {}
    public static void resetSmoke() { smokeRenderedPositions.clear(); }
    @Override public void render(MachineFractionTowerBlockEntity be, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        var raw = Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState());
        if (!(raw instanceof FractionTowerBakedModel model)) return;
        pose.pushPose(); pose.translate(.5, 0, .5);
        var consumer = buffers.getBuffer(RenderType.cutout());
        for (var quad : model.geometry()) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
        if (!model.geometry().isEmpty() && Boolean.getBoolean("hbm_m.clientSmoke")) smokeRenderedPositions.add(be.getBlockPos().immutable());
        pose.popPose();
    }
    @Override public boolean shouldRenderOffScreen(MachineFractionTowerBlockEntity be) { return true; }
}
