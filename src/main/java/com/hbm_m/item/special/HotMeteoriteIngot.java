package com.hbm_m.item.special;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;

/** Preserves the existing meteorite item API and persisted heat key. */
public final class HotMeteoriteIngot extends HotForgingIngot {
    public static final int MAX_HEAT = 200;
    public static final int FORGING_MIN_HEAT = MAX_HEAT / 2;

    public HotMeteoriteIngot(Supplier<? extends Item> cold) {
        super(cold, MAX_HEAT, "hbm_meteorite_heat");
    }
}
