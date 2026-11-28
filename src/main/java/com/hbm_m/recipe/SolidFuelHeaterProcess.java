package com.hbm_m.recipe;

/** Registry-independent arithmetic from TileEntityFireboxBase/TileEntityHeaterOven. */
public final class SolidFuelHeaterProcess {
    public static final int SMOKE_CAPACITY = 50, SMOKE_PER_PULSE = 12;
    public record Step(int heat, int remaining, boolean on, int spentTU, int generatedTU, int wastedTU, int lostTU, boolean decrement) { }
    private SolidFuelHeaterProcess() { }
    public static Step burning(int heat, int cap, int remaining, int burnHeat, boolean ignition) {
        if (heat < 0 || cap <= 0 || ignition && heat > cap || remaining < 0 || !ignition && remaining == 0 || burnHeat <= 0) throw new IllegalArgumentException("Invalid solid heater burn state");
        boolean decrement = !ignition && remaining > 0 && heat < cap;
        int spent = ignition || decrement ? burnHeat : 0;
        // A reduced configured cap is an admission limit, never confiscation of paid heat.
        int generated = Math.min(spent, Math.max(0, cap - heat));
        return new Step(heat + generated, remaining - (decrement ? 1 : 0), true, spent, generated, spent - generated, 0, decrement);
    }
    public static Step idle(int heat, int cap) {
        if (cap <= 0 || heat < 0) throw new IllegalArgumentException("Invalid solid heater idle state");
        int lost = Math.min(heat, Math.max(heat / 1000, 1));
        return new Step(heat - lost, 0, false, 0, 0, 0, lost, false);
    }
}
