package com.hbm_m.missile.part;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.Locale;
import java.util.Objects;

/** Immutable, versioned server-side definition for one custom missile part. */
public record MissilePartDefinition(
        ResourceLocation id,
        PartType type,
        PartSize top,
        PartSize bottom,
        FuelType fuel,
        PayloadType payload,
        double capacity,
        double consumption,
        double lift,
        double weight,
        double strength,
        double inaccuracy,
        double health,
        PartRarity rarity,
        String legacyField,
        String title,
        String author,
        String witty,
        boolean hidden
) {
    public static final int FORMAT_VERSION = 1;
    private static final int MAX_METADATA_LENGTH = 1_024;

    public enum PartType { CHIP, WARHEAD, FUSELAGE, FINS, THRUSTER }
    public enum PartSize { ANY, NONE, SIZE_10, SIZE_15, SIZE_20 }
    public enum FuelType { NONE, KEROSENE, SOLID, HYDROGEN, XENON, BALEFIRE }
    public enum PayloadType {
        NONE, HE, INC, BUSTER, CLUSTER, NUCLEAR, TX, N2, BALEFIRE, SCHRAB, TAINT, CLOUD, TURBINE
    }
    public enum PartRarity { COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, STRANGE }

    public MissilePartDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(top, "top");
        Objects.requireNonNull(bottom, "bottom");
        Objects.requireNonNull(fuel, "fuel");
        Objects.requireNonNull(payload, "payload");
        Objects.requireNonNull(rarity, "rarity");
        legacyField = boundedText(id, "legacy_field", legacyField);
        title = boundedText(id, "title", title);
        author = boundedText(id, "author", author);
        witty = boundedText(id, "witty", witty);
        capacity = finiteNonNegative(id, "capacity", capacity);
        consumption = finiteNonNegative(id, "consumption", consumption);
        lift = finiteNonNegative(id, "lift", lift);
        weight = finiteNonNegative(id, "weight", weight);
        strength = finiteNonNegative(id, "strength", strength);
        inaccuracy = finiteNonNegative(id, "inaccuracy", inaccuracy);
        health = finitePositive(id, "health", health);
        validateShape(id, type, top, bottom, fuel, payload,
                capacity, consumption, lift, weight, strength);
    }

    public static MissilePartDefinition fromJson(ResourceLocation id, JsonObject json) {
        int version = GsonHelper.getAsInt(json, "format_version", -1);
        if (version != FORMAT_VERSION) {
            throw new IllegalArgumentException(id + " uses unsupported missile-part format " + version);
        }
        PartType type = parse(PartType.class, id, "type", GsonHelper.getAsString(json, "type"));
        PartSize top = parseSize(id, "top", GsonHelper.getAsString(json, "top"));
        PartSize bottom = parseSize(id, "bottom", GsonHelper.getAsString(json, "bottom"));
        FuelType fuel = parse(FuelType.class, id, "fuel", GsonHelper.getAsString(json, "fuel", "none"));
        PayloadType payload = parse(PayloadType.class, id, "payload", GsonHelper.getAsString(json, "payload", "none"));
        double capacity = finiteNonNegative(id, "capacity", GsonHelper.getAsDouble(json, "capacity", 0D));
        double consumption = finiteNonNegative(id, "consumption", GsonHelper.getAsDouble(json, "consumption", 0D));
        double lift = finiteNonNegative(id, "lift", GsonHelper.getAsDouble(json, "lift", 0D));
        double weight = finiteNonNegative(id, "weight", GsonHelper.getAsDouble(json, "weight", 0D));
        double strength = finiteNonNegative(id, "strength", GsonHelper.getAsDouble(json, "strength", 0D));
        double inaccuracy = finiteNonNegative(id, "inaccuracy", GsonHelper.getAsDouble(json, "inaccuracy", 0D));
        double health = finitePositive(id, "health", GsonHelper.getAsDouble(json, "health", 1D));
        PartRarity rarity = parse(PartRarity.class, id, "rarity", GsonHelper.getAsString(json, "rarity", "common"));

        return new MissilePartDefinition(
                id, type, top, bottom, fuel, payload,
                capacity, consumption, lift, weight, strength, inaccuracy, health, rarity,
                GsonHelper.getAsString(json, "legacy_field", id.getPath()),
                GsonHelper.getAsString(json, "title", ""),
                GsonHelper.getAsString(json, "author", ""),
                GsonHelper.getAsString(json, "witty", ""),
                GsonHelper.getAsBoolean(json, "hidden", false));
    }

    /** Deterministic wire format used by the authoritative server definition snapshot. */
    public void write(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(id);
        buffer.writeEnum(type);
        buffer.writeEnum(top);
        buffer.writeEnum(bottom);
        buffer.writeEnum(fuel);
        buffer.writeEnum(payload);
        buffer.writeDouble(capacity);
        buffer.writeDouble(consumption);
        buffer.writeDouble(lift);
        buffer.writeDouble(weight);
        buffer.writeDouble(strength);
        buffer.writeDouble(inaccuracy);
        buffer.writeDouble(health);
        buffer.writeEnum(rarity);
        buffer.writeUtf(legacyField, MAX_METADATA_LENGTH);
        buffer.writeUtf(title, MAX_METADATA_LENGTH);
        buffer.writeUtf(author, MAX_METADATA_LENGTH);
        buffer.writeUtf(witty, MAX_METADATA_LENGTH);
        buffer.writeBoolean(hidden);
    }

    /** Reads and revalidates one definition received from a server. */
    public static MissilePartDefinition read(FriendlyByteBuf buffer) {
        return new MissilePartDefinition(
                buffer.readResourceLocation(),
                buffer.readEnum(PartType.class),
                buffer.readEnum(PartSize.class),
                buffer.readEnum(PartSize.class),
                buffer.readEnum(FuelType.class),
                buffer.readEnum(PayloadType.class),
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readDouble(),
                buffer.readEnum(PartRarity.class),
                buffer.readUtf(MAX_METADATA_LENGTH),
                buffer.readUtf(MAX_METADATA_LENGTH),
                buffer.readUtf(MAX_METADATA_LENGTH),
                buffer.readUtf(MAX_METADATA_LENGTH),
                buffer.readBoolean());
    }

    private static void validateShape(ResourceLocation id, PartType type, PartSize top, PartSize bottom,
                                      FuelType fuel, PayloadType payload, double capacity, double consumption,
                                      double lift, double weight, double strength) {
        switch (type) {
            case CHIP -> {
                require(id, top == PartSize.ANY && bottom == PartSize.ANY, "chip connectors must be any/any");
                require(id, fuel == FuelType.NONE && payload == PayloadType.NONE, "chip cannot declare fuel or payload");
            }
            case WARHEAD -> {
                require(id, top == PartSize.NONE && isDiameter(bottom), "warhead must terminate in a sized bottom connector");
                require(id, payload != PayloadType.NONE && weight > 0D && strength > 0D, "warhead requires payload, weight and strength");
            }
            case FUSELAGE -> {
                require(id, isDiameter(top) && isDiameter(bottom), "fuselage requires two sized connectors");
                require(id, fuel != FuelType.NONE && capacity > 0D, "fuselage requires fuel and capacity");
            }
            case FINS -> {
                require(id, isDiameter(top) && top == bottom, "fins must match one fuselage diameter");
                require(id, fuel == FuelType.NONE && payload == PayloadType.NONE, "fins cannot declare fuel or payload");
            }
            case THRUSTER -> {
                require(id, isDiameter(top) && bottom == PartSize.NONE, "thruster must terminate a sized top connector");
                require(id, fuel != FuelType.NONE && consumption > 0D && lift > 0D, "thruster requires fuel, consumption and lift");
            }
        }
    }

    public boolean connectsTo(MissilePartDefinition below) {
        return below != null && compatible(this.bottom, below.top);
    }

    public static boolean compatible(PartSize upperBottom, PartSize lowerTop) {
        return upperBottom == PartSize.ANY || lowerTop == PartSize.ANY || upperBottom == lowerTop;
    }

    public boolean isFuelCompatible(MissilePartDefinition other) {
        return other != null && this.fuel != FuelType.NONE && this.fuel == other.fuel;
    }

    private static boolean isDiameter(PartSize size) {
        return size == PartSize.SIZE_10 || size == PartSize.SIZE_15 || size == PartSize.SIZE_20;
    }

    private static PartSize parseSize(ResourceLocation id, String field, String value) {
        String normalized = value.toUpperCase(Locale.ROOT);
        if (normalized.matches("10|15|20")) normalized = "SIZE_" + normalized;
        return parse(PartSize.class, id, field, normalized);
    }

    private static <T extends Enum<T>> T parse(Class<T> type, ResourceLocation id, String field, String value) {
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(id + " has invalid " + field + " value " + value, exception);
        }
    }

    private static double finiteNonNegative(ResourceLocation id, String field, double value) {
        if (!Double.isFinite(value) || value < 0D) throw new IllegalArgumentException(id + " has invalid " + field);
        return value;
    }

    private static double finitePositive(ResourceLocation id, String field, double value) {
        if (!Double.isFinite(value) || value <= 0D) throw new IllegalArgumentException(id + " has invalid " + field);
        return value;
    }

    private static String boundedText(ResourceLocation id, String field, String value) {
        Objects.requireNonNull(value, field);
        if (value.length() > MAX_METADATA_LENGTH) {
            throw new IllegalArgumentException(id + " has oversized " + field);
        }
        return value;
    }

    private static void require(ResourceLocation id, boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(id + ": " + message);
    }
}
