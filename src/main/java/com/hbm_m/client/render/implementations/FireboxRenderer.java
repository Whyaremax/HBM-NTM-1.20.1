package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.HeaterFireboxBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
public final class FireboxRenderer extends SolidFuelHeaterRenderer<HeaterFireboxBlockEntity> {
    public FireboxRenderer(BlockEntityRendererProvider.Context context){super(context);}
}
