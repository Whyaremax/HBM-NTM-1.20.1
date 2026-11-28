package com.hbm_m.item.missile;

import com.hbm_m.missile.CustomMissileData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** An assembled, NBT-backed missile made from the five legacy component slots. */
public final class CustomMissileItem extends MissileItem {
    public CustomMissileItem() {
        super(MissileFormFactor.OTHER, MissileTier.TIER0, MissileFuel.SOLID);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CustomMissileData.fromStack(stack).ifPresentOrElse(data -> {
            CustomMissileData.ValidationResult validation = data.resolve();
            if (!validation.valid()) {
                tooltip.add(Component.translatable("tooltip.hbm_m.custom_missile.invalid", validation.status().name())
                        .withStyle(ChatFormatting.RED));
                return;
            }
            CustomMissileData.Resolved resolved = validation.resolved();
            tooltip.add(Component.translatable("tooltip.hbm_m.custom_missile.payload",
                    resolved.payload().name(), resolved.strength()).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.hbm_m.custom_missile.fuel",
                    resolved.fuel().name(), resolved.fuelCapacity(), resolved.fuelConsumption()));
            tooltip.add(Component.translatable("tooltip.hbm_m.custom_missile.pad_fuel."
                    + resolved.fuel().name().toLowerCase(java.util.Locale.ROOT))
                    .withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.translatable("tooltip.hbm_m.custom_missile.guidance",
                    resolved.inaccuracy() * 100D));
            tooltip.add(Component.translatable("tooltip.hbm_m.custom_missile.health", resolved.health()));
            tooltip.add(Component.translatable("tooltip.hbm_m.custom_missile.size",
                    resolved.fuselage().top().name(), resolved.fuselage().bottom().name())
                    .withStyle(ChatFormatting.GRAY));
        }, () -> tooltip.add(Component.translatable("tooltip.hbm_m.custom_missile.unassembled")
                .withStyle(ChatFormatting.RED)));
    }
}
