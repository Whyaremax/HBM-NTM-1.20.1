package com.hbm_m.client.model;
import com.hbm_m.block.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector4f;

/** Checks real original geometry/texture, nonduplicated BERs and both transformed16px item bounds. */
public final class SilexFelModelChecks {
    private SilexFelModelChecks() {}
    public record Bounds(float minX, float minY, float maxX, float maxY, int vertices) {}
    public static Map<String, Bounds> verify(Minecraft client) {
        var result = new LinkedHashMap<String, Bounds>();
        result.put("fel", verify(client, ModBlocks.FEL.get(), true)); result.put("silex", verify(client, ModBlocks.SILEX.get(), false));
        return Map.copyOf(result);
    }
    private static Bounds verify(Minecraft client, Block block, boolean fel) {
        var state = block.defaultBlockState(); var raw = client.getItemRenderer().getModel(new ItemStack(block), client.level, client.player, 0);
        var world = client.getBlockRenderer().getBlockModel(state);
        if (!(raw instanceof SilexFelBakedModel item) || !(world instanceof SilexFelBakedModel body)
                || item.isFel() != fel || body.isFel() != fel || item.geometry().isEmpty() || body.geometry().isEmpty()) throw new AssertionError("Missing original FEL/SILEX geometry");
        var texture = ResourceLocation.fromNamespaceAndPath("hbm_m", "block/machine/" + (fel ? "fel" : "silex"));
        float minZ = Float.POSITIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        for (var quad : body.geometry()) {
            if (!quad.getSprite().contents().name().equals(texture)) throw new AssertionError("Incorrect FEL/SILEX original texture");
            int[] data = quad.getVertices(); int stride = data.length / 4;
            for (int i = 0; i < 4; i++) {
                minZ = Math.min(minZ, Float.intBitsToFloat(data[i * stride + 2])); maxZ = Math.max(maxZ, Float.intBitsToFloat(data[i * stride + 2]));
                maxY = Math.max(maxY, Float.intBitsToFloat(data[i * stride + 1]));
            }
        }
        float expectedMinZ = fel ? -2.4375F : -1.5F, expectedMaxZ = fel ? 4.5F : 1.5F;
        if (Math.abs(minZ - expectedMinZ) > .0001F || Math.abs(maxZ - expectedMaxZ) > .0001F || Math.abs(maxY - 3) > .0001F)
            throw new AssertionError("FEL/SILEX original extent changed: z=" + minZ + ".." + maxZ + ", y=" + maxY);
        for (int side = -1; side < 6; side++) if (!body.getQuads(state, side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null).isEmpty())
            throw new AssertionError("FEL/SILEX static chunk geometry duplicates its controller renderer");
        PoseStack pose = new PoseStack(); pose.translate(8, 8, 0); pose.scale(16, -16, 16);
        raw = raw.applyTransform(ItemDisplayContext.GUI, pose, false); pose.translate(-.5, -.5, -.5);
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY, iconMaxY = Float.NEGATIVE_INFINITY; int vertices = 0;
        for (var quad : raw.getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null)) {
            int[] data = quad.getVertices(); int stride = data.length / 4;
            for (int i = 0; i < 4; i++) {
                int offset = i * stride;
                var point = new Vector4f(Float.intBitsToFloat(data[offset]), Float.intBitsToFloat(data[offset + 1]), Float.intBitsToFloat(data[offset + 2]), 1).mul(pose.last().pose());
                if (!Float.isFinite(point.x()) || !Float.isFinite(point.y())) throw new AssertionError("Nonfinite laser-machine icon vertex");
                minX = Math.min(minX, point.x()); minY = Math.min(minY, point.y()); maxX = Math.max(maxX, point.x()); iconMaxY = Math.max(iconMaxY, point.y()); vertices++;
            }
        }
        var bounds = new Bounds(minX, minY, maxX, iconMaxY, vertices);
        if (vertices == 0 || minX < 0 || minY < 0 || maxX > 16 || iconMaxY > 16) throw new AssertionError("Laser-machine icon escapes16px slot: " + bounds);
        return bounds;
    }
}
