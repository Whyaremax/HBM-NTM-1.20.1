package com.hbm_m.armormod.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

public final class BottledCloudItem extends ItemArmorMod {
    private static final AttributeModifier SPEED = new AttributeModifier(
            UUID.fromString("1d11e63e-28c4-4e14-b09f-fe0bd1be708f"), "HBM Bottled Cloud",
            .125D, AttributeModifier.Operation.MULTIPLY_TOTAL);

    public BottledCloudItem() { super(new Properties(), ArmorModificationHelper.plate_only); }

    @Override public Multimap<Attribute, AttributeModifier> getModifiers(ItemStack armor) {
        return ImmutableMultimap.of(Attributes.MOVEMENT_SPEED, SPEED);
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.bottled_cloud"),
                Component.translatable("tooltip.hbm_m.bottled_cloud.source"));
    }

    public static boolean isInstalled(Player player) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == EquipmentSlot.CHEST
                && ArmorModificationHelper.pryMod(chest, ArmorModificationHelper.plate_only).getItem() instanceof BottledCloudItem;
    }
}
