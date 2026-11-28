package com.hbm_m.handler;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.mob.MaskManEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.util.ContaminationUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Loaded-only, once-per-second encounter driven by a survival player's dose and Ore Acidizer milestones. */
@Mod.EventBusSubscriber(modid = MainRegistry.MOD_ID)
public final class MaskManEncounters {
    private static final String TIMER = "hbm_m:mask_man_exposure_seconds";
    private MaskManEncounters() {}

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD || level.getGameTime() % 20 != 0) return;
        if (!ModClothConfig.get().enableMaskManEncounters) return;
        for (var player : level.players()) sample(player);
    }

    public static void sample(ServerPlayer player) {
        var level = player.serverLevel();
        var settings = ModClothConfig.get();
        var saved = player.getPersistentData();
        int delay = Mth.clamp(settings.maskManDelaySeconds, 5, 86_400);
        if (!settings.enableMaskManEncounters || level.dimension() != Level.OVERWORLD || level.getDifficulty() == Difficulty.PEACEFUL
                || !player.isAlive() || player.isCreative() || player.isSpectator() || !qualified(player, settings)) {
            saved.remove(TIMER);
            return;
        }
        int seconds = Mth.clamp(saved.getInt(TIMER), 0, delay - 1) + 1;
        saved.putInt(TIMER, seconds);
        if (delay > 60 && seconds == delay - 60) message(player, "approach", ChatFormatting.RED);
        if (seconds < delay) return;
        saved.remove(TIMER);
        var nearby = new AABB(player.getX() - 80, level.getMinBuildHeight(), player.getZ() - 80,
                player.getX() + 80, level.getMaxBuildHeight(), player.getZ() + 80);
        if (!level.getEntitiesOfClass(MaskManEntity.class, nearby, MaskManEntity::isAlive).isEmpty()) return;
        var origin = player.blockPosition();
        for (int attempt = 0; attempt < 8; attempt++) {
            int dx = Mth.clamp((int) (level.random.nextGaussian() * 20), -48, 48);
            int dz = Mth.clamp((int) (level.random.nextGaussian() * 20), -48, 48);
            if (dx * dx + dz * dz < 64) continue;
            var column = origin.offset(dx, 0, dz);
            if (!level.hasChunkAt(column) || !level.getWorldBorder().isWithinBounds(column)) continue;
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (spawn(level, surface)) {
                message(player, "arrived", ChatFormatting.RED);
                return;
            }
        }
        message(player, "failed", ChatFormatting.BLUE);
    }

    private static boolean qualified(ServerPlayer player, ModClothConfig settings) {
        var item = ModItems.CRYSTALLIZER.get();
        var stat = player.getStats();
        if ((stat.getValue(Stats.ITEM_CRAFTED.get(item)) <= 0 && stat.getValue(Stats.ITEM_USED.get(item)) <= 0)
                || ContaminationUtil.getRads(player) < Mth.clamp(settings.maskManMinimumDose, 0, 1000)) return false;
        if (!settings.maskManRequiresUnderground) return true;
        var level = player.serverLevel();
        return level.hasChunkAt(player.blockPosition())
                && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ()) > player.getY() + 3;
    }

    private static boolean spawn(ServerLevel level, BlockPos pos) {
        var maskMan = ModEntities.MASK_MAN.get().create(level);
        if (maskMan == null) return false;
        maskMan.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, level.random.nextFloat() * 360, 0);
        AABB box = maskMan.getBoundingBox();
        if (!level.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                || !level.noCollision(maskMan) || level.containsAnyLiquid(box)) return false;
        return level.addFreshEntity(maskMan);
    }

    private static void message(ServerPlayer player, String suffix, ChatFormatting style) {
        player.displayClientMessage(Component.translatable("message.hbm_m.mask_man." + suffix).withStyle(style), false);
    }
}
