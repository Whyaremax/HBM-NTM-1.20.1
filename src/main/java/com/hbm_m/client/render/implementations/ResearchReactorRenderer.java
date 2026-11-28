package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.ResearchReactorBlock;
import com.hbm_m.blockentity.machines.ResearchReactorBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.model.data.ModelData;

/** Reuses the original base/rod geometry; rods visibly follow server control position. */
public final class ResearchReactorRenderer implements BlockEntityRenderer<ResearchReactorBlockEntity> {
    public ResearchReactorRenderer(BlockEntityRendererProvider.Context context) {}
    public static boolean smokeRendered;
    public static final java.util.Set<String> smokeDrawnParts = new java.util.HashSet<>();
    @Override public void render(ResearchReactorBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (Boolean.getBoolean("hbm_m.clientSmoke")) smokeRendered = true;
        pose.pushPose(); pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - be.getBlockState().getValue(ResearchReactorBlock.FACING).toYRot()));
        draw("research_base", pose, buffers, light, overlay);
        pose.translate(0, be.rodLevel, 0);
        draw("research_rods", pose, buffers, light, overlay); pose.popPose();
    }
    private static void draw(String path, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var model = Minecraft.getInstance().getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("hbm_m", "block/machines/" + path));
        var type = RenderType.cutout(); var consumer = buffers.getBuffer(type);
        var random = RandomSource.create(42);
        int drawn = 0;
        for (int side = -1; side < 6; side++) {
            random.setSeed(42);
            for (var quad : model.getQuads(null, side < 0 ? null : Direction.values()[side], random, ModelData.EMPTY, type)) {
                consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
                drawn++;
            }
        }
        if (drawn > 0 && Boolean.getBoolean("hbm_m.clientSmoke")) smokeDrawnParts.add(path);
    }
    @Override public boolean shouldRenderOffScreen(ResearchReactorBlockEntity be) { return true; }
}
