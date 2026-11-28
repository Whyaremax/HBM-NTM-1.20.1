package com.hbm_m.powerarmor.render;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import com.google.gson.JsonObject;
import com.hbm_m.client.loader.AbstractObjPartModelLoader;
import com.hbm_m.interfaces.IArmorLayerConfig;
import com.hbm_m.interfaces.IArmorModelConfig;
import com.hbm_m.lib.RefStrings;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/** Common OBJ parts and legacy registry suffixes shared by these humanoid suits. */
final class LegacySuitModelSet implements IArmorLayerConfig, IArmorModelConfig {
    private static final String[] PLAIN_HEAD = {"Helmet"};
    private static final String[] CHEST = {"Chest", "RightArm", "LeftArm"};
    private static final String[] LEGS = {"RightLeg", "LeftLeg"}, FEET = {"RightBoot", "LeftBoot"};
    private final String id;
    private final Class<? extends ArmorItem> armorClass;
    private final ModelResourceLocation model;
    private final Map<String, Material> materials;
    private final String[] head, chest, order;
    private final Predicate<ItemStack> matchesVariant;

    LegacySuitModelSet(String id, Class<? extends ArmorItem> armorClass, boolean lamps) {
        this(id, armorClass, lamps, false);
    }

    LegacySuitModelSet(String id, Class<? extends ArmorItem> armorClass, boolean lamps, boolean cassette) {
        this(id, armorClass, lamps, cassette ? "Cassette" : null, id + "_armor", stack -> true);
    }

    LegacySuitModelSet(String id, Class<? extends ArmorItem> armorClass, boolean lamps, String chestAttachment,
                       String modelPath, Predicate<ItemStack> matchesVariant) {
        this(id, armorClass, lamps ? "Lamps" : null, lamps ? "lamps" : null, chestAttachment, modelPath, matchesVariant);
    }

    LegacySuitModelSet(String id, Class<? extends ArmorItem> armorClass, String headAttachment, String headTexture,
                       String chestAttachment, String modelPath, Predicate<ItemStack> matchesVariant) {
        this(id, armorClass, headAttachment, headTexture, modelPath, matchesVariant, chestAttachment == null
                ? Map.of() : Map.of(chestAttachment, chestAttachment.toLowerCase(java.util.Locale.ROOT)));
    }

    LegacySuitModelSet(String id, Class<? extends ArmorItem> armorClass, String headAttachment, String headTexture,
                       String modelPath, Predicate<ItemStack> matchesVariant, Map<String, String> chestAttachments) {
        this.id = id;
        this.armorClass = armorClass;
        this.model = new ModelResourceLocation(RefStrings.resourceLocation(modelPath), "inventory");
        this.matchesVariant = matchesVariant;
        this.head = headAttachment == null ? PLAIN_HEAD : new String[]{"Helmet", headAttachment};
        var chestOrder = new java.util.ArrayList<>(java.util.List.of(CHEST));
        chestOrder.addAll(chestAttachments.keySet().stream().sorted().toList());
        this.chest = chestOrder.toArray(String[]::new);
        var parts = new LinkedHashMap<String, Material>();
        parts.put("Helmet", texture("helmet"));
        if (headAttachment != null) parts.put(headAttachment, texture(headTexture));
        parts.put("Chest", texture("chest"));
        chestAttachments.keySet().stream().sorted().forEach(part -> parts.put(part, texture(chestAttachments.get(part))));
        for (String arm : new String[]{"RightArm", "LeftArm"}) parts.put(arm, texture("arm"));
        for (String leg : LEGS) parts.put(leg, texture("leg"));
        for (String boot : FEET) parts.put(boot, texture("leg"));
        this.materials = Map.copyOf(parts);
        this.order = parts.keySet().toArray(String[]::new);
    }

    private Material texture(String part) {
        return new Material(InventoryMenu.BLOCK_ATLAS, RefStrings.resourceLocation("block/armor/" + id + "_" + part));
    }

    AbstractObjPartModelLoader<?> loader() { return new SuitLoader(); }

    private final class SuitLoader extends AbstractObjPartModelLoader<SuitModel> {
        @Override
        protected Set<String> getPartNames(JsonObject json) { return materials.keySet(); }

        @Override
        protected SuitModel createBakedModel(HashMap<String, BakedModel> parts, ItemTransforms transforms, ResourceLocation location) {
            String path = location.getPath();
            var type = path.endsWith("_plate") || path.endsWith("_plate_jetpack") ? ArmorItem.Type.CHESTPLATE
                    : path.endsWith("_legs") ? ArmorItem.Type.LEGGINGS : AbstractArmorBakedModel.resolveItemArmorType(location);
            return new SuitModel(parts, transforms, type, "gun_pa_melee".equals(path) && "ncrpa".equals(id));
        }
    }

    private final class SuitModel extends AbstractArmorBakedModel {
        private final boolean controller;
        SuitModel(Map<String, BakedModel> parts, ItemTransforms transforms, ArmorItem.Type type, boolean controller) {
            super(parts, transforms, LegacySuitModelSet.this, type);
            this.controller = controller;
        }

        @Override
        protected String[] itemParts() { return controller ? new String[]{"LeftArm", "RightArm"} : super.itemParts(); }

        @Override
        public SuitModel withTransforms(ItemTransforms transforms) { return new SuitModel(parts, transforms, itemArmorType, controller); }
    }

    @Override public String getArmorTypeId() { return id; }
    @Override public String getArmorSetId() { return id; }
    @Override public ModelResourceLocation getBakedModelLocation() { return model; }
    @Override public ModelResourceLocation getBaseModelLocation() { return model; }
    @Override public Map<String, Material> getPartMaterials() { return materials; }
    @Override public Class<? extends ArmorItem> getArmorItemClass() { return armorClass; }
    @Override public boolean isItemValid(ItemStack stack) {
        return armorClass.isInstance(stack.getItem()) && matchesVariant.test(stack);
    }
    @Override public String[] getPartOrder() { return order; }
    @Override public String[] getPartsForType(ArmorItem.Type type) {
        if (type == null) return order;
        return switch (type) {
            case HELMET -> head;
            case CHESTPLATE -> chest;
            case LEGGINGS -> LEGS;
            case BOOTS -> FEET;
        };
    }
}
