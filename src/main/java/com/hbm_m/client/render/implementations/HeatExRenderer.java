package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.HeatExBlock;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.client.model.HeatExBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public final class HeatExRenderer implements BlockEntityRenderer<HeatExBlockEntity> {
    public static boolean smokeRendered;
    public static final Set<String> smokeDrawnParts = new HashSet<>();
    public static void resetSmoke() { smokeRendered = false; smokeDrawnParts.clear(); }
    public HeatExRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(HeatExBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var baked = Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState());
        if (!(baked instanceof HeatExBakedModel model)) return;
        pose.pushPose(); pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(270 - be.getBlockState().getValue(HeatExBlock.FACING).toYRot()));
        var consumer = buffers.getBuffer(RenderType.cutout());
        for (var quad : model.geometry()) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
        if (!model.geometry().isEmpty() && Boolean.getBoolean("hbm_m.clientSmoke")) {
            smokeRendered = true; smokeDrawnParts.add(HeatExBakedModel.BODY);
        }
        pose.popPose();
    }
    @Override public boolean shouldRenderOffScreen(HeatExBlockEntity be) { return true; }
}
