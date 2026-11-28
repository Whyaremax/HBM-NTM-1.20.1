package com.hbm_m.client.render.implementations;

import com.hbm_m.blockentity.machines.fusion.MachineIterBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class IterRenderer implements BlockEntityRenderer<MachineIterBlockEntity> {
    public static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath("hbm_m", "block/machines/iter_exterior");
    private static final List<String> SHELL_PARTS = List.of("Motors", "Rails", "Toroidal", "Torus");

    public IterRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(MachineIterBlockEntity reactor, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        if (reactor.getLevel() == null
                || !(Minecraft.getInstance().getModelManager().getModel(MODEL) instanceof SteamFacilityBakedModel model)) {
            return;
        }

        // The opaque controller would otherwise shade the whole exterior.
        int exteriorLight = LevelRenderer.getLightColor(reactor.getLevel(), reactor.getBlockPos().above());
        pose.pushPose();
        pose.translate(0.5, 1.0 / 16, 0.5);
        for (String part : SHELL_PARTS) {
            FusionAttachmentRenderer.draw(model, part, pose, buffers, exteriorLight, overlay);
        }

        boolean running = reactor.isRunning();
        float rotation = (reactor.getLevel().getGameTime() % 360 + partialTick) * 5;
        pose.pushPose();
        if (running) pose.mulPose(Axis.YP.rotationDegrees(rotation));
        FusionAttachmentRenderer.draw(model, "Solenoid", pose, buffers, exteriorLight, overlay);
        pose.popPose();

        var translucent = buffers.getBuffer(RenderType.translucent());
        for (var quad : model.part("Windows")) {
            translucent.putBulkData(pose.last(), quad, 1, 1, 1, 1, exteriorLight, overlay, true);
        }
        if (running) {
            pose.mulPose(Axis.YP.rotationDegrees(-rotation));
            for (var quad : model.part("Plasma")) {
                translucent.putBulkData(pose.last(), quad, 0.38F, 0.78F, 1, 0.88F,
                        LightTexture.FULL_BRIGHT, overlay, false);
            }
        }
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
