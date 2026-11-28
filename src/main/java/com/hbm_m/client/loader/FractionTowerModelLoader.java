package com.hbm_m.client.loader;

import com.google.gson.JsonObject;
import com.hbm_m.client.model.FractionTowerBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

public final class FractionTowerModelLoader extends AbstractObjPartModelLoader<FractionTowerBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json) { return Set.of(FractionTowerBakedModel.BODY); }
    @Override protected FractionTowerBakedModel createBakedModel(HashMap<String, BakedModel> parts,
            ItemTransforms transforms, ResourceLocation location) { return new FractionTowerBakedModel(parts, transforms); }
}
