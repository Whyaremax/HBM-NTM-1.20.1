package com.hbm_m.client.render.implementations;
import com.hbm_m.block.machines.MachineSolarBoilerBlock;
import com.hbm_m.blockentity.machines.MachineSolarBoilerBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
/** Original solar receiver Base; reflected beams are drawn once by each contributing mirror. */
public final class SolarBoilerRenderer implements BlockEntityRenderer<MachineSolarBoilerBlockEntity> {
    public static boolean smokeRendered;
    public SolarBoilerRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(MachineSolarBoilerBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model)) return;
        pose.pushPose(); pose.translate(.5, 0, .5); pose.mulPose(Axis.YP.rotationDegrees(270 - be.getBlockState().getValue(MachineSolarBoilerBlock.FACING).toYRot()));
        var quads = model.part("Base"); var consumer = buffers.getBuffer(RenderType.cutout());
        for (var quad : quads) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
        if (!quads.isEmpty() && Boolean.getBoolean("hbm_m.clientSmoke")) smokeRendered = true; pose.popPose();
    }
    @Override public boolean shouldRenderOffScreen(MachineSolarBoilerBlockEntity be) { return true; }
}
