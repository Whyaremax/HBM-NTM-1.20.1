package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The two original wings are equipment or a chestplate attachment, never both at once. */
public final class WingsItem extends ItemArmorMod implements Equipable {
    public final boolean murky;

    public WingsItem(boolean murky) {
        super(new Properties(), ArmorModificationHelper.plate_only);
        this.murky = murky;
    }

    @Override public EquipmentSlot getEquipmentSlot() { return EquipmentSlot.CHEST; }
    @Override public EquipmentSlot getEquipmentSlot(ItemStack stack) { return EquipmentSlot.CHEST; }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    public static @Nullable WingsItem equipped(ItemStack chest) {
        if (chest.isEmpty() || chest.getCount() != 1) return null;
        if (chest.getItem() instanceof WingsItem wings) return wings;
        if (!ArmorModificationHelper.hasMods(chest)) return null;
        var attachment = ArmorModificationHelper.pryMod(chest, ArmorModificationHelper.plate_only);
        return attachment.getItem() instanceof WingsItem wings && ArmorModificationHelper.isApplicable(chest, attachment) ? wings : null;
    }

    @Override public List<Component> getEffectTooltipLines() {
        return murky ? List.of(Component.translatable("tooltip.hbm_m.wings.murky"),
                Component.translatable("tooltip.hbm_m.wings.murky_controls",
                        Component.keybind("key.jump"), Component.keybind("key.sneak"), Component.keybind("key.hbm_m.lunar_jetpack")))
                : List.of(Component.translatable("tooltip.hbm_m.wings.limp", Component.keybind("key.sneak")));
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.hbm_m.wings.fit"));
    }
}
