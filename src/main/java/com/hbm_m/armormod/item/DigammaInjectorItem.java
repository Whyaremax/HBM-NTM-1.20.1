package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.item.ModItems;
import com.hbm_m.platform.PlayerPersistentData;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.UUID;

/** Chest-extra injectors. All dose, wear and max-health transitions are server authoritative. */
public final class DigammaInjectorItem extends ItemArmorMod {
    private static final UUID TRIGAMMA_MODIFIER_ID = UUID.fromString("86d44ca9-44f1-4ca6-bdbb-d9d33bead251");
    private static final String CAP_KEY = "hbm_trigamma_health_cap";
    private static final int STABILITY_TICKS = 60 * 20;
    private final boolean trigamma;

    public DigammaInjectorItem(boolean trigamma) {
        super(new Properties(), ArmorModificationHelper.extra);
        this.trigamma = trigamma;
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable(trigamma ? "tooltip.hbm_m.injector_knife" : "tooltip.hbm_m.injector_5htp"));
    }

    public static void tickPlayer(Player player) {
        if (player.level().isClientSide) return;
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        var tag = PlayerPersistentData.get(player);
        var maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) return;
        var extra = ArmorModificationHelper.pryMod(chest, ArmorModificationHelper.extra);
        boolean active = ModClothConfig.get().enableDigammaHazard && player.isAlive()
                && !player.isSpectator() && !player.getAbilities().instabuild;
        if (!active || !extra.is(ModItems.INJECTOR_KNIFE.get())) {
            if (maxHealth.getModifier(TRIGAMMA_MODIFIER_ID) != null) maxHealth.removeModifier(TRIGAMMA_MODIFIER_ID);
            tag.remove(CAP_KEY);
            float dose = HbmLivingProps.getDigamma(player);
            if (active && extra.is(ModItems.INJECTOR_5HTP.get()) && dose >= 5F) {
                ArmorModificationHelper.removeMod(chest, ArmorModificationHelper.extra);
                HbmLivingProps.setDigamma(player, dose - 5F);
                player.addEffect(new MobEffectInstance(ModEffects.STABILITY.get(), STABILITY_TICKS));
                player.heal(20F);
                player.playSound(SoundEvents.GENERIC_DRINK, 1F, 1.1F);
            }
            return;
        }
        if (player.tickCount % 50 != 0 && maxHealth.getModifier(TRIGAMMA_MODIFIER_ID) != null) return;
        // Derive the cap from the actual attribute including other mods.
        // Keep the health trade-off bound to the worn device; removing that
        // device restores the capacity, but does not heal the player.
        float before = player.getMaxHealth();
        maxHealth.removeModifier(TRIGAMMA_MODIFIER_ID);
        float available = player.getMaxHealth();
        double cap = tag.contains(CAP_KEY, Tag.TAG_ANY_NUMERIC) ? tag.getDouble(CAP_KEY) : available;
        if (!Double.isFinite(cap)) cap = available;
        if (player.tickCount % 50 == 0) cap = Math.max(2D, Math.min(cap, before) - 2D);
        cap = Math.min(available, Math.max(2D, cap));
        tag.putDouble(CAP_KEY, cap);
        if (cap < available) {
            maxHealth.addTransientModifier(new AttributeModifier(TRIGAMMA_MODIFIER_ID, "HBM Trigamma health cap",
                    cap / available - 1D, AttributeModifier.Operation.MULTIPLY_TOTAL));
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
    }
}
