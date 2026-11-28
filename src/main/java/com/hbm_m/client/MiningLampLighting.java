package com.hbm_m.client;

import com.hbm_m.item.protection.MiningHelmetItem;
import com.hbm_m.main.MainRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** One virtual client light source at the face lit by the mining helmet. No blocks are altered. */
@Mod.EventBusSubscriber(modid = MainRegistry.MOD_ID, value = Dist.CLIENT)
public final class MiningLampLighting {
    private static final int RANGE = 50;
    private record Light(ClientChunkCache owner, BlockPos pos, long packedPos, int strength) {}
    private static volatile Light source;
    private MiningLampLighting() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        var level = client.level;
        var player = client.player;
        if (level == null || player == null || player.isSpectator() || !player.isAlive()
                || !MiningHelmetItem.isLampOn(player.getItemBySlot(EquipmentSlot.HEAD))) {
            change(level, null, 0);
            return;
        }
        if ((level.getGameTime() & 1L) != 0) return;
        var hit = player.pick(RANGE, 1F, false);
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
            var pos = block.getBlockPos().relative(block.getDirection());
            int strength = Mth.clamp((int) (25 - player.getEyePosition().distanceTo(block.getLocation()) * 25 / RANGE), 0, 15);
            if (strength > 0 && level.hasChunkAt(pos) && level.getBlockState(pos).isAir()) {
                change(level, pos, strength);
                return;
            }
        }
        change(level, null, 0);
    }

    private static void change(ClientLevel level, BlockPos pos, int strength) {
        var old = source;
        var owner = level == null ? null : level.getChunkSource();
        if (old != null && old.owner() == owner && old.pos().equals(pos) && old.strength() == strength) {
            // Normal server light packets can replace a section's client light data.
            if ((level.getGameTime() & 7L) == 0 && level.getBrightness(LightLayer.BLOCK, pos) < strength)
                level.getLightEngine().checkBlock(pos);
            return;
        }
        if (old == null && pos == null) return;
        source = owner == null || pos == null ? null : new Light(owner, pos.immutable(), pos.asLong(), strength);
        if (old != null && old.owner() == owner && level.hasChunkAt(old.pos())) level.getLightEngine().checkBlock(old.pos());
        if (source != null) level.getLightEngine().checkBlock(pos);
    }

    public static int emission(Object owner, long packedPos) {
        var light = source;
        return light != null && light.packedPos() == packedPos && light.owner() == owner ? light.strength() : 0;
    }
}
