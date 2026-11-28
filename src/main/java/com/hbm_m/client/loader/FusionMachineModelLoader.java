package com.hbm_m.client.loader;
import com.google.gson.JsonObject;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
/** Exact original mesh groups, with live-only plasma/flanges excluded from item previews. */
public final class FusionMachineModelLoader extends AbstractObjPartModelLoader<SteamFacilityBakedModel>{
    public static final Set<String> TORUS_PARTS=Set.of("Torus","Magnet","Bolts1","Bolts2","Bolts3","Bolts4","Plasma");
    private static final Set<String> ITER_PARTS = Set.of("Windows", "Motors", "Rails", "Toroidal", "Torus", "Solenoid", "Plasma");
    @Override protected Set<String> getPartNames(JsonObject json){String path=json.get("model").getAsString();if(path.endsWith("/iter_exterior.obj"))return ITER_PARTS;if(path.endsWith("/torus.obj"))return TORUS_PARTS;if(path.endsWith("/klystron.obj"))return Set.of("Klystron","Rotor");if(path.endsWith("/collector.obj"))return Set.of("Collector");if(path.endsWith("/boiler_fusion.obj"))return Set.of("Boiler");if(path.endsWith("/coupler.obj"))return Set.of("Coupler");if(path.endsWith("/mhdt.obj"))return Set.of("Turbine","Coils");if(path.endsWith("/breeder_fusion.obj"))return Set.of("Breeder");if(path.endsWith("/icf.obj"))return Set.of("Circle");throw new IllegalArgumentException("Unsupported original fusion model "+path);}
    @Override protected SteamFacilityBakedModel createBakedModel(HashMap<String,BakedModel> parts,ItemTransforms transforms,ResourceLocation id){var names=new java.util.HashSet<>(parts.keySet());names.remove("Base");return new SteamFacilityBakedModel(parts,transforms,names,names.contains("Magnet")?Set.of("Torus","Magnet"):names);}
}
