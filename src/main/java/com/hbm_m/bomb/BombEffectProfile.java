package com.hbm_m.bomb;

import java.util.Locale;

/**
 * Stable, serialized world-effect identities used by bombs and payloads.
 *
 * <p>Profiles describe how the shared explosion service treats terrain and
 * visuals. They deliberately do not name a particular bomb, allowing missiles
 * and datapack-defined payloads to reuse the same behavior.</p>
 */
public enum BombEffectProfile {
    STANDARD,
    CONVENTIONAL,
    INCENDIARY,
    TAINT,
    FLEIJA,
    SOLINIUM,
    BALEFIRE,
    /** Surface-column crater used by Gerald/Horizons' falling meteor. */
    HORIZONS;

    public static BombEffectProfile parse(String value) {
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown bomb effect profile " + value, exception);
        }
    }

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
