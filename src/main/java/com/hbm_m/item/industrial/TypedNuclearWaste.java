package com.hbm_m.item.industrial;

import com.hbm_m.item.ModItems;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Explicit legacy isotope metadata. Generic published waste never acquires a guessed source. */
public final class TypedNuclearWaste {
    public enum Isotope { U235, U233, NP237, PU239, PU240, PU241, AM242, SCHRABIDIUM, TH232 }
    public enum Family { SHORT, LONG }
    public record Definition(Family family, Isotope isotope, boolean depleted, boolean tiny) {
        public String path() {
            return "nuclear_waste_" + family.name().toLowerCase(java.util.Locale.ROOT)
                    + (depleted ? "_depleted" : "") + (tiny ? "_tiny" : "")
                    + "_" + isotope.name().toLowerCase(java.util.Locale.ROOT);
        }
        public String texture() {
            return "nuclear_waste_" + family.name().toLowerCase(java.util.Locale.ROOT)
                    + (depleted ? "_depleted" : "") + (tiny ? "_tiny" : "");
        }
    }
    public static final class WasteItem extends Item {
        public final Definition definition;
        private WasteItem(Definition definition) { super(new Properties()); this.definition = definition; }
        @Override public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level,
                List<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
            lines.add(net.minecraft.network.chat.Component.translatable("tooltip.hbm_m.typed_waste_source", definition.isotope().name()));
            lines.add(net.minecraft.network.chat.Component.translatable(definition.depleted()
                    ? "tooltip.hbm_m.typed_waste_aged" : "tooltip.hbm_m.typed_waste_fresh"));
            lines.add(net.minecraft.network.chat.Component.translatable("tooltip.hbm_m.typed_waste_silex"));
        }
    }
    private TypedNuclearWaste() {}
    public static List<Isotope> isotopes(Family family) {
        return family == Family.LONG ? List.of(Isotope.U235, Isotope.U233, Isotope.NP237, Isotope.TH232, Isotope.SCHRABIDIUM)
                : List.of(Isotope.U235, Isotope.U233, Isotope.NP237, Isotope.PU239, Isotope.PU240, Isotope.PU241, Isotope.AM242, Isotope.SCHRABIDIUM);
    }
    public static Map<String, RegistrySupplier<Item>> registerAll(DeferredRegister<Item> registry) {
        var result = new LinkedHashMap<String, RegistrySupplier<Item>>();
        for (var family : Family.values()) for (var isotope : isotopes(family))
            for (boolean depleted : new boolean[]{false, true}) for (boolean tiny : new boolean[]{false, true}) {
                var definition = new Definition(family, isotope, depleted, tiny);
                result.put(definition.path(), registry.register(definition.path(), () -> new WasteItem(definition)));
            }
        return Collections.unmodifiableMap(result);
    }
    public static ItemStack stack(Family family, Isotope isotope, boolean depleted, boolean tiny, int count) {
        if (!isotopes(family).contains(isotope) || count <= 0) return ItemStack.EMPTY;
        var path = new Definition(family, isotope, depleted, tiny).path();
        var item = ModItems.TYPED_NUCLEAR_WASTE.get(path);
        if (item == null) throw new IllegalStateException("Unregistered typed waste: " + path);
        return new ItemStack(item.get(), count);
    }
}
