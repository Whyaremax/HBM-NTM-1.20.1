package com.hbm_m.armormod.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class IronCladdingItem extends ItemArmorMod {
    public IronCladdingItem() { super(new Properties(), ArmorModificationHelper.cladding); }

    @Override public Multimap<Attribute, AttributeModifier> getModifiers(ItemStack armor) {
        return ImmutableMultimap.of(Attributes.KNOCKBACK_RESISTANCE,
                createModifier(armor, Attributes.KNOCKBACK_RESISTANCE, "HBM iron cladding", .5, AttributeModifier.Operation.ADDITION));
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.iron_cladding"));
    }
}
