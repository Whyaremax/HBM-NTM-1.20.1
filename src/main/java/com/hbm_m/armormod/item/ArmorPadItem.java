package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

public final class ArmorPadItem extends ItemArmorMod {
    public enum Kind {
        RUBBER(.5F), SLIME(.25F), STATIC(.75F);

        final float fallMultiplier;
        Kind(float fallMultiplier) { this.fallMultiplier = fallMultiplier; }
    }

    // Packet-driven movement can arrive before the player's tick resets walkDistO.
    // Sample the server's accumulated walk distance once per tick, only for wearers.
    private record WalkSample(long tick, float distance) {}
    private static final Map<ServerPlayer, WalkSample> WALKING = new WeakHashMap<>();
    private final Kind kind;

    public ArmorPadItem(Kind kind) {
        super(new Properties(), ArmorModificationHelper.boots_only);
        this.kind = kind;
    }

    @Override
    public List<Component> getEffectTooltipLines() {
        var reduction = Component.translatable("tooltip.hbm_m.armor_pads.fall", Math.round(100 * (1 - kind.fallMultiplier)));
        if (kind == Kind.STATIC) return List.of(reduction, Component.translatable("tooltip.hbm_m.armor_pads.static"));
        return List.of(reduction);
    }

    private static ArmorPadItem wornPad(LivingEntity wearer) {
        ItemStack boots = wearer.getItemBySlot(EquipmentSlot.FEET);
        if (boots.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == EquipmentSlot.FEET
                && ArmorModificationHelper.pryMod(boots, ArmorModificationHelper.boots_only).getItem() instanceof ArmorPadItem pad)
            return pad;
        return null;
    }

    public static float cushionFall(LivingEntity wearer, float amount) {
        var pad = wornPad(wearer);
        return pad == null ? amount : amount * pad.kind.fallMultiplier;
    }

    public static void tickWalking(ServerPlayer player) {
        var pad = wornPad(player);
        if (pad == null || pad.kind != Kind.STATIC || player.isSpectator() || player.getAbilities().instabuild) {
            WALKING.remove(player);
            return;
        }
        long tick = player.level().getGameTime();
        WalkSample now = new WalkSample(tick, player.walkDist);
        WalkSample previous = WALKING.get(player);
        if (previous != null && previous.tick == tick) return;
        WALKING.put(player, now);
        if (previous == null || previous.tick + 1 != tick || !(now.distance > previous.distance)
                || !player.onGround() || player.isPassenger() || player.isSwimming() || !ModArmorFSB.hasFSBArmorIgnoreCharge(player)) return;
        for (ItemStack stack : player.getArmorSlots()) {
            if (stack.getItem() instanceof ModArmorFSBPowered piece) {
                long charge = piece.drain / 2;
                if (charge == 0) charge = piece.consumption / 40;
                if (charge > 0 && piece.getCharge(stack) < piece.getMaxCharge(stack)) piece.chargeBattery(stack, charge);
            }
        }
    }
}
