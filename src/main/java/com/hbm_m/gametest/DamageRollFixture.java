package com.hbm_m.gametest;

import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;

/** Controls one real hit's roll without assuming vanilla or another mod didn't use the entity RNG first. */
final class DamageRollFixture {
    private DamageRollFixture() {}

    static boolean hurt(ServerPlayer player, DamageSource source, float amount, long seed) {
        boolean[] reached = {false};
        Consumer<LivingHurtEvent> hook = event -> {
            if (event.getEntity() == player && event.getSource() == source) {
                player.getRandom().setSeed(seed);
                reached[0] = true;
            }
        };
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, hook);
        try {
            player.invulnerableTime = 0;
            player.hurt(source, amount);
            return reached[0];
        } finally { MinecraftForge.EVENT_BUS.unregister(hook); }
    }
}
