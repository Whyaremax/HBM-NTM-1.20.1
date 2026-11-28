package com.hbm_m.powerarmor;

import com.hbm_m.powerarmor.layer.PowerArmorEmptyModel;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** Shared input-only cells for the original Steam and Diesel suits. */
public abstract class FluidFueledArmor extends ModArmorFSB {
    public static final int CAPACITY = 64_000;
    public static final int FILL_RATE = 500;
    public static final int IMPACT_COST = 50;
    private static final String FUEL = "fuel";

    protected FluidFueledArmor(ArmorMaterial material, Type type) {
        super(material, type, new Properties(), "hbm_m:textures/models/armor/starmetal_layer_1.png");
    }

    /** Display identity of the consumed fuel units. Nothing can extract these units as a fluid. */
    protected abstract Fluid primaryFuel();
    protected boolean acceptsFuel(Fluid fluid) { return fluid == primaryFuel(); }
    public abstract int fuelColor();

    public static int getFuel(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (!(stack.getItem() instanceof FluidFueledArmor) || stack.getCount() != 1
                || tag == null || !tag.contains(FUEL, Tag.TAG_INT)) return 0;
        return Mth.clamp(tag.getInt(FUEL), 0, CAPACITY);
    }

    static void spendFuel(ItemStack stack, int amount) {
        int current = getFuel(stack);
        if (current > 0 && amount > 0) stack.getOrCreateTag().putInt(FUEL, Math.max(0, current - amount));
    }

    public static boolean wearsFluidSuit(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof FluidFueledArmor
                && hasFSBArmorIgnoreCharge(player);
    }

    @Override public final boolean isArmorEnabled(ItemStack stack) { return getFuel(stack) > 0; }
    @Override public final boolean isDamageable(ItemStack stack) { return false; }
    @Override public final int getMaxDamage(ItemStack stack) { return 0; }
    @Override public final boolean isBarVisible(ItemStack stack) { return getFuel(stack) < CAPACITY; }
    @Override public final int getBarWidth(ItemStack stack) { return Math.round(getFuel(stack) * 13f / CAPACITY); }
    @Override public final int getBarColor(ItemStack stack) { return fuelColor(); }

    @Override
    public void onArmorTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Player player) {
        super.onArmorTick(stack, level, player);
        if (level.isClientSide || player.isCreative() || player.isSpectator()
                || player.getItemBySlot(EquipmentSlot.CHEST) != stack
                || level.getGameTime() % 10 != 0 || !hasFSBArmor(player)) return;
        for (ItemStack piece : player.getArmorSlots()) spendFuel(piece, 1);
    }

    @Override
    public final void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(PowerArmorEmptyModel.itemExtension());
    }

    @Override
    public final ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new Cell(stack);
    }

    private final class Cell implements ICapabilityProvider, IFluidHandlerItem {
        private final ItemStack stack;
        private final LazyOptional<IFluidHandlerItem> capability = LazyOptional.of(() -> this);

        private Cell(ItemStack stack) { this.stack = stack; }

        @Override public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(cap, capability);
        }

        @Override public ItemStack getContainer() { return stack; }
        @Override public int getTanks() { return 1; }
        @Override public int getTankCapacity(int tank) { return tank == 0 ? CAPACITY : 0; }

        @Override public @NotNull FluidStack getFluidInTank(int tank) {
            int amount = tank == 0 ? getFuel(stack) : 0;
            return amount > 0 ? new FluidStack(primaryFuel(), amount) : FluidStack.EMPTY;
        }

        @Override public boolean isFluidValid(int tank, @NotNull FluidStack resource) {
            return tank == 0 && !resource.isEmpty() && acceptsFuel(resource.getFluid());
        }

        @Override public int fill(@NotNull FluidStack resource, FluidAction action) {
            if (stack.getCount() != 1 || !isFluidValid(0, resource)) return 0;
            int current = getFuel(stack);
            int accepted = Math.min(Math.min(resource.getAmount(), FILL_RATE), CAPACITY - current);
            if (accepted > 0 && action.execute()) stack.getOrCreateTag().putInt(FUEL, current + accepted);
            return accepted;
        }

        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
        @Override public @NotNull FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
    }
}
