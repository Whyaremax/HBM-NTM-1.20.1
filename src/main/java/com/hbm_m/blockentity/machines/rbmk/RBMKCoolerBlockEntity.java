package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler.RBMKType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.RBMKCoolerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Source cooler: 50 mB cold PFC -> 50 mB warm PFC, -200 heat in a loaded 5x5 plane. */
public final class RBMKCoolerBlockEntity extends RBMKColumnBlockEntity
        implements MenuProvider, IFluidStandardTransceiverMK2 {
    public static final int TANK_CAPACITY = 4_000, COOLANT_PER_TICK = 50;
    public static final double HEAT_REDUCTION = 200;
    public final FluidTank coldTank = tank(ModFluids.PERFLUOROMETHYL_COLD.getSource());
    public final FluidTank hotTank = tank(ModFluids.PERFLUOROMETHYL.getSource());
    private final RBMKColumnBlockEntity[] neighborCache = new RBMKColumnBlockEntity[25];
    private int cacheTimer, generation;
    private long lastEpoch = Long.MIN_VALUE;
    private boolean capsLive = true;
    private CompoundTag quarantined;
    private FluidPort port = new FluidPort();

    public RBMKCoolerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RBMK_COOLER_BE.get(), pos, state);
    }
    private FluidTank tank(Fluid fluid) {
        return new FluidTank(fluid, TANK_CAPACITY) {
            @Override public void onContentsChanged() { RBMKCoolerBlockEntity.this.setChanged(); }
        };
    }
    public static void tick(Level level, BlockPos pos, BlockState state, RBMKCoolerBlockEntity be) {
        if (level.isClientSide || !be.usable()) return;
        long epoch = level.getGameTime();
        if (epoch <= be.lastEpoch) return;
        be.lastEpoch = epoch;
        if (be.cacheTimer-- <= 0) {
            be.cacheTimer = 60;
            for (int i = 0; i < 25; i++) {
                BlockPos at = pos.offset(-2 + i / 5, 0, -2 + i % 5);
                be.neighborCache[i] = level.hasChunkAt(at)
                        && level.getBlockEntity(at) instanceof RBMKColumnBlockEntity column ? column : null;
            }
        }
        if (be.coldTank.getFill() >= COOLANT_PER_TICK
                && be.coldTank.getStoredFluid() == ModFluids.PERFLUOROMETHYL_COLD.getSource()
                && (be.hotTank.isEmpty() || be.hotTank.getStoredFluid() == ModFluids.PERFLUOROMETHYL.getSource())
                && be.hotTank.getSpaceMb() >= COOLANT_PER_TICK
                && be.coldTank.getPressure() == 0 && be.hotTank.getPressure() == 0) {
            // Commit the fixed-substance batch before applying cooling. No banked unpaid cooling.
            be.coldTank.drainMb(COOLANT_PER_TICK);
            be.hotTank.fillMb(ModFluids.PERFLUOROMETHYL.getSource(), COOLANT_PER_TICK);
            for (int i = 0; i < be.neighborCache.length; i++) {
                var column = be.neighborCache[i];
                if (column == null) continue;
                if (column.isRemoved() || column.getLevel() != level || !level.hasChunkAt(column.getBlockPos())
                        || level.getBlockEntity(column.getBlockPos()) != column) {
                    be.neighborCache[i] = null;
                    continue;
                }
                if (Double.isFinite(column.heat)) {
                    column.heat = Math.max(20, column.heat - HEAT_REDUCTION);
                    column.setChanged();
                }
            }
        }
        // Original ordering: cooling, native transfer, then the shared column heat simulation.
        be.trySubscribe(ModFluids.PERFLUOROMETHYL_COLD.getSource(), level, pos.below(), Direction.DOWN);
        be.provideWarm(pos.above(4), Direction.UP);
        int loaderDepth = be.isLoader(pos.below()) ? 1 : be.isLoader(pos.below(2)) ? 2 : 0;
        if (loaderDepth > 0) {
            for (Direction side : Direction.Plane.HORIZONTAL)
                be.provideWarm(pos.below(loaderDepth).relative(side), side);
            be.provideWarm(pos.below(loaderDepth + 1), Direction.DOWN);
        }
        baseTick(level, pos, state, be);
    }
    private boolean isLoader(BlockPos at) {
        return level.hasChunkAt(at) && level.getBlockState(at).is(ModBlocks.RBMK_LOADER.get());
    }
    private void provideWarm(BlockPos at, Direction side) {
        if (!hotTank.isEmpty()) tryProvide(hotTank, level, at, side);
    }
    @Override public boolean isLoaded() {
        return capsLive && !isRemoved() && level != null && level.hasChunkAt(worldPosition)
                && level.getBlockEntity(worldPosition) == this;
    }
    public boolean isStateQuarantined() { return quarantined != null; }
    private boolean usable() {
        return isLoaded() && quarantined == null && coldTank.getPressure() == 0 && hotTank.getPressure() == 0
                && coldTank.getMaxFill() == TANK_CAPACITY && hotTank.getMaxFill() == TANK_CAPACITY
                && coldTank.getTankType() == ModFluids.PERFLUOROMETHYL_COLD.getSource()
                && hotTank.getTankType() == ModFluids.PERFLUOROMETHYL.getSource();
    }
    @Override public boolean canConnect(Fluid fluid, Direction side) {
        return usable() && (fluid == ModFluids.PERFLUOROMETHYL_COLD.getSource() && side == Direction.DOWN
                || fluid == ModFluids.PERFLUOROMETHYL.getSource() && side == Direction.UP);
    }
    @Override public FluidTank[] getAllTanks() { return new FluidTank[]{coldTank, hotTank}; }
    @Override public FluidTank[] getReceivingTanks() { return usable() ? new FluidTank[]{coldTank} : FluidTank.EMPTY_ARRAY; }
    @Override public FluidTank[] getSendingTanks() { return usable() ? new FluidTank[]{hotTank} : FluidTank.EMPTY_ARRAY; }
    @Override public long transferFluid(Fluid fluid, int pressure, long amount) {
        if (level == null || level.isClientSide || !usable()) return amount;
        return IFluidStandardTransceiverMK2.super.transferFluid(fluid, pressure, amount);
    }
    @Override public void useUpFluid(Fluid fluid, int pressure, long amount) {
        if (level != null && !level.isClientSide && usable() && amount > 0)
            IFluidStandardTransceiverMK2.super.useUpFluid(fluid, pressure, amount);
    }

    /** Generation-fenced views remain dead even if the same BE instance is revived later. */
    private final class FluidPort implements IFluidHandler {
        private final int born = generation;
        private final LazyOptional<IFluidHandler> capability = LazyOptional.of(() -> this);
        private boolean valid() { return born == generation && usable(); }
        @Override public int getTanks() { return 2; }
        @Override public int getTankCapacity(int tank) { return tank >= 0 && tank < 2 ? TANK_CAPACITY : 0; }
        @Override public FluidStack getFluidInTank(int tank) {
            if (!valid() || tank < 0 || tank > 1) return FluidStack.EMPTY;
            var storage = tank == 0 ? coldTank : hotTank;
            return storage.isEmpty() ? FluidStack.EMPTY : new FluidStack(storage.getTankType(), storage.getFill());
        }
        @Override public boolean isFluidValid(int tank, FluidStack stack) {
            return valid() && tank == 0 && !stack.isEmpty() && !stack.hasTag()
                    && stack.getFluid() == ModFluids.PERFLUOROMETHYL_COLD.getSource();
        }
        @Override public int fill(FluidStack stack, FluidAction action) {
            if (!isFluidValid(0, stack) || action.execute() && level.isClientSide) return 0;
            int amount = Math.min(stack.getAmount(), coldTank.getSpaceMb());
            if (action.execute()) coldTank.fillMb(ModFluids.PERFLUOROMETHYL_COLD.getSource(), amount);
            return amount;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) {
            return !stack.isEmpty() && !stack.hasTag() && stack.getFluid() == ModFluids.PERFLUOROMETHYL.getSource()
                    ? drain(stack.getAmount(), action) : FluidStack.EMPTY;
        }
        @Override public FluidStack drain(int max, FluidAction action) {
            if (!valid() || max <= 0 || action.execute() && level.isClientSide) return FluidStack.EMPTY;
            int amount = Math.min(max, hotTank.getFill());
            if (amount <= 0) return FluidStack.EMPTY;
            if (action.execute()) hotTank.drainMb(amount);
            return new FluidStack(ModFluids.PERFLUOROMETHYL.getSource(), amount);
        }
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) return usable() ? port.capability.cast() : LazyOptional.empty();
        return super.getMachineCapability(cap, side);
    }
    @Override public void invalidateCaps() {
        capsLive = false; generation++; port.capability.invalidate();
        java.util.Arrays.fill(neighborCache, null); cacheTimer = 0;
        super.invalidateCaps();
    }
    @Override public void reviveCaps() { super.reviveCaps(); capsLive = true; generation++; port = new FluidPort(); }
    @Override public void onChunkUnloaded() { invalidateCaps(); super.onChunkUnloaded(); }
    @Override public Component getDisplayName() { return Component.translatable("block.hbm_m.rbmk_cooler"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RBMKCoolerMenu(id, inventory, this);
    }
    @Override public RBMKType getRBMKType() { return RBMKType.OTHER; }
    @Override public ColumnType getConsoleType() { return ColumnType.COOLER; }
    @Override public CompoundTag getNBTForConsole() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("cold", coldTank.getFill()); tag.putInt("warm", hotTank.getFill());
        tag.putInt("capacity", TANK_CAPACITY); tag.putBoolean("quarantined", isStateQuarantined());
        return tag;
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (quarantined != null) { tag.merge(quarantined.copy()); return; }
        tag.putInt("rbmkCoolerVersion", 1); tag.putLong("coolerEpoch", lastEpoch);
        coldTank.writeToNBT(tag, "t0"); hotTank.writeToNBT(tag, "t1");
    }
    private static boolean validTank(CompoundTag tag, String prefix, Fluid expected) {
        if (!tag.contains(prefix + "_amount"))
            return !tag.contains(prefix + "_max") && !tag.contains(prefix + "_type") && !tag.contains(prefix + "_p");
        if (!tag.contains(prefix + "_amount", Tag.TAG_INT) || !tag.contains(prefix + "_max", Tag.TAG_INT)
                || !tag.contains(prefix + "_type", Tag.TAG_STRING) || !tag.contains(prefix + "_p", Tag.TAG_SHORT)) return false;
        int amount = tag.getInt(prefix + "_amount");
        if (amount < 0 || amount > TANK_CAPACITY || tag.getInt(prefix + "_max") != TANK_CAPACITY
                || tag.getShort(prefix + "_p") != 0) return false;
        String fluid = tag.getString(prefix + "_type");
        return fluid.equals(BuiltInRegistries.FLUID.getKey(expected).toString())
                || amount == 0 && (fluid.equals("minecraft:empty") || fluid.equals("hbm_m:none"));
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        generation++; port.capability.invalidate(); port = new FluidPort();
        java.util.Arrays.fill(neighborCache, null); cacheTimer = 0;
        coldTank.setFill(0); coldTank.setTankType(ModFluids.PERFLUOROMETHYL_COLD.getSource());
        hotTank.setFill(0); hotTank.setTankType(ModFluids.PERFLUOROMETHYL.getSource());
        boolean valid = (!tag.contains("rbmkCoolerVersion") || tag.contains("rbmkCoolerVersion", Tag.TAG_INT)
                && tag.getInt("rbmkCoolerVersion") == 1)
                && (!tag.contains("coolerEpoch") || tag.contains("coolerEpoch", Tag.TAG_LONG))
                && (!tag.contains("heat") || tag.contains("heat", Tag.TAG_DOUBLE)) && Double.isFinite(heat) && heat >= 0
                && validTank(tag, "t0", ModFluids.PERFLUOROMETHYL_COLD.getSource())
                && validTank(tag, "t1", ModFluids.PERFLUOROMETHYL.getSource());
        quarantined = valid ? null : tag.copy();
        if (!valid) { heat = 20; return; }
        heat = Math.max(20, heat);
        lastEpoch = tag.contains("coolerEpoch") ? tag.getLong("coolerEpoch") : Long.MIN_VALUE;
        coldTank.fillMb(ModFluids.PERFLUOROMETHYL_COLD.getSource(), tag.getInt("t0_amount"));
        hotTank.fillMb(ModFluids.PERFLUOROMETHYL.getSource(), tag.getInt("t1_amount"));
    }
}
