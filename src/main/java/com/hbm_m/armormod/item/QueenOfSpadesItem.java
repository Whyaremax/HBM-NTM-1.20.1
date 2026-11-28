package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/** Loot-only, independent one-in-three rolls for the legacy helmet and chestplate mounts. */
public final class QueenOfSpadesItem extends ItemArmorMod {
    public QueenOfSpadesItem() { super(new Properties(), ArmorModificationHelper.helmet_only); }

    public static boolean fits(ArmorItem armor, ItemStack card) {
        return card.getCount() == 1 && (armor.getEquipmentSlot() == EquipmentSlot.HEAD || armor.getEquipmentSlot() == EquipmentSlot.CHEST);
    }

    public static boolean isFitted(ItemStack armor, EquipmentSlot expectedSlot) {
        if (!(armor.getItem() instanceof ArmorItem piece) || piece.getEquipmentSlot() != expectedSlot) return false;
        var fitted = ArmorModificationHelper.pryMod(armor, ArmorModificationHelper.helmet_only);
        return fitted.getItem() instanceof QueenOfSpadesItem && fits(piece, fitted);
    }

    public static boolean tryBlock(Player player, DamageSource source) {
        if (!(player instanceof ServerPlayer server) || !server.isAlive() || server.isSpectator()
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.GENERIC_KILL)) return false;
        if (!wins(server, EquipmentSlot.HEAD) && !wins(server, EquipmentSlot.CHEST)) return false;
        server.playNotifySound(SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, .5f, 1f + server.getRandom().nextFloat() * .5f);
        return true;
    }

    private static boolean wins(ServerPlayer player, EquipmentSlot slot) {
        return isFitted(player.getItemBySlot(slot), slot) && player.getRandom().nextInt(3) == 0;
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.queen_of_spades.effect").withStyle(ChatFormatting.RED),
                Component.translatable("tooltip.hbm_m.queen_of_spades.fit"), Component.translatable("jei.hbm_m.queen_of_spades.source"));
    }

    @Override public List<Component> getFittedEffectTooltipLines(ItemStack armor) {
        return List.of(Component.translatable("tooltip.hbm_m.queen_of_spades.effect").withStyle(ChatFormatting.RED));
    }
}
