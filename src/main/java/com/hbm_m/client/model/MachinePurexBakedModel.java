package com.hbm_m.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/** Original 5×5×5 PUREX parts: controller-only world geometry, complete inventory representation. */
public final class MachinePurexBakedModel extends AbstractMultipartBakedModel {
    public static final List<String> PARTS = List.of("Base", "Frame", "Fan", "Pump");
    private final Map<String, List<BakedQuad>> geometry = new HashMap<>();
    private List<BakedQuad> itemQuads;

    public MachinePurexBakedModel(Map<String, BakedModel> parts, ItemTransforms transforms) { super(parts, transforms); }
    @Override protected boolean shouldSkipWorldRendering(@Nullable BlockState state) { return state != null; }
    @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
            ModelData data, @Nullable RenderType type) {
        if (state != null || side != null) return List.of();
        if (itemQuads == null) {
            var combined = new ArrayList<BakedQuad>();
            for (var part : PARTS) combined.addAll(getPartQuads(part));
            itemQuads = List.copyOf(combined);
        }
        return itemQuads;
    }
    public List<BakedQuad> getPartQuads(String name) {
        return geometry.computeIfAbsent(name, key -> {
            var part = getPart(key);
            if (part == null) return List.of();
            var result = new ArrayList<BakedQuad>();
            for (int side = -1; side < 6; side++) result.addAll(part.getQuads(null,
                    side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null));
            return List.copyOf(result);
        });
    }
    @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
        getTransforms().getTransform(context).apply(left, pose);
        // Preserve raw legacy pivots for animation; center only the inventory representation.
        pose.translate(.5, 0, .5);
        return this;
    }
    @Override public void clearCaches() { super.clearCaches(); itemQuads = null; geometry.clear(); }
}
