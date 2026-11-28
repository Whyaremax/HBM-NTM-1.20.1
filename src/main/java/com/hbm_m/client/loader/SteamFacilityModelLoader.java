package com.hbm_m.client.loader;

import com.google.gson.JsonObject;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

public final class SteamFacilityModelLoader extends AbstractObjPartModelLoader<SteamFacilityBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json) {
        var names = new LinkedHashSet<String>(); for (var part : json.getAsJsonArray("parts")) names.add(part.getAsString()); return names;
    }
    @Override protected SteamFacilityBakedModel createBakedModel(HashMap<String, BakedModel> parts, ItemTransforms transforms, ResourceLocation id) {
        return new SteamFacilityBakedModel(parts, transforms);
    }
}
