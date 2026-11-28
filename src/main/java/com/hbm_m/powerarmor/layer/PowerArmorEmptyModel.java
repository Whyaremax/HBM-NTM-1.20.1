package com.hbm_m.powerarmor.layer;

import org.jetbrains.annotations.NotNull;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
//? if forge {
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
//?}

/**
 * A "no-op" armor model.
 *
 * The real geometry for power armor is rendered via {@link AbstractObjArmorLayer} implementations
 * (Forge OBJ pipeline). This model exists only to satisfy vanilla's armor layer expectations.
 */
public class PowerArmorEmptyModel extends HumanoidModel<LivingEntity> {

    //? if forge {
    public static IClientItemExtensions itemExtension() {
        return new IClientItemExtensions() {
            private PowerArmorEmptyModel model;

            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                                   EquipmentSlot slot, HumanoidModel<?> original) {
                if (model == null) {
                    model = new PowerArmorEmptyModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModModelLayers.POWER_ARMOR));
                }
                return model;
            }
        };
    }
    //?}

    public PowerArmorEmptyModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void renderToBuffer(@NotNull PoseStack poseStack, @NotNull VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        // Do nothing. The actual model is rendered via AbstractObjArmorLayer to use Forge's OBJ loader.
    }
}

