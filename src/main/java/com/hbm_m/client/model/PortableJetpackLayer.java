package com.hbm_m.client.model;

import com.hbm_m.armormod.item.ModularJetpackItem;
import com.hbm_m.armormod.item.ModularJetpackItem.Part;
import com.hbm_m.armormod.item.PortableJetpackItem;
import com.hbm_m.armormod.item.PortableJetpackItem.Profile;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.mixin.LivingEntityRendererInvoker;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The original ModelJetPack's part positions and 32x32 UVs, attached to the modern torso pose. */
@Mod.EventBusSubscriber(modid = RefStrings.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PortableJetpackLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation MODULAR_MODEL = RefStrings.resourceLocation("armor/jetpack_modular");
    private static final EnumMap<Profile, ResourceLocation> TEXTURES = new EnumMap<>(Profile.class);
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    public static int renderedFrames;
    public static Profile lastRendered;
    public static final java.util.Set<String> smokeModularParts = new java.util.HashSet<>();
    static {
        for (var profile : Profile.values()) if (profile != Profile.MODULAR)
            TEXTURES.put(profile, RefStrings.resourceLocation("textures/models/jetpack_" + profile.id + ".png"));
    }
    private final ModelPart pack;

    private PortableJetpackLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
        var mesh = new MeshDefinition();
        var boxes = CubeListBuilder.create().mirror()
                .texOffs(12, 10).addBox(-2, 3, 0, 4, 6, 1)
                .texOffs(0, 0).addBox(.5F, 2, .5F, 3, 8, 3)
                .texOffs(0, 11).addBox(-3.5F, 2, .5F, 3, 8, 3)
                .texOffs(0, 22).addBox(1, 1, 1, 2, 1, 2)
                .texOffs(0, 25).addBox(-3, 1, 1, 2, 1, 2)
                .texOffs(8, 22).addBox(1, 9.5F, 1, 2, 1, 2)
                .texOffs(8, 25).addBox(-3, 9.5F, 1, 2, 1, 2)
                .texOffs(12, 0).addBox(.5F, 10.5F, .5F, 3, 2, 3)
                .texOffs(12, 5).addBox(-3.5F, 10.5F, .5F, 3, 2, 3);
        mesh.getRoot().addOrReplaceChild("pack", boxes, PartPose.offset(0, 0, 3));
        pack = LayerDefinition.create(mesh, 32, 32).bakeRoot().getChild("pack");
    }

    @SubscribeEvent public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) ((LivingEntityRendererInvoker) renderer).hbm_m$getLayers().add(new PortableJetpackLayer(renderer));
        }
    }

    @SubscribeEvent public static void addModels(ModelEvent.RegisterAdditional event) {
        event.register(MODULAR_MODEL);
    }

    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
            float limbSwing, float limbAmount, float partial, float age, float yaw, float pitch) {
        if (player.isInvisible()) return;
        var equipped = PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
        if (equipped == null) return;
        var profile = equipped.item().profile;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        if (profile == Profile.MODULAR) {
            if (!renderModular(pose, buffers, light, ModularJetpackItem.loadout(equipped.pack()))) {
                pose.popPose();
                return;
            }
        } else pack.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURES.get(profile))), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        if (SMOKE) { renderedFrames++; lastRendered = profile; }
    }

    private static boolean renderModular(PoseStack pose, MultiBufferSource buffers, int light, ModularJetpackItem.Loadout loadout) {
        if (!(Minecraft.getInstance().getModelManager().getModel(MODULAR_MODEL) instanceof SteamFacilityBakedModel model)
                || model.part("Base").isEmpty()) return false;
        pose.translate(0, 0, .06);
        pose.scale(.0625F, .0625F, .0625F);
        if (SMOKE) smokeModularParts.clear();
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
        var transform = pose.last();
        draw(model, "Base", transform, out, light);
        if (loadout.tank() != null) {
            draw(model, "Tank", transform, out, light);
            if (loadout.extension()) draw(model, "ExtensionTanks", transform, out, light);
        }
        if (loadout.thruster() != null) draw(model, loadout.thruster() == Part.THRUSTER_LARGE ? "ThrusterLarge" : "Thrusters", transform, out, light);
        if (loadout.control() == Part.STABILIZER) draw(model, "Stabilizer", transform, out, light);
        else if (loadout.control() == Part.WINGS) {
            draw(model, "WingLeft", transform, out, light);
            draw(model, "WingRight", transform, out, light);
        }
        return true;
    }

    private static void draw(SteamFacilityBakedModel model, String name, PoseStack.Pose pose,
            com.mojang.blaze3d.vertex.VertexConsumer out, int light) {
        var quads = model.part(name);
        for (var quad : quads) out.putBulkData(pose, quad, 1F, 1F, 1F, 1F, light, OverlayTexture.NO_OVERLAY, true);
        if (SMOKE && !quads.isEmpty()) smokeModularParts.add(name);
    }
}
