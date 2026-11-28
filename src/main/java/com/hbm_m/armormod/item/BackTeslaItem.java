package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import com.hbm_m.powerarmor.TeslaDischarge;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** The legacy back module draws from the fitted powered chestplate, never from inventory. */
public final class BackTeslaItem extends ItemArmorMod {
    public BackTeslaItem() { super(new Properties(), ArmorModificationHelper.plate_only); }

    public static boolean isFitted(ItemStack chest) {
        if (!(chest.getItem() instanceof ModArmorFSBPowered armor) || armor.getEquipmentSlot() != EquipmentSlot.CHEST) return false;
        var mod = ArmorModificationHelper.pryMod(chest, ArmorModificationHelper.plate_only);
        return mod.getCount() == 1 && mod.getItem() instanceof BackTeslaItem;
    }

    public static int tick(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive() || player.getAbilities().instabuild) return 0;
        var level = player.serverLevel();
        if (Math.floorMod(level.getGameTime() + player.getId(), TeslaDischarge.PERIOD) != 0) return 0;
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!isFitted(chest) || !ModArmorFSB.hasFSBArmor(player)) return 0;
        var armor = (ModArmorFSBPowered) chest.getItem();
        long paid = Math.max(0L, armor.consumption);
        if (armor.getCharge(chest) < Math.max(1L, paid)) return 0;
        int arcs = TeslaDischarge.pulse(level, player.position().add(0, 1.25, 0), 5, player);
        // The old per-tick 1-in-5 wear roll spent one normal chest impact charge.
        // Pay it once per bounded five-tick pulse that actually finds an arc.
        if (arcs > 0 && paid > 0) armor.dischargeBattery(chest, paid);
        return arcs;
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.back_tesla.set"),
                Component.translatable("tooltip.hbm_m.back_tesla.range"));
    }
}
