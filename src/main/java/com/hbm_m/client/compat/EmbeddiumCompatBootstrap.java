package com.hbm_m.client.compat;

import com.hbm_m.main.MainRegistry;
import dev.architectury.platform.Platform;

/** Keeps optional Embeddium API classes out of the clean-client class path. */
public final class EmbeddiumCompatBootstrap {
    private EmbeddiumCompatBootstrap() { }

    public static void init() {
        if (!Platform.isModLoaded("embeddium")) return;
        try {
            Class.forName("com.hbm_m.client.compat.EmbeddiumFlashOptions")
                    .getMethod("register").invoke(null);
        } catch (ReflectiveOperationException exception) {
            MainRegistry.LOGGER.warn("Could not add HBM nuclear-flash option to Embeddium", exception);
        }
    }
}
