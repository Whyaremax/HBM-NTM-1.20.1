package com.hbm_m.item.protection;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

/** A one-use outfit pack. Old armor is returned intact rather than being overwritten. */
public final class HazmatKitItem extends Item {
    private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private final List<Supplier<? extends Item>> outfit;

    public HazmatKitItem(Supplier<? extends Item> head, Supplier<? extends Item> chest,
            Supplier<? extends Item> legs, Supplier<? extends Item> feet) {
        super(new Properties().stacksTo(1));
        outfit = List.of(head, chest, legs, feet);
    }

    public List<ItemStack> unpackedPieces() {
        return outfit.stream().map(each -> new ItemStack(each.get())).toList();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!player.getAbilities().instabuild && SLOTS.stream().map(player::getItemBySlot).anyMatch(EnchantmentHelper::hasBindingCurse)) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.hbm_m.hazmat_kit.bound"), true);
            return InteractionResultHolder.fail(held);
        }
        if (!level.isClientSide) {
            var suit = unpackedPieces();
            for (int i = 0; i < SLOTS.size(); i++) {
                var slot = SLOTS.get(i);
                var previous = player.getItemBySlot(slot);
                player.setItemSlot(slot, suit.get(i));
                if (!previous.isEmpty() && !player.getInventory().add(previous)) player.drop(previous, false);
            }
            if (!player.getAbilities().instabuild) held.shrink(1);
            level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1F, 1F);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.hazmat_kit.equip").withStyle(ChatFormatting.GRAY));
    }
}
