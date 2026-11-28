package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.MachineStorageDrumBlockEntity;
import com.hbm_m.client.model.StorageDrumBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
public final class StorageDrumRenderer implements BlockEntityRenderer<MachineStorageDrumBlockEntity> {
    public static boolean smokeRendered;
    public StorageDrumRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(MachineStorageDrumBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var raw = Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState());
        if (!(raw instanceof StorageDrumBakedModel model)) return;
        pose.pushPose(); pose.translate(.5, 0, .5); var consumer = buffers.getBuffer(RenderType.cutout());
        for (var quad : model.geometry()) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
        if (!model.geometry().isEmpty() && Boolean.getBoolean("hbm_m.clientSmoke")) smokeRendered = true; pose.popPose();
    }
}
