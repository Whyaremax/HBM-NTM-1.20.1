package com.hbm_m.blockentity.machines;
import com.hbm_m.blockentity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
public final class HeaterFireboxBlockEntity extends SolidFuelHeaterBlockEntity {
    public HeaterFireboxBlockEntity(BlockPos pos,BlockState state) { super(ModBlockEntities.FIREBOX_BE.get(),pos,state,false); }
}
