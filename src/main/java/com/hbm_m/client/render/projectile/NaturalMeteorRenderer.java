package com.hbm_m.client.render.projectile;

import com.hbm_m.entity.projectile.NaturalMeteorEntity;
import com.hbm_m.lib.RefStrings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

/** The legacy spinning, lit five-block cube, using the original molten meteor artwork. */
public final class NaturalMeteorRenderer extends EntityRenderer<NaturalMeteorEntity> {
    private static final ResourceLocation TEXTURE = RefStrings.resourceLocation("textures/block/block_meteor_molten.png");
    private static final float[][][] FACES = {
        {{-1,-1,-1},{-1,1,-1},{1,1,-1},{1,-1,-1}}, {{1,-1,1},{1,1,1},{-1,1,1},{-1,-1,1}},
        {{-1,-1,1},{-1,1,1},{-1,1,-1},{-1,-1,-1}}, {{1,-1,-1},{1,1,-1},{1,1,1},{1,-1,1}},
        {{-1,1,-1},{-1,1,1},{1,1,1},{1,1,-1}}, {{-1,-1,1},{-1,-1,-1},{1,-1,-1},{1,-1,1}}
    };

    public NaturalMeteorRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public ResourceLocation getTextureLocation(NaturalMeteorEntity entity) { return TEXTURE; }

    @Override public void render(NaturalMeteorEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, 1.5, 0);
        pose.mulPose(new Quaternionf().rotationAxis((entity.tickCount + partial) * .1745329F, .5773503F, .5773503F, .5773503F));
        pose.scale(2.5F, 2.5F, 2.5F);
        var entry = pose.last();
        VertexConsumer target = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (var face : FACES) for (int i = 0; i < 4; i++) {
            var corner = face[i];
            target.vertex(entry.pose(), corner[0], corner[1], corner[2]).color(255, 255, 255, 255)
                    .uv(i >= 2 ? 1 : 0, i == 0 || i == 3 ? 1 : 0).overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(0xF000F0).normal(entry.normal(), 0, 1, 0).endVertex();
        }
        pose.popPose();
        super.render(entity, yaw, partial, pose, buffers, light);
    }
}
