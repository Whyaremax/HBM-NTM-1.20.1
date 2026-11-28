package com.hbm_m.recipe;

import com.hbm_m.inventory.material.MaterialStack;
import com.hbm_m.inventory.material.MaterialType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.*;

public class CrucibleSmeltingRecipes {

    /** Exact volume per item; legacy quanta become ninths of a modern mB. */
    public record SmeltingEntry(Ingredient input, MaterialType output, int amountNumerator, int amountDenominator) {
        public SmeltingEntry {
            if (input == null || output == null || amountNumerator <= 0 || amountDenominator <= 0 || 9 % amountDenominator != 0)
                throw new IllegalArgumentException("Unsupported crucible material yield");
        }
        public SmeltingEntry(Ingredient input, MaterialType output, int amountMb) { this(input, output, amountMb, 1); }
        public int amountMb() { return amountNumerator / amountDenominator; }
        public long amountNinths() { return (long) amountNumerator * (9 / amountDenominator); }
        public int exactInputCount() { return amountDenominator / gcd(amountNumerator, amountDenominator); }
        public int exactOutputMb() { return amountNumerator / gcd(amountNumerator, amountDenominator); }
        private static int gcd(int a, int b) { while (b != 0) { int c = a % b; a = b; b = c; } return a; }
    }

    private static final List<SmeltingEntry> RECIPES = new ArrayList<>();

    public static void register(Ingredient input, MaterialType mat, int mb) {
        RECIPES.add(new SmeltingEntry(input, mat, mb));
    }

    public static void registerFraction(Ingredient input, MaterialType material, int numerator, int denominator) {
        RECIPES.add(new SmeltingEntry(input, material, numerator, denominator));
    }

    public static @org.jetbrains.annotations.Nullable SmeltingEntry resolve(ItemStack input) {
        if (input.isEmpty()) return null;
        for (var entry : RECIPES) if (entry.input().test(input)) return entry;
        return null;
    }

    private static void ingotTag(String forgeTag, MaterialType mat) {
        TagKey<Item> key = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", forgeTag));
        register(Ingredient.of(key), mat, MaterialStack.MB_PER_INGOT);
    }

    private static void dustTag(String forgeTag, MaterialType mat, int mb) {
        TagKey<Item> key = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", forgeTag));
        register(Ingredient.of(key), mat, mb);
    }

    private static void nuggetTag(String tag,MaterialType material){registerFraction(Ingredient.of(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",tag))),material,1000,9);}

    /** Smelts a specific hbm_m item id (used for alloying intermediates that have no forge tag). */
    private static void itemId(String path, MaterialType mat, int mb) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("hbm_m", path);
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)) return;
        register(Ingredient.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)), mat, mb);
    }

    private static void itemIdFraction(String path, MaterialType mat, int numerator, int denominator) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("hbm_m", path);
        if (net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id))
            registerFraction(Ingredient.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)), mat, numerator, denominator);
    }

    public static void registerDefaults() {
        RECIPES.clear();

        ingotTag("ingots/iron",         MaterialType.IRON);
        ingotTag("ingots/gold",         MaterialType.GOLD);
        ingotTag("ingots/copper",       MaterialType.COPPER);
        ingotTag("ingots/red_copper",   MaterialType.MINGRADE);
        dustTag("wires/dense/mingrade", MaterialType.MINGRADE, MaterialStack.MB_PER_INGOT);
        ingotTag("ingots/titanium",     MaterialType.TITANIUM);
        ingotTag("ingots/aluminum",     MaterialType.ALUMINIUM);
        ingotTag("ingots/aluminium",    MaterialType.ALUMINIUM);
        ingotTag("ingots/tungsten",     MaterialType.TUNGSTEN);
        ingotTag("ingots/zirconium",    MaterialType.ZIRCONIUM);
        ingotTag("ingots/osmiridium",   MaterialType.OSMIRIDIUM);
        ingotTag("ingots/steel",        MaterialType.STEEL);
        ingotTag("ingots/alloy",        MaterialType.ALLOY);
        ingotTag("ingots/dura_steel",   MaterialType.DURA_STEEL);
        ingotTag("ingots/desh",         MaterialType.DESH);
        ingotTag("ingots/star_metal",   MaterialType.STAR_METAL);
        ingotTag("ingots/starmetal",    MaterialType.STAR_METAL);
        itemId("wire_dense_star_metal", MaterialType.STAR_METAL, MaterialStack.MB_PER_INGOT);
        itemId("plate_cast_star_metal", MaterialType.STAR_METAL, MaterialStack.MB_PER_PLATE);
        ingotTag("ingots/tcalloy",      MaterialType.TCALLOY);
        ingotTag("ingots/cdalloy",      MaterialType.CDALLOY);
        ingotTag("ingots/cmb",          MaterialType.CMB);
        ingotTag("ingots/schrabidium",  MaterialType.SCHRABIDIUM);
        ingotTag("ingots/schrabidate",  MaterialType.SCHRABIDATE);
        dustTag("dusts/schrabidate",    MaterialType.SCHRABIDATE, MaterialStack.MB_PER_INGOT);
        dustTag("wires/dense/schrabidate", MaterialType.SCHRABIDATE, MaterialStack.MB_PER_INGOT);
        itemId("plate_cast_schrabidate",MaterialType.SCHRABIDATE,MaterialStack.MB_PER_PLATE);
        ingotTag("ingots/bbronze",      MaterialType.BBRONZE);
        ingotTag("ingots/abronze",      MaterialType.ABRONZE);
        ingotTag("ingots/saturnite",    MaterialType.SATURNITE);
        ingotTag("ingots/gunmetal",     MaterialType.GUNMETAL);
        ingotTag("ingots/gunsteel",     MaterialType.WEAPON_STEEL);
        ingotTag("ingots/lead",         MaterialType.LEAD);
        ingotTag("ingots/bismuth",      MaterialType.BISMUTH);
        ingotTag("ingots/beryllium",    MaterialType.BERYLLIUM);
        ingotTag("ingots/cobalt",       MaterialType.COBALT);
        ingotTag("ingots/nickel",       MaterialType.NICKEL);
        ingotTag("ingots/niobium",      MaterialType.NIOBIUM);
        dustTag("wires/dense/niobium",  MaterialType.NIOBIUM, MaterialStack.MB_PER_INGOT);
        ingotTag("ingots/strontium",    MaterialType.STRONTIUM);
        ingotTag("ingots/calcium",      MaterialType.CALCIUM);
        ingotTag("ingots/bscco",        MaterialType.BSCCO);
        dustTag("dusts/calcium",        MaterialType.CALCIUM,MaterialStack.MB_PER_INGOT);
        nuggetTag("nuggets/bismuth",    MaterialType.BISMUTH);
        nuggetTag("nuggets/strontium",  MaterialType.STRONTIUM);
        nuggetTag("nuggets/calcium",    MaterialType.CALCIUM);
        nuggetTag("nuggets/copper",     MaterialType.COPPER);

        dustTag("ores/iron",    MaterialType.IRON,    MaterialStack.MB_PER_INGOT * 2);
        dustTag("ores/copper",  MaterialType.COPPER,  MaterialStack.MB_PER_INGOT * 2);
        dustTag("ores/gold",    MaterialType.GOLD,    MaterialStack.MB_PER_INGOT * 2);
        dustTag("ores/titanium",MaterialType.TITANIUM,MaterialStack.MB_PER_INGOT * 2);

        // Alloying intermediates — consumed directly by MoltenAlloyRecipes, never cast.
        registerFraction(Ingredient.of(net.minecraft.world.item.Items.COAL), MaterialType.CARBON,1000,9);
        registerFraction(Ingredient.of(net.minecraft.world.item.Items.CHARCOAL), MaterialType.CARBON,1000,9);
        itemIdFraction("nugget_arsenic",MaterialType.ARSENIC,1000,9);
        itemIdFraction("nugget_technetium",MaterialType.TECHNETIUM,1000,9);
        registerFraction(Ingredient.of(net.minecraft.world.item.Items.REDSTONE), MaterialType.REDSTONE,1000,9);

        // Raw hematite/malachite ore blocks — port of crucible.hematite / crucible.malachite
        // (flux input and slag byproduct omitted, no flux/slag material exists in this port).
        blockItemId("resource_hematite",       MaterialType.IRON,   MaterialStack.MB_PER_INGOT * 2);
        blockItemId("stone_resource_hematite", MaterialType.IRON,   MaterialStack.MB_PER_INGOT * 2);
        blockItemId("resource_malachite",      MaterialType.COPPER, MaterialStack.MB_PER_INGOT * 2);
        blockItemId("stone_resource_malachite",MaterialType.COPPER, MaterialStack.MB_PER_INGOT * 2);
        com.hbm_m.item.industrial.BedrockOreFragments.registerSmeltingRecipes();
        IcfFoundationMaterials.registerSmelting();
    }

    /** Smelts the item form of a registered block (ore blocks etc). */
    private static void blockItemId(String path, MaterialType mat, int mb) {
        itemId(path, mat, mb);
    }

    public static List<SmeltingEntry> getRecipes() {
        return Collections.unmodifiableList(RECIPES);
    }

    public static MaterialStack smelt(ItemStack input) {
        var entry = resolve(input); if (entry == null) return null;
        try {
            long amount = Math.multiplyExact(entry.amountNinths(), (long) input.getCount()) / 9;
            return amount > Integer.MAX_VALUE ? null : new MaterialStack(entry.output(), (int) amount);
        } catch (ArithmeticException overflow) { return null; }
    }
}
