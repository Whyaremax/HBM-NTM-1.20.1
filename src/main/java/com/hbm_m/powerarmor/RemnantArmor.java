package com.hbm_m.powerarmor;

import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Remnants and NCR Ranger are deliberately not interchangeable powered sets. */
public final class RemnantArmor extends SealedPowerArmorItem {
    public enum Suit { REMNANTS, NCR_RANGER }

    private static final AttributeModifier RANGER_SPRINT = new AttributeModifier(
            UUID.fromString("59bf9b6d-986f-40c3-b65c-f643ed32952e"), "HBM NCR Ranger sprint", .1,
            AttributeModifier.Operation.ADDITION);
    private static final PowerArmorSpecs SPECS = new PowerArmorSpecs(2_500_000, 10_000, 25, 2_000)
            // Landing is resolved before a damage source exists; other defenses use the resistance table.
            .setResistances(1F, 0F, 0F, 0F, 0F, 0F, 0F)
            .setFeatures(true, false, true, true)
            .setSounds("hbm_m:step.powered", "hbm_m:step.powered", "hbm_m:step.powered")
            .addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20, 3, true, false));

    private final Suit suit;

    public RemnantArmor(Type type, Suit suit) {
        super(suit == Suit.REMNANTS ? ModArmorMaterials.RPA : ModArmorMaterials.NCRPA, type, SPECS);
        this.suit = suit;
    }

    public Suit suit() { return suit; }

    @Override public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String layer) {
        String prefix = suit == Suit.REMNANTS ? "rpa" : "ncrpa";
        String part = switch (slot) {
            case HEAD -> "helmet";
            case LEGS, FEET -> "leg";
            default -> "chest";
        };
        return "hbm_m:textures/block/armor/" + prefix + "_" + part + ".png";
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (suit != Suit.NCR_RANGER) return;
        tooltip.add(Component.translatable("tooltip.hbm_m.ncrpa.source").withStyle(ChatFormatting.GRAY));
        if (getType() == Type.HELMET) tooltip.add(Component.translatable("tooltip.hbm_m.ncrpa.optics").withStyle(ChatFormatting.GRAY));
        if (getType() == Type.CHESTPLATE) {
            tooltip.add(Component.translatable("tooltip.hbm_m.ncrpa.sprint").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.hbm_m.ncr_ranged.suit").withStyle(ChatFormatting.GRAY));
        }
    }

    public static boolean wearsChest(Player player, Suit suit) {
        return player != null && player.isAlive() && !player.isSpectator()
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof RemnantArmor armor
                && armor.suit == suit && armor.getType() == Type.CHESTPLATE;
    }

    public static boolean hasRangerOptics(Player player) {
        return wearsChest(player, Suit.NCR_RANGER) && hasFSBArmor(player);
    }

    /** Legacy NCR chestplate mechanically assists sprinting, even if the rest of the suit is off. */
    static void updateSprint(Player player) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        if (player.isSprinting() && wearsChest(player, Suit.NCR_RANGER)) {
            if (!speed.hasModifier(RANGER_SPRINT)) speed.addTransientModifier(RANGER_SPRINT);
        } else if (speed.hasModifier(RANGER_SPRINT)) {
            speed.removeModifier(RANGER_SPRINT);
        }
    }
}
