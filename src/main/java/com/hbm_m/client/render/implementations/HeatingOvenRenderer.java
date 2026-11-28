package com.hbm_m.client.render.implementations;

import com.hbm_m.blockentity.machines.HeatingOvenBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Published renderer retained; the common renderer reproduces the original oven slide and inner parts. */
public final class HeatingOvenRenderer extends SolidFuelHeaterRenderer<HeatingOvenBlockEntity> {
    public HeatingOvenRenderer(BlockEntityRendererProvider.Context context) { super(context); }
}
