package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.inventory.menu.MissileAssemblyMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.missile.MissilePartItem;
import com.hbm_m.missile.CustomMissileData;
import com.hbm_m.missile.part.MissilePartDefinition;
import com.hbm_m.missile.part.MissilePartDefinitionManager;
import com.hbm_m.platform.ModItemStackHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Server-authoritative custom missile assembly station.
 *
 * <p>The old MVP guessed part classes from registry-name fragments and produced a preset missile
 * instantly. This implementation validates the actual versioned part definitions, consumes FE
 * over time, persists interrupted work, and emits one NBT-backed custom missile atomically.</p>
 */
public class MissileAssemblyBlockEntity extends BaseMachineBlockEntity implements MenuProvider {
    public static final int SLOT_CHIP = 0;
    public static final int SLOT_WARHEAD = 1;
    public static final int SLOT_FUSELAGE = 2;
    public static final int SLOT_FINS = 3;
    public static final int SLOT_THRUSTER = 4;
    public static final int SLOT_OUTPUT = 5;
    public static final int SLOT_COUNT = 6;

    public static final int BUILD_TICKS = 200;
    public static final long ENERGY_PER_TICK = 25L;
    public static final long ENERGY_CAPACITY = 50_000L;
    public static final long ENERGY_RECEIVE = 2_000L;

    private int progress;
    @Nullable
    private CustomMissileData pendingBuild;
    private int syncedBuilding;
    private int syncedChipState;
    private int syncedWarheadState;
    private int syncedFuselageState;
    private int syncedStabilityState = -1;
    private int syncedThrusterState;
    private int syncedCanBuild;
    private CustomMissileData.ValidationStatus syncedValidation = CustomMissileData.ValidationStatus.MISSING_CHIP;
    private static final CustomMissileData.ValidationStatus[] VALIDATION_STATES = CustomMissileData.ValidationStatus.values();

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> BUILD_TICKS;
                case 2 -> menuEnergy() & 0xFFFF;
                case 3 -> isClientLevel() ? syncedBuilding : pendingBuild == null ? 0 : 1;
                case 4 -> chipState();
                case 5 -> warheadState();
                case 6 -> fuselageState();
                case 7 -> stabilityState();
                case 8 -> thrusterState();
                case 9 -> isClientLevel() ? syncedCanBuild : canBuildAuthoritative() ? 1 : 0;
                case 10 -> menuEnergy() >>> 16;
                case 11 -> validationStatus().ordinal();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> progress = Math.max(0, Math.min(BUILD_TICKS, value));
                // Menu DataSlots arrive as signed shorts on Forge 1.20.1.
                case 2 -> energy = (energy & 0xFFFF0000L) | (value & 0xFFFFL);
                case 3 -> syncedBuilding = value == 0 ? 0 : 1;
                case 4 -> syncedChipState = normalizeState(value);
                case 5 -> syncedWarheadState = normalizeState(value);
                case 6 -> syncedFuselageState = normalizeState(value);
                case 7 -> syncedStabilityState = Math.max(-1, Math.min(1, value));
                case 8 -> syncedThrusterState = normalizeState(value);
                case 9 -> syncedCanBuild = value == 0 ? 0 : 1;
                case 10 -> energy = (energy & 0xFFFFL) | ((value & 0x7FFFL) << 16);
                case 11 -> syncedValidation = value >= 0 && value < VALIDATION_STATES.length
                        ? VALIDATION_STATES[value] : CustomMissileData.ValidationStatus.UNKNOWN_DEFINITION;
                default -> { }
            }
        }

        @Override
        public int getCount() {
            return 12;
        }
    };

    private int menuEnergy() {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, energy));
    }

    public CustomMissileData.ValidationStatus validationStatus() {
        return isClientLevel() ? syncedValidation : validateInputs().status();
    }

    public MissileAssemblyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MISSILE_ASSEMBLY_BE.get(), pos, state,
                SLOT_COUNT, ENERGY_CAPACITY, ENERGY_RECEIVE);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MissileAssemblyBlockEntity be) {
        if (level.isClientSide) return;
        be.ensureNetworkInitialized();
        be.tickBuild();
    }

    private void tickBuild() {
        if (pendingBuild == null) return;
        CustomMissileData.ValidationResult current = validateInputs();
        if (!current.valid() || !pendingBuild.equals(current.data())
                || !inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) {
            cancelBuild();
            return;
        }
        if (energy < ENERGY_PER_TICK) return;

        setEnergyStored(energy - ENERGY_PER_TICK);
        progress++;
        if (progress >= BUILD_TICKS) {
            finishBuild(current.data());
        } else if (progress == 1 || progress % 5 == 0) {
            setChanged();
            sendUpdateToClient();
        }
    }

    public boolean startBuild() {
        if (pendingBuild != null || !inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) return false;
        CustomMissileData.ValidationResult validation = validateInputs();
        if (!validation.valid()) return false;
        pendingBuild = validation.data();
        progress = 0;
        setChanged();
        sendUpdateToClient();
        return true;
    }

    /** Kept as the packet-facing legacy method name. It now starts a timed job. */
    public void construct() {
        startBuild();
    }

    private void finishBuild(CustomMissileData data) {
        ItemStack result = new ItemStack(ModItems.MISSILE_CUSTOM.get());
        data.writeToStack(result);

        inventory.extractItem(SLOT_CHIP, 1, false);
        inventory.extractItem(SLOT_WARHEAD, 1, false);
        inventory.extractItem(SLOT_FUSELAGE, 1, false);
        if (!inventory.getStackInSlot(SLOT_FINS).isEmpty()) inventory.extractItem(SLOT_FINS, 1, false);
        inventory.extractItem(SLOT_THRUSTER, 1, false);
        inventory.setStackInSlot(SLOT_OUTPUT, result);

        progress = 0;
        pendingBuild = null;
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        setChanged();
        sendUpdateToClient();
    }

    private void cancelBuild() {
        if (pendingBuild == null && progress == 0) return;
        pendingBuild = null;
        progress = 0;
        setChanged();
        sendUpdateToClient();
    }

    public CustomMissileData.ValidationResult validateInputs() {
        return CustomMissileData.assemble(
                inventory.getStackInSlot(SLOT_CHIP),
                inventory.getStackInSlot(SLOT_WARHEAD),
                inventory.getStackInSlot(SLOT_FUSELAGE),
                inventory.getStackInSlot(SLOT_FINS),
                inventory.getStackInSlot(SLOT_THRUSTER));
    }

    public boolean canBuild() {
        if (isClientLevel()) return syncedCanBuild != 0;
        return canBuildAuthoritative();
    }

    private boolean canBuildAuthoritative() {
        return pendingBuild == null && inventory.getStackInSlot(SLOT_OUTPUT).isEmpty() && validateInputs().valid();
    }

    public boolean isBuilding() {
        return isClientLevel() ? syncedBuilding != 0 : pendingBuild != null;
    }

    public int getProgress() {
        return progress;
    }

    public int chipState() {
        if (isClientLevel()) return syncedChipState;
        return typeState(SLOT_CHIP, MissilePartDefinition.PartType.CHIP);
    }

    public int fuselageState() {
        if (isClientLevel()) return syncedFuselageState;
        return typeState(SLOT_FUSELAGE, MissilePartDefinition.PartType.FUSELAGE);
    }

    public int thrusterState() {
        if (isClientLevel()) return syncedThrusterState;
        ItemStack stack = inventory.getStackInSlot(SLOT_THRUSTER);
        if (stack.isEmpty()) return 0;
        CustomMissileData.ValidationStatus status = validateInputs().status();
        return status == CustomMissileData.ValidationStatus.VALID
                || status == CustomMissileData.ValidationStatus.WARHEAD_CONNECTOR_MISMATCH
                || status == CustomMissileData.ValidationStatus.WARHEAD_TOO_HEAVY
                || status == CustomMissileData.ValidationStatus.FINS_CONNECTOR_MISMATCH ? 1 : 0;
    }

    /** -1 = optional slot empty, 0 = invalid, 1 = compatible. */
    public int stabilityState() {
        if (isClientLevel()) return syncedStabilityState;
        ItemStack stack = inventory.getStackInSlot(SLOT_FINS);
        if (stack.isEmpty()) return -1;
        MissilePartDefinition fins = definition(stack);
        MissilePartDefinition fuselage = definition(inventory.getStackInSlot(SLOT_FUSELAGE));
        return fins != null && fuselage != null
                && fins.type() == MissilePartDefinition.PartType.FINS
                && fuselage.connectsTo(fins) ? 1 : 0;
    }

    public int warheadState() {
        if (isClientLevel()) return syncedWarheadState;
        MissilePartDefinition warhead = definition(inventory.getStackInSlot(SLOT_WARHEAD));
        MissilePartDefinition fuselage = definition(inventory.getStackInSlot(SLOT_FUSELAGE));
        MissilePartDefinition thruster = definition(inventory.getStackInSlot(SLOT_THRUSTER));
        return warhead != null && fuselage != null && thruster != null
                && warhead.type() == MissilePartDefinition.PartType.WARHEAD
                && warhead.connectsTo(fuselage) && warhead.weight() <= thruster.lift() ? 1 : 0;
    }

    private int typeState(int slot, MissilePartDefinition.PartType expected) {
        MissilePartDefinition definition = definition(inventory.getStackInSlot(slot));
        return definition != null && definition.type() == expected ? 1 : 0;
    }

    @Nullable
    private static MissilePartDefinition definition(ItemStack stack) {
        if (!(stack.getItem() instanceof MissilePartItem part)) return null;
        return MissilePartDefinitionManager.find(part.definitionId()).orElse(null);
    }

    private boolean isClientLevel() {
        return level != null && level.isClientSide;
    }

    private static int normalizeState(int value) {
        return value == 0 ? 0 : 1;
    }

    @Override
    protected boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SLOT_COUNT || slot == SLOT_OUTPUT || !(stack.getItem() instanceof MissilePartItem part)) {
            return false;
        }
        MissilePartDefinition.PartType expected = switch (slot) {
            case SLOT_CHIP -> MissilePartDefinition.PartType.CHIP;
            case SLOT_WARHEAD -> MissilePartDefinition.PartType.WARHEAD;
            case SLOT_FUSELAGE -> MissilePartDefinition.PartType.FUSELAGE;
            case SLOT_FINS -> MissilePartDefinition.PartType.FINS;
            case SLOT_THRUSTER -> MissilePartDefinition.PartType.THRUSTER;
            default -> null;
        };
        MissilePartDefinition loaded = MissilePartDefinitionManager.find(part.definitionId()).orElse(null);
        if (loaded != null) return loaded.type() == expected;

        // Client resource data is not authoritative; this fallback only controls slot UX before
        // the server definition sync arrives. Assembly validation never uses the name fallback.
        String path = part.definitionId().getPath();
        return switch (expected) {
            case CHIP -> path.startsWith("mp_c_");
            case WARHEAD -> path.startsWith("mp_warhead_");
            case FUSELAGE -> path.startsWith("mp_fuselage_");
            case FINS -> path.startsWith("mp_stability_") || path.equals("mp_s_20");
            case THRUSTER -> path.startsWith("mp_thruster_");
        };
    }

    @Override
    protected boolean isCriticalSlot(int slot) {
        return slot >= 0 && slot < SLOT_COUNT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("missile_build_progress", progress);
        if (pendingBuild != null) tag.put("missile_pending_build", pendingBuild.toTag());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        progress = Math.max(0, Math.min(BUILD_TICKS, tag.getInt("missile_build_progress")));
        pendingBuild = tag.contains("missile_pending_build")
                ? CustomMissileData.fromTag(tag.getCompound("missile_pending_build")).orElse(null)
                : null;
        if (pendingBuild == null) progress = 0;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.hbm_m.missile_assembly");
    }

    @Override
    public Component getDisplayName() {
        return getDefaultName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new MissileAssemblyMenu(id, inv, this);
    }

    public ContainerData getDataAccess() {
        return dataAccess;
    }

    public ModItemStackHandlerContainer asContainer() {
        return new ModItemStackHandlerContainer(inventory, this::setChanged);
    }
}
