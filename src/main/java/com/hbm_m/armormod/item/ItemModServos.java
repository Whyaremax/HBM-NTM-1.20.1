package com.hbm_m.armormod.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

public final class ItemModServos extends ItemArmorMod {
    private final boolean desh;

    public ItemModServos(boolean desh) {
        super(new Properties(), ArmorModificationHelper.servos);
        this.desh = desh;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getModifiers(ItemStack stack) {
        if (!(stack.getItem() instanceof ArmorItem armor)) return ImmutableMultimap.of();
        return switch (armor.getType()) {
            case CHESTPLATE -> ImmutableMultimap.of(Attributes.ATTACK_DAMAGE,
                    createModifier(stack, Attributes.ATTACK_DAMAGE, "HBM servo strength",
                            desh ? 1.5D : .5D, AttributeModifier.Operation.MULTIPLY_TOTAL));
            case LEGGINGS -> ImmutableMultimap.of(Attributes.MOVEMENT_SPEED,
                    createModifier(stack, Attributes.MOVEMENT_SPEED, "HBM servo movement",
                            desh ? .5D : .25D, AttributeModifier.Operation.MULTIPLY_TOTAL));
            default -> ImmutableMultimap.of();
        };
    }

    private Component chestTooltip() {
        return Component.translatable("tooltip.hbm_m.servos.chest", desh ? "III" : "I", desh ? 150 : 50);
    }

    private Component legsTooltip() {
        return Component.translatable("tooltip.hbm_m.servos.legs", desh ? "III" : "II", desh ? 50 : 25);
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(chestTooltip(), legsTooltip());
    }

    @Override public List<Component> getFittedEffectTooltipLines(ItemStack armor) {
        if (armor.getItem() instanceof ArmorItem piece) {
            return switch (piece.getType()) {
                case CHESTPLATE -> List.of(chestTooltip());
                case LEGGINGS -> List.of(legsTooltip());
                default -> List.of();
            };
        }
        return List.of();
    }

    public static void tickEffects(LivingEntity wearer) {
        if (wearer.level().isClientSide() || !wearer.isAlive() || wearer.tickCount % 10 != 0 || wearer.isSpectator()) return;
        if (wornServos(wearer, EquipmentSlot.CHEST) instanceof ItemModServos chest)
            pulse(wearer, MobEffects.DIG_SPEED, chest.desh ? 2 : 0);
        if (wornServos(wearer, EquipmentSlot.LEGS) instanceof ItemModServos legs)
            pulse(wearer, MobEffects.JUMP, legs.desh ? 2 : 1);
    }

    private static net.minecraft.world.item.Item wornServos(LivingEntity wearer, EquipmentSlot slot) {
        ItemStack stack = wearer.getItemBySlot(slot);
        if (!(stack.getItem() instanceof ArmorItem armor) || armor.getEquipmentSlot() != slot)
            return net.minecraft.world.item.Items.AIR;
        return ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.servos).getItem();
    }

    private static void pulse(LivingEntity wearer, MobEffect effect, int amplifier) {
        var existing = wearer.getEffect(effect);
        if (existing == null || existing.getAmplifier() < amplifier
                || (existing.getAmplifier() == amplifier && existing.getDuration() <= 30)) {
            // As in the source, removal lets this short effect expire instead
            // of clearing an independent effect added by a potion or beacon.
            wearer.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false));
        }
    }
}
