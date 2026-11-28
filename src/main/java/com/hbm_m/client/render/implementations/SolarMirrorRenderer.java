package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.MachineSolarMirrorsBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;
/** Original independently aimed mirror; four bounded additive faces per active reflected beam. */
public final class SolarMirrorRenderer implements BlockEntityRenderer<MachineSolarMirrorsBlockEntity> {
    public static final Set<String> smokeParts = new HashSet<>();
    public static boolean smokeAimed, smokeBeam;
    public SolarMirrorRenderer(BlockEntityRendererProvider.Context context) {}
    public static void resetSmoke() { smokeParts.clear(); smokeAimed = false; smokeBeam = false; SolarBoilerRenderer.smokeRendered = false; }
    @Override public void render(MachineSolarMirrorsBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model)) return;
        pose.pushPose(); pose.translate(.5, 0, .5); draw(model, "Base", pose, buffers, light, overlay); var target = be.getTargetPos();
        pose.pushPose();
        if (target != null && target.getY() > be.getBlockPos().getY()) {
            var delta = Vec3.atLowerCornerOf(target.subtract(be.getBlockPos())); double length = delta.length();
            double pitch = 90 - Math.toDegrees(Math.asin(delta.y / length)), yaw = -Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90;
            pose.translate(0, 1, 0); pose.mulPose(Axis.YP.rotationDegrees((float) yaw)); pose.mulPose(Axis.XN.rotationDegrees((float) pitch)); pose.translate(0, -1, 0);
            if (Boolean.getBoolean("hbm_m.clientSmoke")) smokeAimed = true;
        }
        draw(model, "Mirror", pose, buffers, light, overlay); pose.popPose();
        if (target != null && be.isActive() && be.getHeatContribution() > 0) {
            var start = new Vec3(0, 1.0625, 0); var end = new Vec3(target.getX() - be.getBlockPos().getX(), target.getY() - be.getBlockPos().getY() + .5, target.getZ() - be.getBlockPos().getZ());
            var direction = end.subtract(start).normalize(); var side = direction.cross(new Vec3(0, 1, 0)); if (side.lengthSqr() < .001) side = new Vec3(1, 0, 0); else side = side.normalize();
            var up = direction.cross(side).normalize(); var out = buffers.getBuffer(RenderType.lightning());
            for (var axis : new Vec3[]{side.scale(.5), up.scale(.5)}) {
                vertex(out, pose, start.subtract(axis), .035F); vertex(out, pose, start.add(axis), .035F); vertex(out, pose, end.add(axis), .008F); vertex(out, pose, end.subtract(axis), .008F);
                vertex(out, pose, start.add(axis), .035F); vertex(out, pose, start.subtract(axis), .035F); vertex(out, pose, end.subtract(axis), .008F); vertex(out, pose, end.add(axis), .008F);
            }
            if (Boolean.getBoolean("hbm_m.clientSmoke")) smokeBeam = true;
        }
        pose.popPose();
    }
    private static void vertex(VertexConsumer out, PoseStack pose, Vec3 point, float alpha) { out.vertex(pose.last().pose(), (float) point.x, (float) point.y, (float) point.z).color(1F, 1F, 1F, alpha).endVertex(); }
    private static void draw(SteamFacilityBakedModel model, String part, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var quads = model.part(part); var consumer = buffers.getBuffer(RenderType.cutout()); for (var quad : quads) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
        if (!quads.isEmpty() && Boolean.getBoolean("hbm_m.clientSmoke")) smokeParts.add(part);
    }
    @Override public boolean shouldRenderOffScreen(MachineSolarMirrorsBlockEntity be) { return true; }
}
