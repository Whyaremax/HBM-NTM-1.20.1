package com.hbm_m.event;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.hazard.HazardEntry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.hazard.modifier.HazardModifier;
import com.hbm_m.util.ContaminationUtil;

import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Опасности выброшенных предметов (гидрореактивность, взрыв в огне). Порт логики {@link com.hbm.hazard.HazardSystem#updateHeldItem} (1.7.10).
 */
public class HazardEventHandler {

    public static void init() {
        // Use the canonical server callback and visit every loaded dimension.
        // Architectury's level-post hook is not delivered by Forge's dedicated
        // GameTest server, which also left visible gas inert on that server path.
        TickEvent.SERVER_POST.register(server -> {
            for (ServerLevel level : server.getAllLevels()) {
                onLevelTick(level);
            }
        });
    }

    private static void onLevelTick(ServerLevel level) {
        for (Entity entity : level.getAllEntities()) {
            if (entity.isRemoved()) {
                continue;
            }

            if (entity instanceof LivingEntity living) {
                applyAirborneAsbestos(level, living);
            }

            if (!(entity instanceof ItemEntity itemEntity)) {
                continue;
            }

            ItemStack stack = itemEntity.getItem();
            if (stack.isEmpty()) {
                continue;
            }

            for (HazardEntry entry : HazardSystem.getHazardsFromStack(stack)) {
                float levelValue = HazardModifier.evalAllModifiers(stack, null, entry.baseLevel, entry.mods);
                if (levelValue > 0) {
                    entry.type.updateEntity(itemEntity, levelValue);
                }
            }
        }
    }

    /**
     * No-collision blocks are intentionally skipped by parts of vanilla's
     * collision callback path. Sample both body and breathing height on the
     * authoritative server so a visible cloud can never become an inert trap.
     */
    private static void applyAirborneAsbestos(ServerLevel level, LivingEntity living) {
        BlockPos body = living.blockPosition();
        BlockPos eye = BlockPos.containing(living.getX(), living.getEyeY(), living.getZ());
        if (level.getBlockState(body).is(ModBlocks.GAS_ASBESTOS.get())
                || level.getBlockState(eye).is(ModBlocks.GAS_ASBESTOS.get())) {
            ContaminationUtil.applyAsbestos(living, 1);
        }
    }
}
