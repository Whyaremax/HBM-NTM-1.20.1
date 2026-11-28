package com.hbm_m.client.model;

import java.util.function.Consumer;
import java.util.function.Supplier;

import com.hbm_m.item.protection.FilterCarrier;
import com.hbm_m.item.protection.RespiratorItem.Style;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Head-space geometry and original UVs from NTM's gas mask, M65 and goggles. */
public final class RespiratorModels {
    private static final boolean VERIFY_RENDER = Boolean.getBoolean("hbm_m.respiratorOnly");
    public static int smokeRenders;
    public static Style smokeStyle;
    public static boolean smokeFilterVisible;
    private RespiratorModels() {}

    public static void initialize(Consumer<IClientItemExtensions> consumer, Supplier<Style> styleSupplier) {
        consumer.accept(new IClientItemExtensions() {
            private HumanoidModel<LivingEntity> model;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                    HumanoidModel<?> original) {
                Style style = styleSupplier.get();
                if (style.texture == null || style == Style.RAG || style == Style.TREATED_RAG) return original;
                if (model == null) model = new HumanoidModel<>(build(style, false).bakeRoot());
                model.setAllVisible(false);
                model.head.visible = true;
                model.head.copyFrom(original.head);
                model.young = original.young;
                model.crouching = original.crouching;
                model.riding = original.riding;
                updateCartridge(model.head, stack, style);
                return model;
            }
        });
    }

    static ModelPart bakeMountedHead(Style style) {
        return build(style, true).bakeRoot().getChild("head");
    }

    static void updateCartridge(ModelPart head, ItemStack stack, Style style) {
        boolean loaded = !FilterCarrier.getFilter(stack).isEmpty();
        if (style != Style.GOGGLES && style != Style.ASH_GOGGLES) head.getChild("cartridge").visible = loaded;
        if (VERIFY_RENDER) {
            smokeStyle = style;
            smokeFilterVisible = loaded;
            smokeRenders++;
        }
    }

    private static LayerDefinition build(Style style, boolean mounted) {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0F);
        PartDefinition head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        switch (style) {
            case STANDARD -> {
                box(head, "face", 0, 0, -4, -8, -4.2F, 8, 8, 3);
                box(head, "left_eye", 22, 0, -3, -5, -4.75F, 2, 2, 1);
                box(head, "right_eye", 22, 0, 1, -5, -4.75F, 2, 2, 1);
                box(head, "strap", 0, 22, -4.15F, -5, -1, 8.3F, 1, 5.2F);
                head.addOrReplaceChild("mouth", CubeListBuilder.create().texOffs(0, 11).mirror()
                        .addBox(0, 0, 0, 2, 2, 2), PartPose.offsetAndRotation(-1, -3, -4.25F, -0.7853982F, 0, 0));
                head.addOrReplaceChild("cartridge", CubeListBuilder.create().texOffs(0, 15).mirror()
                        .addBox(0, 2, -0.5F, 3, 4, 3), PartPose.offsetAndRotation(-1.5F, -3, -4.25F, -0.7853982F, 0, 0));
            }
            case GOGGLES, ASH_GOGGLES -> {
                box(head, "brow", 0, 0, -4.5F, -5, -4.5F, 9, 3, 1);
                box(head, "strap", 0, 4, -4.5F, -5, -3.5F, 9, 2, 5);
                box(head, "left_eye", 20, 0, -3, -4.5F, -5, 2, 2, 1);
                box(head, "right_eye", 26, 0, 1, -4.5F, -5, 2, 2, 1);
                box(head, "back", 0, 11, -4.5F, -5, 0.5F, 9, 1, 4);
            }
            default -> {
                if (!mounted) head.addOrReplaceChild("mask", CubeListBuilder.create().texOffs(0, 0).mirror()
                        .addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.18F)), PartPose.ZERO);
                box(head, "nose", 0, 16, -1.5F, -3.5F, -5, 3, 3, 1);
                rotated(head, "outlet", 0, 20, -1, -3.5F, -5, -0.4799655F, 0, -2, 0, 2, 2, 1);
                rotated(head, "nose_slope", 8, 16, -1.5F, -2, -4, 0.6108652F, 0, 0, -2, 3, 2, 2);
                box(head, "left_eye", 0, 23, -3.5F, -6, -4.3F, 3, 3, 0);
                box(head, "right_eye", 0, 26, 0.5F, -6, -4.3F, 3, 3, 0);
                box(head, "coupling", 6, 20, -1, -3.2F, -6, 2, 2, 1);
                var cartridge = head.addOrReplaceChild("cartridge", CubeListBuilder.create(), PartPose.ZERO);
                rotated(cartridge, "connector", 6, 23, -1, -2, -4, 0.6108652F, 0, 0, -3, 2, 2, 1);
                rotated(cartridge, "filter_core", 18, 21, -1.5F, -2, -4, 0.6108652F, 0, -1, -5, 3, 4, 2);
                rotated(cartridge, "filter_cap", 18, 16, -2, -2, -4, 0.6108652F, 0, -0.5F, -5, 4, 3, 2);
            }
        }
        return LayerDefinition.create(mesh, style == Style.STANDARD || style == Style.GOGGLES || style == Style.ASH_GOGGLES ? 64 : 32, 32);
    }

    private static void box(PartDefinition parent, String name, int u, int v,
            float x, float y, float z, float width, float height, float depth) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).mirror()
                .addBox(x, y, z, width, height, depth), PartPose.ZERO);
    }

    private static void rotated(PartDefinition parent, String name, int u, int v, float pivotX, float pivotY,
            float pivotZ, float rotationX, float x, float y, float z, float width, float height, float depth) {
        parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).mirror()
                .addBox(x, y, z, width, height, depth), PartPose.offsetAndRotation(pivotX, pivotY, pivotZ, rotationX, 0, 0));
    }
}
