package com.hbm_m.client.render.mob;

import com.hbm_m.entity.mob.BallsOTronPrime;
import com.hbm_m.lib.RefStrings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Restored Mark Zero meshes. Their authored nose points along positive local Y. */
public final class BallsOTronRenderer extends EntityRenderer<BallsOTronPrime> {
    private static final ResourceLocation HEAD_TEXTURE = RefStrings.resourceLocation("textures/entity/mark_zero_head.png");
    private static final ResourceLocation BODY_TEXTURE = RefStrings.resourceLocation("textures/entity/mark_zero_body.png");
    private LegacyBossMesh head, body;
    private Frustum visibleFrustum;
    private int visibleSegments;

    public BallsOTronRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius = 0; }

    @Override public boolean shouldRender(BallsOTronPrime worm, Frustum frustum, double x, double y, double z) {
        visibleFrustum = frustum;
        return super.shouldRender(worm, frustum, x, y, z);
    }

    public int visibleSegments() { return visibleSegments; }

    @Override public void render(BallsOTronPrime worm, float yaw, float partialTick, PoseStack poses,
            MultiBufferSource buffers, int light) {
        if (head == null) {
            head = LegacyBossMesh.load(RefStrings.resourceLocation("models/mobs/bot_prime_head.obj"));
            body = LegacyBossMesh.load(RefStrings.resourceLocation("models/mobs/bot_prime_body.obj"));
        }
        Vec3 origin = new Vec3(Mth.lerp(partialTick, worm.xOld, worm.getX()), Mth.lerp(partialTick, worm.yOld, worm.getY()),
                Mth.lerp(partialTick, worm.zOld, worm.getZ()));
        Vec3 front = origin.add(0, 1.5, 0);
        int overlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(worm.hurtTime > 0 || worm.deathTime > 0));
        visibleSegments = 0;
        if (visibleFrustum == null || visibleFrustum.isVisible(worm.getBoundingBox().inflate(4)))
            draw(head, worm.heading(), front.subtract(origin), poses, buffers.getBuffer(RenderType.entityCutoutNoCull(HEAD_TEXTURE)), light, overlay);
        if (worm.hasChain()) {
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(BODY_TEXTURE));
            for (var segment : worm.getParts()) {
                Vec3 point = new Vec3(Mth.lerp(partialTick, segment.xOld, segment.getX()),
                        Mth.lerp(partialTick, segment.yOld, segment.getY()) + 1,
                        Mth.lerp(partialTick, segment.zOld, segment.getZ()));
                var block = BlockPos.containing(point);
                if (worm.level().hasChunkAt(block) && (visibleFrustum == null || visibleFrustum.isVisible(segment.getBoundingBox().inflate(3)))) {
                    draw(body, front.subtract(point).normalize(), point.subtract(origin), poses, out,
                            LevelRenderer.getLightColor(worm.level(), block), overlay);
                    visibleSegments++;
                }
                front = point;
            }
        }
        super.render(worm, yaw, partialTick, poses, buffers, light);
    }

    private static void draw(LegacyBossMesh mesh, Vec3 axis, Vec3 offset, PoseStack poses, VertexConsumer out, int light, int overlay) {
        poses.pushPose();
        poses.translate(offset.x, offset.y, offset.z);
        if (axis.lengthSqr() > 0) poses.mulPose(new Quaternionf().rotationTo(0, 1, 0, (float) axis.x, (float) axis.y, (float) axis.z));
        mesh.drawAll(poses, out, light, overlay);
        poses.popPose();
    }
    @Override public ResourceLocation getTextureLocation(BallsOTronPrime worm) { return HEAD_TEXTURE; }
}
