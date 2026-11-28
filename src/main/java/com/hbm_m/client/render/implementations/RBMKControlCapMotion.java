package com.hbm_m.client.render.implementations;

/** Interpolates received rod positions; never extrapolates from the unachieved target. */
final class RBMKControlCapMotion {
    private final int normalTicks;
    private double from, to, since, lastFrame;
    private int duration;
    private boolean initialized;

    RBMKControlCapMotion(int normalTicks) {
        if (normalTicks <= 0) throw new IllegalArgumentException("Animation window must be positive");
        this.normalTicks = normalTicks;
    }

    double sample(double actual, double time) {
        double next = Double.isFinite(actual) ? Math.min(1, Math.max(0, actual)) : 0;
        if (!initialized || time < lastFrame) {
            initialized = true;
            from = to = next;
            since = time;
            duration = normalTicks;
        } else if (to != next) {
            from = at(time);
            to = next;
            since = time;
            // A received emergency insertion should not look like a slow motor stroke.
            duration = next == 0 && from > .1 ? 1 : normalTicks;
        }
        lastFrame = time;
        return at(time);
    }

    private double at(double time) {
        double fraction = Math.min(1, Math.max(0, (time - since) / duration));
        return from + (to - from) * fraction;
    }
}
