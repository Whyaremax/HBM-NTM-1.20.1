package com.hbm_m.powerarmor;

import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A diesel-powered mobility and optics set. It is not a hazmat or radiation seal. */
public final class DieselSuitArmor extends FluidFueledArmor {
    public DieselSuitArmor(Type type) {
        super(ModArmorMaterials.DIESELSUIT, type);
        enableVATS(true);
        enableThermalSight(true);
        if (type == Type.CHESTPLATE) {
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 2, true, false));
            addEffect(new MobEffectInstance(MobEffects.JUMP, 20, 2, true, false));
        }
    }

    @Override protected Fluid primaryFuel() { return ModFluids.DIESEL.getSource(); }
    @Override protected boolean acceptsFuel(Fluid fluid) {
        return super.acceptsFuel(fluid) || fluid == ModFluids.DIESEL_CRACK.getSource();
    }
    @Override public int fuelColor() { return 0xE9AA54; }

    @Override
    public void onArmorTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Player player) {
        super.onArmorTick(stack, level, player);
        if (!(level instanceof ServerLevel server) || player.getItemBySlot(EquipmentSlot.LEGS) != stack
                || player.isSpectator() || level.getGameTime() % 3 != 0 || !hasFSBArmor(player)) return;
        double yaw = Math.toRadians(player.yBodyRot);
        double backX = .6 * Math.sin(yaw), backZ = -.6 * Math.cos(yaw);
        double sideX = .275 * Math.cos(yaw), sideZ = .275 * Math.sin(yaw);
        double y = player.getY() + (player.isCrouching() ? .72 : 1.02);
        for (int side : new int[] {-1, 1}) {
            server.sendParticles(ParticleTypes.SMOKE, player.getX() + backX + side * sideX, y,
                    player.getZ() + backZ + side * sideZ, 0, backX, 0, backZ, .04);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.hbm_m.dieselsuit_fuel", getFuel(stack), CAPACITY).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.hbm_m.dieselsuit_use").withStyle(ChatFormatting.GRAY));
    }
}
