package com.hbm_m.missile;

import com.hbm_m.item.missile.MissilePartItem;
import com.hbm_m.missile.part.MissilePartDefinition;
import com.hbm_m.missile.part.MissilePartDefinitionManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;

/**
 * Versioned, registry-stable description of an assembled custom missile.
 *
 * <p>Legacy missiles stored numeric item registry IDs in NBT. Those IDs are not stable across
 * modpacks or registry remaps, so the modern format stores namespaced part-definition IDs and
 * resolves all gameplay statistics on the authoritative server.</p>
 */
public record CustomMissileData(
        ResourceLocation chip,
        ResourceLocation warhead,
        ResourceLocation fuselage,
        @Nullable ResourceLocation fins,
        ResourceLocation thruster
) {
    public static final int FORMAT_VERSION = 1;
    public static final String STACK_TAG = "hbm_m:custom_missile";

    public enum ValidationStatus {
        VALID,
        MISSING_CHIP,
        MISSING_WARHEAD,
        MISSING_FUSELAGE,
        INVALID_FINS,
        MISSING_THRUSTER,
        UNKNOWN_DEFINITION,
        INVALID_CHIP,
        INVALID_WARHEAD,
        INVALID_FUSELAGE,
        INVALID_THRUSTER,
        WARHEAD_CONNECTOR_MISMATCH,
        WARHEAD_TOO_HEAVY,
        FINS_CONNECTOR_MISMATCH,
        THRUSTER_CONNECTOR_MISMATCH,
        FUEL_MISMATCH
    }

    public record Resolved(
            MissilePartDefinition chip,
            MissilePartDefinition warhead,
            MissilePartDefinition fuselage,
            @Nullable MissilePartDefinition fins,
            MissilePartDefinition thruster,
            MissilePartDefinition.PayloadType payload,
            MissilePartDefinition.FuelType fuel,
            double strength,
            double fuelCapacity,
            double fuelConsumption,
            double lift,
            double weight,
            double inaccuracy,
            double health,
            int poweredFlightTicks
    ) {
    }

    public record ValidationResult(
            ValidationStatus status,
            @Nullable CustomMissileData data,
            @Nullable Resolved resolved
    ) {
        public boolean valid() {
            return status == ValidationStatus.VALID && data != null && resolved != null;
        }

        private static ValidationResult invalid(ValidationStatus status) {
            return new ValidationResult(status, null, null);
        }
    }

    public static ValidationResult assemble(ItemStack chip, ItemStack warhead, ItemStack fuselage,
                                            ItemStack fins, ItemStack thruster) {
        ResourceLocation chipId = partId(chip).orElse(null);
        if (chipId == null) return ValidationResult.invalid(ValidationStatus.MISSING_CHIP);
        ResourceLocation warheadId = partId(warhead).orElse(null);
        if (warheadId == null) return ValidationResult.invalid(ValidationStatus.MISSING_WARHEAD);
        ResourceLocation fuselageId = partId(fuselage).orElse(null);
        if (fuselageId == null) return ValidationResult.invalid(ValidationStatus.MISSING_FUSELAGE);
        ResourceLocation finsId = null;
        if (!fins.isEmpty()) {
            finsId = partId(fins).orElse(null);
            if (finsId == null) return ValidationResult.invalid(ValidationStatus.INVALID_FINS);
        }
        ResourceLocation thrusterId = partId(thruster).orElse(null);
        if (thrusterId == null) return ValidationResult.invalid(ValidationStatus.MISSING_THRUSTER);

        return new CustomMissileData(chipId, warheadId, fuselageId, finsId, thrusterId).resolve();
    }

    public ValidationResult resolve() {
        return resolve(MissilePartDefinitionManager.all());
    }

    /** Visible for deterministic unit tests and data-generation validation. */
    public ValidationResult resolve(Map<ResourceLocation, MissilePartDefinition> definitions) {
        MissilePartDefinition chipDef = definitions.get(chip);
        MissilePartDefinition warheadDef = definitions.get(warhead);
        MissilePartDefinition fuselageDef = definitions.get(fuselage);
        MissilePartDefinition finsDef = fins == null ? null : definitions.get(fins);
        MissilePartDefinition thrusterDef = definitions.get(thruster);
        if (chipDef == null || warheadDef == null || fuselageDef == null || thrusterDef == null
                || (fins != null && finsDef == null)) {
            return ValidationResult.invalid(ValidationStatus.UNKNOWN_DEFINITION);
        }
        if (chipDef.type() != MissilePartDefinition.PartType.CHIP) {
            return ValidationResult.invalid(ValidationStatus.INVALID_CHIP);
        }
        if (warheadDef.type() != MissilePartDefinition.PartType.WARHEAD) {
            return ValidationResult.invalid(ValidationStatus.INVALID_WARHEAD);
        }
        if (fuselageDef.type() != MissilePartDefinition.PartType.FUSELAGE) {
            return ValidationResult.invalid(ValidationStatus.INVALID_FUSELAGE);
        }
        if (finsDef != null && finsDef.type() != MissilePartDefinition.PartType.FINS) {
            return ValidationResult.invalid(ValidationStatus.INVALID_FINS);
        }
        if (thrusterDef.type() != MissilePartDefinition.PartType.THRUSTER) {
            return ValidationResult.invalid(ValidationStatus.INVALID_THRUSTER);
        }
        if (!warheadDef.connectsTo(fuselageDef)) {
            return ValidationResult.invalid(ValidationStatus.WARHEAD_CONNECTOR_MISMATCH);
        }
        if (warheadDef.weight() > thrusterDef.lift()) {
            return ValidationResult.invalid(ValidationStatus.WARHEAD_TOO_HEAVY);
        }
        if (finsDef != null && !fuselageDef.connectsTo(finsDef)) {
            return ValidationResult.invalid(ValidationStatus.FINS_CONNECTOR_MISMATCH);
        }
        if (!fuselageDef.connectsTo(thrusterDef)) {
            return ValidationResult.invalid(ValidationStatus.THRUSTER_CONNECTOR_MISMATCH);
        }
        if (!fuselageDef.isFuelCompatible(thrusterDef)) {
            return ValidationResult.invalid(ValidationStatus.FUEL_MISMATCH);
        }

        double inaccuracy = chipDef.inaccuracy() * (finsDef == null ? 1D : finsDef.inaccuracy());
        double health = warheadDef.health() + fuselageDef.health() + thrusterDef.health()
                + (finsDef == null ? 0D : finsDef.health());
        int poweredTicks = (int) Math.max(0D, Math.min(Integer.MAX_VALUE,
                Math.floor(fuselageDef.capacity() / thrusterDef.consumption())));
        Resolved resolved = new Resolved(
                chipDef, warheadDef, fuselageDef, finsDef, thrusterDef,
                warheadDef.payload(), fuselageDef.fuel(), warheadDef.strength(),
                fuselageDef.capacity(), thrusterDef.consumption(), thrusterDef.lift(),
                warheadDef.weight(), inaccuracy, health, poweredTicks);
        return new ValidationResult(ValidationStatus.VALID, this, resolved);
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("format_version", FORMAT_VERSION);
        tag.putString("chip", chip.toString());
        tag.putString("warhead", warhead.toString());
        tag.putString("fuselage", fuselage.toString());
        if (fins != null) tag.putString("fins", fins.toString());
        tag.putString("thruster", thruster.toString());
        return tag;
    }

    public static Optional<CustomMissileData> fromTag(CompoundTag tag) {
        if (tag.getInt("format_version") != FORMAT_VERSION) return Optional.empty();
        ResourceLocation chip = parseRequired(tag, "chip");
        ResourceLocation warhead = parseRequired(tag, "warhead");
        ResourceLocation fuselage = parseRequired(tag, "fuselage");
        ResourceLocation thruster = parseRequired(tag, "thruster");
        if (chip == null || warhead == null || fuselage == null || thruster == null) return Optional.empty();
        ResourceLocation fins = null;
        if (tag.contains("fins", Tag.TAG_STRING)) {
            fins = ResourceLocation.tryParse(tag.getString("fins"));
            if (fins == null) return Optional.empty();
        }
        return Optional.of(new CustomMissileData(chip, warhead, fuselage, fins, thruster));
    }

    public static Optional<CustomMissileData> fromStack(ItemStack stack) {
        CompoundTag root = stack.getTag();
        if (root == null || !root.contains(STACK_TAG, Tag.TAG_COMPOUND)) return Optional.empty();
        return fromTag(root.getCompound(STACK_TAG));
    }

    public void writeToStack(ItemStack stack) {
        stack.getOrCreateTag().put(STACK_TAG, toTag());
    }

    private static Optional<ResourceLocation> partId(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof MissilePartItem part)) return Optional.empty();
        return Optional.of(part.definitionId());
    }

    @Nullable
    private static ResourceLocation parseRequired(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_STRING)) return null;
        return ResourceLocation.tryParse(tag.getString(key));
    }
}
