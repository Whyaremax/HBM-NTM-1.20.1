package com.hbm_m.powerarmor;

import java.util.List;
import java.util.UUID;

import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

/** M1TTY's electric life support, without replacing potion effects or trusting client movement keys. */
public final class EnvironmentSuitArmor extends SealedPowerArmorItem {
    private static final PowerArmorSpecs SPECS = new PowerArmorSpecs(100_000, 1_000, 0, 250)
            .addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 1, true, false))
            .addEffect(new MobEffectInstance(MobEffects.JUMP, 20, 0, true, false));

    private static final AttributeModifier SPRINT = new AttributeModifier(
            UUID.fromString("6ab858ba-d712-485c-bae9-e5e765fc555a"), "Environment suit sprint assist",
            0.1, AttributeModifier.Operation.ADDITION);
    private static final AttributeModifier SWIM = new AttributeModifier(
            UUID.fromString("510995f5-e0b8-490e-b0ca-7625b3224e7c"), "Environment suit swim assist",
            0.75, AttributeModifier.Operation.MULTIPLY_TOTAL);

    public EnvironmentSuitArmor(Type type) {
        super(ModArmorMaterials.ENVIRONMENT, type, SPECS);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.hbm_m.envsuit.diving").withStyle(ChatFormatting.AQUA));
    }

    public static boolean isEnabled(Player player) {
        return !player.isSpectator()
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof EnvironmentSuitArmor
                && hasFSBArmor(player);
    }

    public static boolean underwaterOptics(Player player) {
        return player.isEyeInFluid(FluidTags.WATER) && isEnabled(player);
    }

    /** Called before server movement and drowning logic. Both transient modifiers are cleared on exit or power loss. */
    public static void updateLifeSupport(Player player) {
        boolean active = isEnabled(player);
        boolean inWater = active && player.isInWater();
        setModifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPRINT, active && player.isSprinting());
        setModifier(player.getAttribute(ForgeMod.SWIM_SPEED.get()), SWIM, inWater);
        if (inWater && player.getAirSupply() != player.getMaxAirSupply()) {
            player.setAirSupply(player.getMaxAirSupply());
        }
    }

    private static void setModifier(AttributeInstance attribute, AttributeModifier modifier, boolean enabled) {
        if (attribute == null || attribute.hasModifier(modifier) == enabled) return;
        if (enabled) attribute.addTransientModifier(modifier);
        else attribute.removeModifier(modifier);
    }
}
