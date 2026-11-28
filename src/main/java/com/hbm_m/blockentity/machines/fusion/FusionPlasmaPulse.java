package com.hbm_m.blockentity.machines.fusion;

/** A transient, bounded physical plasma delivery; never a fluid or saved energy balance. */
public record FusionPlasmaPulse(long plasma, double neutronFlux, float red, float green, float blue,
                               long electricalLimit) {
    public static final long MAX_PLASMA = 1_000_000_000L;

    public FusionPlasmaPulse(long plasma, double neutronFlux, float red, float green, float blue) {
        this(plasma, neutronFlux, red, green, blue, FusionMhdtPower.MAX_OUTPUT);
    }

    public FusionPlasmaPulse {
        if (plasma < 1 || plasma > MAX_PLASMA || !Double.isFinite(neutronFlux)
                || neutronFlux < 0 || neutronFlux > 1_000_000
                || electricalLimit < 0 || electricalLimit > FusionMhdtPower.MAX_OUTPUT)
            throw new IllegalArgumentException("Invalid bounded fusion plasma/flux delivery");
        for (float component : new float[]{red, green, blue})
            if (!Float.isFinite(component) || component < 0 || component > 1)
                throw new IllegalArgumentException("Invalid fusion plasma color");
    }

    /** Original forge attenuation rounds plasma up and does not attenuate neutron flux. */
    public FusionPlasmaPulse forwardedThreeQuarters() {
        return new FusionPlasmaPulse((plasma * 3 + 3) / 4, neutronFlux, red, green, blue,
                electricalLimit * 3 / 4);
    }
}
