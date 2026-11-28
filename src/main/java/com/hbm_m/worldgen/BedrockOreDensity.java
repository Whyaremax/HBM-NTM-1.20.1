package com.hbm_m.worldgen;

import com.hbm_m.inventory.fluid.ModFluids;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Portiert {@code ItemBedrockOreBase.getOreLevel}/{@code BedrockOre.getTier}/{@code getBoreFluid}
 * aus dem 1.7.10-Original: die Erzqualitaet an einer Weltposition ist deterministisch (nicht
 * zufaellig), damit der Ore Density Scanner sie vorher anzeigen kann. Four unnormalised
 * original simplex octaves retain the source's amplitudes 1/2/4/8 and density tiers.
 */
public final class BedrockOreDensity {

    private BedrockOreDensity() {}

    public enum Type {
        LIGHT, HEAVY, RARE, ACTINIDE, NONMETAL, CRYSTAL;
        public String key(){return name().toLowerCase(java.util.Locale.ROOT);}
    }

    private static final double SCALE = 0.01;
    private static final long LEVEL_SEED = 2114043L;
    private static final long TYPE_SEED_BASE = 2082127L;
    private static final LegacyBedrockNoise LEVEL=new LegacyBedrockNoise(LEVEL_SEED);
    private static final LegacyBedrockNoise[] ORES=java.util.Arrays.stream(Type.values()).map(type->new LegacyBedrockNoise(TYPE_SEED_BASE+type.ordinal())).toArray(LegacyBedrockNoise[]::new);

    public static double getDensity(int x, int z, Type type) {
        double level = LEVEL.value(x * SCALE, z * SCALE);
        double t = ORES[type.ordinal()].value(x * SCALE, z * SCALE);
        double raw = Math.abs(level * t) * 0.05;
        return Math.max(0, Math.min(2, raw));
    }

    public static double getTotalDensity(int x, int z) {
        double sum = 0;
        for (Type type : Type.values()) sum += getDensity(x, z, type);
        return sum / Type.values().length;
    }

    public static int getTier(double density) {
        if (density > 1.5) return 4;
        if (density > 1.0) return 3;
        if (density > 0.75) return 2;
        return 1;
    }

    /** {@link Fluids#EMPTY} == kein Fluid noetig (Tier 1). */
    public static Fluid getBoreFluid(double density) {
        if (density > 1.5) return ModFluids.SOLVENT.getSource();
        if (density > 1.0) return ModFluids.SULFURIC_ACID.getSource();
        if (density > 0.75) return Fluids.WATER;
        return Fluids.EMPTY;
    }

    public static int getBoreFluidAmountMb(double density) {
        if (density > 1.5) return 2000;
        if (density > 0.75) return 1000;
        return 0;
    }
}
