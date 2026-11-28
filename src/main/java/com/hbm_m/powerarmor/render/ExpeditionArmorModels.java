package com.hbm_m.powerarmor.render;

import com.hbm_m.client.model.AbstractMultipartBakedModel;
import com.hbm_m.interfaces.IArmorLayerConfig;
import com.hbm_m.powerarmor.ExpeditionArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ModelEvent;

final class ExpeditionArmorModels {
    private static final LegacySuitModelSet TAURUN = new LegacySuitModelSet("taurun", ExpeditionArmor.class,
            false, null, "taurun_armor", stack -> ((ExpeditionArmor) stack.getItem()).suit() == ExpeditionArmor.Suit.TAURUN);
    private static final LegacySuitModelSet TRENCHMASTER = new LegacySuitModelSet("trenchmaster", ExpeditionArmor.class,
            "Light", "helmet", null, "trenchmaster_armor", stack -> ((ExpeditionArmor) stack.getItem()).suit() == ExpeditionArmor.Suit.TRENCHMASTER);

    private ExpeditionArmorModels() {}
    static void loaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register("taurun_armor_parts", TAURUN.loader());
        event.register("trenchmaster_armor_parts", TRENCHMASTER.loader());
    }
    static void inventoryModels(ModelEvent.RegisterAdditional event) {
        event.register(TAURUN.getBakedModelLocation());
        event.register(TRENCHMASTER.getBakedModelLocation());
    }

    static final class TaurunLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends AbstractObjArmorLayer<T, M> {
        TaurunLayer(RenderLayerParent<T, M> parent) { super(parent); }
        @Override protected IArmorLayerConfig createConfig() { return TAURUN; }
    }

    static final class TrenchmasterLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends AbstractObjArmorLayer<T, M> {
        TrenchmasterLayer(RenderLayerParent<T, M> parent) { super(parent); }
        @Override protected IArmorLayerConfig createConfig() { return TRENCHMASTER; }
        @Override protected void renderExtraParts(PoseStack pose, MultiBufferSource buffers, int light, EquipmentSlot slot,
                AbstractMultipartBakedModel model, ModelResourceLocation location, boolean crouching) {
            if (slot == EquipmentSlot.HEAD) renderPart(pose, buffers, light, getCachedPart(model, location, "Light"),
                    getParentModel().head, "Light", crouching);
        }
        @Override protected Vec3 getBasePivot(String part, ModelPart bone, boolean crouching) {
            return super.getBasePivot("Light".equals(part) ? "Helmet" : part, bone, crouching);
        }
    }
}
