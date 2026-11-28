package com.hbm_m.item.industrial;

import java.util.Locale;

/** Legacy PWR reaction curves and aggregate assembly yield, in neutron-flux units. */
public enum PWRFuelDefinition {
    MEU(5, 600, true),
    HEU233(7.5, 25, false),
    HEU235(7.5, 22.5, false),
    MEN(7.5, 675, true),
    HEN237(7.5, 27.5, false),
    MOX(7.5, 600, true),
    MEP(7.5, 675, true),
    HEP239(10, 22.5, false),
    HEP241(10, 25, false),
    MEA(7.5, 750, true),
    HEA242(10, 25, false),
    HES326(12.5, 27.5, false),
    HES327(12.5, 30, false),
    BFB_AM_MIX(2.5, 15, false, 250_000_000),
    BFB_PU241(2.5, 15, false, 250_000_000);

    private final double heatEmission, coefficient;
    private final boolean logarithmic;
    private final long yield;

    PWRFuelDefinition(double heatEmission, double coefficient, boolean logarithmic) {
        this(heatEmission, coefficient, logarithmic, 1_000_000_000);
    }
    PWRFuelDefinition(double heatEmission, double coefficient, boolean logarithmic, long yield) {
        this.heatEmission = heatEmission; this.coefficient = coefficient;
        this.logarithmic = logarithmic; this.yield = yield;
    }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    public double heatEmission() { return heatEmission; }
    public long yield() { return yield; }
    public boolean logarithmic() { return logarithmic; }
    public double coefficient() { return coefficient; }

    public double response(double incomingFlux) {
        if (!Double.isFinite(incomingFlux) || incomingFlux < 0) return 0;
        if (logarithmic) return Math.log10(incomingFlux / 2_500D + 1) * coefficient;
        // The legacy FunctionSqrt uses BobMathUtil.squirt, not plain sqrt:
        // this regularization has f(0)=0 and a finite slope near zero.
        double denominator = incomingFlux + 2;
        return (Math.sqrt(incomingFlux + 1D / (denominator * denominator)) - 1D / denominator) * coefficient;
    }

    public static PWRFuelDefinition byId(String id) {
        for (var value : values()) if (value.id().equals(id)) return value;
        return null;
    }
}
