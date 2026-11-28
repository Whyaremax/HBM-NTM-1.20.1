package com.hbm_m.sound;


import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

//? if forge {
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
//?}
//? if fabric {
/*import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
//? if forge {
@OnlyIn(Dist.CLIENT)
//?}
//? if fabric {
/*@Environment(EnvType.CLIENT)*///?}
public class ClientSoundManager {
    
    // Ключ теперь String, чтобы хранить "координаты_типЗвука"
    private static final Map<String, AbstractTickableSoundInstance> ACTIVE_SOUNDS = new ConcurrentHashMap<>();
    
    private static final int FAILED_TURBINE_RETRY_TICKS = 20;
    private static final Map<BlockPos, Long> TURBINE_RETRIES = new HashMap<>();
    private static WeakReference<ClientLevel> turbineLevel = new WeakReference<>(null);
    private static long lastTurbineStart = Long.MIN_VALUE;

    public static boolean isListenerInRange(BlockPos pos, double range) {
        var player = Minecraft.getInstance().player;
        return player != null
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= range * range;
    }

    @SuppressWarnings("unchecked")
    public static void updateTurbineSound(BlockPos pos, boolean playing, double range, Supplier<?> supplier) {
        Minecraft client = Minecraft.getInstance();
        if (turbineLevel.get() != client.level) {
            turbineLevel = new WeakReference<>(client.level);
            TURBINE_RETRIES.clear();
            lastTurbineStart = Long.MIN_VALUE;
        }

        // SoundEngine.play waits for a channel. Apply the same range check used by the loop before requesting one.
        if (!playing || client.level == null || !isListenerInRange(pos, range)
                || client.options.getSoundSourceVolume(SoundSource.MASTER) <= 0
                || client.options.getSoundSourceVolume(SoundSource.BLOCKS) <= 0) {
            stopSpecificSound(pos, "machine");
            return;
        }
        if (isSoundActive(pos, "machine")) return;

        long tick = client.level.getGameTime();
        Long retryAt = TURBINE_RETRIES.get(pos);
        // Stagger starts in turbine halls and back off when the sound engine has no free channel.
        if (tick == lastTurbineStart
                || retryAt != null && tick < retryAt && retryAt - tick <= FAILED_TURBINE_RETRY_TICKS) return;

        lastTurbineStart = tick;
        updateDoorSound(pos, "machine", true, (Supplier<AbstractTickableSoundInstance>) supplier);
        if (isSoundActive(pos, "machine")) TURBINE_RETRIES.remove(pos);
        else TURBINE_RETRIES.put(pos.immutable(), tick + FAILED_TURBINE_RETRY_TICKS);
    }

    private static String getKey(BlockPos pos, String type) {
        return pos.asLong() + "_" + type;
    }

    public static void updateDoorSound(BlockPos pos, String soundType, boolean isMoving, Supplier<AbstractTickableSoundInstance> loopSoundSupplier) {
        String key = getKey(pos, soundType);
        if (isMoving) {
            ACTIVE_SOUNDS.compute(key, (k, existing) -> {
                // На повторном заходе/перезагрузке чанка или re-login инстанс может
                // остаться в map, но SoundManager уже выгрузил его. Проверяем через
                // isActive() — иначе loop не возобновляется.
                if (existing == null || existing.isStopped()
                        || !Minecraft.getInstance().getSoundManager().isActive(existing)) {
                    AbstractTickableSoundInstance newSound = loopSoundSupplier.get();
                    Minecraft.getInstance().getSoundManager().play(newSound);
                    return newSound;
                }
                return existing;
            });
        } else {
            stopSpecificSound(pos, soundType);
        }
    }

    /**
     * Raw-версия для общего кода: позволяет передавать Supplier без упоминания
     * клиентских типов в сигнатурах common-классов.
     */
    @SuppressWarnings("unchecked")
    public static void updateDoorSoundRaw(BlockPos pos, String soundType, boolean isMoving, Supplier<?> loopSoundSupplier) {
        updateDoorSound(pos, soundType, isMoving, (Supplier<AbstractTickableSoundInstance>) loopSoundSupplier);
    }
    
    public static void playOneShotSound(BlockPos pos, SoundEvent sound, float volume) {
        if (sound == null) return;
        SimpleSoundInstance soundInstance = new SimpleSoundInstance(
            sound, SoundSource.BLOCKS, volume, 1.0f, RandomSource.create(),
            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5
        );
        Minecraft.getInstance().getSoundManager().play(soundInstance);
    }
    
    public static void stopSpecificSound(BlockPos pos, String soundType) {
        if ("machine".equals(soundType)) TURBINE_RETRIES.remove(pos);
        AbstractTickableSoundInstance existingSound = ACTIVE_SOUNDS.remove(getKey(pos, soundType));
        if (existingSound != null) {
            Minecraft.getInstance().getSoundManager().stop(existingSound);
        }
    }

    public static void stopSound(BlockPos pos) {
        // Останавливаем все возможные типы звуков для этой позиции
        stopSpecificSound(pos, "loop1");
        stopSpecificSound(pos, "loop2");
        stopSpecificSound(pos, "machine"); // для совместимости
    }

    /** Visible to the headed client smoke harness so loop regressions are tested end to end. */
    public static boolean isSoundActive(BlockPos pos, String soundType) {
        AbstractTickableSoundInstance sound = ACTIVE_SOUNDS.get(getKey(pos, soundType));
        return sound != null && !sound.isStopped()
                && Minecraft.getInstance().getSoundManager().isActive(sound);
    }
    
    public static void clearAll() {
        TURBINE_RETRIES.clear();
        turbineLevel.clear();
        lastTurbineStart = Long.MIN_VALUE;
        ACTIVE_SOUNDS.values().forEach(sound -> Minecraft.getInstance().getSoundManager().stop(sound));
        ACTIVE_SOUNDS.clear();
    }

    // Метод для старых машин
    public static void updateSound(BlockEntity be, boolean shouldBePlaying, Supplier<? extends AbstractTickableSoundInstance> soundSupplier) {
        updateDoorSound(be.getBlockPos(), "machine", shouldBePlaying, (Supplier<AbstractTickableSoundInstance>) soundSupplier);
    }
}
