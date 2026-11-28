package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class NightVisionModItem extends ItemArmorMod {
    private static final String DISABLED = "hbm_night_vision_off";

    public NightVisionModItem() {
        super(new Properties(), ArmorModificationHelper.helmet_only);
    }

    @Override
    public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.helmet_optics",
                Component.keybind("key.hbm_m.helmet_optics")));
    }

    private static ItemStack fittedOptic(Player player) {
        var helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.getItem() instanceof ModArmorFSBPowered power && power.getEquipmentSlot() == EquipmentSlot.HEAD)
            return ArmorModificationHelper.pryMod(helmet, ArmorModificationHelper.helmet_only);
        return ItemStack.EMPTY;
    }

    public static boolean hasOptic(Player player) {
        return player != null && player.isAlive() && !player.isSpectator()
                && fittedOptic(player).getItem() instanceof NightVisionModItem;
    }

    public static boolean isEnabled(Player player) {
        if (player == null || !player.isAlive() || player.isSpectator()) return false;
        ItemStack optic = fittedOptic(player);
        return enabled(optic);
    }

    private static boolean enabled(ItemStack optic) {
        return optic.getItem() instanceof NightVisionModItem && (optic.getTag() == null || !optic.getTag().getBoolean(DISABLED));
    }

    public static boolean active(Player player) {
        return isEnabled(player) && ModArmorFSB.hasFSBArmor(player);
    }

    /** The packet supplies only intent, never the stack, recipient, or power balance. */
    public static boolean setEnabled(ServerPlayer player, boolean desired) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu) return false;
        ItemStack optic = fittedOptic(player);
        if (!(optic.getItem() instanceof NightVisionModItem) || enabled(optic) == desired
                || player.getCooldowns().isOnCooldown(optic.getItem())) return false;
        var tag = optic.getOrCreateTag();
        if (desired) {
            tag.remove(DISABLED);
            if (tag.isEmpty()) optic.setTag(null);
        } else tag.putBoolean(DISABLED, true);
        ArmorModificationHelper.applyMod(player.getItemBySlot(EquipmentSlot.HEAD), optic);
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        player.getCooldowns().addCooldown(optic.getItem(), 4);
        player.displayClientMessage(Component.translatable(desired
                ? "message.hbm_m.helmet_optics.on" : "message.hbm_m.helmet_optics.off"), true);
        return true;
    }

    public static void tickUpkeep(ServerPlayer player) {
        // General armor idle draw is separate. The original optics took one hit's
        // charge from the helmet with a 1-in-200 chance on each enabled tick.
        if (!player.getAbilities().instabuild && active(player) && player.getRandom().nextInt(200) == 0) {
            var helmet = player.getItemBySlot(EquipmentSlot.HEAD);
            var power = (ModArmorFSBPowered) helmet.getItem();
            power.dischargeBattery(helmet, power.consumption);
        }
    }
}
