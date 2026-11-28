package com.hbm_m.datagen.recipes.custom;
//? if forge {

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.hbm_m.lib.RefStrings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

/**
 * Resolves ordinary material items to their Forge recipe-interchangeability tag.
 *
 * <p>This is deliberately a datagen-only contract. It does not register hazards,
 * capabilities, or runtime behavior on anything supplied by another mod.</p>
 */
public final class ForgeMaterialCompat {
    private static final Set<String> PLAIN_PLATES = Set.of(
            "iron", "steel", "gold", "gunmetal", "gunsteel", "titanium", "lead",
            "saturnite", "schrabidium", "copper", "aluminum", "aluminium",
            "advanced_alloy", "combine_steel", "dura_steel", "desh",
            "dineutronium", "euphemium", "polymer");

    private static final Set<String> PLAIN_WIRES = Set.of(
            "copper", "gold", "iron", "steel", "titanium", "tungsten",
            "advanced_alloy", "schrabidium", "saturnite", "combine_steel",
            "aluminum", "aluminium", "magnetized_tungsten");

    private static final Map<String, String> CIRCUIT_TIERS = Map.ofEntries(
            Map.entry("silicon_circuit", "basic"),
            Map.entry("analog_circuit", "basic"),
            Map.entry("integrated_circuit", "basic"),
            Map.entry("advanced_circuit", "advanced"),
            Map.entry("bismoid_circuit", "elite"),
            Map.entry("quantum_circuit", "ultimate"));

    private ForgeMaterialCompat() {
    }

    public static Ingredient ingredient(ItemLike item) {
        Item resolved = item.asItem();
        return tagLocation(BuiltInRegistries.ITEM.getKey(resolved))
                .map(ForgeMaterialCompat::itemTag)
                .map(Ingredient::of)
                .orElseGet(() -> Ingredient.of(resolved));
    }

    public static Optional<ResourceLocation> tagLocation(ResourceLocation itemId) {
        if (itemId == null) return Optional.empty();

        String namespace = itemId.getNamespace();
        String path = itemId.getPath();
        if ("minecraft".equals(namespace)) {
            return switch (path) {
                case "iron_ingot" -> forge("ingots/iron");
                case "gold_ingot" -> forge("ingots/gold");
                case "copper_ingot" -> forge("ingots/copper");
                case "iron_nugget" -> forge("nuggets/iron");
                case "gold_nugget" -> forge("nuggets/gold");
                default -> Optional.empty();
            };
        }
        if (!RefStrings.MODID.equals(namespace)) return Optional.empty();

        // Dusted stock encodes a paid fold stage, not a portable material grade.
        if (path.startsWith("steel_dusted_") || path.equals("chainsteel_hot_ingot")) return Optional.empty();

        String circuitTier = CIRCUIT_TIERS.get(path);
        if (circuitTier != null) return forge("circuits/" + circuitTier);
        if (path.equals("plate_cast_bismuth")) return forge("plates/bismuth");

        if (path.endsWith("_ingot") && path.length() > "_ingot".length()) {
            return forge("ingots/" + canonicalMaterial(
                    path.substring(0, path.length() - "_ingot".length())));
        }
        if (path.startsWith("plate_")) {
            String material = path.substring("plate_".length());
            if (PLAIN_PLATES.contains(material)) return forge("plates/" + canonicalMaterial(material));
        }
        if (path.startsWith("wire_")) {
            String material = path.substring("wire_".length());
            if (PLAIN_WIRES.contains(material)) return forge("wires/" + canonicalMaterial(material));
        }
        if (path.startsWith("nugget_") && !path.endsWith("_tiny")) {
            String material = path.substring("nugget_".length());
            if (!material.isBlank()) return forge("nuggets/" + canonicalMaterial(material));
        }
        if (path.endsWith("_powder") && path.length() > "_powder".length()) {
            String material = path.substring(0, path.length() - "_powder".length());
            return forge("dusts/" + canonicalMaterial(material));
        }
        return Optional.empty();
    }

    public static TagKey<Item> itemTag(ResourceLocation location) {
        return TagKey.create(Registries.ITEM, location);
    }

    private static Optional<ResourceLocation> forge(String path) {
        return Optional.of(ResourceLocation.fromNamespaceAndPath("forge", path));
    }

    private static String canonicalMaterial(String material) {
        return "aluminium".equals(material) ? "aluminum" : material;
    }
}
//?}
