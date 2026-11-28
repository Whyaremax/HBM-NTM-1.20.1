package com.hbm_m.powerarmor.render;

import com.hbm_m.client.loader.AbstractObjPartModelLoader;
import com.hbm_m.interfaces.IArmorLayerConfig;
import com.hbm_m.powerarmor.SteamSuitArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public final class SteamSuitModels {
    private static final LegacySuitModelSet SUIT = new LegacySuitModelSet("steamsuit", SteamSuitArmor.class, false);
    public static final ModelResourceLocation MODEL = SUIT.getBakedModelLocation();

    private SteamSuitModels() {}

    public static AbstractObjPartModelLoader<?> loader() { return SUIT.loader(); }

    public static final class Layer<T extends LivingEntity, M extends HumanoidModel<T>> extends AbstractObjArmorLayer<T, M> {
        public Layer(RenderLayerParent<T, M> parent) { super(parent); }
        @Override protected IArmorLayerConfig createConfig() { return SUIT; }
    }
}
