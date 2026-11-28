package com.hbm_m.powerarmor.render;

import com.hbm_m.client.loader.AbstractObjPartModelLoader;
import com.hbm_m.interfaces.IArmorLayerConfig;
import com.hbm_m.powerarmor.LunarArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;

public final class LunarArmorModels {
    private static final LegacySuitModelSet SUIT = new LegacySuitModelSet("bj", LunarArmor.class, false,
            null, "bj_armor", stack -> !((LunarArmor) stack.getItem()).isWinged());
    private static final LegacySuitModelSet WINGED_SUIT = new LegacySuitModelSet("bj", LunarArmor.class, false,
            "Jetpack", "bj_plate_jetpack", stack -> ((LunarArmor) stack.getItem()).isWinged());
    public static final ModelResourceLocation MODEL = SUIT.getBakedModelLocation();

    private LunarArmorModels() {}

    public static AbstractObjPartModelLoader<?> loader() { return SUIT.loader(); }
    public static AbstractObjPartModelLoader<?> wingedLoader() { return WINGED_SUIT.loader(); }

    public static final class Layer<T extends LivingEntity, M extends HumanoidModel<T>> extends AbstractObjArmorLayer<T, M> {
        public Layer(RenderLayerParent<T, M> parent) { super(parent); }
        @Override protected IArmorLayerConfig createConfig() { return SUIT; }
    }

    public static final class WingedLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends AbstractObjArmorLayer<T, M> {
        public WingedLayer(RenderLayerParent<T, M> parent) { super(parent); }
        @Override protected IArmorLayerConfig createConfig() { return WINGED_SUIT; }

        @Override
        protected void renderExtraParts(PoseStack poses, MultiBufferSource buffers, int light, EquipmentSlot slot,
                                        com.hbm_m.client.model.AbstractMultipartBakedModel multipart,
                                        ModelResourceLocation location, boolean crouching) {
            if (slot == EquipmentSlot.CHEST) {
                var jetpack = getCachedPart(multipart, location, "Jetpack");
                if (jetpack == null && Boolean.getBoolean("hbm_m.clientSmoke")) {
                    throw new AssertionError("The equipped Lunar jetpack has no original mesh");
                }
                renderPart(poses, buffers, light, jetpack, getParentModel().body, "Jetpack", crouching);
            }
        }
    }
}
