package com.hbm_m.client.loader;

import com.google.gson.JsonObject;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

public final class SoyuzRailPadModelLoader extends AbstractObjPartModelLoader<SteamFacilityBakedModel> {
    private static final Set<String> PARTS = partNames();

    private static Set<String> partNames() {
        var names = new HashSet<>(Set.of("Launchpad", "Carriage", "Rotor", "Mount"));
        for (int i = 1; i <= 5; i++) names.add("Strut" + i);
        for (int row = 1; row <= 4; row++) {
            for (int side = 1; side <= 4; side++) names.add("Wheel_" + row + "_" + side);
        }
        return Set.copyOf(names);
    }

    @Override protected Set<String> getPartNames(JsonObject model) { return PARTS; }
    @Override protected SteamFacilityBakedModel createBakedModel(HashMap<String, BakedModel> parts,
            ItemTransforms transforms, ResourceLocation id) {
        return new SteamFacilityBakedModel(parts, transforms, PARTS, Set.of("Launchpad"));
    }
}
