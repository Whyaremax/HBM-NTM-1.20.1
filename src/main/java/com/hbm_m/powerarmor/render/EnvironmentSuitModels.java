package com.hbm_m.powerarmor.render;

import com.hbm_m.client.loader.AbstractObjPartModelLoader;
import com.hbm_m.client.model.AbstractMultipartBakedModel;
import com.hbm_m.interfaces.IArmorLayerConfig;
import com.hbm_m.powerarmor.EnvironmentSuitArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class EnvironmentSuitModels {
    private static final LegacySuitModelSet SUIT = new LegacySuitModelSet("envsuit", EnvironmentSuitArmor.class, true);
    public static final ModelResourceLocation MODEL = SUIT.getBakedModelLocation();

    private EnvironmentSuitModels() {}

    public static AbstractObjPartModelLoader<?> loader() { return SUIT.loader(); }

    public static final class Layer<T extends LivingEntity, M extends HumanoidModel<T>> extends AbstractObjArmorLayer<T, M> {
        public Layer(RenderLayerParent<T, M> parent) { super(parent); }
        @Override protected IArmorLayerConfig createConfig() { return SUIT; }

        @Override
        protected void renderExtraParts(PoseStack poses, MultiBufferSource buffers, int light, EquipmentSlot slot,
                                        AbstractMultipartBakedModel model, ModelResourceLocation location, boolean crouching) {
            if (slot != EquipmentSlot.HEAD) return;
            renderPart(poses, buffers, LightTexture.FULL_BRIGHT, getCachedPart(model, location, "Lamps"),
                    getParentModel().head, "Lamps", crouching);
        }

        @Override
        protected Vec3 getBasePivot(String part, ModelPart bone, boolean crouching) {
            return super.getBasePivot("Lamps".equals(part) ? "Helmet" : part, bone, crouching);
        }

        @Override
        protected RenderType armorRenderType(String part, Material material) {
            return "Helmet".equals(part) ? RenderType.entityTranslucent(material.atlasLocation())
                    : super.armorRenderType(part, material);
        }
    }
}
