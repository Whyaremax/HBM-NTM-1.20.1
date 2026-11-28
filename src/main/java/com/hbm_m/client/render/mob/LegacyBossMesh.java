package com.hbm_m.client.render.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** A texture-UV OBJ with named, independently poseable groups in original model units. */
public final class LegacyBossMesh {
    private record Vertex(float[] pos, float[] uv, float[] normal) {
        void put(PoseStack.Pose pose, VertexConsumer out, int light, int overlay) {
            out.vertex(pose.pose(), pos[0], pos[1], pos[2]).color(255, 255, 255, 255)
                    .uv(uv[0], 1 - uv[1]).overlayCoords(overlay).uv2(light)
                    .normal(pose.normal(), normal[0], normal[1], normal[2]).endVertex();
        }
    }

    private final Map<String, List<Vertex>> groups;
    private LegacyBossMesh(Map<String, List<Vertex>> groups) { this.groups = groups; }

    public static LegacyBossMesh load(ResourceLocation id) {
        var positions = new ArrayList<float[]>();
        var uv = new ArrayList<float[]>();
        var normals = new ArrayList<float[]>();
        var faces = new HashMap<String, List<Vertex>>();
        var group = faces.computeIfAbsent("body", name -> new ArrayList<>());
        try (var stream = Minecraft.getInstance().getResourceManager().open(id);
             var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String row;
            while ((row = reader.readLine()) != null) {
                String[] values = row.strip().split("\\s+");
                switch (values[0]) {
                    case "o", "g" -> group = faces.computeIfAbsent(values[1], name -> new ArrayList<>());
                    case "v" -> positions.add(numbers(values, 3));
                    case "vt" -> uv.add(numbers(values, 2));
                    case "vn" -> normals.add(numbers(values, 3));
                    case "f" -> {
                        var polygon = new ArrayList<Vertex>(values.length - 1);
                        for (int i = 1; i < values.length; i++) {
                            var indices = values[i].split("/");
                            polygon.add(new Vertex(positions.get(Integer.parseInt(indices[0]) - 1),
                                    uv.get(Integer.parseInt(indices[1]) - 1), normals.get(Integer.parseInt(indices[2]) - 1)));
                        }
                        if (polygon.size() == 4) group.addAll(polygon);
                        else for (int i = 1; i + 1 < polygon.size(); i++) {
                            group.add(polygon.get(0));
                            group.add(polygon.get(i));
                            group.add(polygon.get(i + 1));
                            group.add(polygon.get(i + 1)); // Entity RenderType uses quads.
                        }
                    }
                    default -> { }
                }
            }
            return new LegacyBossMesh(Map.copyOf(faces));
        } catch (IOException | RuntimeException ex) {
            throw new IllegalArgumentException("Cannot decode HBM mesh " + id, ex);
        }
    }

    private static float[] numbers(String[] fields, int count) {
        float[] values = new float[count];
        for (int i = 0; i < count; i++) values[i] = Float.parseFloat(fields[i + 1]);
        return values;
    }

    int vertices(String group) { return groups.getOrDefault(group, List.of()).size(); }
    public void draw(String group, PoseStack poses, VertexConsumer out, int light, int overlay) {
        var pose = poses.last();
        for (var vertex : groups.getOrDefault(group, List.of())) vertex.put(pose, out, light, overlay);
    }
    void drawAll(PoseStack poses, VertexConsumer out, int light, int overlay) {
        var pose = poses.last();
        for (var group : groups.values()) for (var vertex : group) vertex.put(pose, out, light, overlay);
    }
}
