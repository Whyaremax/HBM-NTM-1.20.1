package com.hbm_m.client.loader;
import com.google.gson.JsonObject;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
/** Here Base is an actual original OBJ group, not the fallback used by other multipart models. */
public final class SolarFacilityModelLoader extends AbstractObjPartModelLoader<SteamFacilityBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json) { return json.get("model").getAsString().contains("solar_mirror") ? Set.of("Base", "Mirror") : Set.of("Base"); }
    @Override protected SteamFacilityBakedModel createBakedModel(HashMap<String, BakedModel> parts, ItemTransforms transforms, ResourceLocation id) { return new SteamFacilityBakedModel(parts, transforms, parts.keySet()); }
}
