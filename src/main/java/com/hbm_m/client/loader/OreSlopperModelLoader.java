package com.hbm_m.client.loader;
import com.google.gson.JsonObject;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
/** Base is an actual original group here, not the loader's synthetic merged fallback. */
public final class OreSlopperModelLoader extends AbstractObjPartModelLoader<SteamFacilityBakedModel>{
    public static final Set<String> PARTS=Set.of("Base","Slider","Hydraulics","Bucket","BladesLeft","BladesRight","Fan");
    @Override protected Set<String> getPartNames(JsonObject json){return PARTS;}
    @Override protected SteamFacilityBakedModel createBakedModel(HashMap<String,BakedModel> parts,ItemTransforms transforms,ResourceLocation id){return new SteamFacilityBakedModel(parts,transforms,PARTS);}
}
