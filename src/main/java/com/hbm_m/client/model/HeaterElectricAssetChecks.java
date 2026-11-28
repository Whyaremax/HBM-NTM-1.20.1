package com.hbm_m.client.model;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.main.MainRegistry;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Checks the actual baked16px icon and byte-identical legacy skin/audio/raw geometry. */
public final class HeaterElectricAssetChecks {
    private HeaterElectricAssetChecks() {}
    public static void verify(Minecraft client) {
        var bounds = SteamFacilityModelChecks.verify(client, ModBlocks.ELECTRIC_HEATER.get(), Set.of("Plane"));
        var body = (SteamFacilityBakedModel) client.getBlockRenderer().getBlockModel(ModBlocks.ELECTRIC_HEATER.get().defaultBlockState());
        for (var quad : body.part("Plane")) if (!quad.getSprite().contents().name().equals(id("block/machine/electric_heater")))
            throw new AssertionError("Original electric heater skin was lost");
        for (var facing : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            var pose = new com.mojang.blaze3d.vertex.PoseStack();
            com.hbm_m.client.render.implementations.HeaterElectricRenderer.applyBodyPose(pose, facing, true);
            int count = 0;
            for (var quad : body.part("Plane")) {
                var vertices = quad.getVertices(); int stride = vertices.length / 4;
                for (int i = 0; i < 4; i++) {
                    int at = i * stride;
                    var point = new org.joml.Vector4f(Float.intBitsToFloat(vertices[at]), Float.intBitsToFloat(vertices[at+1]), Float.intBitsToFloat(vertices[at+2]), 1).mul(pose.last().pose());
                    if (!Float.isFinite(point.x) || !Float.isFinite(point.y) || !Float.isFinite(point.z)
                            || point.x < 0 || point.x > 1 || point.y < 0 || point.y > 1 || point.z < 0 || point.z > 1)
                        throw new AssertionError("Recovery preview escapes one-cell collision for " + facing + ": " + point);
                    count++;
                }
            }
            if (count == 0) throw new AssertionError("Recovery preview lost the original mesh");
        }
        var expected = Map.of("textures/block/machine/electric_heater.png", "57b13b77df2b23e9fb7676911388a90736ca26df6247fdc241b419197b976e6d",
                "sounds/block/electric_hum.ogg", "47f4c813a35bfe3d72a16051692aff0ddeb7dfffe61179b3500c4f595f241784");
        try {
            for (var entry : expected.entrySet()) try (var input = client.getResourceManager().getResource(id(entry.getKey())).orElseThrow().open()) {
                if (!hash(input.readAllBytes()).equals(entry.getValue())) throw new AssertionError("Original heater asset changed: " + entry.getKey());
            }
            try (var reader = client.getResourceManager().getResource(id("models/block/machines/electric_heater.obj")).orElseThrow().openAsReader()) {
                String mesh = new java.io.BufferedReader(reader).lines().filter(line -> !line.startsWith("mtllib ") && !line.startsWith("usemtl "))
                        .collect(Collectors.joining("\n", "", "\n"));
                if (!hash(mesh.getBytes(StandardCharsets.UTF_8)).equals("3a5e943abbcc4398be35aa9adad6a8df4c6501e178a00c1621c69242b455aa7f"))
                    throw new AssertionError("Original electric heater world geometry changed");
            }
        } catch (java.io.IOException | java.security.NoSuchAlgorithmException error) { throw new AssertionError(error); }
        MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_ASSET_PASS bounds={} rawSourcePlane=true originalSkinAndHum=true noDuplicateWorldMesh=true recoveryPreviewWithinOneCellAll4Facings=true", bounds);
    }
    private static String hash(byte[] data) throws java.security.NoSuchAlgorithmException { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)); }
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", path); }
}
