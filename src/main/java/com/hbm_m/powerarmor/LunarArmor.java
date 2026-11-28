package com.hbm_m.powerarmor;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Base Lunar cybernetic set. Its passive shielding is distinct from the powered Rad-X bonus. */
public final class LunarArmor extends ModPowerArmorItem {
    public static final int SHUTDOWN_GRACE = 100;
    private static final String ONLINE = "hbm_lunar_online";
    private static final String DUE = "hbm_lunar_shutdown_due";
    private static final PowerArmorSpecs SPECS = new PowerArmorSpecs(10_000_000, 10_000, 100, 1_000)
            .setFeatures(true, true, true, true)
            .setDR(1, 0, 0, 0, 0, 0, 0, 0)
            .setSounds("hbm_m:step.metal", "hbm_m:step.iron_jump", "hbm_m:step.iron_land")
            .addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 1, true, false))
            .addEffect(new MobEffectInstance(MobEffects.JUMP, 20, 0, true, false))
            .addEffect(new MobEffectInstance(MobEffects.SATURATION, 20, 0, true, false));
    private final boolean winged;

    public LunarArmor(Type type) {
        this(type, false);
    }

    public LunarArmor(Type type, boolean winged) {
        super(ModArmorMaterials.LUNAR, type, new Properties(), SPECS);
        this.winged = winged;
    }

    public boolean isWinged() { return winged; }

    public static boolean hasPoweredLunarSet(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof LunarArmor && hasFSBArmor(player);
    }

    public static boolean hasPoweredWingedSet(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof LunarArmor armor
                && armor.isWinged() && hasFSBArmor(player);
    }

    @Override
    public void onArmorTick(ItemStack stack, Level level, Player player) {
        // Record the powered edge before any piece spends its final charge.
        if (!level.isClientSide && ModClothConfig.get().enableLunarShutdownPenalty && !player.isCreative()
                && !player.isSpectator() && player.isAlive() && hasPoweredLunarSet(player)) {
            var state = player.getItemBySlot(EquipmentSlot.HEAD).getOrCreateTag();
            if (!state.getBoolean(ONLINE)) state.putBoolean(ONLINE, true);
            if (state.contains(DUE)) state.remove(DUE);
        }
        super.onArmorTick(stack, level, player);
        if (level.isClientSide || getEquipmentSlot() != EquipmentSlot.HEAD || player.getItemBySlot(EquipmentSlot.HEAD) != stack) return;

        if (!ModClothConfig.get().enableLunarShutdownPenalty || player.isCreative() || player.isSpectator()
                || !player.isAlive() || !hasFSBArmorIgnoreCharge(player)) {
            clearShutdown(stack);
            return;
        }
        if (hasFSBArmor(player)) return;
        var state = stack.getTag();
        if (state == null || !state.getBoolean(ONLINE)) return; // Trying on an uncharged set is harmless.

        long now = level.getGameTime();
        long deadline = state.getLong(DUE);
        if (deadline == 0 || deadline > now + SHUTDOWN_GRACE) {
            state.putLong(DUE, now + SHUTDOWN_GRACE);
            player.displayClientMessage(Component.translatable("message.hbm_m.lunar.shutdown_warning").withStyle(ChatFormatting.RED), true);
        } else if (now >= deadline) {
            clearShutdown(stack);
            if (net.minecraft.world.item.enchantment.EnchantmentHelper.hasBindingCurse(stack)) return;
            // Vacate the worn slot before handing the real stack to the inventory.
            // The vanilla insert mutates its count; only drop the remaining stack.
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.getInventory().add(stack);
            if (!stack.isEmpty() && player.drop(stack, false) == null) {
                player.setItemSlot(EquipmentSlot.HEAD, stack); // Another server mod may veto the drop.
                return;
            }
            player.hurt(ModDamageSources.lunar(level), 1000F);
        }
    }

    private static void clearShutdown(ItemStack stack) {
        var state = stack.getTag();
        if (state != null) {
            state.remove(ONLINE);
            state.remove(DUE);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!level.isClientSide && getEquipmentSlot() == EquipmentSlot.HEAD
                && entity instanceof Player player && player.getItemBySlot(EquipmentSlot.HEAD) != stack) {
            clearShutdown(stack);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (getEquipmentSlot() == EquipmentSlot.HEAD) {
            tooltip.add(Component.translatable("tooltip.hbm_m.lunar.shutdown").withStyle(ChatFormatting.GOLD));
        }
        if (winged) {
            tooltip.add(Component.translatable("tooltip.hbm_m.lunar.jetpack").withStyle(ChatFormatting.GRAY));
        }
    }
}
