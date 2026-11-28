package com.hbm_m.item.industrial;

import com.hbm_m.item.ModItems;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.world.item.Item;

/** Legacy research-plate waste metadata1 is hot; published cooled IDs stay unchanged. */
public final class ResearchSpentFuel {
    private ResearchSpentFuel() {}
    public static String path(ResearchFuelPlateItem.Kind kind) {
        return "waste_plate_" + kind.name().toLowerCase(Locale.ROOT) + "_hot";
    }
    public static Map<String, RegistrySupplier<Item>> registerHot(DeferredRegister<Item> registry) {
        var result = new LinkedHashMap<String, RegistrySupplier<Item>>();
        for (var kind : ResearchFuelPlateItem.Kind.values()) {
            String path = path(kind);
            result.put(path, registry.register(path, () -> new Item(new Item.Properties().stacksTo(1))));
        }
        return Collections.unmodifiableMap(result);
    }
    public static Item getHot(ResearchFuelPlateItem.Kind kind) {
        var item = ModItems.HOT_RESEARCH_PLATES.get(path(kind));
        if (item == null) throw new IllegalStateException("Unregistered hot research plate: " + kind);
        return item.get();
    }
}

