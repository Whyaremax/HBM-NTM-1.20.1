package com.hbm_m.client.loader;

import com.google.gson.JsonObject;
import com.hbm_m.client.model.HeatExBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

public final class HeatExModelLoader extends AbstractObjPartModelLoader<HeatExBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json) { return Set.of(HeatExBakedModel.BODY); }
    @Override protected HeatExBakedModel createBakedModel(HashMap<String, BakedModel> parts, ItemTransforms transforms, ResourceLocation location) { return new HeatExBakedModel(parts, transforms); }
}
