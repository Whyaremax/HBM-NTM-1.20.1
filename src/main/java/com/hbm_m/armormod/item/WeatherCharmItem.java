package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Both original helmet charms; carried items and third-party tags have no effects. */
public final class WeatherCharmItem extends ItemArmorMod {
    public enum Mode { NONE, DEFLECT, PREVENT }
    private final Mode mode;

    public WeatherCharmItem(Mode mode) {
        super(new Properties(), ArmorModificationHelper.helmet_only);
        this.mode = mode;
    }

    public static Mode wornMode(LivingEntity wearer) {
        var head = fitted(wearer, EquipmentSlot.HEAD);
        var chest = fitted(wearer, EquipmentSlot.CHEST);
        return head.ordinal() >= chest.ordinal() ? head : chest;
    }

    private static Mode fitted(LivingEntity wearer, EquipmentSlot slot) {
        var piece = wearer.getItemBySlot(slot);
        if (piece.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot) {
            var stack = ArmorModificationHelper.pryMod(piece, ArmorModificationHelper.helmet_only);
            if (stack.getItem() instanceof WeatherCharmItem charm && stack.getCount() == 1) return charm.mode;
        }
        return Mode.NONE;
    }

    public Mode mode() { return mode; }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("tooltip.hbm_m.charm.area", com.hbm_m.handler.WeatherPedestals.COVERAGE));
    }

    public static float broadcasterDamage(LivingEntity wearer, float amount) {
        var head = fitted(wearer, EquipmentSlot.HEAD);
        var chest = fitted(wearer, EquipmentSlot.CHEST);
        if (head == Mode.PREVENT || chest == Mode.PREVENT) return 0F;
        if (head == Mode.DEFLECT) amount *= .5F;
        if (chest == Mode.DEFLECT) amount *= .5F;
        return amount;
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.charm." + (mode == Mode.DEFLECT ? "deflect" : "prevent")),
                Component.translatable("tooltip.hbm_m.charm." + (mode == Mode.DEFLECT ? "half" : "immune")));
    }
}
