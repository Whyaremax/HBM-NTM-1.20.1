package com.hbm_m.blockentity.machines;

import com.hbm_m.advancement.ReactorPowerCredit;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.api.heat.IHeatSource;
import com.hbm_m.block.machines.HeatExBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.interfaces.IItemFluidIdentifier;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.fluid.trait.FT_Coolable;
import com.hbm_m.inventory.fluid.trait.FT_Coolable.CoolingType;
import com.hbm_m.inventory.menu.ContainerDataCodec;
import com.hbm_m.inventory.menu.HeatExMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/** Original reusable coolant heater: hot fluid -> cold fluid + a real thermal buffer. */
public final class HeatExBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2, IHeatSource {
    public static final int TANK_CAPACITY = 24_000, MAX_CYCLES = 24_000, MAX_DELAY = 1200, DATA_COUNT = 8;
    public static final long MAX_HEAT = 2_000_000_000L;
    private long heat;
    private final ReactorPowerCredit.Buffer heatCredits = new ReactorPowerCredit.Buffer();

    public ReactorPowerCredit heatCredit() { return heatCredits.source(heat); }
    private int amountToCool = MAX_CYCLES, tickDelay = 1, cycleTicks, syncTicks;
    private boolean dirty, loading, capabilitiesLive = true;
    private int capabilityGeneration;
    private final FluidTank[] tanks = new FluidTank[2];
    private LazyOptional<IFluidHandler> fluids;

    public HeatExBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEATEX_BE.get(), pos, state, 1, 0, 0);
        tanks[0] = tank(); tanks[1] = tank();
        tanks[0].conform(ModFluids.COOLANT_HOT.getSource());
        tanks[1].conform(ModFluids.COOLANT.getSource());
        fluids = LazyOptional.of(Port::new);
    }
    private FluidTank tank() { return new FluidTank(TANK_CAPACITY) {
        @Override public void onContentsChanged() { changed(); }
    }; }
    private void changed() { if (!loading) { dirty = true; setChanged(); } }
    public FluidTank[] getTanks() { return tanks; }
    public int getAmountToCool() { return amountToCool; }
    public int getTickDelay() { return tickDelay; }
    @Override public long getHeatStored() { return heat; }
    @Override public long extractHeat(long request, boolean simulate) {
        if (!isLoaded() || level.isClientSide || request <= 0) return 0;
        long amount = Math.min(heat, request);
        if (!simulate && amount > 0) { heat -= amount; changed(); }
        return amount;
    }
    /** Compatibility with the original heat-source vocabulary; callers cannot overdraw. */
    public void useUpHeat(int amount) { extractHeat(amount, false); }
    public boolean configure(int amount, int delay) {
        if (amount < 1 || amount > MAX_CYCLES || delay < 1 || delay > MAX_DELAY) return false;
        amountToCool = amount; tickDelay = delay; cycleTicks = 0; changed(); sendUpdateToClient(); return true;
    }
    private @Nullable FT_Coolable trait(Fluid fluid) {
        FT_Coolable value = FluidType.getTrait(fluid, FT_Coolable.class);
        if (value == null || value.amountReq <= 0 || value.amountProduced <= 0 || value.heatEnergy <= 0
                || !Double.isFinite(value.getEfficiency(CoolingType.HEATEXCHANGER))
                || value.getEfficiency(CoolingType.HEATEXCHANGER) <= 0 || value.coolsTo == null
                || value.coolsTo == Fluids.EMPTY || value.coolsTo == ModFluids.NONE.getSource()) return null;
        return value;
    }
    public boolean canConfigureFluid(Fluid fluid) {
        var conversion = trait(fluid);
        return conversion != null && (tanks[0].isEmpty() || VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(), fluid))
                && (tanks[1].isEmpty() || VanillaFluidEquivalence.sameSubstance(tanks[1].getStoredFluid(), conversion.coolsTo));
    }
    /** Never retypes nonempty fluid; malformed or unsupported identifiers leave both tanks intact. */
    public boolean configureFluid(Fluid fluid) {
        if (!canConfigureFluid(fluid)) return false;
        var conversion = trait(fluid);
        if (!VanillaFluidEquivalence.sameSubstance(tanks[0].getTankType(), fluid)) tanks[0].conform(fluid);
        if (!VanillaFluidEquivalence.sameSubstance(tanks[1].getTankType(), conversion.coolsTo)) tanks[1].conform(conversion.coolsTo);
        changed(); return true;
    }
    public static void tick(Level level, BlockPos pos, BlockState state, HeatExBlockEntity be) {
        if (level.isClientSide || be.isRemoved()) return;
        be.ensureNetworkInitialized();
        ItemStack identifier = be.inventory.getStackInSlot(0);
        if (identifier.getItem() instanceof IItemFluidIdentifier selector) {
            Fluid requested = selector.getType(level, pos, identifier);
            if (!VanillaFluidEquivalence.sameSubstance(be.tanks[0].getTankType(), requested)) be.configureFluid(requested);
        }
        // Match the legacy 0.1% per-tick thermal loss, without narrowing overflow.
        long before = be.heat;
        be.heat = be.heat * 999 / 1000;
        if (before != be.heat) be.changed();
        if (++be.cycleTicks >= be.tickDelay) { be.cycleTicks = 0; be.convert(); }
        // Native network ports live on the four 3x3 corners, not arbitrary adjacent chunks.
        Direction facing = state.getValue(HeatExBlock.FACING), right = facing.getClockWise();
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) {
            BlockPos corner = pos.offset(right.getStepX() * x - facing.getStepX() * z, 0, right.getStepZ() * x - facing.getStepZ() * z);
            Direction outward = z < 0 ? facing : facing.getOpposite();
            BlockPos adjacent = corner.relative(outward);
            if (!level.hasChunkAt(adjacent)) continue;
            be.trySubscribe(be.tanks[0].getTankType(), level, adjacent, outward);
            if (!be.tanks[1].isEmpty()) be.tryProvide(be.tanks[1], level, adjacent, outward);
        }
        if (++be.syncTicks >= 10) { be.syncTicks = 0; if (be.dirty) be.sendUpdateToClient(); be.dirty = false; }
    }
    private void convert() {
        Fluid input = tanks[0].getStoredFluid(); var conversion = trait(input);
        if (conversion == null || !canConfigureFluid(input)) return;
        double energyPerCycle = conversion.heatEnergy * conversion.getEfficiency(CoolingType.HEATEXCHANGER);
        if (!Double.isFinite(energyPerCycle) || energyPerCycle < 1 || energyPerCycle > MAX_HEAT) return;
        // Thermal-buffer backpressure is intentional: overflowing heat is not discarded.
        long heatPerCycle = (long) Math.floor(energyPerCycle);
        long count = Math.min(amountToCool, Math.min(tanks[0].getFill() / conversion.amountReq,
                (TANK_CAPACITY - tanks[1].getFill()) / conversion.amountProduced));
        count = Math.min(count, (MAX_HEAT - heat) / heatPerCycle);
        if (count <= 0) return;
        if (tanks[1].isEmpty()) tanks[1].conform(conversion.coolsTo);
        heatCredits.added(heat, count * heatPerCycle, tanks[0].reactorPowerCredit());
        tanks[0].drainMb((int) count * conversion.amountReq);
        tanks[1].fillMb(conversion.coolsTo, (int) count * conversion.amountProduced);
        heat += count * heatPerCycle; changed();
    }
    @Override protected boolean isItemValidForSlot(int slot, ItemStack stack) { return slot == 0 && stack.getItem() instanceof IItemFluidIdentifier; }
    @Override public FluidTank[] getAllTanks() { return tanks; }
    @Override public FluidTank[] getReceivingTanks() { return new FluidTank[]{tanks[0]}; }
    @Override public FluidTank[] getSendingTanks() { return new FluidTank[]{tanks[1]}; }
    @Override public boolean isLoaded() { return capabilitiesLive && level != null && !isRemoved() && level.hasChunkAt(worldPosition); }
    @Override public boolean canConnect(Fluid fluid, Direction side) {
        if (!isLoaded() || side == null) return false;
        Direction facing = getBlockState().getValue(HeatExBlock.FACING);
        return (side == facing || side == facing.getOpposite()) && (canConfigureFluid(fluid)
                || VanillaFluidEquivalence.sameSubstance(tanks[1].getTankType(), fluid));
    }
    @Override public long getDemand(Fluid fluid, int pressure) { return isLoaded() && pressure == 0 && canConfigureFluid(fluid) ? TANK_CAPACITY - tanks[0].getFill() : 0; }
    @Override public long transferFluid(Fluid fluid, int pressure, long amount) {
        if (amount <= 0 || getDemand(fluid, pressure) <= 0) return amount;
        configureFluid(fluid); return amount - tanks[0].fillMb(fluid, (int) Math.min(Integer.MAX_VALUE, amount));
    }
    @Override public long getFluidAvailable(Fluid fluid, int pressure) {
        return isLoaded() && pressure == 0 && VanillaFluidEquivalence.sameSubstance(fluid, tanks[1].getTankType()) ? tanks[1].getFill() : 0;
    }
    @Override public void useUpFluid(Fluid fluid, int pressure, long amount) {
        if (amount > 0 && getFluidAvailable(fluid, pressure) > 0) tanks[1].drainMb((int) Math.min(amount, Integer.MAX_VALUE));
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap, @Nullable Direction side) {
        // The sole item slot is a reusable control identifier, not a process
        // input/output contract; automation is exclusively via fluid ports.
        if (cap == ForgeCapabilities.ITEM_HANDLER) return LazyOptional.empty();
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            Direction facing = getBlockState().getValue(HeatExBlock.FACING);
            return side == null || side == facing || side == facing.getOpposite() ? fluids.cast() : LazyOptional.empty();
        }
        return super.getMachineCapability(cap, side);
    }
    private final class Port implements IFluidHandler {
        private final int generation = capabilityGeneration;
        private boolean live() { return generation == capabilityGeneration && isLoaded(); }
        @Override public int getTanks() { return 2; }
        @Override public FluidStack getFluidInTank(int index) { return index >= 0 && index < 2 && !tanks[index].isEmpty() ? new FluidStack(tanks[index].getStoredFluid(), tanks[index].getFill()) : FluidStack.EMPTY; }
        @Override public int getTankCapacity(int index) { return index >= 0 && index < 2 ? TANK_CAPACITY : 0; }
        @Override public boolean isFluidValid(int index, FluidStack stack) { return index == 0 && live() && canConfigureFluid(stack.getFluid()); }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !live() || !canConfigureFluid(resource.getFluid())) return 0;
            int amount = Math.min(resource.getAmount(), TANK_CAPACITY - tanks[0].getFill());
            if (!action.execute()) return amount;
            configureFluid(resource.getFluid()); return tanks[0].fillMb(resource.getFluid(), amount);
        }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) {
            return resource.isEmpty() || !VanillaFluidEquivalence.sameSubstance(resource.getFluid(), tanks[1].getTankType()) ? FluidStack.EMPTY : drain(resource.getAmount(), action);
        }
        @Override public FluidStack drain(int amount, FluidAction action) {
            if (!live() || amount <= 0 || tanks[1].isEmpty()) return FluidStack.EMPTY;
            int drained = Math.min(amount, tanks[1].getFill()); Fluid fluid = tanks[1].getStoredFluid();
            if (action.execute()) tanks[1].drainMb(drained);
            return new FluidStack(fluid, drained);
        }
    }
    @Override public void invalidateCaps() { capabilityGeneration++; capabilitiesLive = false; fluids.invalidate(); super.invalidateCaps(); }
    @Override public void reviveCaps() { super.reviveCaps(); super.onLoad(); capabilitiesLive = true; fluids = LazyOptional.of(Port::new); }
    @Override protected Component getDefaultName() { return Component.translatable("container.hbm_m.heatex"); }
    @Override public Component getDisplayName() { return getDefaultName(); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new HeatExMenu(id, inv, this, getMenuData()); }
    public ContainerData getMenuData() { return new ContainerData() {
        @Override public int get(int index) { return index < 4 ? ContainerDataCodec.word(heat, index)
                : index < 6 ? ContainerDataCodec.word(amountToCool, index - 4) : index == 6 ? tickDelay : 0; }
        @Override public void set(int index, int value) {}
        @Override public int getCount() { return DATA_COUNT; }
    }; }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag); tag.putInt("HeatExVersion", 1); tag.putLong("ThermalHeat", heat);
        tag.putInt("AmountToCool", amountToCool); tag.putInt("CycleDelay", tickDelay); tag.putInt("CycleTicks", cycleTicks);
        tanks[0].writeToNBT(tag, "Hot"); tanks[1].writeToNBT(tag, "Cold");
    }
    @Override public void load(CompoundTag tag) {
        loading = true; super.load(tag);
        heat = Math.max(0, Math.min(MAX_HEAT, tag.getLong("ThermalHeat")));
        heatCredits.clear();
        amountToCool = Math.max(1, Math.min(MAX_CYCLES, tag.contains("AmountToCool") ? tag.getInt("AmountToCool") : MAX_CYCLES));
        tickDelay = Math.max(1, Math.min(MAX_DELAY, tag.contains("CycleDelay") ? tag.getInt("CycleDelay") : 1));
        cycleTicks = Math.max(0, Math.min(tickDelay - 1, tag.getInt("CycleTicks")));
        if (tag.contains("Hot_amount")) tanks[0].readFromNBT(tag, "Hot");
        if (tag.contains("Cold_amount")) tanks[1].readFromNBT(tag, "Cold");
        loading = false;
    }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition.offset(-1, 0, -1), worldPosition.offset(2, 2, 2)); }
}
