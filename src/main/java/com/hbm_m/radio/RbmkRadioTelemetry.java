package com.hbm_m.radio;

import com.hbm_m.blockentity.machines.rbmk.*;
import com.hbm_m.item.rbmk.RBMKRodItem;
import java.util.Locale;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Explicit, read-only 1.7.10 telemetry names; never interprets channel text as a command. */
public final class RbmkRadioTelemetry {
    private RbmkRadioTelemetry() {}

    public static final String[] NAMES = {"columnheat", "extraction", "rodheat", "depletion",
            "xenon", "flux", "fastflux", "slowflux", "feed", "steam"};

    public static Long read(BlockEntity source, String name) {
        if (!(source instanceof RBMKColumnBlockEntity column)) return null;
        name = name.toLowerCase(Locale.ROOT);
        if ("columnheat".equals(name)) return number(column.heat);
        if (column instanceof RBMKControlBlockEntity rod && "extraction".equals(name)) return number(rod.level * 100);
        if (column instanceof RBMKBoilerBlockEntity boiler) return switch (name) {
            case "feed" -> (long) boiler.waterTank.getFill();
            case "steam" -> (long) boiler.steamTank.getFill();
            default -> null;
        };
        if (!(column instanceof RBMKRodBlockEntity rod)) return null;
        var fuel = rod.fuelSlot;
        boolean loaded = fuel.getItem() instanceof RBMKRodItem;
        return switch (name) {
            case "rodheat" -> loaded ? number(RBMKRodItem.getHullHeat(fuel)) : null;
            case "depletion" -> loaded ? number(100 - RBMKRodItem.getEnrichment(fuel) * 100) : null;
            case "xenon" -> loaded ? number(RBMKRodItem.getPoison(fuel)) : null;
            case "flux" -> number(rod.lastFluxQuantity);
            case "fastflux" -> number(rod.lastFluxQuantity * rod.lastFluxRatio);
            case "slowflux" -> number(rod.lastFluxQuantity * (1 - rod.lastFluxRatio));
            default -> null;
        };
    }

    private static Long number(double value) { return Double.isFinite(value) ? (long) value : null; }
}
