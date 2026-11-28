package com.hbm_m.item.protection;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class MiningHelmetItem extends ArmorItem {
    private static final String LAMP = "isOn";
    public static final float THRESHOLD = .5F;

    public MiningHelmetItem() {
        super(ModArmorMaterials.MINING_HELMET, Type.HELMET, new Properties().stacksTo(1));
    }

    public static boolean isLampOn(ItemStack stack) {
        return stack.is(ModItems.NO9.get()) && stack.hasTag() && stack.getTag().getBoolean(LAMP);
    }

    public static boolean setLamp(ServerPlayer actor, boolean enabled) {
        var helmet = actor.getItemBySlot(EquipmentSlot.HEAD);
        if (!actor.isAlive() || actor.isSpectator() || !helmet.is(ModItems.NO9.get())
                || isLampOn(helmet) == enabled || actor.getCooldowns().isOnCooldown(helmet.getItem())) return false;
        helmet.getOrCreateTag().putBoolean(LAMP, enabled);
        actor.getCooldowns().addCooldown(helmet.getItem(), 4);
        actor.serverLevel().playSound(null, actor.blockPosition(),
                enabled ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH,
                SoundSource.PLAYERS, enabled ? 1F : .5F, enabled ? 1.5F : 2F);
        actor.inventoryMenu.broadcastChanges();
        return true;
    }

    public static boolean reduces(LivingEntity entity, DamageSource damage) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.NO9.get())
                && !damage.is(DamageTypeTags.BYPASSES_ARMOR) && !damage.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    // The original OBJ is rendered over the moving head by the dedicated armor layer.
    @Override public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "hbm_m:textures/block/armor/no9_helmet.png";
    }

    @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        com.hbm_m.powerarmor.render.MiningHelmetModels.hideVanilla(consumer);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flags) {
        tooltip.add(Component.translatable("tooltip.hbm_m.no9.threshold", THRESHOLD).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("tooltip.hbm_m.no9.lamp",
                Component.keybind("key.hbm_m.mining_lamp")).withStyle(ChatFormatting.GRAY));
    }
}
