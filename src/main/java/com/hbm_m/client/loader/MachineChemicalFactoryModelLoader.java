package com.hbm_m.client.loader;

import com.google.gson.JsonObject;
import com.hbm_m.client.model.MachineChemicalFactoryBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

public final class MachineChemicalFactoryModelLoader extends AbstractObjPartModelLoader<MachineChemicalFactoryBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json) {
        return Set.copyOf(MachineChemicalFactoryBakedModel.PARTS);
    }
    @Override protected MachineChemicalFactoryBakedModel createBakedModel(HashMap<String, BakedModel> parts,
            ItemTransforms transforms, ResourceLocation location) {
        return new MachineChemicalFactoryBakedModel(parts, transforms);
    }
}
