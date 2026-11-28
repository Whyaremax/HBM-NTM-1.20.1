package com.hbm_m.item.industrial;

import com.hbm_m.item.ModItems;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Separate resource IDs replace the legacy metadata variants without changing existing IDs. */
public final class PWRFuels {
    private PWRFuels() {}
    public static String path(PWRFuelDefinition definition, PWRFuelItem.State state) {
        return "pwr_fuel_" + switch (state) { case FRESH -> ""; case HOT -> "hot_"; case DEPLETED -> "depleted_"; } + definition.id();
    }
    public static Map<String, RegistrySupplier<Item>> registerAll(DeferredRegister<Item> registry) {
        var result = new LinkedHashMap<String, RegistrySupplier<Item>>();
        for (var definition : PWRFuelDefinition.values()) for (var state : PWRFuelItem.State.values()) {
            String path = path(definition, state);
            result.put(path, registry.register(path, () -> new PWRFuelItem(new Item.Properties(), definition, state)));
        }
        return Collections.unmodifiableMap(result);
    }
    public static ItemStack stack(PWRFuelDefinition definition, PWRFuelItem.State state, int count) {
        if (definition == null || state == null || count <= 0) return ItemStack.EMPTY;
        var item = ModItems.PWR_FUELS.get(path(definition, state));
        if (item == null) throw new IllegalStateException("Unregistered PWR fuel: " + definition + "/" + state);
        return new ItemStack(item.get(), count);
    }
}
