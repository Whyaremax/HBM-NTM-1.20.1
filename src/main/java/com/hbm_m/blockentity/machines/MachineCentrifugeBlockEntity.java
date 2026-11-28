package com.hbm_m.blockentity.machines;

import com.hbm_m.advancement.IndustryAdvancements;
import com.hbm_m.advancement.Milestones;

import com.hbm_m.block.machines.MachineCentrifugeBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.hazard.BerylliumDust;
import com.hbm_m.inventory.menu.MachineCentrifugeMenu;
import com.hbm_m.recipe.CentrifugeRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Centrifuge machine.
 * Implements energy storage + simple progress cycle used by the GUI.
 */
public class MachineCentrifugeBlockEntity extends BaseMachineBlockEntity {

    private static final int BATTERY_SLOT = 0;
    private static final int INPUT_SLOT = 1;
    private static final int OUTPUT_SLOT_START = 2;
    private static final int OUTPUT_SLOTS = 4;
    private static final int TOTAL_SLOTS = OUTPUT_SLOT_START + OUTPUT_SLOTS;

    public static final long MAX_POWER = 50_000L;
    private static final long MAX_RECEIVE = 1_000L;
    private static final long ENERGY_PER_TICK = 25L;

    private static final int MAX_PROGRESS = 145;

    private int progress = 0;
    private ItemStack paidInput = ItemStack.EMPTY;
    private ItemStack[] paidOutputs;

    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> MAX_PROGRESS;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // read-only
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public MachineCentrifugeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CENTRIFUGE_BE.get(), pos, state, TOTAL_SLOTS, MAX_POWER, MAX_RECEIVE);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.hbm_m.centrifuge");
    }

    @Override
    public Component getDisplayName() {
        return getDefaultName();
    }

    @Override
    protected boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot >= OUTPUT_SLOT_START && slot < OUTPUT_SLOT_START + OUTPUT_SLOTS) {
            return false;
        }
        if (slot == BATTERY_SLOT) {
            return isEnergyProviderItem(stack);
        }
        return true;
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        Milestones.rememberOperatorIfAbsent(this, player);
        return new MachineCentrifugeMenu(containerId, playerInventory, this, containerData);
    }

    public ContainerData getContainerData() {
        return containerData;
    }

    public void drops() {
        SimpleContainer container = new SimpleContainer(inventory.getSlots());
        for (int i = 0; i < inventory.getSlots(); i++) {
            container.setItem(i, inventory.getStackInSlot(i));
        }
        Containers.dropContents(this.level, this.worldPosition, container);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, MachineCentrifugeBlockEntity blockEntity) {
        if (level.isClientSide()) {
            return;
        }

        blockEntity.ensureNetworkInitialized();
        blockEntity.chargeFromBattery();

        if (level.getGameTime() % 10L == 0L) {
            blockEntity.updateEnergyDelta(blockEntity.getEnergyStored());
        }

        boolean dirty = false;

        ItemStack input = blockEntity.inventory.getStackInSlot(INPUT_SLOT);
        ItemStack[] outputs = input.isEmpty() ? null : CentrifugeRecipes.getOutput(level, input);
        if (blockEntity.progress > 0 && !blockEntity.matchesPaidBatch(input, outputs)) {
            blockEntity.clearPaidBatch();
            dirty = true;
        }

        if (outputs != null && blockEntity.getEnergyStored() >= ENERGY_PER_TICK && blockEntity.outputsFit(outputs)) {
            if (blockEntity.progress == 0) {
                blockEntity.paidInput = input.copyWithCount(1);
                blockEntity.paidOutputs = outputs;
            }
            blockEntity.setEnergyStored(blockEntity.getEnergyStored() - ENERGY_PER_TICK);
            blockEntity.progress++;
            dirty = true;

            if (blockEntity.progress >= MAX_PROGRESS) {
                blockEntity.finishCycle(input, outputs);
                blockEntity.clearPaidBatch();
            }
        }

        if (dirty) {
            blockEntity.setChanged();
            // The open menu syncs its progress separately. Keep inspection
            // state fresh without broadcasting the saved batch every tick.
            if (blockEntity.progress == 0 || level.getGameTime() % 10L == 0L) blockEntity.sendUpdateToClient();
        }
    }

    private void clearPaidBatch() {
        progress = 0;
        paidInput = ItemStack.EMPTY;
        paidOutputs = null;
    }

    private boolean matchesPaidBatch(ItemStack input, ItemStack[] outputs) {
        if (input.isEmpty() || !ItemStack.isSameItemSameTags(input, paidInput)
                || outputs == null || paidOutputs == null || outputs.length != paidOutputs.length) return false;
        for (int i = 0; i < outputs.length; i++) {
            if (!ItemStack.matches(outputs[i], paidOutputs[i])) return false;
        }
        return true;
    }

    private boolean outputsFit(ItemStack[] outputs) {
        for (int i = 0; i < OUTPUT_SLOTS && i < outputs.length; i++) {
            ItemStack result = outputs[i];
            if (result.isEmpty()) {
                continue;
            }

            ItemStack outputSlot = inventory.getStackInSlot(OUTPUT_SLOT_START + i);
            if (!outputSlot.isEmpty() && !ItemStack.isSameItemSameTags(outputSlot, result)) {
                return false;
            }

            if (outputSlot.getCount() + result.getCount()
                    > Math.min(result.getMaxStackSize(), inventory.getSlotLimit(OUTPUT_SLOT_START + i))) {
                return false;
            }
        }

        return true;
    }

    private void finishCycle(ItemStack input, ItemStack[] outputs) {
        boolean berylliumPowderMade = false;
        for (int i = 0; i < OUTPUT_SLOTS && i < outputs.length; i++) {
            ItemStack result = outputs[i];
            if (result.isEmpty()) continue;

            int slot = OUTPUT_SLOT_START + i;
            ItemStack outputSlot = inventory.getStackInSlot(slot);
            if (outputSlot.isEmpty()) {
                inventory.setStackInSlot(slot, result.copy());
            } else if (ItemStack.isSameItemSameTags(outputSlot, result)) {
                outputSlot.grow(result.getCount());
            } else {
                continue;
            }
            if (BerylliumDust.isPowder(result)) berylliumPowderMade = true;
            IndustryAdvancements.enrichmentProduced(this, result);
        }

        input.shrink(1);
        if (berylliumPowderMade) {
            // The center above the controller is another physical column part.
            var front = getBlockState().getValue(MachineCentrifugeBlock.FACING).getNormal();
            BerylliumDust.emit(level, Vec3.atCenterOf(worldPosition).add(front.getX() * 0.56, 0.85, front.getZ() * 0.56));
        }
    }

    private void chargeFromBattery() {
        chargeFromBatterySlot(BATTERY_SLOT);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (progress <= 0 || paidInput.isEmpty() || paidOutputs == null) return;
        var work = new CompoundTag();
        work.putInt("ticks", progress);
        work.put("input", paidInput.save(new CompoundTag()));
        var products = new ListTag();
        for (ItemStack output : paidOutputs) products.add(output.save(new CompoundTag()));
        work.put("outputs", products);
        tag.put("paidBatch", work);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        clearPaidBatch();
        var work = tag.getCompound("paidBatch");
        int ticks = work.getInt("ticks");
        var input = ItemStack.of(work.getCompound("input"));
        var products = work.getList("outputs", Tag.TAG_COMPOUND);
        if (ticks <= 0 || ticks >= MAX_PROGRESS || input.getCount() != 1 || products.size() != OUTPUT_SLOTS) return;
        paidOutputs = new ItemStack[OUTPUT_SLOTS];
        for (int i = 0; i < OUTPUT_SLOTS; i++) paidOutputs[i] = ItemStack.of(products.getCompound(i));
        paidInput = input;
        progress = ticks;
    }
}
