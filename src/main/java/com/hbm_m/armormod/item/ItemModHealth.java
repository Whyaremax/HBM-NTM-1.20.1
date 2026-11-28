package com.hbm_m.armormod.item;

// Это мод, который увеличивает максимальное здоровье игрока при установке на броню.
// Он подходит для всех типов брони и добавляет соответствующую строку в тултип
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class ItemModHealth extends ItemArmorMod {

    private final double health;


    public ItemModHealth(Properties pProperties, int type, double health) {
        super(pProperties, type);
        this.health = health;
    }

    public boolean canFit(ArmorItem armor) { return armor.getType() == ArmorItem.Type.CHESTPLATE; }

    @Override
    public List<Component> getEffectTooltipLines() {
        double hearts = health / 2D;
        String display = hearts == (long) hearts ? Long.toString((long) hearts) : Double.toString(hearts);
        var bonus = Component.translatable("tooltip.hbm_m.armor_health_bonus", display).withStyle(ChatFormatting.RED);
        var slot = Component.translatable("tooltip.hbm_m.armor_health_fit");
        return this == com.hbm_m.item.ModItems.BLACK_DIAMOND.orElse(null)
                ? List.of(bonus, slot, Component.translatable("tooltip.hbm_m.armor_health_nostalgia").withStyle(ChatFormatting.DARK_GRAY))
                : List.of(bonus, slot);
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getModifiers(ItemStack armor) {
        Multimap<Attribute, AttributeModifier> multimap = HashMultimap.create();
        if (!(armor.getItem() instanceof ArmorItem piece) || !canFit(piece)) return multimap;
        multimap.put(
            Attributes.MAX_HEALTH,
            createModifier(armor, Attributes.MAX_HEALTH, "HBM Armor Mod Health", this.health, AttributeModifier.Operation.ADDITION)
        );

        return multimap;
    }

}
