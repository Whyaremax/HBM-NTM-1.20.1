package com.hbm_m.item.industrial;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** One PWR fuel assembly. Installed fuel/burnup belongs to the server controller. */
public final class PWRFuelItem extends Item {
    public enum State { FRESH, HOT, DEPLETED }
    private final PWRFuelDefinition definition;
    private final State state;
    public PWRFuelItem(Properties properties, PWRFuelDefinition definition, State state) {
        super(properties); this.definition = definition; this.state = state;
    }
    public PWRFuelDefinition definition() { return definition; }
    public State state() { return state; }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.hbm_m.pwr.fuel_state." + state.name().toLowerCase(java.util.Locale.ROOT))
                .withStyle(state == State.FRESH ? ChatFormatting.GRAY : ChatFormatting.GOLD));
        if (state == State.FRESH) {
            lines.add(Component.translatable("tooltip.hbm_m.pwr.fuel_heat", definition.heatEmission()));
            lines.add(Component.translatable("tooltip.hbm_m.pwr.fuel_yield", definition.yield()));
            lines.add(Component.translatable("tooltip.hbm_m.pwr.fuel_curve." + (definition.logarithmic() ? "logarithmic" : "sqrt"), definition.coefficient()));
        }
    }
}
