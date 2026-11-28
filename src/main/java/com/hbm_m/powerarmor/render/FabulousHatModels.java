package com.hbm_m.powerarmor.render;

import com.google.gson.JsonObject;
import com.hbm_m.client.loader.AbstractObjPartModelLoader;
import com.hbm_m.interfaces.IArmorLayerConfig;
import com.hbm_m.interfaces.IArmorModelConfig;
import com.hbm_m.item.protection.FabulousHatItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class FabulousHatModels {
    static final ModelResourceLocation MODEL = new ModelResourceLocation(RefStrings.resourceLocation("nossy_hat_armor"), "inventory");
    private static final Map<String, Material> MATERIALS = Map.of("Helmet",
            new Material(InventoryMenu.BLOCK_ATLAS, RefStrings.resourceLocation("block/armor/nossy_hat")));
    private static final Config CONFIG = new Config();

    private FabulousHatModels() {}

    static AbstractObjPartModelLoader<?> loader() {
        return new AbstractObjPartModelLoader<HatModel>() {
            @Override protected Set<String> getPartNames(JsonObject json) { return MATERIALS.keySet(); }
            @Override protected HatModel createBakedModel(HashMap<String, BakedModel> parts,
                    ItemTransforms transforms, ResourceLocation location) {
                return new HatModel(parts, transforms);
            }
        };
    }

    private static final class Config implements IArmorLayerConfig, IArmorModelConfig {
        @Override public String getArmorTypeId() { return "nossy_hat"; }
        @Override public String getArmorSetId() { return "nossy_hat"; }
        @Override public ModelResourceLocation getBakedModelLocation() { return MODEL; }
        @Override public ModelResourceLocation getBaseModelLocation() { return MODEL; }
        @Override public Map<String, Material> getPartMaterials() { return MATERIALS; }
        @Override public Class<? extends ArmorItem> getArmorItemClass() { return FabulousHatItem.class; }
        @Override public boolean isItemValid(ItemStack stack) { return stack.getItem() instanceof FabulousHatItem; }
        @Override public String[] getPartOrder() { return new String[]{"Helmet"}; }
        @Override public String[] getPartsForType(ArmorItem.Type type) { return getPartOrder(); }
    }

    private static final class HatModel extends AbstractArmorBakedModel {
        HatModel(Map<String, BakedModel> parts, ItemTransforms transforms) {
            super(parts, transforms, CONFIG, ArmorItem.Type.HELMET);
        }
        @Override public HatModel withTransforms(ItemTransforms transforms) { return new HatModel(parts, transforms); }
    }

    static final class Layer<T extends LivingEntity, M extends HumanoidModel<T>> extends AbstractObjArmorLayer<T, M> {
        Layer(RenderLayerParent<T, M> parent) { super(parent); }
        @Override protected IArmorLayerConfig createConfig() { return CONFIG; }
        @Override protected Vec3 getBasePivot(String part, ModelPart bone, boolean crouching) { return Vec3.ZERO; }
    }
}
