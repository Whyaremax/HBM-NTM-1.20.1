package com.hbm_m.client.render.entity;

import com.hbm_m.entity.mob.CyberCrabEntity;
import com.hbm_m.lib.RefStrings;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class CyberCrabRenderer extends MobRenderer<CyberCrabEntity, CyberCrabRenderer.Model> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(RefStrings.resourceLocation("cyber_crab"), "main");
    private static final ResourceLocation SKIN = RefStrings.resourceLocation("textures/entity/cyber_crab.png");

    public CyberCrabRenderer(EntityRendererProvider.Context context) { super(context, new Model(context.bakeLayer(LAYER)), .28F); }
    @Override public ResourceLocation getTextureLocation(CyberCrabEntity crab) { return SKIN; }

    public static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var body = CubeListBuilder.create().mirror().texOffs(1, 1).addBox(-2, -3, -2, 4, 1, 4)
                .texOffs(17, 1).addBox(-2, -4, -3, 4, 1, 6).texOffs(33, 1).addBox(-1.5F, -5, -1.5F, 3, 1, 3)
                .texOffs(49, 1).addBox(-2, -4.5F, -1, 4, 1, 2).texOffs(1, 9).addBox(-3, -4, -2, 6, 1, 4)
                .texOffs(1, 25).addBox(-1, -4.5F, -2, 2, 1, 4).texOffs(17, 25).addBox(-2.5F, -3.5F, -1.5F, 5, 1, 3)
                .texOffs(33, 25).addBox(-1.5F, -3.5F, -2.5F, 3, 1, 5);
        var center = mesh.getRoot().addOrReplaceChild("center", body, PartPose.offsetAndRotation(0, 24, 0, 0, -Mth.HALF_PI, 0));
        int[][] uv = {{25, 9, 33, 17, 17, 1}, {41, 9, 57, 9, 33, 9},
                      {1, 17, 41, 17, 49, 9}, {17, 17, 49, 17, 9, 17}};
        float[] fangs = {-40F, 50F, -130F, 140F};
        for (int i = 0; i < 4; i++) {
            var leg = center.addOrReplaceChild("leg" + i, CubeListBuilder.create(), PartPose.offset(0, -3, 0));
            leg.addOrReplaceChild("limb", CubeListBuilder.create().mirror().texOffs(uv[i][0], uv[i][1])
                    .addBox(-.5F, 0, 2, 1, 1, 3), PartPose.rotation(-10F * Mth.DEG_TO_RAD, 0, 0));
            leg.addOrReplaceChild("foot", CubeListBuilder.create().mirror().texOffs(uv[i][2], uv[i][3])
                    .addBox(-.5F, 1, 4, 1, 3, 1), PartPose.rotation(10F * Mth.DEG_TO_RAD, 0, 0));
            center.addOrReplaceChild("fang" + i, CubeListBuilder.create().mirror().texOffs(uv[i][4], uv[i][5])
                    .addBox(-.5F, 0, 1.5F, 1, 1, 1), PartPose.offsetAndRotation(0, -3, 0, -25F * Mth.DEG_TO_RAD, fangs[i] * Mth.DEG_TO_RAD, 0));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    public static final class Model extends HierarchicalModel<CyberCrabEntity> {
        private final ModelPart root;
        private final ModelPart[] legs = new ModelPart[4];
        Model(ModelPart root) {
            this.root = root;
            for (int i = 0; i < 4; i++) legs[i] = root.getChild("center").getChild("leg" + i);
        }
        @Override public ModelPart root() { return root; }
        @Override public void setupAnim(CyberCrabEntity crab, float stride, float amount, float time, float yaw, float pitch) {
            float walk = Mth.cos(stride * 1.3324F) * -.6F * amount;
            legs[0].yRot = Mth.PI * .25F + walk;
            legs[1].yRot = -Mth.PI * .25F - walk;
            legs[2].yRot = -Mth.PI * .75F - walk;
            legs[3].yRot = Mth.PI * .75F + walk;
        }
    }
}
