package com.hbm_m.powerarmor;

import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import com.hbm_m.powerarmor.layer.PowerArmorEmptyModel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;

import java.util.UUID;
import java.util.function.Consumer;

/** The two legacy loot-only suits use no battery and wear neither armor nor a power cell down. */
public final class ExpeditionArmor extends ModArmorFSB {
    private static final AttributeModifier STEP = new AttributeModifier(UUID.fromString("38b3d341-810f-4712-ab53-baa89ffacab6"),
            "HBM expedition armor step", .4D, AttributeModifier.Operation.ADDITION);
    public enum Suit { TAURUN, TRENCHMASTER }
    private final Suit suit;

    public ExpeditionArmor(Type type, Suit suit) {
        super(suit == Suit.TAURUN ? ModArmorMaterials.TAURUN : ModArmorMaterials.TRENCHMASTER, type,
                new Item.Properties(), suit == Suit.TAURUN ? "hbm_m:textures/block/armor/taurun_chest.png"
                        : "hbm_m:textures/block/armor/trenchmaster_chest.png");
        this.suit = suit;
        setStepSize(1);
        effect(MobEffects.DAMAGE_BOOST, suit == Suit.TAURUN ? 0 : 2);
        if (suit == Suit.TRENCHMASTER) {
            effect(MobEffects.DIG_SPEED, 1);
            effect(MobEffects.JUMP, 1);
            effect(MobEffects.MOVEMENT_SPEED, 0);
            enableVATS(true);
        }
    }

    private void effect(MobEffect type, int amp) { addEffect(new MobEffectInstance(type, 20, amp, true, false, true)); }
    public Suit suit() { return suit; }

    public static boolean wearsFullSet(LivingEntity entity) {
        if (!(entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ExpeditionArmor chest)) return false;
        for (var type : Type.values()) {
            if (!(entity.getItemBySlot(type.getSlot()).getItem() instanceof ExpeditionArmor piece)
                    || piece.getType() != type || piece.suit != chest.suit) return false;
        }
        return true;
    }

    public static boolean isTrenchmaster(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ExpeditionArmor piece
                && piece.suit == Suit.TRENCHMASTER && wearsFullSet(player);
    }

    public static void tickStep(Player player) {
        var attribute = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (attribute == null) return;
        if (player.isAlive() && !player.isSpectator() && wearsFullSet(player)) {
            if (!attribute.hasModifier(STEP)) attribute.addTransientModifier(STEP);
        } else if (attribute.hasModifier(STEP)) {
            attribute.removeModifier(STEP);
        }
    }

    public static boolean cannotDodge(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_ARMOR) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.is(DamageTypes.GENERIC_KILL) || source.is(ModDamageTypes.RADIATION)
                || source.is(ModDamageTypes.DIGAMMA) || source.is(ModDamageTypes.ASBESTOS);
    }

    @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(PowerArmorEmptyModel.itemExtension());
    }
}
