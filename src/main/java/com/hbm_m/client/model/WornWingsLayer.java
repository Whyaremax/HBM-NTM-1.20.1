package com.hbm_m.client.model;

import com.hbm_m.armormod.item.WingsItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.mixin.LivingEntityRendererInvoker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Original four articulated pieces, baked once and drawn against the modern player torso pose. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WornWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelResourceLocation MODEL = new ModelResourceLocation(RefStrings.resourceLocation("wings_murk_worn"), "inventory");
    private static final RenderType TYPE = RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS);
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    public static int renderedFrames;
    public static boolean lastMurky;

    private WornWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @SubscribeEvent public static void bake(ModelEvent.RegisterAdditional event) { event.register(MODEL); }
    @SubscribeEvent public static void layers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) ((LivingEntityRendererInvoker) renderer).hbm_m$getLayers().add(new WornWingsLayer(renderer));
        }
    }

    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
            float limbSwing, float limbAmount, float partial, float age, float yaw, float pitch) {
        if (player.isInvisible()) return;
        var wings = WingsItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
        if (wings == null || !(Minecraft.getInstance().getModelManager().getModel(MODEL) instanceof SteamFacilityBakedModel model)) return;
        float baseAngle, tipAngle;
        if (wings.murky) {
            baseAngle = player.onGround() ? 20F : (float) (Math.sin(age * .2D) * 20D);
            tipAngle = player.onGround() ? 160F : (float) (Math.sin(age * .2D - Math.PI * .5D) * 50D + 30D);
        } else {
            boolean descending = player.getY() - player.yOld < -.1D || player.getDeltaMovement().y < -.1D;
            baseAngle = player.onGround() || !descending ? 30F : 0F;
            tipAngle = player.onGround() ? -30F : descending ? 10F : 20F;
        }
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.scale(1F / 16F, 1F / 16F, 1F / 16F);
        pose.translate(0, -2, 0);
        var out = buffers.getBuffer(TYPE);
        drawWing(pose, out, light, model, "LeftBase", "LeftTip", 1, baseAngle, tipAngle);
        drawWing(pose, out, light, model, "RightBase", "RightTip", -1, baseAngle, tipAngle);
        pose.popPose();
        if (SMOKE && model.part("LeftBase").size() > 0 && model.part("RightBase").size() > 0
                && model.part("LeftTip").size() > 0 && model.part("RightTip").size() > 0) {
            renderedFrames++;
            lastMurky = wings.murky;
        }
    }

    private static void drawWing(PoseStack pose, VertexConsumer out, int light, SteamFacilityBakedModel model,
                                 String base, String tip, int side, float baseAngle, float tipAngle) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-side * 10F));
        pose.translate(side, 5, 3);
        pose.mulPose(Axis.YP.rotationDegrees(side * baseAngle * .5F));
        pose.mulPose(Axis.ZP.rotationDegrees(side * (baseAngle + 5F)));
        pose.mulPose(Axis.XP.rotationDegrees(45F));
        pose.mulPose(Axis.ZP.rotationDegrees(side * baseAngle));
        pose.translate(-side, -5, -3);
        draw(pose, out, light, model, base);
        pose.translate(side * 16, 5, 2);
        pose.mulPose(Axis.YP.rotationDegrees(side * tipAngle));
        pose.mulPose(Axis.ZP.rotationDegrees(side * (tipAngle * .25F + 5F)));
        pose.translate(-side * 16, -5, -2);
        draw(pose, out, light, model, tip);
        pose.popPose();
    }

    private static void draw(PoseStack pose, VertexConsumer out, int light, SteamFacilityBakedModel model, String part) {
        for (var quad : model.part(part))
            out.putBulkData(pose.last(), quad, 1F, 1F, 1F, 1F, light, OverlayTexture.NO_OVERLAY, true);
    }
}
