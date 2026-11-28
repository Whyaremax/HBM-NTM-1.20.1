package com.hbm_m.blockentity.machines;

import com.hbm_m.block.machines.SirenBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.sound.ClientSoundBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Client sound anchor; powered state itself is synchronized in the blockstate. */
public final class SirenBlockEntity extends BlockEntity {
    private static final String SOUND_CLASS = "com.hbm_m.sound.SirenSoundInstance";

    public SirenBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SIREN_BE.get(), pos, state);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, SirenBlockEntity siren) {
        boolean powered = state.hasProperty(SirenBlock.POWERED) && state.getValue(SirenBlock.POWERED);
        ClientSoundBootstrap.updateSound(siren, powered, siren::newSound);
    }

    private Object newSound() {
        try {
            return Class.forName(SOUND_CLASS).getConstructor(BlockPos.class).newInstance(worldPosition);
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException("Unable to create siren sound", exception);
        }
    }

    @Override
    public void setRemoved() {
        ClientSoundBootstrap.stopSound(level, worldPosition);
        super.setRemoved();
    }
}
