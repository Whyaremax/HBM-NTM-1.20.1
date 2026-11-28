package com.hbm_m.client.model;
import com.hbm_m.block.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector4f;
/** Actual original grey barrel geometry/texture and transformed16px inventory bounds. */
public final class StorageDrumModelChecks {
    private StorageDrumModelChecks() {}
    public record Bounds(float minX, float minY, float maxX, float maxY, int vertices) {}
    public static Bounds verify(Minecraft client) {
        var state = ModBlocks.MACHINE_STORAGE_DRUM.get().defaultBlockState();
        var raw = client.getItemRenderer().getModel(new ItemStack(ModBlocks.MACHINE_STORAGE_DRUM.get()), client.level, client.player, 0);
        var world = client.getBlockRenderer().getBlockModel(state);
        if (!(raw instanceof StorageDrumBakedModel item) || !(world instanceof StorageDrumBakedModel body)
                || item.geometry().isEmpty() || body.geometry().isEmpty()) throw new AssertionError("Storage drum lost its original plain-barrel model");
        var texture = ResourceLocation.fromNamespaceAndPath("hbm_m", "block/machine/drum_gray");
        for (var model : new StorageDrumBakedModel[]{item, body}) for (var quad : model.geometry()) if (!quad.getSprite().contents().name().equals(texture))
            throw new AssertionError("Storage drum uses a missing/incorrect original grey texture");
        for (int side = -1; side < 6; side++) if (!body.getQuads(state, side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null).isEmpty())
            throw new AssertionError("Storage drum world geometry is rendered twice");
        PoseStack pose = new PoseStack(); pose.translate(8, 8, 0); pose.scale(16, -16, 16); raw = raw.applyTransform(ItemDisplayContext.GUI, pose, false); pose.translate(-.5, -.5, -.5);
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY; int vertices = 0;
        for (var quad : raw.getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null)) {
            int[] data = quad.getVertices(); int stride = data.length / 4;
            for (int i = 0; i < 4; i++) { int offset = i * stride;
                var point = new Vector4f(Float.intBitsToFloat(data[offset]), Float.intBitsToFloat(data[offset + 1]), Float.intBitsToFloat(data[offset + 2]), 1).mul(pose.last().pose());
                if (!Float.isFinite(point.x()) || !Float.isFinite(point.y())) throw new AssertionError("Nonfinite storage-drum icon vertex");
                minX = Math.min(minX, point.x()); minY = Math.min(minY, point.y()); maxX = Math.max(maxX, point.x()); maxY = Math.max(maxY, point.y()); vertices++; }
        }
        var result = new Bounds(minX, minY, maxX, maxY, vertices);
        if (vertices == 0 || minX < 0 || minY < 0 || maxX > 16 || maxY > 16) throw new AssertionError("Storage-drum icon escapes16px slot: " + result); return result;
    }
}
