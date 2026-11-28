package com.hbm_m.item.satellite;

import com.hbm_m.item.ISatChip;
import com.hbm_m.satellite.Satellite;
import com.hbm_m.satellite.SatelliteManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Handheld readout for a matching-frequency orbital payload. */
public final class ItemSatInterface extends ItemSatChip {
    public ItemSatInterface(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) return super.use(level, player, hand);
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server)) return InteractionResultHolder.sidedSuccess(stack, true);

        int frequency = ISatChip.getFreqS(stack);
        Satellite satellite = SatelliteManager.get(server).getSatFromFreq(frequency);
        if (satellite == null) {
            player.sendSystemMessage(Component.translatable(
                    "message.hbm_m.satellite.not_connected", frequency).withStyle(ChatFormatting.RED));
        } else {
            player.sendSystemMessage(Component.translatable(
                    "message.hbm_m.satellite.connected", frequency,
                    satellite.getRegistryId().toString()).withStyle(ChatFormatting.GREEN));
            player.sendSystemMessage(satellite.status(server));
        }
        return InteractionResultHolder.success(stack);
    }
}
