package com.hbm_m.blockentity.machines;

import com.hbm_m.block.machines.ExposureChamberBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.interfaces.IUpgradeInfoProvider;
import com.hbm_m.inventory.UpgradeManager;
import com.hbm_m.inventory.menu.ExposureChamberMenu;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.ExposureChamberProcess;
import com.hbm_m.recipe.ExposureChamberProcess.Particle;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class ExposureChamberBlockEntity extends BaseMachineBlockEntity implements IUpgradeInfoProvider {
    public static final int CAPSULE = 0, SHELL = 1, FEED = 2, PRODUCT = 3, BATTERY = 4, UPGRADE_A = 5, UPGRADE_B = 6, SLOTS = 7;
    public static final int DATA_COUNT = 8;
    private static final Map<UpgradeType, Integer> UPGRADES = Map.of(UpgradeType.SPEED, 3, UpgradeType.POWER, 3, UpgradeType.OVERDRIVE, 3);
    private final UpgradeManager upgrades = new UpgradeManager();
    private LazyOptional<IItemHandler> io = LazyOptional.empty();
    private Particle particle;
    private int doses, progress;
    private String workRecipe = "";
    private ExposureChamberProcess.Work work = ExposureChamberProcess.work(0, 0, 0);
    private Status status = Status.IDLE;
    private boolean complete;
    private long nextStructureCheck = Long.MIN_VALUE;

    public enum Status { IDLE, NO_PARTICLE, WRONG_FEED, SHELL_BLOCKED, PRODUCT_BLOCKED, NO_POWER, INCOMPLETE, RUNNING }

    public ExposureChamberBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EXPOSURE_CHAMBER.get(), pos, state, SLOTS, ExposureChamberProcess.CAPACITY, 250_000);
    }

    private ExposureChamberBlock block() { return (ExposureChamberBlock) getBlockState().getBlock(); }
    private Direction facing() { return getBlockState().getValue(ExposureChamberBlock.FACING); }

    public static void tick(Level level, BlockPos pos, BlockState state, ExposureChamberBlockEntity machine) {
        if (!(level instanceof ServerLevel server) || machine.isRemoved()) return;
        machine.ensureNetworkInitialized();
        machine.run(server);
        boolean active = machine.status == Status.RUNNING;
        if (active != state.getValue(ExposureChamberBlock.ACTIVE))
            server.setBlock(pos, state.setValue(ExposureChamberBlock.ACTIVE, active), 2);
    }

    private void run(ServerLevel server) {
        var bounds = getRenderBoundingBox();
        if (!server.hasChunksAt(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                BlockPos.containing(bounds.maxX - 1, bounds.maxY - 1, bounds.maxZ - 1))) {
            nextStructureCheck = Long.MIN_VALUE;
            stop(Status.INCOMPLETE);
            return;
        }
        if (server.getGameTime() >= nextStructureCheck) {
            complete = inspectStructure(server);
            nextStructureCheck = server.getGameTime() + 20;
        }
        if (!complete) { stop(Status.INCOMPLETE); return; }
        chargeFromBatterySlot(BATTERY);
        upgrades.checkSlots(inventory, UPGRADE_A, UPGRADE_B, UPGRADES);
        var next = ExposureChamberProcess.work(upgrades.getLevel(UpgradeType.SPEED), upgrades.getLevel(UpgradeType.POWER),
                upgrades.getLevel(UpgradeType.OVERDRIVE));
        if (!next.equals(work)) { stop(Status.IDLE); work = next; }

        var feed = inventory.getStackInSlot(FEED);
        if (feed.isEmpty()) { stop(Status.IDLE); return; }
        var capsule = inventory.getStackInSlot(CAPSULE);
        var pending = doses == 0 ? Particle.from(capsule) : particle;
        if (pending == null) { stop(Status.NO_PARTICLE); return; }
        var reaction = ExposureChamberProcess.match(pending, feed);
        if (reaction == null) { stop(Status.WRONG_FEED); return; }
        var output = reaction.output();
        if (!canStore(PRODUCT, output)) { stop(Status.PRODUCT_BLOCKED); return; }
        if (doses == 0) {
            var shell = capsule.getCraftingRemainingItem();
            if (!canStore(SHELL, shell)) { stop(Status.SHELL_BLOCKED); return; }
            inventory.extractItem(CAPSULE, 1, false);
            store(SHELL, shell);
            particle = pending;
            doses = ExposureChamberProcess.DOSES;
            setChanged();
        }
        if (energy < work.energyPerTick()) { stop(Status.NO_POWER); return; }
        if (!workRecipe.equals(reaction.id())) {
            progress = 0;
            workRecipe = reaction.id();
        }
        setEnergyStored(energy - work.energyPerTick());
        status = Status.RUNNING;
        if (++progress == work.ticks()) {
            inventory.extractItem(FEED, 1, false);
            store(PRODUCT, output);
            if (--doses == 0) particle = null;
            progress = 0;
            workRecipe = "";
        }
        setChanged();
    }

    private boolean inspectStructure(ServerLevel server) {
        var structure = block().getStructureHelper();
        var facing = facing();
        for (var cell : structure.getStructureMap().keySet()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            var at = structure.getRotatedPos(worldPosition, cell, facing);
            if (!(server.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part)
                    || !worldPosition.equals(part.getControllerPos()) || part.getPartRole() != block().getPartRole(cell)) return false;
        }
        return true;
    }

    private void stop(Status next) {
        status = next;
        if (progress != 0 || !workRecipe.isEmpty()) {
            progress = 0;
            workRecipe = "";
            setChanged();
        }
    }

    private boolean canStore(int slot, ItemStack stack) {
        if (stack.isEmpty()) return true;
        var there = inventory.getStackInSlot(slot);
        return there.isEmpty() || ItemStack.isSameItemSameTags(stack, there)
                && there.getCount() + stack.getCount() <= Math.min(inventory.getSlotLimit(slot), there.getMaxStackSize());
    }

    private void store(int slot, ItemStack stack) {
        if (!stack.isEmpty()) inventory.setStackInSlot(slot, stack.copyWithCount(stack.getCount() + inventory.getStackInSlot(slot).getCount()));
    }

    @Override protected boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        // The client does not own the cached particle. Let it attempt a slot click; the server enforces the match.
        boolean client = level != null && level.isClientSide;
        if (slot == CAPSULE) {
            var candidate = Particle.from(stack);
            var feed = inventory.getStackInSlot(FEED);
            return candidate != null && (client || doses == 0 && (feed.isEmpty() || ExposureChamberProcess.match(candidate, feed) != null));
        }
        if (slot == FEED) {
            var pending = doses == 0 ? Particle.from(inventory.getStackInSlot(CAPSULE)) : particle;
            return pending != null && !client ? ExposureChamberProcess.match(pending, stack) != null
                    : ExposureChamberProcess.REACTIONS.stream().anyMatch(r -> stack.is(r.feedstock()));
        }
        if (slot == BATTERY) return isEnergyProviderItem(stack);
        return (slot == UPGRADE_A || slot == UPGRADE_B) && stack.getItem() instanceof ItemMachineUpgrade item
                && UPGRADES.containsKey(item.getUpgradeType());
    }

    @Override public Map<UpgradeType, Integer> getValidUpgrades() { return UPGRADES; }
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override public Component getDisplayName() { return getDefaultName(); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { return new ExposureChamberMenu(id, inv, this); }

    @Override public AABB getRenderBoundingBox() {
        var a = block().getStructureHelper().getRotatedPos(worldPosition, new BlockPos(-2, 0, -8), facing());
        var b = block().getStructureHelper().getRotatedPos(worldPosition, new BlockPos(2, 4, 2), facing());
        return new AABB(a).minmax(new AABB(b));
    }

    @Override public void onLoad() {
        super.onLoad();
        io = LazyOptional.of(() -> new IItemHandler() {
            @Override public int getSlots() { return 4; }
            @Override public ItemStack getStackInSlot(int slot) { return valid(slot) ? inventory.getStackInSlot(slot).copy() : ItemStack.EMPTY; }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return isItemValid(slot, stack) ? inventory.insertItem(slot, stack, simulate) : stack;
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return valid(slot) && (slot == SHELL || slot == PRODUCT) ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
            @Override public int getSlotLimit(int slot) { return valid(slot) ? inventory.getSlotLimit(slot) : 0; }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                return valid(slot) && (slot == CAPSULE || slot == FEED) && isItemValidForSlot(slot, stack);
            }
            private boolean valid(int slot) { return !isRemoved() && slot >= 0 && slot < getSlots(); }
        });
    }

    @Override public void invalidateCaps() { super.invalidateCaps(); io.invalidate(); }
    @Override public boolean canConnectEnergy(@Nullable Direction side) { return side == null; }
    @Override public <T> @NotNull LazyOptional<T> getMachineCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (side != null || isRemoved()) return LazyOptional.empty();
        return cap == ForgeCapabilities.ITEM_HANDLER ? io.cast() : super.getMachineCapability(cap, null);
    }

    public boolean acceptsPort(UniversalMachinePartBlockEntity port, @Nullable Direction face) {
        if (isRemoved() || port.isRemoved() || port.getPartRole() != PartRole.UNIVERSAL_CONNECTOR
                || !worldPosition.equals(port.getControllerPos())) return false;
        var outward = block().portSide(worldPosition, facing(), port.getBlockPos());
        return outward != null && (face == null || face == outward);
    }

    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity port, Capability<T> cap, @Nullable Direction face) {
        return acceptsPort(port, face) ? getCapability(cap, null) : LazyOptional.empty();
    }

    public final ContainerData data = new ContainerData() {
        @Override public int getCount() { return DATA_COUNT; }
        @Override public void set(int index, int value) {}
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> (int) energy & 65535;
                case 1 -> (int) (energy >>> 16);
                case 2 -> progress;
                case 3 -> work.ticks();
                case 4 -> doses;
                case 5 -> status.ordinal();
                case 6 -> work.energyPerTick() & 65535;
                case 7 -> work.energyPerTick() >>> 16;
                default -> 0;
            };
        }
    };

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        var batch = new CompoundTag();
        batch.putInt("Version", 1);
        if (particle != null) batch.putString("Particle", particle.id);
        batch.putInt("Doses", doses);
        batch.putInt("Progress", progress);
        batch.putString("Reaction", workRecipe);
        batch.putInt("Duration", work.ticks());
        batch.putInt("Cost", work.energyPerTick());
        tag.put("ExposureBatch", batch);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        capacity = ExposureChamberProcess.CAPACITY;
        energy = Math.max(0L, Math.min(energy, capacity));
        var batch = tag.getCompound("ExposureBatch");
        particle = batch.getInt("Version") == 1 ? Particle.byId(batch.getString("Particle")) : null;
        doses = particle == null ? 0 : Mth.clamp(batch.getInt("Doses"), 0, ExposureChamberProcess.DOSES);
        if (doses == 0) particle = null;
        upgrades.checkSlots(inventory, UPGRADE_A, UPGRADE_B, UPGRADES);
        work = ExposureChamberProcess.work(upgrades.getLevel(UpgradeType.SPEED), upgrades.getLevel(UpgradeType.POWER),
                upgrades.getLevel(UpgradeType.OVERDRIVE));
        var reaction = ExposureChamberProcess.match(particle, inventory.getStackInSlot(FEED));
        boolean resume = reaction != null && reaction.id().equals(batch.getString("Reaction"))
                && batch.getInt("Duration") == work.ticks() && batch.getInt("Cost") == work.energyPerTick();
        progress = resume ? Mth.clamp(batch.getInt("Progress"), 0, work.ticks() - 1) : 0;
        workRecipe = progress > 0 ? reaction.id() : "";
        nextStructureCheck = Long.MIN_VALUE;
        status = Status.IDLE;
    }
}
