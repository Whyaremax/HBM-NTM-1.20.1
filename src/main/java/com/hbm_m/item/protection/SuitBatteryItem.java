package com.hbm_m.item.protection;

import java.util.List;
import java.util.function.BooleanSupplier;

import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import com.hbm_m.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A paid, one-use charge for worn power armor, not an output battery capability. */
public final class SuitBatteryItem extends Item {
    public static final long CHARGE_PER_PIECE = 150_000;

    public SuitBatteryItem() {
        super(new Properties().stacksTo(4));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack battery = player.getItemInHand(hand);
        var result = activate(level, player, () -> {
            if (battery.isEmpty()) return false;
            battery.shrink(1);
            return true;
        });
        return new InteractionResultHolder<>(result, battery);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        appendChargingTooltip(tooltip);
    }

    public static void appendChargingTooltip(List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.hbm_m.suit_battery.charge").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.hbm_m.suit_battery.requirements").withStyle(ChatFormatting.GRAY));
    }

    /** Only the logical server may remove the pickup and apply a charge. */
    public static InteractionResult activate(Level level, Player player, BooleanSupplier consume) {
        if (player.isSpectator() || !ModArmorFSB.hasFSBArmorIgnoreCharge(player)) return InteractionResult.PASS;
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof ModArmorFSBPowered poweredChest)) return InteractionResult.PASS;
        boolean needsCharge = false;
        for (ItemStack worn : player.getArmorSlots()) {
            if (matchingArmor(worn, poweredChest) && worn.getItem() instanceof ModArmorFSBPowered powered
                    && powered.getCharge(worn) < powered.getMaxCharge(worn)) {
                needsCharge = true;
                break;
            }
        }
        if (!needsCharge) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!consume.getAsBoolean()) return InteractionResult.PASS;

        for (ItemStack worn : player.getArmorSlots()) {
            if (matchingArmor(worn, poweredChest) && worn.getItem() instanceof ModArmorFSBPowered powered) {
                powered.chargeBattery(worn, CHARGE_PER_PIECE);
            }
        }
        player.getInventory().setChanged();
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.inventoryMenu.broadcastChanges();
        level.playSound(null, player.blockPosition(), ModSounds.SUIT_BATTERY.get(), SoundSource.PLAYERS, 1F, 1F);
        return InteractionResult.CONSUME;
    }

    private static boolean matchingArmor(ItemStack stack, ModArmorFSBPowered chest) {
        return stack.getItem() instanceof ModArmorFSBPowered piece && !stack.isEmpty()
                && piece.getClass() == chest.getClass() && piece.getMaterial() == chest.getMaterial();
    }
}
