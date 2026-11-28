package com.hbm_m.blockentity.machines;
import com.hbm_m.blockentity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
/** Published old BE ID/class preserved, with real thermal behavior and explicit legacy recovery. */
public final class HeatingOvenBlockEntity extends SolidFuelHeaterBlockEntity {
    public HeatingOvenBlockEntity(BlockPos pos,BlockState state) { super(ModBlockEntities.HEATING_OVEN_BE.get(),pos,state,true); }
    public static void serverTick(Level level,BlockPos pos,BlockState state,HeatingOvenBlockEntity be) { tick(level,pos,state,be); }
}
