package com.hbm_m.client.render.mob;

import com.hbm_m.entity.mob.MaskManEntity;
import com.hbm_m.lib.RefStrings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Original eight groups, pivots, and the half-health mask/skull appearance. */
public final class MaskManRenderer extends EntityRenderer<MaskManEntity> {
    private static final ResourceLocation MESH = RefStrings.resourceLocation("models/entity/maskman.obj");
    private static final ResourceLocation MASK = RefStrings.resourceLocation("textures/entity/maskman.png");
    private static final ResourceLocation IOU = RefStrings.resourceLocation("textures/entity/iou.png");
    private static final String[] GROUPS = {"Torso", "LLeg", "RLeg", "LArm", "RArm", "Head", "Skull", "IOU"};
    private LegacyBossMesh model;

    public MaskManRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 1;
    }

    private LegacyBossMesh mesh() {
        if (model == null) {
            model = LegacyBossMesh.load(MESH);
            for (var group : GROUPS) if (model.vertices(group) == 0)
                throw new IllegalStateException("Missing original Mask Man mesh group " + group);
        }
        return model;
    }

    @Override public ResourceLocation getTextureLocation(MaskManEntity entity) { return MASK; }
    public boolean renderedOriginal() { return model != null; }

    @Override public void render(MaskManEntity entity, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partial, poses, buffers, light);
        var asset = mesh();
        var bodyYaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        var relativeHead = Mth.wrapDegrees(Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot) - bodyYaw);
        float swing = (float) Math.toDegrees(Mth.cos(entity.walkAnimation.position(partial) / 2F + Mth.PI)
                * 0.7F * entity.walkAnimation.speed(partial));
        int overlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(entity.hurtTime > 0 || entity.deathTime > 0));
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(MASK));
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(-90 - bodyYaw));
        poses.mulPose(Axis.XP.rotationDegrees(-swing * .1F));
        asset.draw("Torso", poses, out, light, overlay);
        limb(asset, "LLeg", poses, out, light, overlay, 1.75, -.5, swing);
        limb(asset, "RLeg", poses, out, light, overlay, 1.75, .5, -swing);
        limb(asset, "LArm", poses, out, light, overlay, 3.75, -1.5, swing * .25F);
        limb(asset, "RArm", poses, out, light, overlay, 3.75, 1.5, -swing * .25F);
        poses.translate(.5, 4, 0);
        poses.mulPose(Axis.YP.rotationDegrees(-relativeHead));
        if (entity.getHealth() >= entity.getMaxHealth() / 2F) asset.draw("Head", poses, out, light, overlay);
        else {
            asset.draw("Skull", poses, out, light, overlay);
            asset.draw("IOU", poses, buffers.getBuffer(RenderType.entityCutoutNoCull(IOU)), light, overlay);
        }
        poses.popPose();
    }

    private static void limb(LegacyBossMesh asset, String group, PoseStack poses, VertexConsumer out,
            int light, int overlay, double height, double z, float swing) {
        poses.pushPose();
        poses.translate(-.5, height, z);
        poses.mulPose(Axis.ZP.rotationDegrees(swing));
        asset.draw(group, poses, out, light, overlay);
        poses.popPose();
    }
}
