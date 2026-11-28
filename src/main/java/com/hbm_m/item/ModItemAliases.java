package com.hbm_m.item;

import com.hbm_m.lib.RefStrings;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** Explicit HBM-owned legacy names; aliases never create another registered Item. */
public final class ModItemAliases {
    private static final Map<ResourceLocation, RegistrySupplier<Item>> ALIASES = new LinkedHashMap<>();

    private ModItemAliases() {}

    public static RegistrySupplier<Item> alias(String oldPath, RegistrySupplier<Item> canonical) {
        if (canonical == null) throw new IllegalArgumentException("Alias target must be declared before " + oldPath);
        var oldId = ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, oldPath);
        if (oldId.equals(canonical.getId()) || !RefStrings.MODID.equals(canonical.getId().getNamespace())
                || ALIASES.putIfAbsent(oldId, canonical) != null) {
            throw new IllegalArgumentException("Invalid/duplicate item alias: " + oldId);
        }
        return canonical;
    }

    public static Map<ResourceLocation, RegistrySupplier<Item>> entries() {
        return Collections.unmodifiableMap(ALIASES);
    }
}
