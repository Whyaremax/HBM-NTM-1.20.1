package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.advancement.ReactorPowerCredit;
import com.hbm_m.advancement.Milestones;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler.RBMKType;
import com.hbm_m.interfaces.IItemFluidIdentifier;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.fluid.trait.FT_Heatable;
import com.hbm_m.inventory.menu.RBMKHeaterMenu;
import com.hbm_m.recipe.RBMKHeaterProcess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** RBMK heat-exchanger column: first heating trait step, actual 2,000 TU per column degree. */
public final class RBMKHeaterBlockEntity extends RBMKColumnBlockEntity implements MenuProvider, IFluidStandardTransceiverMK2 {
    public static final int TANK_CAPACITY = 16_000;
    public final FluidTank inputTank = tank(ModFluids.COOLANT.getSource());
    public final FluidTank outputTank = tank(ModFluids.COOLANT_HOT.getSource());
    private ItemStack identifier = ItemStack.EMPTY;
    public final RBMKInventory inventory = new RBMKInventory(1, i -> this.quarantined == null ? identifier : ItemStack.EMPTY,
            (i, stack) -> { if (this.quarantined == null) identifier = stack; },
            (i, stack) -> i == 0 && stack.getItem() instanceof IItemFluidIdentifier, this::setChanged) {
        @Override public int getMaxStackSize() { return 1; }
    };
    private int generation, lastOperations;
    private long lastEpoch = Long.MIN_VALUE;
    private boolean capsLive = true, recoveryPaused;
    private CompoundTag quarantined;
    private FluidPort port = new FluidPort();

    public RBMKHeaterBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.RBMK_HEATER_BE.get(), pos, state); }
    private FluidTank tank(Fluid fluid) { return new FluidTank(fluid, TANK_CAPACITY) {
        @Override public void onContentsChanged() { RBMKHeaterBlockEntity.this.setChanged(); }
    }; }
    private record Definition(Fluid input, Fluid output, int in, int out, int heat, double efficiency, double temperature) { }
    private static Definition definition(Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY || fluid == ModFluids.NONE.getSource()) return null;
        fluid = VanillaFluidEquivalence.forVanillaContainerFill(fluid);
        var trait = FluidType.getTrait(fluid, FT_Heatable.class);
        if (trait == null) return null;
        var step = trait.getFirstStep();
        double efficiency = trait.getEfficiency(FT_Heatable.HeatingType.HEATEXCHANGER);
        if (step == null || step.amountReq <= 0 || step.amountProduced <= 0 || step.heatReq <= 0
                || step.amountReq > TANK_CAPACITY || step.amountProduced > TANK_CAPACITY
                || !Double.isFinite(efficiency) || efficiency <= 0 || step.typeProduced == null
                || step.typeProduced == Fluids.EMPTY || step.typeProduced == ModFluids.NONE.getSource()) return null;
        return new Definition(fluid, step.typeProduced, step.amountReq, step.amountProduced, step.heatReq,
                efficiency, FluidType.getTemperatureCelsius(step.typeProduced));
    }
    public Fluid getSelectedFluid() { return inputTank.getTankType(); }
    public Fluid getOutputFluid() { return outputTank.getTankType(); }
    public int getLastOperations() { return lastOperations; }
    public boolean isStateQuarantined() { return quarantined != null; }
    public boolean isRecoveryPaused() { return recoveryPaused; }
    public boolean setRecoveryPaused(boolean paused) {
        if (!server() || quarantined != null && !paused) return false;
        recoveryPaused = paused; lastOperations = 0; changed(); return true;
    }
    public boolean setSelectedFluid(Fluid fluid) {
        var rule = definition(fluid);
        if (!server() || quarantined != null || rule == null) return false;
        if (getSelectedFluid() == rule.input() && getOutputFluid() == rule.output()) return true;
        if (!inputTank.isEmpty() || !outputTank.isEmpty()) return false;
        inputTank.conform(rule.input()); outputTank.conform(rule.output()); lastOperations = 0; changed(); return true;
    }
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }
    private boolean server() { return level != null && !level.isClientSide && isLoaded(); }
    @Override public boolean isLoaded() {
        return capsLive && !isRemoved() && level != null && level.hasChunkAt(worldPosition)
                && level.getBlockEntity(worldPosition) == this;
    }
    private boolean usable() { return isLoaded() && quarantined == null && inputTank.getMaxFill() == TANK_CAPACITY
            && outputTank.getMaxFill() == TANK_CAPACITY && inputTank.getPressure() == 0 && outputTank.getPressure() == 0; }

    public static void tick(Level level, BlockPos pos, BlockState state, RBMKHeaterBlockEntity be) {
        if (level.isClientSide || !be.usable() || level.getGameTime() <= be.lastEpoch) return;
        be.lastEpoch = level.getGameTime(); be.lastOperations = 0;
        if (!be.recoveryPaused && be.identifier.getItem() instanceof IItemFluidIdentifier selector) {
            be.setSelectedFluid(selector.getType(level, pos, be.identifier));
        }
        var rule = definition(be.getSelectedFluid());
        if (!be.recoveryPaused && rule != null && be.getOutputFluid() == rule.output()
                && (be.inputTank.isEmpty() || VanillaFluidEquivalence.sameSubstance(be.inputTank.getStoredFluid(), rule.input()))
                && (be.outputTank.isEmpty() || be.outputTank.getStoredFluid() == rule.output())) {
            var plan = RBMKHeaterProcess.plan(be.heat, rule.temperature(), rule.efficiency(), rule.heat(),
                    rule.in(), rule.out(), be.inputTank.getFill(), be.outputTank.getSpaceMb());
            if (plan.operations() > 0) {
                // Validated whole operation: retain product before debiting its finite feed/heat.
                var credit = ReactorPowerCredit.fromReactor(be, ReactorPowerCredit.Family.RBMK);
                if (ReactorPowerCredit.fill(credit, () -> be.outputTank.fillMb(rule.output(), plan.output())) != plan.output())
                    throw new IllegalStateException("Validated RBMK exchanger output rejected its atomic batch");
                be.inputTank.drainMb(plan.input()); be.heat -= plan.heatDebit(); be.lastOperations = plan.operations();
            }
        }
        if (!be.recoveryPaused && rule != null)
            be.trySubscribe(be.getSelectedFluid(), level, pos.below(), Direction.DOWN);
        for (var tank : be.getSendingTanks()) if (!tank.isEmpty()) {
            be.tryProvide(tank, level, pos.above(4), Direction.UP);
            if (be.recoveryPaused) be.tryProvide(tank, level, pos.below(), Direction.DOWN);
        }
        baseTick(level, pos, state, be);
    }
    @Override public boolean canConnect(Fluid fluid, Direction side) {
        return usable() && side != null && (recoveryPaused && (side == Direction.UP || side == Direction.DOWN)
                && (VanillaFluidEquivalence.sameSubstance(fluid, getSelectedFluid()) || fluid == getOutputFluid())
                || !recoveryPaused && (side == Direction.DOWN && VanillaFluidEquivalence.sameSubstance(fluid, getSelectedFluid())
                || side == Direction.UP && fluid == getOutputFluid()));
    }
    @Override public FluidTank[] getAllTanks() { return new FluidTank[]{inputTank, outputTank}; }
    @Override public FluidTank[] getReceivingTanks() { return usable() && !recoveryPaused ? new FluidTank[]{inputTank} : FluidTank.EMPTY_ARRAY; }
    @Override public FluidTank[] getSendingTanks() { return !usable() ? FluidTank.EMPTY_ARRAY
            : recoveryPaused ? new FluidTank[]{inputTank, outputTank} : new FluidTank[]{outputTank}; }
    @Override public long transferFluid(Fluid fluid, int pressure, long amount) {
        return !server() || !usable() || recoveryPaused ? amount : IFluidStandardTransceiverMK2.super.transferFluid(fluid, pressure, amount);
    }
    @Override public void useUpFluid(Fluid fluid, int pressure, long amount) {
        if (server() && usable() && amount > 0) IFluidStandardTransceiverMK2.super.useUpFluid(fluid, pressure, amount);
    }
    private final class FluidPort implements IFluidHandler {
        final int born = generation;
        final LazyOptional<IFluidHandler> cap = LazyOptional.of(() -> this);
        boolean live() { return born == generation && usable(); }
        @Override public int getTanks() { return 2; }
        @Override public int getTankCapacity(int i) { return i == 0 || i == 1 ? TANK_CAPACITY : 0; }
        @Override public FluidStack getFluidInTank(int i) {
            if (!live() || i < 0 || i > 1) return FluidStack.EMPTY;
            var tank = i == 0 ? inputTank : outputTank;
            return tank.isEmpty() ? FluidStack.EMPTY : new FluidStack(tank.getStoredFluid(), tank.getFill());
        }
        @Override public boolean isFluidValid(int i, FluidStack stack) {
            return live() && !recoveryPaused && i == 0 && !stack.isEmpty() && !stack.hasTag()
                    && VanillaFluidEquivalence.sameSubstance(stack.getFluid(), getSelectedFluid()) && definition(getSelectedFluid()) != null;
        }
        @Override public int fill(FluidStack stack, FluidAction action) {
            if (!isFluidValid(0, stack) || action.execute() && !server()) return 0;
            int amount = Math.max(0, Math.min(stack.getAmount(), inputTank.getSpaceMb()));
            if (action.execute()) return inputTank.fillMb(getSelectedFluid(), amount);
            return amount;
        }
        private FluidStack drainTank(FluidTank tank, int amount, FluidAction action) {
            int n = Math.min(Math.max(0, amount), tank.getFill());
            if (n <= 0) return FluidStack.EMPTY;
            var fluid = tank.getStoredFluid();
            if (action.execute()) tank.drainMb(n);
            return new FluidStack(fluid, n);
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) {
            if (!live() || stack.isEmpty() || stack.hasTag() || action.execute() && !server()) return FluidStack.EMPTY;
            if (recoveryPaused && VanillaFluidEquivalence.sameSubstance(stack.getFluid(), getSelectedFluid()))
                return drainTank(inputTank, stack.getAmount(), action);
            return VanillaFluidEquivalence.sameSubstance(stack.getFluid(), getOutputFluid())
                    ? drainTank(outputTank, stack.getAmount(), action) : FluidStack.EMPTY;
        }
        @Override public FluidStack drain(int max, FluidAction action) {
            if (!live() || action.execute() && !server()) return FluidStack.EMPTY;
            return drainTank(recoveryPaused && !inputTank.isEmpty() ? inputTank : outputTank, max, action);
        }
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) return usable() ? port.cap.cast() : LazyOptional.empty();
        // Identifier is reusable configuration, not a production item IO endpoint.
        if (cap == ForgeCapabilities.ITEM_HANDLER || cap == ForgeCapabilities.ENERGY) return LazyOptional.empty();
        return super.getMachineCapability(cap, side);
    }
    @Override public void invalidateCaps() { capsLive = false; generation++; port.cap.invalidate(); super.invalidateCaps(); }
    @Override public void reviveCaps() { super.reviveCaps(); capsLive = true; generation++; port = new FluidPort(); }
    @Override public void onChunkUnloaded() { invalidateCaps(); super.onChunkUnloaded(); }
    @Override public Component getDisplayName() { return Component.translatable("block.hbm_m.rbmk_heater"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        Milestones.rememberOperatorIfAbsent(this, player);
        return new RBMKHeaterMenu(id, inventory, this);
    }
    @Override public RBMKType getRBMKType() { return RBMKType.OTHER; }
    @Override public ColumnType getConsoleType() { return ColumnType.HEATER; }
    @Override public CompoundTag getNBTForConsole() {
        var tag = new CompoundTag(); tag.putInt("water", inputTank.getFill()); tag.putInt("maxWater", TANK_CAPACITY);
        tag.putInt("steam", outputTank.getFill()); tag.putInt("maxSteam", TANK_CAPACITY);
        tag.putString("inputFluid", BuiltInRegistries.FLUID.getKey(getSelectedFluid()).toString());
        tag.putString("outputFluid", BuiltInRegistries.FLUID.getKey(getOutputFluid()).toString()); return tag;
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (quarantined != null) { tag.merge(quarantined.copy()); return; }
        tag.putInt("rbmkHeaterVersion", 1); tag.putLong("heaterEpoch", lastEpoch);
        tag.putInt("heaterLastOperations", lastOperations); tag.putBoolean("heaterRecovery", recoveryPaused);
        tag.put("heaterIdentifier", safeItemSave(identifier));
        inputTank.writeToNBT(tag, "input"); outputTank.writeToNBT(tag, "output");
    }
    private static Fluid readType(CompoundTag tag, String prefix) {
        var key = ResourceLocation.tryParse(tag.getString(prefix + "_type"));
        return key == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(key);
    }
    private static boolean validTank(CompoundTag tag, String prefix, Fluid expected, int capacity) {
        if (!tag.contains(prefix + "_amount")) return !tag.contains(prefix + "_type")
                && !tag.contains(prefix + "_max") && !tag.contains(prefix + "_p");
        if (!tag.contains(prefix + "_amount", Tag.TAG_INT) || !tag.contains(prefix + "_max", Tag.TAG_INT)
                || !tag.contains(prefix + "_type", Tag.TAG_STRING) || !tag.contains(prefix + "_p", Tag.TAG_SHORT)
                || tag.getInt(prefix + "_max") != capacity || tag.getInt(prefix + "_amount") < 0
                || tag.getInt(prefix + "_amount") > capacity || tag.getShort(prefix + "_p") != 0) return false;
        var actual = readType(tag, prefix);
        return VanillaFluidEquivalence.sameSubstance(actual, expected)
                || tag.getInt(prefix + "_amount") == 0 && (actual == Fluids.EMPTY || actual == ModFluids.NONE.getSource())
                && (tag.getString(prefix + "_type").equals("minecraft:empty") || tag.getString(prefix + "_type").equals("hbm_m:none"));
    }
    private static boolean validIdentifier(CompoundTag tag) {
        if (!tag.contains("heaterIdentifier")) return true;
        if (!tag.contains("heaterIdentifier", Tag.TAG_COMPOUND)) return false;
        var itemTag = tag.getCompound("heaterIdentifier");
        if (!itemTag.contains("Count", Tag.TAG_BYTE) || !itemTag.contains("id", Tag.TAG_STRING)) return false;
        var stack = ItemStack.of(itemTag);
        return stack.isEmpty() ? itemTag.getByte("Count") == 0
                : stack.getCount() == 1 && stack.getItem() instanceof IItemFluidIdentifier;
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag); generation++; port.cap.invalidate(); port = new FluidPort();
        boolean legacy = !tag.contains("rbmkHeaterVersion");
        Fluid input = readType(tag, "input");
        if (input == Fluids.EMPTY || input == ModFluids.NONE.getSource()) input = ModFluids.COOLANT.getSource();
        var rule = definition(input);
        boolean valid = (legacy || tag.contains("rbmkHeaterVersion", Tag.TAG_INT) && tag.getInt("rbmkHeaterVersion") == 1)
                && (!tag.contains("heat") || tag.contains("heat", Tag.TAG_DOUBLE)) && Double.isFinite(heat) && heat >= 0
                && (!tag.contains("heaterEpoch") || tag.contains("heaterEpoch", Tag.TAG_LONG))
                && (!tag.contains("heaterLastOperations") || tag.contains("heaterLastOperations", Tag.TAG_INT)
                && tag.getInt("heaterLastOperations") >= 0 && tag.getInt("heaterLastOperations") <= TANK_CAPACITY)
                && (!tag.contains("heaterRecovery") || tag.contains("heaterRecovery", Tag.TAG_BYTE))
                && validIdentifier(tag)
                && rule != null && validTank(tag, "input", rule.input(), legacy ? 10000 : TANK_CAPACITY)
                && validTank(tag, "output", rule.output(), legacy ? 10000 : TANK_CAPACITY);
        quarantined = valid ? null : tag.copy();
        inputTank.setFill(0); outputTank.setFill(0); identifier = ItemStack.EMPTY;
        lastOperations = 0; recoveryPaused = !valid; lastEpoch = Long.MIN_VALUE;
        if (!valid) {
            heat = 20;
            if (level != null) com.hbm_m.handler.rbmk.NeutronNodeWorld.removeNode(level, worldPosition);
            return;
        }
        heat = Math.max(20, heat); inputTank.conform(rule.input()); outputTank.conform(rule.output());
        inputTank.fillMb(rule.input(), tag.getInt("input_amount")); outputTank.fillMb(rule.output(), tag.getInt("output_amount"));
        identifier = tag.contains("heaterIdentifier") ? ItemStack.of(tag.getCompound("heaterIdentifier")) : ItemStack.EMPTY;
        lastEpoch = tag.contains("heaterEpoch") ? tag.getLong("heaterEpoch") : Long.MIN_VALUE;
        lastOperations = tag.getInt("heaterLastOperations"); recoveryPaused = tag.getBoolean("heaterRecovery");
    }
}
