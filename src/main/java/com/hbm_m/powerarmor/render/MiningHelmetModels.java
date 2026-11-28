package com.hbm_m.powerarmor.render;

import com.google.gson.JsonObject;
import com.hbm_m.client.loader.AbstractObjPartModelLoader;
import com.hbm_m.client.model.AbstractMultipartBakedModel;
import com.hbm_m.interfaces.IArmorLayerConfig;
import com.hbm_m.interfaces.IArmorModelConfig;
import com.hbm_m.item.protection.MiningHelmetItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class MiningHelmetModels {
    public static final ModelResourceLocation MODEL = new ModelResourceLocation(RefStrings.resourceLocation("no9_armor"), "inventory");
    private static final Map<String, Material> MATERIALS = Map.of(
            "Helmet", material("block/armor/no9_helmet"), "Insignia", material("block/armor/no9_insignia"),
            "Flame", material("block/armor/no9_flame"));
    private static final Config CONFIG = new Config();
    private MiningHelmetModels() {}

    private static Material material(String path) {
        return new Material(InventoryMenu.BLOCK_ATLAS, RefStrings.resourceLocation(path));
    }

    public static void hideVanilla(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                                                                    HumanoidModel<?> original) {
                original.setAllVisible(false);
                return original;
            }
        });
    }

    public static AbstractObjPartModelLoader<?> loader() { return new Loader(); }

    private static final class Config implements IArmorLayerConfig, IArmorModelConfig {
        @Override public String getArmorTypeId() { return "no9"; }
        @Override public String getArmorSetId() { return "no9"; }
        @Override public ModelResourceLocation getBakedModelLocation() { return MODEL; }
        @Override public ModelResourceLocation getBaseModelLocation() { return MODEL; }
        @Override public Map<String, Material> getPartMaterials() { return MATERIALS; }
        @Override public Class<? extends ArmorItem> getArmorItemClass() { return MiningHelmetItem.class; }
        @Override public boolean isItemValid(ItemStack stack) { return stack.getItem() instanceof MiningHelmetItem; }
        @Override public String[] getPartOrder() { return new String[]{"Helmet", "Insignia", "Flame"}; }
        @Override public String[] getPartsForType(ArmorItem.Type type) { return new String[]{"Helmet", "Insignia"}; }
    }

    private static final class Loader extends AbstractObjPartModelLoader<HelmetModel> {
        @Override protected Set<String> getPartNames(JsonObject json) { return MATERIALS.keySet(); }
        @Override protected HelmetModel createBakedModel(HashMap<String, BakedModel> parts, ItemTransforms transforms,
                                                         ResourceLocation location) {
            return new HelmetModel(parts, transforms);
        }
    }

    private static final class HelmetModel extends AbstractArmorBakedModel {
        HelmetModel(Map<String, BakedModel> parts, ItemTransforms transforms) {
            super(parts, transforms, CONFIG, ArmorItem.Type.HELMET);
        }
        @Override public HelmetModel withTransforms(ItemTransforms transforms) { return new HelmetModel(parts, transforms); }
    }

    public static final class Layer<T extends LivingEntity, M extends HumanoidModel<T>> extends AbstractObjArmorLayer<T, M> {
        public Layer(RenderLayerParent<T, M> parent) { super(parent); }
        @Override protected IArmorLayerConfig createConfig() { return CONFIG; }
        @Override protected Vec3 getBasePivot(String part, ModelPart bone, boolean crouching) { return Vec3.ZERO; }
        @Override protected void renderExtraParts(PoseStack poses, MultiBufferSource buffers, int light, EquipmentSlot slot,
                                                   AbstractMultipartBakedModel model, ModelResourceLocation location,
                                                   boolean crouching, ItemStack stack) {
            if (slot != EquipmentSlot.HEAD) return;
            renderPart(poses, buffers, light, getCachedPart(model, location, "Insignia"), getParentModel().head, "Insignia", crouching);
            if (MiningHelmetItem.isLampOn(stack))
                renderPart(poses, buffers, LightTexture.FULL_BRIGHT, getCachedPart(model, location, "Flame"),
                        getParentModel().head, "Flame", crouching);
        }
    }
}
