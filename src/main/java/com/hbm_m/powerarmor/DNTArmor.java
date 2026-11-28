package com.hbm_m.powerarmor;

import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Original powered Nano Suit, distinct from its passive material and radiation protection. */
public final class DNTArmor extends SealedPowerArmorItem {
    public static final float EXPLOSION_FRACTION = .001F;
    private static final AttributeModifier SPRINT = new AttributeModifier(
            UUID.fromString("6ab858ba-d712-485c-bae9-e5e765fc555a"), "HBM DNT sprint", .25,
            AttributeModifier.Operation.ADDITION);
    private static final PowerArmorSpecs SPECS = new PowerArmorSpecs(1_000_000_000, 1_000_000, 115, 100_000)
            .setFeatures(true, true, true, true)
            .setSounds("hbm_m:step.metal", "hbm_m:step.iron_jump", "hbm_m:step.iron_land")
            .addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20, 9, true, false))
            .addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20, 7, true, false))
            .addEffect(new MobEffectInstance(MobEffects.JUMP, 20, 2, true, false));

    public DNTArmor(Type type) { super(ModArmorMaterials.DNT, type, SPECS); }

    public static boolean hasPoweredDntSet(Player player) {
        return player.isAlive() && !player.isSpectator() && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof DNTArmor
                && hasFSBArmor(player);
    }

    static boolean bypassesSuit(DamageSource source) {
        // Modern administrative kills, void removal, and advanced digamma recovery stay meaningful.
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(ModDamageTypes.DIGAMMA);
    }

    static boolean isBlast(DamageSource source) {
        return source.is(DamageTypeTags.IS_EXPLOSION) || source.is(ModDamageTypes.NUCLEAR_BLAST)
                || source.is(ModDamageTypes.TAU_BLAST) || source.is(ModDamageTypes.BLAST);
    }

    static void payForBlast(Player player, float leakage) {
        if (leakage <= 0) return;
        // Original armor wear divided the already attenuated hit by four (at least one wear point).
        double wear = Math.max(1, Math.floor(leakage / 4D));
        for (var stack : player.getArmorSlots()) if (stack.getItem() instanceof DNTArmor armor)
            armor.dischargeBattery(stack, (long) Math.min(Long.MAX_VALUE, wear * armor.consumption));
    }

    public static void updateSprint(Player player) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        boolean active = player.isSprinting() && hasPoweredDntSet(player);
        boolean installed = speed.getModifier(SPRINT.getId()) != null;
        if (active && !installed) speed.addTransientModifier(SPRINT);
        else if (!active && installed) speed.removeModifier(SPRINT.getId());
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.hbm_m.dnt.protection").withStyle(ChatFormatting.AQUA));
        if (getEquipmentSlot() == EquipmentSlot.FEET)
            tooltip.add(Component.translatable("tooltip.hbm_m.dnt.rocket_boots",
                    Component.keybind("key.jump"), Component.keybind("key.sneak"), Component.keybind("key.hbm_m.lunar_jetpack"))
                    .withStyle(ChatFormatting.GRAY));
    }
}
