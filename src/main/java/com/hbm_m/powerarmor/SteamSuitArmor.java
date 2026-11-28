package com.hbm_m.powerarmor;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** DESH armor with four independently filled steam cells, never an FE battery. */
public final class SteamSuitArmor extends FluidFueledArmor {
    private final Multimap<Attribute, AttributeModifier> wornAttributes;

    public SteamSuitArmor(Type type) {
        super(ModArmorMaterials.STEAMSUIT, type);
        setHasHardLanding(true);
        if (type == Type.CHESTPLATE) addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20, 4, true, false));
        wornAttributes = ImmutableMultimap.<Attribute, AttributeModifier>builder()
                .putAll(super.getDefaultAttributeModifiers(getEquipmentSlot()))
                .put(Attributes.MOVEMENT_SPEED, new AttributeModifier(
                        UUID.nameUUIDFromBytes(("hbm_m:steamsuit/" + type.getName()).getBytes(StandardCharsets.UTF_8)),
                        "Steamsuit weight", -0.025, AttributeModifier.Operation.MULTIPLY_BASE))
                .build();
    }

    public static int getSteam(ItemStack stack) {
        return stack.getItem() instanceof SteamSuitArmor ? getFuel(stack) : 0;
    }

    public static boolean wearsFullSuit(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SteamSuitArmor && wearsFluidSuit(player);
    }

    @Override protected Fluid primaryFuel() { return ModFluids.STEAM.getSource(); }
    @Override public int fuelColor() { return 0x79D3DC; }
    @Override public @NotNull Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == getEquipmentSlot() ? wornAttributes : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.hbm_m.steamsuit_fuel", getSteam(stack), CAPACITY).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.hbm_m.steamsuit_use").withStyle(ChatFormatting.GRAY));
    }
}
