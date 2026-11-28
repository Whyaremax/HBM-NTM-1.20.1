package com.hbm_m.client.render;

import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.client.render.culling.OcclusionCullingHelper;
import com.hbm_m.client.render.shader.IrisRenderBatch;
import com.hbm_m.client.render.shader.ShaderCompatibilityDetector;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Matrix4f;

/** One cached set of immutable model parts per facility, not per block entity. */
public enum FacilityMeshBatch {
    POWERED_CONDENSER("Condenser", "Fan1", "Fan2"),
    LARGE_TURBINE("Body"),
    LEVIATHAN("Body", "Lever", "Blades"),
    COKER("Plane"),
    CRACKING_TOWER("Cube"),
    CATALYTIC_REFORMER("Cylinder.002"),
    VACUUM_DISTILL("Cylinder"),
    HYDROTREATER("Plane");

    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    private static final FacilityMeshBatch[] BATCHES = values();
    public static boolean smokeForceBuffered;
    public int smokePeakInstances, smokeBufferedQuads, smokeShaderBatches;
    private final String[] names;
    private final InstancedStaticPartRenderer[] meshes;
    private boolean attemptedUpload;

    FacilityMeshBatch(String... parts) {
        names = parts;
        meshes = new InstancedStaticPartRenderer[parts.length];
    }

    @FunctionalInterface
    public interface Scene {
        void draw(SteamFacilityBakedModel model, Pass pass);
    }

    public record Pass(boolean gpu, boolean batch, boolean extended) {}

    public void render(BlockEntity be, int overlay, Scene scene) {
        boolean external = ShaderCompatibilityDetector.isExternalShaderActive();
        boolean shadow = external && ShaderCompatibilityDetector.isRenderingShadowPass();
        if (!shadow && !OcclusionCullingHelper.isWithinCameraFrustum(be.getRenderBoundingBox())) return;
        if (!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model)) return;
        boolean extended = external && ShaderCompatibilityDetector.canUseIrisExtendedShader();
        boolean gpu = !(SMOKE && smokeForceBuffered) && overlay == OverlayTexture.NO_OVERLAY
                && (!external || extended) && ShaderCompatibilityDetector.useVboGeometry();
        boolean batch = gpu && !shadow && ModClothConfig.useInstancedBatching();
        if (gpu) upload(model);
        if (gpu && extended && !batch) {
            try (var ignored = IrisRenderBatch.begin(shadow, RenderSystem.getProjectionMatrix())) {
                scene.draw(model, new Pass(true, false, true));
            }
        } else scene.draw(model, new Pass(gpu, batch, extended));
    }

    private void upload(SteamFacilityBakedModel model) {
        if (attemptedUpload) return;
        attemptedUpload = true;
        for (int i = 0; i < names.length; i++) {
            var geometry = new PartGeometry(model.part(names[i]));
            if (geometry.isEmpty()) continue;
            String tag = name() + "/" + names[i];
            try {
                var mesh = new InstancedStaticPartRenderer(geometry.toVboData(tag), geometry.solidQuads());
                mesh.setMdiTraceTag(tag);
                meshes[i] = mesh;
            } catch (RuntimeException exception) {
                MainRegistry.LOGGER.warn("Could not upload {}; keeping buffered rendering for this part", tag, exception);
            }
        }
    }

    /** Submit a transformed part. If unavailable or full, preserve the original cutout draw. */
    public boolean draw(BlockEntity be, SteamFacilityBakedModel model, int i, PoseStack pose,
                        MultiBufferSource buffers, int light, int overlay, Pass pass) {
        var mesh = meshes[i];
        if (pass.gpu && mesh != null && mesh.isInitialized()) {
            var pos = be.getBlockPos();
            float previous = SingleMeshVboRenderer.getFadeAlpha();
            SingleMeshVboRenderer.setFadeAlpha(1F);
            try {
                if (pass.batch && mesh.getInstanceCount() < mesh.capacity()) {
                    mesh.addInstance(pose, light, pos, be, buffers);
                    return true;
                }
                if (pass.extended) {
                    if (!pass.batch && mesh.drawSingleWithIrisExtended(pose, light, pos, be)) return true;
                } else {
                    mesh.renderSingle(pose, light, pos, be, buffers);
                    return true;
                }
            } finally {
                SingleMeshVboRenderer.setFadeAlpha(previous);
            }
        }
        var quads = model.part(names[i]);
        if (quads.isEmpty()) return false;
        if (SMOKE) smokeBufferedQuads += quads.size();
        var consumer = buffers.getBuffer(RenderType.cutout());
        for (var quad : quads) consumer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, overlay, true);
        return true;
    }

    public static void flushAll(Matrix4f projection) {
        for (var batch : BATCHES) for (var mesh : batch.meshes) {
            if (mesh == null || mesh.getInstanceCount() == 0) continue;
            if (SMOKE) {
                batch.smokePeakInstances = Math.max(batch.smokePeakInstances, mesh.getInstanceCount());
                if (ShaderCompatibilityDetector.canUseIrisExtendedShader()) batch.smokeShaderBatches++;
            }
            mesh.flush(projection);
        }
    }

    public static void clearAll() {
        for (var batch : BATCHES) {
            for (int i = 0; i < batch.meshes.length; i++) {
                if (batch.meshes[i] != null) batch.meshes[i].cleanup();
                batch.meshes[i] = null;
            }
            batch.attemptedUpload = false;
        }
    }

    public static void resetSmoke() {
        for (var batch : BATCHES) batch.smokePeakInstances = batch.smokeBufferedQuads = batch.smokeShaderBatches = 0;
    }
}
