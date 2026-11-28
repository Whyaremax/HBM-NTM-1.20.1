package com.hbm_m.powerarmor.render;

import com.hbm_m.client.model.AbstractMultipartBakedModel;
import com.hbm_m.interfaces.IArmorLayerConfig;
import com.hbm_m.powerarmor.RemnantArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ModelEvent;

final class RemnantArmorModels {
    private static final LegacySuitModelSet REMNANTS = new LegacySuitModelSet("rpa", RemnantArmor.class,
            null, null, "rpa_armor", stack -> ((RemnantArmor) stack.getItem()).suit() == RemnantArmor.Suit.REMNANTS,
            Map.of("Fan", "chest", "Glow", "chest"));
    private static final LegacySuitModelSet NCR = new LegacySuitModelSet("ncrpa", RemnantArmor.class,
            "Eyes", "helmet", null, "ncrpa_armor", stack -> ((RemnantArmor) stack.getItem()).suit() == RemnantArmor.Suit.NCR_RANGER);

    private RemnantArmorModels() {}

    static void loaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register("rpa_armor_parts", REMNANTS.loader());
        event.register("ncrpa_armor_parts", NCR.loader());
    }

    static void inventoryModels(ModelEvent.RegisterAdditional event) {
        event.register(REMNANTS.getBakedModelLocation());
        event.register(NCR.getBakedModelLocation());
    }

    static final class RemnantsLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends AbstractObjArmorLayer<T, M> {
        RemnantsLayer(RenderLayerParent<T, M> parent) { super(parent); }
        @Override protected IArmorLayerConfig createConfig() { return REMNANTS; }

        @Override protected void renderExtraParts(PoseStack pose, MultiBufferSource buffers, int light, EquipmentSlot slot,
                                                  AbstractMultipartBakedModel model, ModelResourceLocation location, boolean crouching) {
            if (slot != EquipmentSlot.CHEST) return;
            renderPart(pose, buffers, LightTexture.FULL_BRIGHT, getCachedPart(model, location, "Glow"), getParentModel().body, "Glow", crouching);
            renderPart(pose, buffers, light, getCachedPart(model, location, "Fan"), getParentModel().body, "Fan", crouching);
        }

        @Override protected void transformPart(PoseStack pose, String part) {
            if (!"Fan".equals(part)) return;
            pose.translate(0, 4.875, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-(Util.getMillis() % 720L) / 2F));
            pose.translate(0, -4.875, 0);
        }
    }

    static final class RangerLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends AbstractObjArmorLayer<T, M> {
        RangerLayer(RenderLayerParent<T, M> parent) { super(parent); }
        @Override protected IArmorLayerConfig createConfig() { return NCR; }

        @Override protected void renderExtraParts(PoseStack pose, MultiBufferSource buffers, int light, EquipmentSlot slot,
                                                  AbstractMultipartBakedModel model, ModelResourceLocation location, boolean crouching) {
            if (slot == EquipmentSlot.HEAD) renderPart(pose, buffers, LightTexture.FULL_BRIGHT, getCachedPart(model, location, "Eyes"),
                    getParentModel().head, "Eyes", crouching);
        }

        @Override protected Vec3 getBasePivot(String part, ModelPart bone, boolean crouching) {
            return super.getBasePivot("Eyes".equals(part) ? "Helmet" : part, bone, crouching);
        }
    }
}
