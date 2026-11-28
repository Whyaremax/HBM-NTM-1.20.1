//? if forge {
package com.hbm_m.main;

import com.hbm_m.item.ModItemAliases;
import com.hbm_m.lib.RefStrings;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.RegisterEvent;

/** Installs name aliases before registry freeze, plus old-world numeric-ID migration. */
public final class ForgeItemAliasHandler {
    private ForgeItemAliasHandler() {}

    public static void registerAliases(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.ITEM)) return;
        var registry = (ForgeRegistry<Item>) ForgeRegistries.ITEMS;
        ModItemAliases.entries().forEach((oldId, target) -> registry.addAlias(oldId, target.getId()));
    }

    public static void remapMissingItems(MissingMappingsEvent event) {
        for (var mapping : event.getMappings(Registries.ITEM, RefStrings.MODID)) {
            var target = ModItemAliases.entries().get(mapping.getKey());
            if (target != null) mapping.remap(target.get());
        }
    }
}
//?}
