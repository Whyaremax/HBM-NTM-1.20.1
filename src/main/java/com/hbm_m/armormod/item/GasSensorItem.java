package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.effect.EntityMist;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.sound.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/** A personal alarm for actual HBM clouds, not a detector for any item tagged as a gas. */
public final class GasSensorItem extends ItemArmorMod {
    private static final int HORIZONTAL = 6;
    private static final int VERTICAL = 2;
    private static final int INTERVAL = 20;

    public GasSensorItem() {
        super(new Properties(), ArmorModificationHelper.extra);
    }

    @Override
    public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.gas_sensor"));
    }

    public static boolean carriesSensor(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return false;
        if (player.getOffhandItem().getItem() instanceof GasSensorItem) return true;
        for (ItemStack item : player.getInventory().items)
            if (item.getItem() instanceof GasSensorItem) return true;
        for (ItemStack stack : player.getArmorSlots())
            if (stack.getItem() instanceof ArmorItem
                    && ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.extra).getItem() instanceof GasSensorItem)
                return true;
        return false;
    }

    public static void tickWarning(ServerPlayer player) {
        // Distribute scans over the second, and warn only once even with several sensors.
        if (Math.floorMod(player.level().getGameTime() + player.getId(), INTERVAL) != 0 || !carriesSensor(player)) return;
        if (hasNearbyGas(player.serverLevel(), BlockPos.containing(player.getEyePosition()))) {
            player.playNotifySound(ModSounds.GAS_SENSOR_ALERT.get(), SoundSource.PLAYERS, 1F, 1.5F);
            player.displayClientMessage(Component.translatable("message.hbm_m.gas_sensor.warning"), true);
        }
    }

    public static boolean hasNearbyGas(ServerLevel level, BlockPos eye) {
        var config = ModClothConfig.get();
        if (!config.enableAirborneAsbestos && !config.enableRadiation && !config.enableToxicGasHazard) return false;
        int minX = eye.getX() - HORIZONTAL, maxX = eye.getX() + HORIZONTAL;
        int minZ = eye.getZ() - HORIZONTAL, maxZ = eye.getZ() + HORIZONTAL;
        int minY = Math.max(level.getMinBuildHeight(), eye.getY() - VERTICAL);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, eye.getY() + VERTICAL);
        if (minY > maxY) return false;

        if (config.enableAirborneAsbestos || config.enableRadiation) {
            var asbestos = ModBlocks.GAS_ASBESTOS.get();
            var tombGas = ModBlocks.GAS_RADON_TOMB.get();
            var probe = new BlockPos.MutableBlockPos();
            for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
                for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                    var chunk = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null) continue; // Never generate or force-load nearby terrain.
                    int fromX = Math.max(minX, SectionPos.sectionToBlockCoord(cx));
                    int fromZ = Math.max(minZ, SectionPos.sectionToBlockCoord(cz));
                    int toX = Math.min(maxX, SectionPos.sectionToBlockCoord(cx, 15));
                    int toZ = Math.min(maxZ, SectionPos.sectionToBlockCoord(cz, 15));
                    for (int y = minY; y <= maxY; y++) {
                        if (chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir()) continue;
                        for (int x = fromX; x <= toX; x++) for (int z = fromZ; z <= toZ; z++) {
                            var block = chunk.getBlockState(probe.set(x, y, z)).getBlock();
                            if ((config.enableAirborneAsbestos && block == asbestos)
                                    || (config.enableRadiation && block == tombGas)) return true;
                        }
                    }
                }
            }
        }
        if (!config.enableToxicGasHazard) return false;
        var area = new AABB(minX, minY, minZ, maxX + 1D, maxY + 1D, maxZ + 1D);
        return !level.getEntitiesOfClass(EntityMist.class, area, mist -> {
            var fluid = mist.getFluidType().getFluid();
            return ModFluids.PHOSGENE.getSource().isSame(fluid) || ModFluids.SOURGAS.getSource().isSame(fluid);
        }).isEmpty();
    }
}
