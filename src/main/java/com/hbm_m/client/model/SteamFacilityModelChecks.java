package com.hbm_m.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector4f;

/** Tests real baked vertices and textures rather than assuming a JSON scale fits an inventory slot. */
public final class SteamFacilityModelChecks {
    private SteamFacilityModelChecks() {}
    public record Bounds(float minX, float minY, float maxX, float maxY, int vertices) {}
    public static Bounds verify(Minecraft client, Block block, java.util.Set<String> requiredParts) {
        var model = client.getItemRenderer().getModel(new ItemStack(block), client.level, client.player, 0);
        if (!requiredParts.isEmpty()) {
            var world = client.getBlockRenderer().getBlockModel(block.defaultBlockState());
            if (!(model instanceof SteamFacilityBakedModel item) || !(world instanceof SteamFacilityBakedModel body)
                    || !new java.util.HashSet<>(item.partNames()).equals(requiredParts) || !new java.util.HashSet<>(body.partNames()).equals(requiredParts))
                throw new AssertionError("Steam facility lost original OBJ parts: " + block);
            for (var name : requiredParts) if (item.part(name).isEmpty() || body.part(name).isEmpty()) throw new AssertionError("Empty original part " + name);
            for (int side = -1; side < 6; side++) if (!body.getQuads(block.defaultBlockState(), side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null).isEmpty())
                throw new AssertionError("Animated steam facility also renders a duplicate static mesh");
        }
        PoseStack pose = new PoseStack(); pose.translate(8, 8, 0); pose.scale(16, -16, 16); model = model.applyTransform(ItemDisplayContext.GUI, pose, false); pose.translate(-.5, -.5, -.5);
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY; int vertices = 0;
        for (int side = -1; side < 6; side++) for (var quad : model.getQuads(null, side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null)) {
            if (quad.getSprite().contents().name().getPath().equals("missingno")) throw new AssertionError("Steam facility has missing original texture: " + block);
            int[] data = quad.getVertices(); int stride = data.length / 4;
            for (int i = 0; i < 4; i++) { int offset = i * stride;
                var point = new Vector4f(Float.intBitsToFloat(data[offset]), Float.intBitsToFloat(data[offset + 1]), Float.intBitsToFloat(data[offset + 2]), 1).mul(pose.last().pose());
                if (!Float.isFinite(point.x()) || !Float.isFinite(point.y())) throw new AssertionError("Nonfinite steam-facility icon vertex");
                minX = Math.min(minX, point.x()); minY = Math.min(minY, point.y()); maxX = Math.max(maxX, point.x()); maxY = Math.max(maxY, point.y()); vertices++; }
        }
        var result = new Bounds(minX, minY, maxX, maxY, vertices);
        if (vertices == 0 || minX < 0 || minY < 0 || maxX > 16 || maxY > 16) throw new AssertionError("Steam-facility icon escapes16px slot: " + block + " " + result);
        return result;
    }
}
