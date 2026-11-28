package com.hbm_m.blockentity.machines.fusion;

/** MHD electricity conversion with a rated output and a low-plasma penalty. */
public final class FusionMhdtPower {
    public static final long MAX_PLASMA=1_000_000_000L,DEFAULT_MINIMUM_PLASMA=5_000_000L;
    public static final long MAX_OUTPUT = 20_000_000_000_000L;
    // Even the full-speed deuterium-deuterium phase can supply the rated output.
    private static final long ENERGY_PER_PLASMA = 40_000_000L;
    private FusionMhdtPower(){}
    public static long energyForPulse(long plasma, long minimumPlasma) {
        return energyForPulse(plasma, minimumPlasma, MAX_OUTPUT);
    }

    static long energyForPulse(long plasma, long minimumPlasma, long outputLimit) {
        if (plasma <= 0 || plasma > MAX_PLASMA || minimumPlasma < 1 || minimumPlasma > MAX_PLASMA) return 0;
        long energy = plasma * ENERGY_PER_PLASMA;
        if (plasma < minimumPlasma) energy /= 2;
        return Math.min(energy, outputLimit);
    }
}
