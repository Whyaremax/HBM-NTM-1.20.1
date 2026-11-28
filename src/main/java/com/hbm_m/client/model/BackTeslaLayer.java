package com.hbm_m.client.model;

import com.hbm_m.armormod.item.BackTeslaItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.mixin.LivingEntityRendererInvoker;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RefStrings.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BackTeslaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation MODEL = RefStrings.resourceLocation("entity/back_tesla");
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    public static int renderedFrames;

    private BackTeslaLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) { super(renderer); }

    @SubscribeEvent public static void registerModel(ModelEvent.RegisterAdditional event) { event.register(MODEL); }

    @SubscribeEvent public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) ((LivingEntityRendererInvoker) renderer).hbm_m$getLayers().add(new BackTeslaLayer(renderer));
        }
    }

    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
            float limbSwing, float limbAmount, float partial, float age, float yaw, float pitch) {
        if (player.isInvisible() || !BackTeslaItem.isFitted(player.getItemBySlot(EquipmentSlot.CHEST))) return;
        var manager = Minecraft.getInstance().getModelManager();
        var model = manager.getModel(MODEL);
        if (model == manager.getMissingModel()) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.translate(0, 0, .06);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        AbstractObjArmorLayer.drawAtlasPart(pose, buffers, model, light);
        pose.popPose();
        if (SMOKE) renderedFrames++;
    }
}
