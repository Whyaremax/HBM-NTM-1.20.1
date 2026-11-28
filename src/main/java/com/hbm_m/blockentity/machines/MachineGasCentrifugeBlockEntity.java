package com.hbm_m.blockentity.machines;

import com.hbm_m.advancement.IndustryAdvancements;
import com.hbm_m.advancement.Milestones;

import java.util.Map;
import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.block.machines.MachineGasCentrifugeBlock;
import com.hbm_m.inventory.UpgradeManager;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineGasCentrifugeMenu;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.PseudoFluidTank;
import com.hbm_m.recipe.PseudoFluidType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * Gas Centrifuge BlockEntity.
 * <p>
 * Faithful port of the 1.7.10 cascade-enrichment mechanic: a real piped fluid (UF6/PUF6/WATZ) is
 * converted 1:1 into an internal "pseudo-fluid" stage, which is enriched over time (consuming
 * energy) and periodically handed off to an adjacent Gas Centrifuge for the next enrichment stage,
 * with tangible item byproducts produced at each cycle and at the final stage.
 */
public class MachineGasCentrifugeBlockEntity extends BaseMachineBlockEntity implements IFluidStandardReceiverMK2 {

    private static final int SLOT_COUNT = 7;
    private static final int SLOT_OUTPUT_0 = 0;
    private static final int SLOT_OUTPUT_3 = 3;
    private static final int SLOT_BATTERY = 4;
    private static final int SLOT_FLUID_ID = 5;
    private static final int SLOT_UPGRADE = 6;

    private static final long MAX_POWER = 100_000;
    private static final int PROCESSING_SPEED = 150;
    private static final int PROCESSING_SPEED_HIGH = 80;
    private static final int ENERGY_PER_TICK = 200;
    private static final int ENERGY_PER_TICK_HIGH = 300;

    /** Cascade-chain search range: an adjacent centrifuge's controller may be a few blocks away
     *  once the multiblock footprint is taken into account. */
    private static final int CASCADE_SEARCH_RANGE = 4;

    private static final Map<UpgradeType, Integer> VALID_UPGRADES = Map.of(UpgradeType.SPEED, 1);

    private final FluidTank tank;
    private final PseudoFluidTank inputTank;
    private final PseudoFluidTank outputTank;
    private final UpgradeManager upgradeManager = new UpgradeManager();

    private int progress = 0;
    private boolean isProgressing = false;
    private boolean rawFluidRecovery, fluidDirty, fluidCapsActive = true;
    private int fluidCapabilityGeneration;
    private LazyOptional<IFluidHandler> rawFluids = LazyOptional.of(RawFluidHandler::new);

    private float anim = 0.0F;
    private float prevAnim = 0.0F;

    protected final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> getProcessingSpeed();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 2;
        }
    };

    public MachineGasCentrifugeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GAS_CENTRIFUGE_BE.get(), pos, state, SLOT_COUNT, MAX_POWER, MAX_POWER);
        this.tank = new FluidTank(2000) {
            @Override
            public boolean isFluidValid(Fluid fluid) {
                return PseudoFluidType.FLUID_CONVERSIONS.containsKey(fluid) && super.isFluidValid(fluid);
            }
            @Override public void onContentsChanged() { fluidDirty = true; setChanged(); }
        };
        this.inputTank = new PseudoFluidTank(PseudoFluidType.NONE, 8000);
        this.outputTank = new PseudoFluidTank(PseudoFluidType.NONE, 8000);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, MachineGasCentrifugeBlockEntity entity) {
        entity.prevAnim = entity.anim;

        if (level.isClientSide) {
            if (entity.isProgressing) {
                entity.anim += 0.05F;
            }
            if (entity.anim > (float) (Math.PI * 2.0)) {
                entity.anim -= (float) (Math.PI * 2.0);
            }
            return;
        }

        entity.ensureNetworkInitialized();
        entity.chargeFromBatterySlot(SLOT_BATTERY);
        entity.upgradeManager.checkSlots(entity.inventory, SLOT_UPGRADE, SLOT_UPGRADE, VALID_UPGRADES);

        if (level.getGameTime() % 10L == 0L) {
            entity.updateEnergyDelta(entity.getEnergyStored());
            entity.subscribeToNeighborPipes(level, pos);
        }

        boolean dirty = entity.fluidDirty;

        entity.refreshTankTypeFromIdentifier();
        dirty |= entity.attemptConversion();

        if (entity.canEnrich()) {
            entity.isProgressing = true;
            entity.progress++;

            long cost = entity.isHighSpeed() ? ENERGY_PER_TICK_HIGH : ENERGY_PER_TICK;
            entity.setEnergyStored(entity.getEnergyStored() - cost);
            if (entity.getEnergyStored() < 0) {
                entity.setEnergyStored(0);
                entity.progress = 0;
            }

            if (entity.progress >= entity.getProcessingSpeed()) {
                entity.enrich();
            }
            dirty = true;
        } else {
            if (entity.progress != 0) {
                entity.progress = 0;
                dirty = true;
            }
            if (entity.isProgressing) {
                entity.isProgressing = false;
                dirty = true;
            }
        }

        if (level.getGameTime() % 10L == 0L) {
            BlockState blockState = entity.getBlockState();
            if (blockState.hasProperty(MachineGasCentrifugeBlock.FACING)) {
                Direction facing = blockState.getValue(MachineGasCentrifugeBlock.FACING);
                MachineGasCentrifugeBlockEntity neighbor = entity.findNeighborCentrifuge(level, pos, facing);
                int priorOutput = entity.outputTank.getFill();
                boolean transferred = neighbor != null && entity.attemptTransferTo(neighbor);
                dirty |= priorOutput != entity.outputTank.getFill();

                if (!transferred) dirty |= entity.convertFinalUraniumOutput();
            }
        }

        if (dirty) {
            entity.setChanged();
            entity.sendUpdateToClient();
            entity.fluidDirty = false;
        }
    }

    private boolean isHighSpeed() {
        return upgradeManager.getLevel(UpgradeType.SPEED) > 0;
    }

    public int getProcessingSpeed() {
        return isHighSpeed() ? PROCESSING_SPEED_HIGH : PROCESSING_SPEED;
    }

    /** Reads the fluid-identifier item in the ID slot and (re)conforms {@link #tank} to it. */
    private void refreshTankTypeFromIdentifier() {
        ItemStack idStack = inventory.getStackInSlot(SLOT_FLUID_ID);
        Fluid newType = FluidIdentifierItem.resolvePrimaryForTank(idStack);
        if (newType == null) return;

        if (tank.getTankType() != newType) {
            PseudoFluidType pseudo = PseudoFluidType.FLUID_CONVERSIONS.get(newType);
            if (pseudo != null && tank.getFill() == 0 && inputTank.getFill() == 0 && outputTank.getFill() == 0) {
                inputTank.setTankType(pseudo);
                outputTank.setTankType(pseudo.getOutputType());
                tank.conform(newType);
            }
        }
    }

    /**
     * Subscribes this receiver directly into any adjacent duct's fluid network — mirrors the
     * original 1.7.10 {@code TileEntityMachineGasCent#updateConnections()}, which walked its own
     * exposed neighbor positions and called {@code trySubscribe}. Without this, no duct ever
     * discovers this machine: only dedicated multiblock connector cells auto-register themselves
     * in this codebase's fluid network, and this machine has none (it's a single exposed block).
     */
    private void subscribeToNeighborPipes(Level level, BlockPos pos) {
        if (!acceptsRawStage()) return;
        for (Fluid candidate : PseudoFluidType.FLUID_CONVERSIONS.keySet()) {
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = pos.relative(dir);
                if (level.hasChunkAt(neighbor)) trySubscribe(candidate, level, neighbor, dir);
            }
        }
    }

    /** Converts real piped fluid into the internal pseudo-fluid 1:1, up to the input tank's capacity. */
    private boolean attemptConversion() {
        if (rawFluidRecovery) return false;
        if (inputTank.getFill() >= inputTank.getMaxFill() || tank.getFill() <= 0) {
            return false;
        }
        PseudoFluidType base = PseudoFluidType.FLUID_CONVERSIONS.get(tank.getStoredFluid());
        if (base == null) return false;
        // Piped UF6 is natural uranium, not already-enriched cascade material.
        // Never silently mix it into a downstream LEUF6/MEUF6 stage.
        if (inputTank.getTankType() == PseudoFluidType.NONE && inputTank.getFill() == 0 && outputTank.getFill() == 0) {
            inputTank.setTankType(base); outputTank.setTankType(base.getOutputType());
        }
        if (inputTank.getTankType() != base || outputTank.getTankType() != base.getOutputType()) return false;
        int fill = Math.min(inputTank.getMaxFill() - inputTank.getFill(), tank.getFill());
        if (fill <= 0) return false;

        tank.setFill(tank.getFill() - fill);
        inputTank.setFill(inputTank.getFill() + fill);
        return true;
    }

    private boolean canEnrich() {
        if (rawFluidRecovery) return false;
        PseudoFluidType type = inputTank.getTankType();
        if (type.getFluidConsumed() <= 0 || outputTank.getTankType() != type.getOutputType()) return false;
        if (getEnergyStored() < (isHighSpeed() ? ENERGY_PER_TICK_HIGH : ENERGY_PER_TICK)) return false;
        if (inputTank.getFill() < type.getFluidConsumed()) return false;
        if (outputTank.getFill() + type.getFluidProduced() > outputTank.getMaxFill()) return false;
        if (type.isHighSpeed() && !isHighSpeed()) return false;
        if (type.getOutput().isEmpty()) return false;
        return hasRoomForOutputs(type);
    }

    private boolean hasRoomForOutputs(PseudoFluidType type) {
        return planOutputs(type.getOutput()) != null;
    }

    /** Reserve every coproduct together; independent checks can reuse one empty slot. */
    private ItemStack[] planOutputs(List<ItemStack> outputs) {
        ItemStack[] planned = new ItemStack[4];
        for (int slot = 0; slot < planned.length; slot++) planned[slot] = inventory.getStackInSlot(slot).copy();
        for (ItemStack output : outputs) {
            ItemStack remaining = output.copy();
            for (int pass = 0; pass < 2 && !remaining.isEmpty(); pass++) for (int slot = 0; slot < planned.length && !remaining.isEmpty(); slot++) {
                ItemStack existing = planned[slot];
                if (pass == 0 && !existing.isEmpty() && ItemStack.isSameItemSameTags(existing, remaining)) {
                    int moved = Math.min(remaining.getCount(), Math.max(0, existing.getMaxStackSize() - existing.getCount()));
                    existing.grow(moved); remaining.shrink(moved);
                } else if (pass == 1 && existing.isEmpty()) {
                    int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                    planned[slot] = remaining.copyWithCount(moved); remaining.shrink(moved);
                }
            }
            if (!remaining.isEmpty()) return null;
        }
        return planned;
    }
    private void commitOutputs(ItemStack[] planned) {
        for (int slot = 0; slot < planned.length; slot++) inventory.setStackInSlot(slot, planned[slot]);
    }

    private void enrich() {
        PseudoFluidType type = inputTank.getTankType();
        ItemStack[] planned = planOutputs(type.getOutput());
        if (planned == null) return;
        this.progress = 0;
        inputTank.setFill(inputTank.getFill() - type.getFluidConsumed());
        outputTank.setFill(outputTank.getFill() + type.getFluidProduced());

        commitOutputs(planned);
        if (type == PseudoFluidType.NUF6 || type == PseudoFluidType.PF6
                || type == PseudoFluidType.LEUF6 || type == PseudoFluidType.MEUF6 || type == PseudoFluidType.HEUF6) {
            IndustryAdvancements.enrichmentCycle(this);
            for (var product : type.getOutput()) IndustryAdvancements.enrichmentProduced(this, product);
        }
    }

    /** Hands this centrifuge's outputTank pseudo-fluid to the next centrifuge in the cascade. */
    private boolean attemptTransferTo(MachineGasCentrifugeBlockEntity neighbor) {
        if (neighbor.rawFluidRecovery) return false;
        if (neighbor.tank.getTankType() != this.tank.getTankType()) return false;

        PseudoFluidType outType = this.outputTank.getTankType();
        if (outType == PseudoFluidType.NONE || this.outputTank.getFill() <= 0) return false;
        if (neighbor.inputTank.getTankType() != outType && outType != PseudoFluidType.NONE) {
            if (neighbor.inputTank.getFill() > 0 || neighbor.outputTank.getFill() > 0 || neighbor.progress > 0) return false;
            neighbor.inputTank.setTankType(outType);
            PseudoFluidType next = outType.getOutputType();
            neighbor.outputTank.setTankType(next != null ? next : PseudoFluidType.NONE);
        } else if (neighbor.outputTank.getTankType() != outType.getOutputType()) {
            if (neighbor.outputTank.getFill() > 0) return false;
            neighbor.outputTank.setTankType(outType.getOutputType());
        }

        if (neighbor.inputTank.getFill() >= neighbor.inputTank.getMaxFill() || this.outputTank.getFill() <= 0) {
            return true;
        }

        int fill = Math.min(neighbor.inputTank.getMaxFill() - neighbor.inputTank.getFill(), this.outputTank.getFill());
        this.outputTank.setFill(this.outputTank.getFill() - fill);
        neighbor.inputTank.setFill(neighbor.inputTank.getFill() + fill);
        neighbor.setChanged();
        return true;
    }

    @Nullable
    private MachineGasCentrifugeBlockEntity findNeighborCentrifuge(Level level, BlockPos controllerPos, Direction facing) {
        for (int offset = 1; offset <= CASCADE_SEARCH_RANGE; offset++) {
            BlockPos candidate = controllerPos.relative(facing.getOpposite(), offset);
            if (!level.hasChunkAt(candidate)) break;
            BlockEntity be = level.getBlockEntity(candidate);
            if (be instanceof MachineGasCentrifugeBlockEntity other && other != this) {
                return other;
            }
        }
        return null;
    }

    public static PseudoFluidType getUncascadedInputStage() { return PseudoFluidType.LEUF6; }
    public static PseudoFluidType getUncascadedOutputStage() { return PseudoFluidType.MEUF6; }
    public static int getUncascadedInputAmount() { return 600; }
    public static List<ItemStack> getUncascadedOutputs() {
        return List.of(new ItemStack(ModItems.NUGGET_URANIUM_FUEL.get(), 6), new ItemStack(ModItems.FLUORITE.get()));
    }
    /** The legacy fallback belongs to the LEUF6-processing (second) centrifuge:
     * its OUTPUT is MEUF6, not the first centrifuge's LEUF6 output. */
    private boolean convertFinalUraniumOutput() {
        if (inputTank.getTankType() != getUncascadedInputStage() || outputTank.getTankType() != getUncascadedOutputStage()
                || outputTank.getFill() < getUncascadedInputAmount()) return false;
        ItemStack[] planned = planOutputs(getUncascadedOutputs());
        if (planned == null) return false;
        outputTank.setFill(outputTank.getFill() - getUncascadedInputAmount());
        commitOutputs(planned);
        return true;
    }

    public void drops() {
        if (level == null) return;
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            }
        }
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.hbm_m.gas_centrifuge");
    }

    @Override
    public Component getDisplayName() {
        return getDefaultName();
    }

    @Override
    protected boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot >= SLOT_OUTPUT_0 && slot <= SLOT_OUTPUT_3) {
            return false;
        }
        if (slot == SLOT_BATTERY) {
            return isEnergyProviderItem(stack);
        }
        if (slot == SLOT_FLUID_ID) {
            return stack.getItem() instanceof FluidIdentifierItem;
        }
        if (slot == SLOT_UPGRADE) {
            return stack.getItem() instanceof ItemMachineUpgrade upgrade && upgrade.getUpgradeType() == UpgradeType.SPEED;
        }
        return false;
    }

    @Override
    protected void setupFluidCapability() {
    }

    private boolean processStagesEmpty() { return inputTank.getFill() == 0 && outputTank.getFill() == 0 && progress == 0; }
    public boolean canEnableRawFluidRecovery() { return processStagesEmpty(); }
    public boolean isRawFluidRecovery() { return rawFluidRecovery; }
    public boolean setRawFluidRecovery(boolean enabled) {
        if (level == null || level.isClientSide || isRemoved() || enabled && !processStagesEmpty()) return false;
        if (rawFluidRecovery == enabled) return true;
        rawFluidRecovery = enabled;
        if (!enabled && processStagesEmpty()) {
            refreshTankTypeFromIdentifier();
            PseudoFluidType base = PseudoFluidType.FLUID_CONVERSIONS.get(tank.getTankType());
            if (base != null) { inputTank.setTankType(base); outputTank.setTankType(base.getOutputType()); }
        }
        setChanged(); sendUpdateToClient(); return true;
    }
    private boolean acceptsRawStage() {
        if (rawFluidRecovery) return false;
        PseudoFluidType stage = inputTank.getTankType();
        return stage == PseudoFluidType.NONE ? processStagesEmpty() : PseudoFluidType.FLUID_CONVERSIONS.containsValue(stage);
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) return fluidCapsActive && !isRemoved() ? rawFluids.cast() : LazyOptional.empty();
        return super.getMachineCapability(cap, side);
    }
    @Override public void invalidateCaps() {
        fluidCapsActive = false; fluidCapabilityGeneration++; rawFluids.invalidate(); super.invalidateCaps();
    }
    @Override public void reviveCaps() {
        super.reviveCaps(); fluidCapsActive = true; fluidCapabilityGeneration++; rawFluids = LazyOptional.of(RawFluidHandler::new);
    }
    private final class RawFluidHandler implements IFluidHandler {
        private final int generation = fluidCapabilityGeneration;
        private boolean live() {
            return fluidCapsActive && generation == fluidCapabilityGeneration && !isRemoved() && level != null
                    && level.hasChunkAt(worldPosition) && level.getBlockEntity(worldPosition) == MachineGasCentrifugeBlockEntity.this;
        }
        private IFluidHandler storage() { return tank.getCapability().orElseThrow(IllegalStateException::new); }
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int index) { return live() && index == 0 ? storage().getFluidInTank(0).copy() : FluidStack.EMPTY; }
        @Override public int getTankCapacity(int index) { return live() && index == 0 ? tank.getMaxFill() : 0; }
        @Override public boolean isFluidValid(int index, FluidStack fluid) {
            return live() && index == 0 && !fluid.isEmpty() && acceptsRawStage() && tank.isFluidValid(fluid.getFluid());
        }
        @Override public int fill(FluidStack fluid, FluidAction action) { return isFluidValid(0, fluid) ? storage().fill(fluid, action) : 0; }
        @Override public FluidStack drain(FluidStack fluid, FluidAction action) {
            return live() && rawFluidRecovery && processStagesEmpty() ? storage().drain(fluid, action) : FluidStack.EMPTY;
        }
        @Override public FluidStack drain(int amount, FluidAction action) {
            return live() && rawFluidRecovery && processStagesEmpty() ? storage().drain(amount, action) : FluidStack.EMPTY;
        }
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        Milestones.rememberOperatorIfAbsent(this, player);
        sendUpdateToClient();
        return new MachineGasCentrifugeMenu(containerId, playerInventory, this, data);
    }

    public ContainerData getContainerData() {
        return data;
    }

    public FluidTank getTank() { return tank; }
    public PseudoFluidTank getInputTank() { return inputTank; }
    public PseudoFluidTank getOutputTank() { return outputTank; }

    public boolean isProgressing() { return isProgressing; }
    public int getProgress() { return progress; }

    public float getAnim(float partialTicks) {
        return prevAnim + (anim - prevAnim) * partialTicks;
    }

    @Override
    public FluidTank[] getReceivingTanks() {
        return acceptsRawStage() ? new FluidTank[] { tank } : new FluidTank[0];
    }

    @Override
    public FluidTank[] getAllTanks() {
        return new FluidTank[] { tank };
    }

    @Override
    public boolean isLoaded() {
        return fluidCapsActive && level != null && !isRemoved() && level.hasChunkAt(worldPosition)
                && level.getBlockEntity(worldPosition) == this;
    }

    @Override
    public boolean canConnect(Fluid fluid, Direction fromDir) {
        return fromDir != null && acceptsRawStage() && tank.isFluidValid(fluid);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("progress", progress);
        tag.putBoolean("isProgressing", isProgressing);
        tag.putBoolean("rawFluidRecovery", rawFluidRecovery);
        tag.putFloat("anim", anim);
        tag.putFloat("prevAnim", prevAnim);
        tank.writeToNBT(tag, "tank");
        inputTank.writeToNBT(tag, "inputTank");
        outputTank.writeToNBT(tag, "outputTank");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        progress = tag.getInt("progress");
        isProgressing = tag.getBoolean("isProgressing");
        anim = tag.getFloat("anim");
        prevAnim = tag.getFloat("prevAnim");
        tank.readFromNBT(tag, "tank");
        inputTank.readFromNBT(tag, "inputTank");
        outputTank.readFromNBT(tag, "outputTank");
        rawFluidRecovery = tag.getBoolean("rawFluidRecovery") && processStagesEmpty();
    }
}
