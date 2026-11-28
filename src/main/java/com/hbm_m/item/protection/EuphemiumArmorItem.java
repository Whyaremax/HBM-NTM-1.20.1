package com.hbm_m.item.protection;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Legacy unpowered endgame suit. The helmet seal is independent of the full-set effects. */
public final class EuphemiumArmorItem extends ArmorItem {
    private static final float FALL_SPEED = -.25F;
    private static final int LEGACY_STRENGTH = 127, EFFECT_DURATION = 5;

    public EuphemiumArmorItem(Type type) {
        super(ModArmorMaterials.EUPHEMIUM, type, new Properties().rarity(Rarity.EPIC));
    }

    public static boolean wearsHelmet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.EUPHEMIUM_HELMET.get());
    }

    public static boolean wearsSet(LivingEntity entity) {
        return wearsHelmet(entity)
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.EUPHEMIUM_PLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.EUPHEMIUM_LEGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.EUPHEMIUM_BOOTS.get());
    }

    public static boolean blocksHit(Player wearer, DamageSource source) {
        return wearsSet(wearer) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.is(com.hbm_m.damagesource.ModDamageTypes.DIGAMMA);
    }

    @Override public void onArmorTick(ItemStack stack, Level level, Player player) {
        if (getEquipmentSlot() != EquipmentSlot.CHEST || !player.isAlive() || player.isSpectator() || !wearsSet(player)) return;
        var motion = player.getDeltaMovement();
        if (motion.y < FALL_SPEED) {
            player.setDeltaMovement(motion.x, FALL_SPEED, motion.z);
            player.resetFallDistance();
        }
        if (!level.isClientSide) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, EFFECT_DURATION, LEGACY_STRENGTH, true, false, false));
            // The legacy Resistance bonus lives in blocksHit so limb damage, void and administrative damage follow the same contract.
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, EFFECT_DURATION, 0, true, false, false));
            // The old field_76443_y was Saturation. Directly fill the food reserve without a ticking instant-effect icon.
            if (player.getFoodData().getFoodLevel() < 20 || player.getFoodData().getSaturationLevel() < 20)
                player.getFoodData().eat(20, .5F);
        }
    }

    // No wear even from direct Forge ItemStack damage setters or armor-damaging enchantments.
    @Override public void setDamage(ItemStack stack, int damage) {}
    @Override public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<T> onBroken) { return 0; }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.euphemium.set").withStyle(ChatFormatting.AQUA));
        if (getEquipmentSlot() == EquipmentSlot.HEAD)
            tooltip.add(Component.translatable("tooltip.hbm_m.euphemium.seal").withStyle(ChatFormatting.GRAY));
    }
}
