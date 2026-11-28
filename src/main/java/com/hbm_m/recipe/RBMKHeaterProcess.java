package com.hbm_m.recipe;

/** Whole source heating operations. An RBMK column degree represents 2,000 TU. */
public final class RBMKHeaterProcess {
    public static final double TU_PER_DEGREE = 2_000;
    public record Plan(int operations, int input, int output, double heatDebit) {
        public static final Plan NONE = new Plan(0, 0, 0, 0);
    }
    private RBMKHeaterProcess() { }
    public static Plan plan(double heat, double productTemperature, double efficiency, int heatPerOperation,
                            int inputPerOperation, int outputPerOperation, int input, int outputSpace) {
        if (!Double.isFinite(heat) || !Double.isFinite(productTemperature) || !Double.isFinite(efficiency)
                || efficiency <= 0 || heat <= productTemperature || heatPerOperation <= 0
                || inputPerOperation <= 0 || outputPerOperation <= 0 || input <= 0 || outputSpace <= 0) return Plan.NONE;
        int limit = Math.min(input / inputPerOperation, outputSpace / outputPerOperation);
        double available = heat - productTemperature;
        // The source's efficiency affects throughput; its two efficiency factors
        // cancel in the final heat debit. Also enforce a physical debit ceiling
        // for above-unit custom efficiencies instead of overdrawing below threshold.
        double budget = Math.min(available * TU_PER_DEGREE * efficiency, available * TU_PER_DEGREE);
        int operations = (int) Math.min(limit, Math.floor(budget / heatPerOperation));
        if (operations <= 0) return Plan.NONE;
        double debit = (double) heatPerOperation * operations / TU_PER_DEGREE;
        if (!Double.isFinite(debit) || debit > available) return Plan.NONE;
        return new Plan(operations, operations * inputPerOperation, operations * outputPerOperation, debit);
    }
}
