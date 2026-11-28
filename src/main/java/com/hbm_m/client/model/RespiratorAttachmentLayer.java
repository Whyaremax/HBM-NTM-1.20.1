package com.hbm_m.client.model;

import java.util.EnumMap;
import java.util.List;

import com.hbm_m.armormod.item.RespiratorAttachmentItem;
import com.hbm_m.item.protection.FilterCarrier;
import com.hbm_m.item.protection.RespiratorItem.Style;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.mixin.LivingEntityRendererInvoker;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Legacy face attachment, rendered over a normal helmet without replacing its model. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RespiratorAttachmentLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation STANDARD = texture(Style.M65);
    private static final ResourceLocation MONO = texture(Style.MONO);
    private static final List<String> PARTS = List.of("nose", "outlet", "nose_slope", "left_eye", "right_eye", "coupling", "cartridge");
    private final EnumMap<Style, ModelPart> faces = new EnumMap<>(Style.class);

    private RespiratorAttachmentLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) addLayer(event.getSkin(skin));
        for (var type : List.<EntityType<? extends LivingEntity>>of(EntityType.ARMOR_STAND, EntityType.ZOMBIE,
                EntityType.HUSK, EntityType.DROWNED, EntityType.SKELETON, EntityType.STRAY, EntityType.WITHER_SKELETON,
                EntityType.PIGLIN, EntityType.PIGLIN_BRUTE, EntityType.ZOMBIFIED_PIGLIN)) {
            addLayer(event.getRenderer(type));
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addLayer(LivingEntityRenderer<?, ?> renderer) {
        if (renderer != null && renderer.getModel() instanceof HumanoidModel<?>) {
            ((LivingEntityRendererInvoker) renderer).hbm_m$getLayers().add(new RespiratorAttachmentLayer((LivingEntityRenderer) renderer));
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing,
            float limbSwingAmount, float partialTick, float age, float yaw, float pitch) {
        if (entity.isInvisible()) return;
        var mask = FilterCarrier.getMountedMask(entity.getItemBySlot(EquipmentSlot.HEAD));
        if (!(mask.getItem() instanceof RespiratorAttachmentItem attachment)) return;
        Style style = attachment.respiratorStyle();
        ModelPart face = faces.computeIfAbsent(style, RespiratorModels::bakeMountedHead);
        face.copyFrom(getParentModel().head);
        RespiratorModels.updateCartridge(face, mask, style);
        pose.pushPose();
        face.translateAndRotate(pose);
        pose.translate(0, 0, -0.6 / 16.0);
        var vertices = buffers.getBuffer(RenderType.armorCutoutNoCull(style == Style.MONO ? MONO : STANDARD));
        for (String part : PARTS) {
            face.getChild(part).render(pose, vertices, light, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }

    private static ResourceLocation texture(Style style) {
        return RefStrings.resourceLocation("textures/models/respirator/" + style.texture + ".png");
    }
}
