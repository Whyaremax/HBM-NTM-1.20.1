package com.hbm_m.inventory.menu;

import com.hbm_m.block.machines.dfc.DarkFusionBlock.Role;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity.Status;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;

public final class DarkFusionMenu extends AbstractContainerMenu {
    public static final int TOGGLE = 0;
    public static final int PURGE_FIRST_TANK = 5;
    public static final int SETTING_BASE = 100;
    public static final int PANEL_EXTENSION = 32;

    private static final int STORED = 0;
    private static final int CAPACITY = 4;
    private static final int GENERATION = 8;
    private static final int FIRST_TANK = 12;
    private static final int TANK_WIDTH = 6;
    private static final int STATUS = 24;
    private static final int SETTING = 25;
    private static final int ARMED = 26;
    private static final int HEAT = 27;
    private static final int FIELD = 28;
    private static final int BEAM_LENGTH = 29;
    private static final int SYNCED = 30;
    private static final int DATA_SIZE = 31;

    private final DarkFusionBlockEntity machine;
    private final ContainerData data;
    private final int machineSlots;

    public DarkFusionMenu(int id, Inventory player, FriendlyByteBuf buffer) {
        this(id, player, findMachine(player, buffer), new SimpleContainerData(DATA_SIZE));
    }

    public DarkFusionMenu(int id, Inventory player, DarkFusionBlockEntity machine) {
        this(id, player, machine, serverData(machine));
    }

    private DarkFusionMenu(int id, Inventory player, DarkFusionBlockEntity machine, ContainerData data) {
        super(ModMenuTypes.DARK_FUSION_MENU.get(), id);
        this.machine = machine;
        this.data = data;
        this.machineSlots = machine.getInventory().getSlots();

        var container = new ModItemStackHandlerContainer(machine.getInventory(), machine::setChanged);
        if (role() == Role.CORE) {
            addMachineSlot(container, 0, 62, 53);
            addMachineSlot(container, 1, 80, 53);
            addMachineSlot(container, 2, 98, 53);
        } else if (role() == Role.STABILIZER) {
            addMachineSlot(container, 0, 80, 17);
        } else if (role() == Role.INJECTOR) {
            addMachineSlot(container, 0, 26, 17);
            addMachineSlot(container, 1, 26, 53);
            addMachineSlot(container, 2, 134, 17);
            addMachineSlot(container, 3, 134, 53);
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(player, 9 + row * 9 + col, 8 + col * 18, 84 + PANEL_EXTENSION + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(player, col, 8 + col * 18, 142 + PANEL_EXTENSION));
        }
        addDataSlots(data);
    }

    private void addMachineSlot(ModItemStackHandlerContainer container, int slot, int x, int y) {
        addSlot(new Slot(container, slot, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return machine.getInventory().isItemValid(slot, stack);
            }

            @Override
            public int getMaxStackSize() {
                return machine.getInventory().getSlotLimit(slot);
            }
        });
    }

    private static DarkFusionBlockEntity findMachine(Inventory inventory, FriendlyByteBuf buffer) {
        var pos = buffer.readBlockPos();
        if (inventory.player.level().getBlockEntity(pos) instanceof DarkFusionBlockEntity machine) return machine;
        throw new IllegalStateException("Dark Fusion component missing at " + pos);
    }

    private static ContainerData serverData(DarkFusionBlockEntity machine) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index < CAPACITY) return ContainerDataCodec.word(machine.getEnergyStored(), index - STORED);
                if (index < GENERATION) return ContainerDataCodec.word(machine.getMaxEnergyStored(), index - CAPACITY);
                if (index < FIRST_TANK) return ContainerDataCodec.word(machine.lastGenerated(), index - GENERATION);
                if (index < STATUS) {
                    int tank = (index - FIRST_TANK) / TANK_WIDTH;
                    int word = (index - FIRST_TANK) % TANK_WIDTH;
                    if (tank >= machine.tankCount()) return 0;
                    return switch (word / 2) {
                        case 0 -> ContainerDataCodec.word(machine.tankFill(tank), word);
                        case 1 -> ContainerDataCodec.word(machine.tankCapacity(tank), word - 2);
                        case 2 -> {
                            var fluid = BuiltInRegistries.FLUID.get(machine.tankFluidId(tank));
                            yield ContainerDataCodec.word(BuiltInRegistries.FLUID.getId(fluid), word - 4);
                        }
                        default -> throw new IllegalArgumentException("Unexpected DFC tank data word");
                    };
                }
                return switch (index) {
                    case STATUS -> machine.status().ordinal();
                    case SETTING -> machine.setting();
                    case ARMED -> machine.armed() ? 1 : 0;
                    case HEAT -> machine.heat();
                    case FIELD -> machine.field();
                    case BEAM_LENGTH -> machine.beamLength();
                    case SYNCED -> 1;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return DATA_SIZE;
            }
        };
    }

    public Role role() { return machine.role(); }
    public long stored() { return ContainerDataCodec.readLong(data, STORED); }
    public long capacity() { return ContainerDataCodec.readLong(data, CAPACITY); }
    public long output() { return ContainerDataCodec.readLong(data, GENERATION); }
    public Status status() {
        int index = data.get(STATUS);
        return index >= 0 && index < Status.values().length ? Status.values()[index] : Status.OFFLINE;
    }
    public int setting() { return data.get(SETTING); }
    public boolean armed() { return data.get(ARMED) != 0; }
    public int heat() { return data.get(HEAT); }
    public int field() { return data.get(FIELD); }
    public int beamLength() { return data.get(BEAM_LENGTH); }
    public boolean synced() { return data.get(SYNCED) != 0; }

    public FluidStack tank(int tank) {
        int start = FIRST_TANK + tank * TANK_WIDTH;
        int amount = ContainerDataCodec.readInt(data, start);
        if (amount <= 0) return FluidStack.EMPTY;
        return new FluidStack(tankFluid(tank), amount);
    }

    public Fluid tankFluid(int tank) {
        int start = FIRST_TANK + tank * TANK_WIDTH;
        var fluid = BuiltInRegistries.FLUID.byId(ContainerDataCodec.readInt(data, start + 4));
        return fluid == null ? Fluids.EMPTY : fluid;
    }

    public int tankCapacity(int tank) {
        return ContainerDataCodec.readInt(data, FIRST_TANK + tank * TANK_WIDTH + 2);
    }

    @Override
    public boolean clickMenuButton(Player player, int action) {
        return stillValid(player) && machine.control(player, action);
    }

    @Override
    public boolean stillValid(Player player) {
        var level = machine.getLevel();
        var pos = machine.getBlockPos();
        return level != null && level == player.level() && !machine.isRemoved()
                && level.hasChunkAt(pos) && level.getBlockEntity(pos) == machine
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < machineSlots) {
            moved = moveItemStackTo(stack, machineSlots, slots.size(), true);
        } else {
            moved = machineSlots > 0 && moveItemStackTo(stack, 0, machineSlots, false);
            if (!moved) {
                int hotbar = slots.size() - 9;
                moved = index < hotbar ? moveItemStackTo(stack, hotbar, slots.size(), false)
                        : moveItemStackTo(stack, machineSlots, hotbar, false);
            }
        }
        if (!moved || original.getCount() == stack.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
