package com.hbm_m.client.loader;
import com.google.gson.JsonObject;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
public final class WatzModelLoader extends AbstractObjPartModelLoader<SteamFacilityBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json){return json.get("model").getAsString().contains("pump")?Set.of("Plane"):Set.of("Circle");}
    @Override protected SteamFacilityBakedModel createBakedModel(HashMap<String,BakedModel> parts,ItemTransforms transforms,ResourceLocation id){return new SteamFacilityBakedModel(parts,transforms);}
}
