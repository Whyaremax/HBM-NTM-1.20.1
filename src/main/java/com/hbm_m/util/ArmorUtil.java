package com.hbm_m.util;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.PaABattleHazmat;
import com.hbm_m.item.protection.SchrabidiumArmorItem;
import com.hbm_m.item.tags_and_tiers.AsbestosProtectiveChestplateItem;
import com.hbm_m.powerarmor.FauArmor;
import com.hbm_m.powerarmor.SealedPowerArmorItem;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Минимальный порт проверок брони для {@link ContaminationUtil}. Полный {@link com.hbm.util.ArmorUtil} — по мере переноса FSB/роб.
 */
public final class ArmorUtil {

    private ArmorUtil() {
    }

    public static boolean checkForHazmat(LivingEntity entity) {
        return SealedPowerArmorItem.isSealed(entity) || com.hbm_m.item.protection.EuphemiumArmorItem.wearsSet(entity)
                || SchrabidiumArmorItem.wearsSet(entity) || checkArmor(entity,
                ModItems.HAZMAT_HELMET.orElse(null), ModItems.HAZMAT_CHESTPLATE.orElse(null),
                ModItems.HAZMAT_LEGGINGS.orElse(null), ModItems.HAZMAT_BOOTS.orElse(null))
                || checkArmor(entity, ModItems.HAZMAT_HELMET_RED.orElse(null), ModItems.HAZMAT_PLATE_RED.orElse(null),
                        ModItems.HAZMAT_LEGS_RED.orElse(null), ModItems.HAZMAT_BOOTS_RED.orElse(null))
                || checkArmor(entity, ModItems.HAZMAT_HELMET_GREY.orElse(null), ModItems.HAZMAT_PLATE_GREY.orElse(null),
                        ModItems.HAZMAT_LEGS_GREY.orElse(null), ModItems.HAZMAT_BOOTS_GREY.orElse(null))
                || PaABattleHazmat.isSealed(entity)
                || checkArmor(entity, ModItems.LIQUIDATOR_HELMET.orElse(null), ModItems.LIQUIDATOR_CHESTPLATE.orElse(null),
                        ModItems.LIQUIDATOR_LEGGINGS.orElse(null), ModItems.LIQUIDATOR_BOOTS.orElse(null));
    }

    /** Full-suit protection used by beryllium dust. */
    public static boolean checkForAsbestos(LivingEntity entity) {
        return checkForHazmat(entity) || checkArmor(entity,
                ModItems.ASBESTOS_HELMET.orElse(null), ModItems.ASBESTOS_CHESTPLATE.orElse(null),
                ModItems.ASBESTOS_LEGGINGS.orElse(null), ModItems.ASBESTOS_BOOTS.orElse(null));
    }

    /** These HBM chestplates alone block new exposure inside airborne asbestos. */
    public static boolean checkAsbestosChestProtection(LivingEntity entity) {
        return SealedPowerArmorItem.isSealed(entity) || com.hbm_m.item.protection.EuphemiumArmorItem.wearsSet(entity)
                || SchrabidiumArmorItem.wearsSet(entity)
                || entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ASBESTOS_CHESTPLATE.get())
                || entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof AsbestosProtectiveChestplateItem;
    }

    public static boolean checkForHaz2(LivingEntity entity) {
        return (entity instanceof Player player && FauArmor.wearsFullSuit(player))
                || checkDnt(entity)
                || com.hbm_m.item.protection.EuphemiumArmorItem.wearsSet(entity)
                || checkArmor(entity, ModItems.RPA_HELMET.get(), ModItems.RPA_PLATE.get(),
                        ModItems.RPA_LEGS.get(), ModItems.RPA_BOOTS.get())
                || PaABattleHazmat.isSealed(entity)
                || checkArmor(entity, ModItems.LIQUIDATOR_HELMET.get(), ModItems.LIQUIDATOR_CHESTPLATE.get(),
                        ModItems.LIQUIDATOR_LEGGINGS.get(), ModItems.LIQUIDATOR_BOOTS.get());
    }

    public static boolean checkForDigamma(Player player) {
        // Legacy ordinary digamma shielding is passive; the powered air seal
        // and thermal optics use the separate, charge-sensitive FSB check.
        return FauArmor.wearsFullSuit(player) || checkDnt(player) || player.hasEffect(ModEffects.STABILITY.get());
    }

    private static boolean checkDnt(LivingEntity entity) {
        return checkArmor(entity, ModItems.DNT_HELMET.get(), ModItems.DNT_CHESTPLATE.get(),
                ModItems.DNT_LEGGINGS.get(), ModItems.DNT_BOOTS.get());
    }

    public static boolean checkForDigamma2(Player player) {
        if (player.getMaxHealth() >= 3 || !player.hasEffect(ModEffects.STABILITY.get())
                || !checkArmor(player, ModItems.ROBES_HELMET.get(), ModItems.ROBES_PLATE.get(),
                        ModItems.ROBES_LEGS.get(), ModItems.ROBES_BOOTS.get())) return false;
        for (var robe : player.getArmorSlots()) {
            if (ArmorModificationHelper.hasMods(robe)
                    && !ArmorModificationHelper.pryMod(robe, ArmorModificationHelper.cladding).is(ModItems.IRON_CLADDING.get())) {
                return false;
            }
        }
        return true;
    }

    public static boolean checkForFaraday(Player player) {
        for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            var stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof net.minecraft.world.item.ArmorItem piece) || piece.getEquipmentSlot() != slot) return false;
            if (com.hbm_m.handler.HazmatRegistry.getCladding(stack) > 0) continue;
            var material = piece.getMaterial();
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(piece);
            if (id.getNamespace().equals("minecraft") && (material == net.minecraft.world.item.ArmorMaterials.IRON
                    || material == net.minecraft.world.item.ArmorMaterials.GOLD || material == net.minecraft.world.item.ArmorMaterials.CHAIN)) continue;
            if (!id.getNamespace().equals("hbm_m") || !(material instanceof com.hbm_m.item.tools_and_armor.ModArmorMaterials legacy)) return false;
            boolean protectedPiece = switch (legacy) {
                case ALLOY, STARMETAL, SCHRABIDIUM, HAZMAT, HAZMAT_RED, HAZMAT_GREY, EUPHEMIUM, LIQUIDATOR,
                        STEEL, COMBINE_STEEL, T51, AJR, RPA, TITANIUM, HEV, ENVIRONMENT, LUNAR -> true;
                default -> false;
            };
            if (!protectedPiece) return false;
        }
        return true;
    }

    private static boolean checkArmor(LivingEntity entity, Item helmet, Item chest, Item legs, Item boots) {
        if (helmet == null || chest == null || legs == null || boots == null) {
            return false;
        }
        return checkArmorPiece(entity, helmet, EquipmentSlot.HEAD)
                && checkArmorPiece(entity, chest, EquipmentSlot.CHEST)
                && checkArmorPiece(entity, legs, EquipmentSlot.LEGS)
                && checkArmorPiece(entity, boots, EquipmentSlot.FEET);
    }

    private static boolean checkArmorPiece(LivingEntity entity, Item armor, EquipmentSlot slot) {
        ItemStack stack = entity.getItemBySlot(slot);
        return !stack.isEmpty() && stack.is(armor);
    }
}
