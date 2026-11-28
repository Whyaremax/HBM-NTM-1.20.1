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

/** Original steam-facility OBJ parts: raw pivots retained for controller-only animation. */
public final class SteamFacilityBakedModel extends AbstractMultipartBakedModel {
    private final List<String> names;
    private final List<String> inventoryNames;
    private final Map<String, List<BakedQuad>> geometry = new HashMap<>();
    private List<BakedQuad> combined;
    public SteamFacilityBakedModel(Map<String, BakedModel> parts, ItemTransforms transforms) {
        this(parts, transforms, parts.keySet().stream().filter(name -> !name.equals("Base")).collect(java.util.stream.Collectors.toSet()));
    }
    public SteamFacilityBakedModel(Map<String, BakedModel> parts, ItemTransforms transforms, java.util.Set<String> originalParts) {
        this(parts,transforms,originalParts,originalParts);
    }
    /** Fusion inventory previews intentionally omit live plasma and disconnected flange bolts. */
    public SteamFacilityBakedModel(Map<String,BakedModel> parts,ItemTransforms transforms,java.util.Set<String> originalParts,java.util.Set<String> inventoryParts){
        super(parts,transforms);names=originalParts.stream().sorted().toList();inventoryNames=inventoryParts.stream().filter(originalParts::contains).sorted().toList();
    }
    public List<String> partNames() { return names; }
    @Override protected boolean shouldSkipWorldRendering(@Nullable BlockState state) { return state != null; }
    public List<BakedQuad> part(String name) {
        return geometry.computeIfAbsent(name, key -> {
            var result = new ArrayList<BakedQuad>(); var model = getPart(key);
            if (model != null) for (int side = -1; side < 6; side++) result.addAll(model.getQuads(null,
                    side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null));
            return List.copyOf(result);
        });
    }
    @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType type) {
        if (state != null || side != null) return List.of();
        if (combined == null) { var result = new ArrayList<BakedQuad>(); for (var name : inventoryNames) result.addAll(part(name)); combined = List.copyOf(result); }
        return combined;
    }
    @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
        getTransforms().getTransform(context).apply(left, pose); pose.translate(.5, 0, .5); return this;
    }
    @Override public void clearCaches() { super.clearCaches(); combined = null; geometry.clear(); }
}
