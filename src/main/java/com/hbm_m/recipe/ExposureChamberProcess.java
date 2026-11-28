package com.hbm_m.recipe;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The four default-mode exposure reactions and their shared energy schedule. */
public final class ExposureChamberProcess {
    public static final int CAPACITY = 1_000_000, DOSES = 8;

    private ExposureChamberProcess() {}

    public enum Particle {
        HIGGS("higgs", ModItems.PARTICLE_HIGGS), DARK("dark", ModItems.PARTICLE_DARK),
        SPARKTICLE("sparkticle", ModItems.PARTICLE_SPARKTICLE);

        public final String id;
        private final Supplier<Item> item;

        Particle(String id, Supplier<Item> item) { this.id = id; this.item = item; }
        public ItemStack capsule() { return new ItemStack(item.get()); }

        public static Particle from(ItemStack stack) {
            if (!stack.isEmpty()) for (var p : values()) if (stack.is(p.item.get())) return p;
            return null;
        }

        public static Particle byId(String id) {
            for (var p : values()) if (p.id.equals(id)) return p;
            return null;
        }
    }

    public record Reaction(String id, Particle particle, TagKey<Item> feedstock, ModIngots product) {
        public ItemStack output() { return new ItemStack(ModItems.getIngot(product).get()); }
    }

    public static final List<Reaction> REACTIONS = List.of(
            reaction(Particle.HIGGS, "uranium", ModIngots.SCHRARANIUM, "schraranium"),
            reaction(Particle.HIGGS, "u238", ModIngots.SCHRABIDIUM, "schrabidium"),
            reaction(Particle.DARK, "plutonium", ModIngots.EUPHEMIUM, "euphemium"),
            reaction(Particle.SPARKTICLE, "schrabidate", ModIngots.DINEUTRONIUM, "dineutronium"));

    private static Reaction reaction(Particle particle, String input, ModIngots product, String id) {
        return new Reaction(id, particle, TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", "ingots/" + input)), product);
    }

    public static Reaction match(Particle particle, ItemStack input) {
        for (var reaction : REACTIONS) if (particle == reaction.particle && input.is(reaction.feedstock)) return reaction;
        return null;
    }

    public record Work(int ticks, int energyPerTick) {}

    public static Work work(int speed, int power, int overdrive) {
        return new Work((200 - 50 * speed) * (power / 2 + 1) / (overdrive + 1),
                10_000 * (speed / 2 + 1) / (power + 1) * (overdrive * 2 + 1));
    }
}
