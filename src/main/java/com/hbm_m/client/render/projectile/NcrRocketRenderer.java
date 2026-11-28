package com.hbm_m.client.render.projectile;

import com.hbm_m.entity.projectile.NcrRocketEntity;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

public final class NcrRocketRenderer extends EntityRenderer<NcrRocketEntity> {
    public static final ResourceLocation MODEL = RefStrings.resourceLocation("entity/ncr_rocket");
    private static final boolean VERIFY = Boolean.getBoolean("hbm_m.clientSmoke");
    public static int smokeRenderFrames;

    public NcrRocketRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public void render(NcrRocketEntity rocket, float yaw, float partialTick, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        if (rocket.isLingering()) return;
        var manager = Minecraft.getInstance().getModelManager();
        var model = manager.getModel(MODEL);
        if (model == manager.getMissingModel()) return;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, rocket.yRotO, rocket.getYRot())));
        pose.mulPose(Axis.XN.rotationDegrees(Mth.lerp(partialTick, rocket.xRotO, rocket.getXRot())));
        pose.scale(.125F, .125F, .125F);
        pose.translate(0, 0, 3.5);
        AbstractObjArmorLayer.drawAtlasPart(pose, buffers, model, light);
        pose.popPose();
        if (VERIFY) smokeRenderFrames++;
    }

    @Override public ResourceLocation getTextureLocation(NcrRocketEntity rocket) { return InventoryMenu.BLOCK_ATLAS; }
}
