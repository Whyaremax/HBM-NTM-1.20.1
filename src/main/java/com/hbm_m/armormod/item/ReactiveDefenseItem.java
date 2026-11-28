package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ReactiveDefenseItem extends ItemArmorMod {
    public enum Kind {
        INK("ink"), WATER("bathwater"), WATER_MK2("bathwater_mk2");
        private final String id;
        Kind(String id) { this.id = id; }
    }

    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final List<Item> FLOWERS = List.of(Items.POPPY, Items.BLUE_ORCHID, Items.ALLIUM, Items.AZURE_BLUET,
            Items.RED_TULIP, Items.ORANGE_TULIP, Items.WHITE_TULIP, Items.PINK_TULIP, Items.OXEYE_DAISY);
    private final Kind kind;

    public ReactiveDefenseItem(Kind kind) {
        super(new Properties(), ArmorModificationHelper.extra);
        this.kind = kind;
    }

    public static List<Item> legacyFlowers() { return FLOWERS; }

    /** The causing entity is the shooter for indirect hits; never apply an effect to the projectile. */
    public static boolean defend(LivingEntity wearer, DamageSource hit) {
        if (wearer.level().isClientSide || !wearer.isAlive()
                || hit.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || hit.isCreativePlayer()) return false;
        boolean cancel = false, poison = false, wither = false;
        for (var slot : SLOTS) {
            var worn = wearer.getItemBySlot(slot);
            if (!(worn.getItem() instanceof ArmorItem armor) || armor.getEquipmentSlot() != slot
                    || !(ArmorModificationHelper.pryMod(worn, ArmorModificationHelper.extra).getItem()
                    instanceof ReactiveDefenseItem part)) continue;
            switch (part.kind) {
                case WATER -> poison = true;
                case WATER_MK2 -> wither = true;
                case INK -> {
                    if (wearer.getRandom().nextInt(10) == 0) {
                        cancel = true;
                        if (wearer.getRandom().nextInt(10) == 0) wearer.spawnAtLocation(Items.DANDELION, 1);
                        wearer.spawnAtLocation(FLOWERS.get(wearer.getRandom().nextInt(FLOWERS.size())), 1);
                    }
                }
            }
        }
        if (hit.getEntity() instanceof LivingEntity attacker && attacker.isAlive()) {
            if (poison) attacker.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 2));
            if (wither) attacker.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 4));
        }
        return cancel;
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m." + kind.id),
                Component.translatable("jei.hbm_m." + kind.id + "_source"));
    }

    @Override public List<Component> getFittedEffectTooltipLines(ItemStack armor) {
        return List.of(Component.translatable("tooltip.hbm_m." + kind.id));
    }
}
