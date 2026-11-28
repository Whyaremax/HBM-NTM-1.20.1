package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.MachineIndustrialTurbineBlock;
import com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.client.render.InstancedStaticPartRenderer;
import com.hbm_m.client.render.PartGeometry;
import com.hbm_m.client.render.SingleMeshVboRenderer;
import com.hbm_m.client.render.culling.OcclusionCullingHelper;
import com.hbm_m.client.render.shader.IrisRenderBatch;
import com.hbm_m.client.render.shader.ShaderCompatibilityDetector;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.joml.Matrix4f;

/** Original fixed body, steam-temperature needle and flywheel at its original Y1.5 pivot. */
public final class IndustrialTurbineRenderer implements BlockEntityRenderer<MachineIndustrialTurbineBlockEntity> {
    private static final String[] PARTS = {"Turbine", "Gauge", "Flywheel"};
    private static final InstancedStaticPartRenderer[] MESHES = new InstancedStaticPartRenderer[PARTS.length];
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    private static boolean attemptedUpload;
    public static final Set<String> smokeParts = new HashSet<>();
    public static boolean smokeMoved;
    public static boolean smokeForceFallback;
    public static int smokePeakInstances, smokeFallbackQuads, smokeIrisBatches;
    private static float firstAngle = Float.NaN;
    public IndustrialTurbineRenderer(BlockEntityRendererProvider.Context context) {}
    public static void resetSmoke() {
        smokeParts.clear(); smokeMoved = false; firstAngle = Float.NaN;
        smokePeakInstances = smokeFallbackQuads = smokeIrisBatches = 0;
    }

    public static void clearCaches() {
        for (int part = 0; part < MESHES.length; part++) {
            if (MESHES[part] != null) MESHES[part].cleanup();
            MESHES[part] = null;
        }
        attemptedUpload = false;
    }

    private static void upload(SteamFacilityBakedModel model) {
        if (attemptedUpload) return;
        attemptedUpload = true;
        for (int part = 0; part < PARTS.length; part++) {
            String name = PARTS[part];
            var geometry = new PartGeometry(model.part(name));
            if (geometry.isEmpty()) continue;
            try {
                var mesh = new InstancedStaticPartRenderer(geometry.toVboData("industrial_turbine/" + name), geometry.solidQuads());
                mesh.setMdiTraceTag("IndustrialTurbine/" + name);
                MESHES[part] = mesh;
            } catch (RuntimeException exception) {
                MainRegistry.LOGGER.warn("Could not upload turbine {}; keeping standard rendering for this part", name, exception);
            }
        }
    }

    public static void flushInstancedBatches(Matrix4f projection) {
        for (var mesh : MESHES) {
            if (mesh == null || mesh.getInstanceCount() == 0) continue;
            if (SMOKE) {
                smokePeakInstances = Math.max(smokePeakInstances, mesh.getInstanceCount());
                if (ShaderCompatibilityDetector.canUseIrisExtendedShader()) smokeIrisBatches++;
            }
            mesh.flush(projection);
        }
    }
    @Override public void render(MachineIndustrialTurbineBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        boolean external = ShaderCompatibilityDetector.isExternalShaderActive();
        boolean shadow = external && ShaderCompatibilityDetector.isRenderingShadowPass();
        if (!shadow && !OcclusionCullingHelper.isWithinCameraFrustum(be.getRenderBoundingBox())) return;
        if (!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model)) return;
        boolean extended = external && ShaderCompatibilityDetector.canUseIrisExtendedShader();
        boolean useGpu = !(SMOKE && smokeForceFallback) && overlay == net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY
                && (!external || extended) && ShaderCompatibilityDetector.useVboGeometry();
        if (useGpu) upload(model);
        boolean batched = useGpu && !shadow && ModClothConfig.useInstancedBatching();
        if (useGpu && extended && !batched) {
            try (var ignored = IrisRenderBatch.begin(shadow, RenderSystem.getProjectionMatrix())) {
                renderParts(be, partial, pose, buffers, light, overlay, model, true, false, true);
            }
        } else renderParts(be, partial, pose, buffers, light, overlay, model, useGpu, batched, extended);
    }

    private static void renderParts(MachineIndustrialTurbineBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers,
                                    int light, int overlay, SteamFacilityBakedModel model, boolean gpu, boolean batched, boolean extended) {
        var fluid = be.getInputTanks()[0].getTankType(); int stage = fluid == ModFluids.ULTRAHOTSTEAM.getSource() ? 3 : fluid == ModFluids.SUPERHOTSTEAM.getSource() ? 2 : fluid == ModFluids.HOTSTEAM.getSource() ? 1 : 0;
        float angle = be.getAnim(partial);
        if (SMOKE) { if (Float.isNaN(firstAngle)) firstAngle = angle; else smokeMoved |= Math.abs(angle - firstAngle) > 1; }
        pose.pushPose(); pose.translate(.5, 0, .5); pose.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(MachineIndustrialTurbineBlock.FACING).toYRot()));
        draw(be, model, 0, pose, buffers, light, overlay, gpu, batched, extended);
        pose.pushPose(); pose.translate(0, 1.5, 0); pose.mulPose(Axis.ZP.rotationDegrees(135 - stage * 90)); pose.translate(0, -1.5, 0);
        draw(be, model, 1, pose, buffers, light, overlay, gpu, batched, extended); pose.popPose();
        pose.pushPose(); pose.translate(0, 1.5, 0); pose.mulPose(Axis.ZN.rotationDegrees(angle)); pose.translate(0, -1.5, 0);
        draw(be, model, 2, pose, buffers, light, overlay, gpu, batched, extended); pose.popPose(); pose.popPose();
    }

    private static void draw(MachineIndustrialTurbineBlockEntity be, SteamFacilityBakedModel model, int part,
                             PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                             boolean gpu, boolean batched, boolean extended) {
        String name = PARTS[part];
        var quads = model.part(name);
        if (quads.isEmpty()) return;
        if (SMOKE) smokeParts.add(name);
        var mesh = MESHES[part];
        if (gpu && mesh != null && mesh.isInitialized()) {
            var pos = be.getBlockPos();
            float previousFade = SingleMeshVboRenderer.getFadeAlpha();
            SingleMeshVboRenderer.setFadeAlpha(1F);
            try {
                if (batched && mesh.getInstanceCount() < mesh.capacity()) {
                    mesh.addInstance(pose, light, pos, be, buffers);
                    return;
                }
                if (extended) {
                    if (!batched && mesh.drawSingleWithIrisExtended(pose, light, pos, be)) return;
                } else {
                    mesh.renderSingle(pose, light, pos, be, buffers);
                    return;
                }
            } finally { SingleMeshVboRenderer.setFadeAlpha(previousFade); }
        }
        if (SMOKE) smokeFallbackQuads += quads.size();
        var consumer = buffers.getBuffer(RenderType.cutout());
        for (var quad : quads) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
    }

    // Multiblock geometry can be visible even when the controller's section
    // is culled. Keep traversal, but reject off-camera full bounds in render().
    @Override public boolean shouldRenderOffScreen(MachineIndustrialTurbineBlockEntity be) { return true; }
}
