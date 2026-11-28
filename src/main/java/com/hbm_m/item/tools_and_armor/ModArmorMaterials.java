package com.hbm_m.item.tools_and_armor;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Supplier;

public enum ModArmorMaterials implements ArmorMaterial {




    ALLOY("alloy", 40, new int[]{3, 8, 6, 3}, 12,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.ADVANCED_ALLOY).get())),

    STARMETAL("starmetal", 150, new int[]{ 3, 8, 6, 3 }, 100,
            SoundEvents.ARMOR_EQUIP_GOLD, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.STARMETAL).get())),

    SCHRABIDIUM("schrabidium", 100, new int[]{ 3, 8, 6, 3 }, 50,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.SCHRABIDIUM).get())),

    SECURITY("security", 100, new int[]{3, 8, 6, 3}, 15,
            SoundEvents.ARMOR_EQUIP_CHAIN, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_KEVLAR.get())),

    HAZMAT("hazmat", 26, new int[]{ 2, 4, 2, 1 }, 25,
            SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, () -> Ingredient.of(ModItems.HAZMAT_CLOTH.get())),

    HAZMAT_RED("hazmat_red", 60, new int[]{ 2, 5, 4, 1 }, 5,
            SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, () -> Ingredient.of(ModItems.HAZMAT_CLOTH_RED.get())),

    HAZMAT_GREY("hazmat_grey", 60, new int[]{ 2, 5, 4, 1 }, 5,
            SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, () -> Ingredient.of(ModItems.HAZMAT_CLOTH_GREY.get())),

    RESPIRATOR_RAG("respirator_rag", 150, new int[]{ 1, 1, 1, 1 }, 0,
            SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, () -> Ingredient.of(ModItems.RAG.get())),

    PAA("paa", 75, new int[]{ 3, 8, 6, 3 }, 25,
            SoundEvents.ARMOR_EQUIP_GOLD, 1.75f, 0.07f, () -> Ingredient.of(ModItems.PLATE_PAA.get())),

    PAA_MINING("paa_mining", 75, new int[]{ 3, 8, 6, 3 }, 25,
            SoundEvents.ARMOR_EQUIP_GOLD, 1.75f, 0.07f, () -> Ingredient.of(ModItems.PLATE_PAA.get())),

    EUPHEMIUM("euphemium", 15_000_000, new int[]{3, 8, 6, 3}, 100,
            SoundEvents.ARMOR_EQUIP_GENERIC, 0f, 0f, () -> Ingredient.EMPTY),

    LIQUIDATOR("liquidator", 750, new int[]{ 3, 8, 6, 3 }, 10,
            SoundEvents.ARMOR_EQUIP_IRON, 1.5f, 1.0f, () -> Ingredient.of(ModItems.PLATE_LEAD.get())),

    STEEL("steel", 30, new int[]{3, 8, 6, 3}, 5,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.STEEL).get())),

    BALLISTIC_JACKET("jackt", 30, new int[]{3, 8, 6, 3}, 5,
            SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.STEEL).get())),

    BALLISTIC_JACKET_DRIFT("jackt2", 30, new int[]{3, 8, 6, 3}, 5,
            SoundEvents.ARMOR_EQUIP_LEATHER, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.STEEL).get())),

    ZIRCONIUM("zirconium", 1000, new int[]{2, 5, 3, 1}, 1000,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.ZIRCONIUM).get())),

    COBALT("cobalt", 70, new int[]{ 3, 8, 6, 3 }, 60,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.COBALT).get())),

    COMBINE_STEEL("cmb", 60, new int[]{3, 8, 6, 3}, 50,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.COMBINE_STEEL).get())),

    ROBES("robes", 15, new int[]{2, 5, 4, 1}, 12,
            SoundEvents.ARMOR_EQUIP_CHAIN, 0f, 0f, () -> Ingredient.of(net.minecraft.world.item.Items.IRON_INGOT)),

    TAURUN("taurun", 0, new int[]{3, 8, 6, 3}, 10,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_IRON.get())),

    TRENCHMASTER("trenchmaster", 0, new int[]{3, 8, 6, 3}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_IRON.get())),

    T51("t51", 150, new int[]{3, 8, 6, 3}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_ARMOR_TITANIUM.get())),

    AJR("ajr", 150, new int[]{3, 8, 6, 3}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_ARMOR_AJR.get())),

    RPA("rpa", 150, new int[]{3, 8, 6, 3}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_ARMOR_AJR.get())),

    NCRPA("ncrpa", 150, new int[]{3, 8, 6, 3}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_ARMOR_AJR.get())),

    ASBESTOS("asbestos", 20, new int[]{ 1, 4, 3, 1 }, 5,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.ASBESTOS_CLOTH.get())),

    MINING_HELMET("no9", 0, new int[]{3, 0, 0, 0}, 5,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.EMPTY),

    TITANIUM("titanium", 25, new int[]{3, 8, 6, 3}, 9,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.TITANIUM).get())),

    HEV("hev", 150, new int[]{ 3, 8, 6, 3 }, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 2f, 0f, () -> Ingredient.of(ModItems.PLATE_ARMOR_HEV.get())),

    ENVIRONMENT("envsuit", 150, new int[]{3, 8, 6, 3}, 10,
            SoundEvents.ARMOR_EQUIP_IRON, 2f, 0f, () -> Ingredient.of(ModItems.PLATE_ARMOR_HEV.get())),

    FAU("fau", 150, new int[]{3, 8, 6, 3}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_ARMOR_FAU.get())),

    LUNAR("bj", 150, new int[]{3, 8, 6, 3}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_ARMOR_LUNAR.get())),

    DNT("dnt", 150, new int[]{3, 8, 6, 3}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_ARMOR_DNT.get())),

    // The 1.7.10 novelty suit, separate from the powered Nano Suit (legacy dns_*).
    DNT_SCRAP("dnt_scrap", 3, new int[]{1, 1, 1, 1}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.getIngot(ModIngots.DINEUTRONIUM).get())),

    STEAMSUIT("steamsuit", 150, new int[]{3, 8, 6, 3}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f,
            () -> Ingredient.of(ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.DESH).get())),

    DIESELSUIT("dieselsuit", 150, new int[]{3, 8, 6, 3}, 0,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, .25f, () -> Ingredient.of(ModItems.PLATE_COPPER.get())),

    // Legacy Bismuth armor has no powered state.
    BISMUTH("bismuth", 100, new int[]{ 3, 8, 6, 3 }, 100,
            SoundEvents.ARMOR_EQUIP_IRON, 0f, 0f, () -> Ingredient.of(ModItems.PLATE_BISMUTH.get()));





    private final String name;
    private final int durabilityMultiplier;
    private final int[] protectionAmounts;
    private final int enchantmentValue;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;
    private final Supplier<Ingredient> repairIngredient;

    private static final int[] BASE_DURABILITY = { 11, 16, 16, 13 };

    ModArmorMaterials(String name, int durabilityMultiplier, int[] protectionAmounts, int enchantmentValue, SoundEvent equipSound,
                      float toughness, float knockbackResistance, Supplier<Ingredient> repairIngredient) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.protectionAmounts = protectionAmounts;
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repairIngredient = repairIngredient;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type pType) {
        // Use the original leg base for the restored legacy materials without changing existing sets' stats.
        if ((this == PAA || this == PAA_MINING || this == EUPHEMIUM || this == ASBESTOS
                || this == COBALT || this == STARMETAL || this == SCHRABIDIUM
                || this == COMBINE_STEEL || this == ROBES || this == ZIRCONIUM
                || this == STEEL || this == TITANIUM || this == ALLOY || this == SECURITY
                || this == RPA || this == NCRPA || this == BISMUTH || this == T51 || this == AJR
                || this == DNT_SCRAP) && pType == ArmorItem.Type.LEGGINGS)
            return 15 * this.durabilityMultiplier;
        return BASE_DURABILITY[pType.ordinal()] * this.durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type pType) {
        return this.protectionAmounts[pType.ordinal()];
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public SoundEvent getEquipSound() {
        return this.equipSound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return this.repairIngredient.get();
    }

    @Override
    public String getName() {
        return MainRegistry.MOD_ID + ":" + this.name;
    }

    @Override
    public float getToughness() {
        return this.toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return this.knockbackResistance;
    }

}
