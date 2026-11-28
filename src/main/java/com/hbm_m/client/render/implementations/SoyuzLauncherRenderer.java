package com.hbm_m.client.render.implementations;

import org.jetbrains.annotations.Nullable;

import java.util.concurrent.atomic.AtomicLong;

import com.hbm_m.block.decorations.SoyuzLauncherBlock;
import com.hbm_m.blockentity.machines.SoyuzLauncherBlockEntity;
import com.hbm_m.client.model.SoyuzLauncherBakedModel;
import com.hbm_m.client.model.SoyuzRocketBakedModel;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.client.render.AbstractPartBasedRenderer;
import com.hbm_m.client.render.LegacyAnimator;
import com.hbm_m.client.render.MeshRenderCache;
import com.hbm_m.client.render.SingleMeshVboRenderer;
import com.hbm_m.lib.RefStrings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * BER for the Soyuz launch tower: renders the 6 static OBJ parts (Table,
 * TowerBase, Tower, SupportBase, Support, Legs) via the VBO path (see
 * {@link SoyuzLauncherBakedModel} for why baked-quad world rendering is
 * skipped), plus:
 * <ul>
 *   <li>the mounted rocket ({@link SoyuzRocketBakedModel}'s "Rocket" part)
 *       while {@code hasRocket()} is true</li>
 *   <li>the Tower/Support "arm" pivot animation, matching legacy
 *       {@code SoyuzLauncherPronter.prontLauncher(rot)}'s
 *       {@code glTranslate -> glRotate -> glTranslate} dance</li>
 * </ul>
 */
public class SoyuzLauncherRenderer extends AbstractPartBasedRenderer<SoyuzLauncherBlockEntity, SoyuzLauncherBakedModel> {

    private static final AtomicLong SUCCESSFUL_WORLD_RENDERS = new AtomicLong();

    private static final String CACHE_PREFIX = "soyuz_launcher";
    private static final ResourceLocation ROCKET_MODEL_ID =
            ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "block/deco_soyuz_rocket");

    /** Ticks over which the arms fully open/close, matching legacy {@code timer = 20}. */
    private static final int ARM_ANIM_TICKS = 20;
    private static final double ARM_OPEN_DEGREES = 45.0D;
    private static final double[] WHEEL_FORWARD = {17, 19, 29, 31};
    private static final double[] WHEEL_SIDE = {6.75, 5.25, -5.25, -6.75};

    public SoyuzLauncherRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    protected SoyuzLauncherBakedModel getModelType(BakedModel rawModel) {
        return rawModel instanceof SoyuzLauncherBakedModel m ? m : null;
    }

    @Override
    protected Direction getFacing(SoyuzLauncherBlockEntity be) {
        return be.getBlockState().getValue(SoyuzLauncherBlock.FACING);
    }

    @Override
    public boolean shouldRender(SoyuzLauncherBlockEntity pad, Vec3 camera) {
        return pad.isRailPad() ? pad.getRenderBoundingBox().distanceToSqr(camera) <= 96 * 96
                : super.shouldRender(pad, camera);
    }

    @Override
    public void render(SoyuzLauncherBlockEntity pad, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (!pad.isRailPad()) {
            super.render(pad, partialTick, pose, buffers, light, overlay);
            return;
        }
        if (!pad.isRailPadBuilt() || pad.getLevel() == null
                || !(Minecraft.getInstance().getBlockRenderer().getBlockModel(pad.getBlockState()) instanceof SteamFacilityBakedModel model)) {
            return;
        }
        float preparation = pad.getRailPreparation();
        int countdown = pad.getCountdown();
        float carriage = pad.isStarting() ? fraction(countdown - 500, 100) : fraction(preparation, 200);
        float rotor = pad.isStarting() ? fraction(countdown - 400, 100) : fraction(preparation - 200, 200);
        float struts = pad.isStarting() ? fraction(countdown, 20) : fraction(preparation - 400, 80);
        double distance = (1 - carriage) * 19.5;
        float tilt = (1 - rotor) * 180;

        int daylight = LevelRenderer.getLightColor(pad.getLevel(), pad.getBlockPos().above(4));
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(270 - getFacing(pad).toYRot()));
        pose.translate(-4, 0, -4);
        FusionAttachmentRenderer.draw(model, "Launchpad", pose, buffers, daylight, overlay);
        for (int i = 1; i <= 5; i++) {
            pose.pushPose();
            pose.translate(0, 0, (i == 5 ? 3 : 4.5) * (1 - struts));
            FusionAttachmentRenderer.draw(model, "Strut" + i, pose, buffers, daylight, overlay);
            pose.popPose();
        }

        if (pad.isStarting() && pad.hasRocket()) renderRocket(pad, pose, daylight, buffers, 4);
        pose.translate(0, 0, -distance);
        FusionAttachmentRenderer.draw(model, "Carriage", pose, buffers, daylight, overlay);
        for (int row = 0; row < WHEEL_FORWARD.length; row++) {
            for (int side = 0; side < WHEEL_SIDE.length; side++) {
                pose.pushPose();
                double x = WHEEL_SIDE[side];
                double z = WHEEL_FORWARD[row];
                pose.translate(x, 0, -z);
                pose.mulPose(Axis.YP.rotationDegrees((float) (distance * 360 / Math.PI) * (side % 2 == 0 ? 1 : -1)));
                pose.translate(-x, 0, z);
                FusionAttachmentRenderer.draw(model, "Wheel_" + (row + 1) + "_" + (side + 1), pose, buffers, daylight, overlay);
                pose.popPose();
            }
        }
        pivotX(pose, -18, -tilt);
        FusionAttachmentRenderer.draw(model, "Rotor", pose, buffers, daylight, overlay);
        pivotX(pose, -6, tilt);
        FusionAttachmentRenderer.draw(model, "Mount", pose, buffers, daylight, overlay);
        if (!pad.isStarting() && pad.hasRocket()) renderRocket(pad, pose, daylight, buffers, 4);
        pose.popPose();
        SUCCESSFUL_WORLD_RENDERS.incrementAndGet();
    }

    private static float fraction(float ticks, int duration) { return Mth.clamp(ticks / duration, 0, 1); }

    private static void pivotX(PoseStack pose, double z, float degrees) {
        pose.translate(0, 24.5, z);
        pose.mulPose(Axis.XP.rotationDegrees(degrees));
        pose.translate(0, -24.5, -z);
    }

    @Override
    protected void renderParts(SoyuzLauncherBlockEntity be, SoyuzLauncherBakedModel model, LegacyAnimator animator,
                                float partialTick, int packedLight, int packedOverlay,
                                PoseStack poseStack, MultiBufferSource bufferSource) {
        double rot = computeArmAngle(be, partialTick);

        boolean rendered = false;
        for (String partName : SoyuzLauncherBakedModel.ALL_PARTS) {
            BakedModel part = model.getPart(partName);
            if (part == null) continue;

            SingleMeshVboRenderer renderer = MeshRenderCache.getOrCreateRenderer(CACHE_PREFIX, partName, part);
            if (renderer == null) continue;

            if (partName.equals(SoyuzLauncherBakedModel.TOWER) && rot != 0.0D) {
                renderPivoted(renderer, poseStack, packedLight, be, bufferSource, 0, 5.5, 5.5, rot, true);
            } else if (partName.equals(SoyuzLauncherBakedModel.SUPPORT) && rot != 0.0D) {
                renderPivoted(renderer, poseStack, packedLight, be, bufferSource, 0, 5.5, -6.5, rot, false);
            } else {
                renderer.render(poseStack, packedLight, be.getBlockPos(), be, bufferSource);
            }
            rendered = true;
        }

        if (be.hasRocket()) {
            renderRocket(be, poseStack, packedLight, bufferSource, 5);
        }
        if (rendered) SUCCESSFUL_WORLD_RENDERS.incrementAndGet();
    }

    /** Runtime evidence hook used by the opt-in headed client smoke test. */
    public static long successfulWorldRenderCount() {
        return SUCCESSFUL_WORLD_RENDERS.get();
    }

    /** Reproduces legacy {@code glTranslate(px,py,pz) -> glRotate(rot,axisX,0,0) -> glTranslate(-px,-py,-pz)}. */
    private void renderPivoted(SingleMeshVboRenderer renderer, PoseStack poseStack, int packedLight,
                                SoyuzLauncherBlockEntity be, MultiBufferSource bufferSource,
                                double px, double py, double pz, double rot, boolean positiveX) {
        poseStack.pushPose();
        poseStack.translate(px, py, pz);
        poseStack.mulPose((positiveX ? Axis.XP : Axis.XN).rotationDegrees((float) rot));
        poseStack.translate(-px, -py, -pz);
        renderer.render(poseStack, packedLight, be.getBlockPos(), be, bufferSource);
        poseStack.popPose();
    }

    /** 0 = closed/gripping rocket, 45 = fully open. Mirrors legacy {@code RenderSoyuzLauncher}'s {@code rot} calc. */
    private double computeArmAngle(SoyuzLauncherBlockEntity be, float partialTick) {
        double rot = be.hasRocket() ? 0.0D : ARM_OPEN_DEGREES;
        if (be.isStarting() && be.getCountdown() < ARM_ANIM_TICKS) {
            rot = (ARM_ANIM_TICKS - be.getCountdown() + partialTick) * ARM_OPEN_DEGREES / ARM_ANIM_TICKS;
        }
        return rot;
    }

    private void renderRocket(SoyuzLauncherBlockEntity be, PoseStack poseStack, int packedLight, MultiBufferSource bufferSource, int height) {
        BakedModel rocketModel = getRocketModel();
        if (!(rocketModel instanceof SoyuzRocketBakedModel model)) return;

        BakedModel part = model.getPart(SoyuzRocketBakedModel.ROCKET);
        if (part == null) return;

        SingleMeshVboRenderer renderer = MeshRenderCache.getOrCreateRenderer("soyuz_launcher_rocket", "Rocket", part);
        if (renderer == null) return;

        poseStack.pushPose();
        poseStack.translate(0, height, 0);
        renderer.render(poseStack, packedLight, be.getBlockPos(), be, bufferSource);
        poseStack.popPose();
    }

    @Nullable
    private static BakedModel getRocketModel() {
        var modelManager = Minecraft.getInstance().getModelManager();
        BakedModel model = modelManager.getModel(ROCKET_MODEL_ID);
        return (model == null || model == modelManager.getMissingModel()) ? null : model;
    }
}
