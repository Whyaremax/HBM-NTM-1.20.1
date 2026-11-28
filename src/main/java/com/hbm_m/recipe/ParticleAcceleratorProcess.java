package com.hbm_m.recipe;

import com.hbm_m.lib.RefStrings;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

/**
 * Server-independent rules from the legacy Albion particle line. A source/detector
 * can plan a step without mutating energy, coolant or inventory during validation.
 */
public final class ParticleAcceleratorProcess {
    public static final int MAX_DEFOCUS = 1_000;
    public static final long SOURCE_POWER = 100_000, MAGNET_POWER = 100_000, DETECTOR_POWER = 100_000, RF_POWER = 250_000;
    public static final int COOLANT_TANK_MB = 4_000;
    public static final float ROOM_KELVIN = 293F, OPERATING_KELVIN = 123F;
    private static final int FIELD_DELTA = 100;

    private ParticleAcceleratorProcess() {}

    public enum Status {
        OK, NO_COOLING, NO_POWER, NO_COIL, OVERSPEED, DEFOCUSED, UNKNOWN_RECIPE, UNDERSPEED, NO_CONTAINER, OUTPUT_BLOCKED
    }

    public enum Coil {
        GOLD(0, 2_200, 15), NIOBIUM(1_500, 8_400, 21),
        BSCCO(7_500, 15_000, 27), CHLOROPHYTE(14_500, 75_000, 51);
        public final int minMomentum, maxMomentum, minStraightDistance;
        Coil(int minMomentum, int maxMomentum, int minStraightDistance) {
            this.minMomentum = minMomentum;
            this.maxMomentum = maxMomentum;
            this.minStraightDistance = minStraightDistance;
        }
    }

    public record Beam(Direction direction, int momentum, int defocus, int distance) {
        public Beam {
            if (!direction.getAxis().isHorizontal() || Math.min(momentum, Math.min(defocus, distance)) < 0) {
                throw new IllegalArgumentException("Invalid particle beam");
            }
        }
        public static Beam injected(Direction direction) { return new Beam(direction, 0, 0, 0); }
    }

    /** paidEnergy is zero when a component never engages. A paid RF can still cause a defocus crash. */
    public record Step(Beam beam, Status status, long paidEnergy) {}
    public record Detection(Status status, long paidEnergy, Collision collision) {}
    /** A detector commits this bill together; inputs and pre-existing outputs are never modified by planning. */
    public record CollectionPlan(Status status, int shellsA, int shellsB, ItemStack outputA, ItemStack outputB) {}

    public record Cooling(float kelvin, int consumedColdMb, int producedWarmMb) {
        public boolean ready() { return kelvin <= OPERATING_KELVIN; }
    }

    /** One ordinary legacy cooling tick: ambient heat plus a paid cold/warm PFM exchange. */
    public static Cooling cool(float previousKelvin, int coldAvailable, int warmSpace) {
        if (!Float.isFinite(previousKelvin)) previousKelvin = ROOM_KELVIN;
        float temperature = Math.min(ROOM_KELVIN, Math.max(0F, previousKelvin) + 2.5F);
        int needed = (int) Math.ceil(Math.max(0F, Math.min(temperature - OPERATING_KELVIN, 7.5F)) * 2F);
        int moved = Math.max(0, Math.min(needed, Math.min(coldAvailable, warmSpace)));
        return new Cooling(temperature - 0.5F * moved, moved, moved);
    }

    /** Three beamline cells in the legacy part. */
    public static Beam drift(Beam beam) {
        return new Beam(beam.direction, beam.momentum, beam.defocus, add(beam.distance, 3));
    }

    public static Step rf(Beam beam, boolean cooled, long storedEnergy) {
        var ready = power(cooled, storedEnergy, RF_POWER);
        if (ready != Status.OK) return new Step(beam, ready, 0);
        var accelerated = new Beam(beam.direction, add(beam.momentum, FIELD_DELTA), add(beam.defocus, FIELD_DELTA),
                add(beam.distance, 9));
        return new Step(accelerated, accelerated.defocus <= MAX_DEFOCUS ? Status.OK : Status.DEFOCUSED, RF_POWER);
    }

    public static Step quadrupole(Beam beam, Coil coil, boolean cooled, long storedEnergy) {
        if (coil == null) return new Step(beam, Status.NO_COIL, 0);
        long work = beam.momentum < coil.minMomentum ? MAGNET_POWER * 10 : MAGNET_POWER;
        var ready = power(cooled, storedEnergy, work);
        if (ready != Status.OK) return new Step(beam, ready, 0);
        if (beam.momentum > coil.maxMomentum) return new Step(beam, Status.OVERSPEED, 0);
        return new Step(new Beam(beam.direction, beam.momentum, Math.max(0, beam.defocus - FIELD_DELTA),
                add(beam.distance, 3)), Status.OK, work);
    }

    public static Step dipole(Beam beam, Coil coil, Direction below, Direction atOrAbove, Direction powered,
                               int threshold, boolean redstone, boolean cooled, long storedEnergy) {
        if (threshold < 0 || !below.getAxis().isHorizontal() || !atOrAbove.getAxis().isHorizontal()
                || !powered.getAxis().isHorizontal()) throw new IllegalArgumentException("Invalid dipole route");
        if (coil == null) return new Step(beam, Status.NO_COIL, 0);
        Direction exit = beam.momentum < threshold ? below : redstone ? powered : atOrAbove;
        boolean straight = exit == beam.direction;
        long work = MAGNET_POWER;
        if (!straight && beam.momentum < coil.minMomentum) work *= 10;
        if (!straight && beam.distance < coil.minStraightDistance) work *= 10;
        var ready = power(cooled, storedEnergy, work);
        if (ready != Status.OK) return new Step(beam, ready, 0);
        if (!straight && beam.momentum > coil.maxMomentum) return new Step(beam, Status.OVERSPEED, 0);
        return new Step(new Beam(exit, beam.momentum, beam.defocus, straight ? add(beam.distance, 3) : 0), Status.OK, work);
    }

    public static Detection detect(Beam beam, ItemStack first, ItemStack second, boolean cooled, long storedEnergy) {
        if (beam.defocus != 0) return new Detection(Status.DEFOCUSED, 0, null);
        var ready = power(cooled, storedEnergy, DETECTOR_POWER);
        if (ready != Status.OK) return new Detection(ready, 0, null);
        var recipe = COLLISIONS.stream().filter(row -> row.available() && row.matches(first, second)).findFirst();
        if (recipe.isEmpty()) return new Detection(Status.UNKNOWN_RECIPE, DETECTOR_POWER, null);
        if (beam.momentum < recipe.get().requiredMomentum) return new Detection(Status.UNDERSPEED, DETECTOR_POWER, null);
        return new Detection(Status.OK, DETECTOR_POWER, recipe.get());
    }

    public static CollectionPlan planCollection(Detection detection, ItemStack shellA, ItemStack shellB,
                                                 ItemStack existingA, ItemStack existingB) {
        if (detection.status != Status.OK || detection.collision == null) return rejected(detection.status);
        var result = detection.collision.result().orElse(List.of());
        if (result.isEmpty()) return rejected(Status.UNKNOWN_RECIPE);
        var a = result.get(0);
        var b = result.size() == 2 ? result.get(1) : ItemStack.EMPTY;
        var remainderA = a.getCraftingRemainingItem();
        var remainderB = b.isEmpty() ? ItemStack.EMPTY : b.getCraftingRemainingItem();
        if (!canSpend(shellA, remainderA) || !canSpend(shellB, remainderB)) return rejected(Status.NO_CONTAINER);
        if (!fits(existingA, a) || !fits(existingB, b)) return rejected(Status.OUTPUT_BLOCKED);
        return new CollectionPlan(Status.OK, remainderA.isEmpty() ? 0 : remainderA.getCount(),
                remainderB.isEmpty() ? 0 : remainderB.getCount(), a, b);
    }

    private static CollectionPlan rejected(Status status) {
        return new CollectionPlan(status, 0, 0, ItemStack.EMPTY, ItemStack.EMPTY);
    }

    private static boolean canSpend(ItemStack source, ItemStack cost) {
        return cost.isEmpty() || (ItemStack.isSameItemSameTags(source, cost) && source.getCount() >= cost.getCount());
    }

    private static boolean fits(ItemStack slot, ItemStack add) {
        return add.isEmpty() || (slot.isEmpty() ? add.getCount() <= add.getMaxStackSize()
                : ItemStack.isSameItemSameTags(slot, add) && slot.getCount() + add.getCount() <= slot.getMaxStackSize());
    }

    private static Status power(boolean cooled, long stored, long required) {
        return !cooled ? Status.NO_COOLING : stored < required ? Status.NO_POWER : Status.OK;
    }

    private static int add(int base, int amount) { return (int) Math.min(Integer.MAX_VALUE, (long) base + amount); }

    public record Collision(ResourceLocation id, ResourceLocation first, ResourceLocation second, boolean secondIsTag,
                            int requiredMomentum, List<ResourceLocation> outputs) {
        public Collision {
            outputs = List.copyOf(outputs);
            if (requiredMomentum <= 0 || outputs.isEmpty() || outputs.size() > 2) throw new IllegalArgumentException("Invalid collision");
        }
        public boolean matches(ItemStack a, ItemStack b) {
            return matchesFirst(a) && matchesSecond(b) || matchesFirst(b) && matchesSecond(a);
        }
        private boolean matchesFirst(ItemStack stack) {
            return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(first);
        }
        private boolean matchesSecond(ItemStack stack) {
            return !stack.isEmpty() && (secondIsTag ? stack.is(TagKey.create(Registries.ITEM, second))
                    : BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(second));
        }
        public boolean available() {
            return BuiltInRegistries.ITEM.containsKey(first) && (secondIsTag || BuiltInRegistries.ITEM.containsKey(second))
                    && outputs.stream().allMatch(BuiltInRegistries.ITEM::containsKey);
        }
        public Optional<List<ItemStack>> result() {
            return available() ? Optional.of(outputs.stream().map(item -> new ItemStack(BuiltInRegistries.ITEM.get(item))).toList())
                    : Optional.empty();
        }
    }

    private static Collision row(String id, String first, String second, int speed, String... outputs) {
        return new Collision(RefStrings.resourceLocation(id), ResourceLocation.tryParse(first), ResourceLocation.tryParse(second),
                false, speed, java.util.Arrays.stream(outputs).map(ResourceLocation::tryParse).toList());
    }

    private static final List<Collision> COLLISIONS = List.of(
            row("antimatter", "hbm_m:particle_hydrogen", "hbm_m:particle_copper", 300, "hbm_m:particle_amat"),
            row("antischrabidium", "hbm_m:particle_amat", "hbm_m:particle_amat", 400, "hbm_m:particle_aschrab"),
            row("dark_matter", "hbm_m:particle_aschrab", "hbm_m:particle_aschrab", 10_000, "hbm_m:particle_dark"),
            row("muon", "hbm_m:particle_hydrogen", "hbm_m:particle_amat", 2_500, "hbm_m:particle_muon"),
            row("higgs", "hbm_m:particle_hydrogen", "hbm_m:particle_lead", 6_500, "hbm_m:particle_higgs"),
            row("tachyon", "hbm_m:particle_muon", "hbm_m:particle_higgs", 5_000, "hbm_m:particle_tachyon"),
            row("strange", "hbm_m:particle_muon", "hbm_m:particle_dark", 12_500, "hbm_m:particle_strange"),
            row("sparkticle", "hbm_m:particle_strange", "hbm_m:magic_powder", 12_500, "hbm_m:particle_sparkticle", "hbm_m:dust"),
            row("digamma", "hbm_m:particle_sparkticle", "hbm_m:particle_higgs", 70_000, "hbm_m:particle_digamma"),
            // These two legacy expensive-item forms do not yet have modern IDs. Preserve
            // their distinct bill here; never substitute ordinary gold powder or emit AIR.
            new Collision(RefStrings.resourceLocation("degenerate_matter"), RefStrings.resourceLocation("item_expensive_gold_dust"),
                    ResourceLocation.fromNamespaceAndPath("forge", "ingots/schrabidate"), true, 10_000,
                    List.of(RefStrings.resourceLocation("item_expensive_degenerate_matter"))),
            row("chicken", "minecraft:chicken", "minecraft:chicken", 100, "hbm_m:nugget", "hbm_m:nugget")
    );

    public static List<Collision> collisions() { return COLLISIONS; }

    public static boolean isFeedstock(ItemStack stack) {
        return !stack.isEmpty() && !stack.hasTag() && COLLISIONS.stream()
                .anyMatch(recipe -> recipe.available() && (recipe.matchesFirst(stack) || recipe.matchesSecond(stack)));
    }
}
