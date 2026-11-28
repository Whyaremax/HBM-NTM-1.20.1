package com.hbm_m.main;

import com.hbm_m.lib.RefStrings;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.decoration.PaintingVariant;

/** Code-backed painting variants for 1.20.1's non-datapack registry. */
public final class ModPaintingVariants {
    private ModPaintingVariants() {}

    public static final DeferredRegister<PaintingVariant> PAINTING_VARIANTS =
            DeferredRegister.create(RefStrings.MODID, Registries.PAINTING_VARIANT);

    /** Legacy 64x48 texture, expressed in the 1.20.1 registry's block units. */
    public static final RegistrySupplier<PaintingVariant> BOBER1 =
            PAINTING_VARIANTS.register("bober1", () -> new PaintingVariant(4, 3));

    public static void init() {
        PAINTING_VARIANTS.register();
    }
}
