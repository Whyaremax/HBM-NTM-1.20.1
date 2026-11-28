package com.hbm_m.item.industrial;

import com.hbm_m.item.ModItems;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Legacy plate response curves; burnup belongs to the stack, not the Item singleton. */
public final class ResearchFuelPlateItem extends Item {
    public enum Kind { U233, U235, MOX, PU239, SA326, RA226BE, PU238BE }
    public final Kind kind;
    public ResearchFuelPlateItem(Properties properties, Kind kind) {
        super(properties.stacksTo(1)); this.kind = kind;
    }
    public int lifetime() {
        return switch (kind) {
            case U233, U235 -> 2200000; case MOX -> 2400000;
            case PU239, SA326 -> 2000000; case RA226BE -> 1300000; case PU238BE -> 1000000;
        };
    }
    public int response(int flux) {
        double x = Math.max(0, Math.min(10000, flux));
        double value = switch (kind) {
            case U233 -> Math.sqrt(x) * 5; case U235 -> Math.sqrt(x) * 4;
            case MOX -> Math.log10(x + 1) * 25;
            case PU239 -> Math.max(0, x - x * x / 10000) * 0.5;
            case SA326 -> x * 0.8; case RA226BE -> 30; case PU238BE -> 50;
        };
        return (int) Math.min(20000, value);
    }
    public boolean isSource() { return kind == Kind.RA226BE || kind == Kind.PU238BE; }
    public static int burnup(ItemStack stack) {
        return stack.hasTag() ? Math.max(0, stack.getTag().getInt("hbm_m:research_burnup")) : 0;
    }
    public boolean burn(ItemStack stack, int flux, int emitted) {
        long used = (long) burnup(stack) + (isSource() ? emitted : Math.max(0, flux));
        stack.getOrCreateTag().putInt("hbm_m:research_burnup", (int) Math.min(lifetime(), used));
        return used >= lifetime();
    }
    public ItemStack depleted() {
        return new ItemStack(com.hbm_m.item.industrial.ResearchSpentFuel.getHot(kind));
    }
    public ItemStack cooledDepleted() {
        return new ItemStack(switch (kind) {
            case MOX -> ModItems.WASTE_PLATE_MOX.get(); case SA326 -> ModItems.WASTE_PLATE_SA326.get();
            case RA226BE -> ModItems.WASTE_PLATE_RA226BE.get(); case PU238BE -> ModItems.WASTE_PLATE_PU238BE.get();
            case U233 -> ModItems.WASTE_PLATE_U233.get();
            case U235 -> ModItems.WASTE_PLATE_U235.get();
            case PU239 -> ModItems.WASTE_PLATE_PU239.get();
        });
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.hbm_m.research_fuel", Math.max(0, lifetime() - burnup(stack)), lifetime()));
        if (isSource()) lines.add(Component.translatable("tooltip.hbm_m.research_source"));
    }
}
