package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.compat.FirstAidHealing;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.extprop.HbmLivingProps;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;

/** Special-slot leg upgrades: finite emergency revives or persistent radiation-backed Shackles. */
public final class ArmorRevivalItem extends ItemArmorMod {
    public enum Profile {
        SCRUMPY(1), WILD_PEGASUS(3), SHACKLES(0);
        final int charges;
        Profile(int charges) { this.charges = charges; }
    }

    private static final String SHACKLES_USES = "hbm_m:shacklesUses";
    private static final int MAX_COUNT = 2500; // Avoid overflow or rollover of the cumulative cost.
    private final Profile profile;

    public ArmorRevivalItem(Profile profile) {
        super(new Properties().setNoRepair(), ArmorModificationHelper.extra, profile.charges);
        this.profile = profile;
    }

    @Override public boolean isEnchantable(ItemStack stack) { return false; }
    @Override public boolean isBookEnchantable(ItemStack stack, ItemStack book) { return false; }

    public static boolean tryRevive(LivingEntity wearer, DamageSource source) {
        if (!(wearer.level() instanceof ServerLevel level) || wearer.isRemoved() || wearer.isSpectator()
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || wearer instanceof Player player && player.getAbilities().instabuild) return false;
        var leggings = wearer.getItemBySlot(EquipmentSlot.LEGS);
        if (!(leggings.getItem() instanceof ArmorItem armor) || armor.getEquipmentSlot() != EquipmentSlot.LEGS) return false;
        var mod = ArmorModificationHelper.pryMod(leggings, ArmorModificationHelper.extra);
        if (!(mod.getItem() instanceof ArmorRevivalItem item) || mod.getCount() != 1) return false;
        var profile = item.profile;
        boolean shackles = profile == Profile.SHACKLES;
        var settings = ModClothConfig.get();
        if (shackles && settings.enableRadiation) {
            // Lethal radiation clears the live dose before it applies damage so a
            // successful totem resurrection doesn't immediately die again. Do
            // not let that reset disguise a radiation death from the Shackles.
            if (source.is(ModDamageTypes.RADIATION) || HbmLivingProps.getRadiation(wearer) >= Math.min(1000F, settings.maxPlayerRad))
                return false;
        } else if (!shackles && item.remaining(mod) == 0) return false;

        // In First Aid a zero vital limb is the authoritative death. Never
        // pay a charge or report success if the supported limb adapter failed.
        if (wearer instanceof Player player && ModList.get().isLoaded("firstaid") && !FirstAidHealing.restoreLimbs(player)) return false;
        wearer.setHealth(wearer.getMaxHealth());
        if (!wearer.isAlive() || wearer.isDeadOrDying()) return false;

        if (shackles) {
            int uses = Math.min(MAX_COUNT, shacklesUses(mod) + 1);
            mod.getOrCreateTag().putInt(SHACKLES_USES, uses);
            ArmorModificationHelper.applyMod(leggings, mod);
            HbmLivingProps.incrementRadiation(wearer, (float) uses * uses);
        } else {
            mod.setDamageValue(mod.getDamageValue() + 1);
            if (item.remaining(mod) == 0) ArmorModificationHelper.removeMod(leggings, ArmorModificationHelper.extra);
            else ArmorModificationHelper.applyMod(leggings, mod);
            wearer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 99));
        }
        wearer.playSound(SoundEvents.TOTEM_USE, 1F, .85F);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, wearer.getX(), wearer.getY(.6), wearer.getZ(), 20, .55, .6, .55, .12);
        if (wearer instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.hbm_m.armor_revived", mod.getHoverName()), true);
            player.containerMenu.broadcastChanges();
            if (player.containerMenu != player.inventoryMenu) player.inventoryMenu.broadcastChanges();
        }
        return true;
    }

    public static int shacklesUses(ItemStack stack) {
        return stack.getTag() == null ? 0 : Math.max(0, Math.min(MAX_COUNT, stack.getTag().getInt(SHACKLES_USES)));
    }

    private int remaining(ItemStack stack) { return Math.max(0, profile.charges - stack.getDamageValue()); }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable(profile == Profile.SHACKLES ? "tooltip.hbm_m.shackles" : "tooltip.hbm_m.armor_revive"),
                Component.translatable("tooltip.hbm_m.armor_revive_fit"));
    }

    private List<Component> stateTooltip(ItemStack mod) {
        if (profile != Profile.SHACKLES) return List.of(Component.translatable("tooltip.hbm_m.armor_revive_charges", remaining(mod)).withStyle(ChatFormatting.GOLD));
        int next = Math.min(MAX_COUNT, shacklesUses(mod) + 1);
        return List.of(Component.translatable("tooltip.hbm_m.shackles_next_cost", next * next).withStyle(ChatFormatting.GOLD));
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.addAll(stateTooltip(stack));
    }

    @Override public List<Component> getFittedEffectTooltipLines(ItemStack armor) {
        var lines = new ArrayList<>(getEffectTooltipLines());
        lines.addAll(stateTooltip(ArmorModificationHelper.pryMod(armor, ArmorModificationHelper.extra)));
        return lines;
    }
}
