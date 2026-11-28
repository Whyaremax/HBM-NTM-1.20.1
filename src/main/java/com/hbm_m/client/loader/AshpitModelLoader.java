package com.hbm_m.client.loader;
import com.google.gson.JsonObject;import com.hbm_m.client.model.SteamFacilityBakedModel;import java.util.HashMap;import java.util.Set;import net.minecraft.client.renderer.block.model.ItemTransforms;import net.minecraft.client.resources.model.BakedModel;import net.minecraft.resources.ResourceLocation;
/** The original heating-oven mesh, recoloured with the original Ashpit skin; inventory shows Main and Door only. */
public final class AshpitModelLoader extends AbstractObjPartModelLoader<SteamFacilityBakedModel>{
 public static final Set<String> PARTS=Set.of("Main","Door","Inner","InnerBurning");
 @Override protected Set<String> getPartNames(JsonObject json){return PARTS;}
 @Override protected SteamFacilityBakedModel createBakedModel(HashMap<String,BakedModel> parts,ItemTransforms transforms,ResourceLocation id){return new SteamFacilityBakedModel(parts,transforms,PARTS,Set.of("Main","Door"));}
}
