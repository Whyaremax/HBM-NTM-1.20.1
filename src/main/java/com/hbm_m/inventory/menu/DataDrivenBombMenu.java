package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.bomb.BombDefinition;
import com.hbm_m.bomb.BombDefinitionManager;
import com.hbm_m.bomb.BombGuiLayout;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class DataDrivenBombMenu extends AbstractContainerMenu {
    private static final int STATUS_WORDS = 3;
    private static final int MAX_HINT_ALTERNATIVES = 8;
    private static final int ARMED = 1, READY = 2;
    private final DataDrivenBombBlockEntity bomb;
    private final net.minecraft.world.Container container;
    private final int componentSlots;
    private final ContainerData status;
    private final BombGuiLayout layout;
    private final List<List<Item>> requirements;
    private final BombDefinition openedDefinition;

    public DataDrivenBombMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, null, OpenData.read(buffer));
    }

    public DataDrivenBombMenu(int id, Inventory inventory, DataDrivenBombBlockEntity bomb) {
        this(id, inventory, bomb, OpenData.forBomb(bomb));
    }

    private DataDrivenBombMenu(int id, Inventory inventory, DataDrivenBombBlockEntity bomb, OpenData data) {
        super(ModMenuTypes.DATA_DRIVEN_BOMB_MENU.get(), id);
        this.bomb = bomb;
        this.openedDefinition = bomb == null ? null : BombDefinitionManager.find(bomb.definitionId()).orElse(null);
        this.componentSlots = data.slotCount;
        this.layout = BombGuiLayout.resolve(data.layoutId, componentSlots);
        this.requirements = data.requirements;
        // Always use a local menu inventory on the client, even when the chunk
        // is present. World BE packets must not overwrite synchronized slots.
        this.container = bomb != null ? bomb : new SimpleContainer(componentSlots);
        this.status = bomb == null ? new SimpleContainerData(STATUS_WORDS) : new ContainerData() {
            @Override public int get(int index) {
                return switch (index) {
                    case 0 -> (bomb.isArmed() ? ARMED : 0) | (bomb.isReady() ? READY : 0);
                    case 1 -> bomb.fuseRemaining() & 0xFFFF;
                    case 2 -> bomb.fuseRemaining() >>> 16;
                    default -> 0;
                };
            }
            @Override public void set(int index, int value) { }
            @Override public int getCount() { return STATUS_WORDS; }
        };
        addDataSlots(status);

        for (int slot = 0; slot < componentSlots; slot++) {
            final int componentSlot = slot;
            BombGuiLayout.Point point = layout.componentSlot(slot);
            addSlot(new Slot(container, slot, point.x(), point.y()) {
                @Override public boolean mayPlace(ItemStack stack) {
                    if (bomb != null) return bomb.canPlaceItem(componentSlot, stack);
                    var allowed = requirements.get(componentSlot);
                    return !isArmed() && (allowed.isEmpty() || allowed.contains(stack.getItem()));
                }
                @Override public boolean mayPickup(Player player) {
                    return !isArmed();
                }
                @Override public int getMaxStackSize() {
                    return bomb != null ? bomb.getMaxStackSize() : data.maxStackSize;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9,
                        layout.inventoryX() + column * 18, layout.inventoryY() + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, layout.inventoryX() + column * 18, layout.hotbarY()));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return bomb == null || (bomb.stillValid(player) && openedDefinition != null
                && BombDefinitionManager.find(bomb.definitionId()).orElse(null) == openedDefinition);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack original = slot.getItem();
        ItemStack copy = original.copy();
        if (index < componentSlots) {
            if (!moveItemStackTo(original, componentSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int component = 0; component < componentSlots && !original.isEmpty(); component++) {
                if (getSlot(component).mayPlace(original)
                        && moveItemStackTo(original, component, component + 1, false)) moved = true;
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (original.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, original);
        return copy;
    }

    public boolean isArmed() { return (status.get(0) & ARMED) != 0; }
    public boolean isReady() { return (status.get(0) & READY) != 0; }
    public int fuseRemaining() { return (status.get(1) & 0xFFFF) | ((status.get(2) & 0xFFFF) << 16); }
    public BombGuiLayout layout() { return layout; }
    public int componentSlots() { return componentSlots; }
    public List<Item> requirements(int slot) { return requirements.get(slot); }

    public static void writeOpenData(FriendlyByteBuf buffer, DataDrivenBombBlockEntity bomb) {
        var data = OpenData.forBomb(bomb);
        buffer.writeVarInt(data.slotCount);
        buffer.writeResourceLocation(data.layoutId);
        buffer.writeVarInt(data.maxStackSize);
        for (var allowed : data.requirements) {
            buffer.writeVarInt(allowed.size());
            for (var item : allowed) buffer.writeId(BuiltInRegistries.ITEM, item);
        }
    }

    /** Counts matching component slots from the menu's synchronized item view. */
    public int countComponents(Item item) {
        int count = 0;
        for (int slot = 0; slot < componentSlots; slot++) {
            if (getSlot(slot).getItem().is(item)) count++;
        }
        return count;
    }

    private record OpenData(int slotCount, ResourceLocation layoutId, int maxStackSize,
                            List<List<Item>> requirements) {
        private static OpenData forBomb(DataDrivenBombBlockEntity bomb) {
            var definition = BombDefinitionManager.require(bomb.definitionId());
            var rows = new java.util.ArrayList<List<Item>>(definition.slotCount());
            var fixed = definition.fixedComponents();
            for (int slot = 0; slot < definition.slotCount(); slot++) {
                rows.add(fixed.isEmpty() || fixed.get(slot).size() > MAX_HINT_ALTERNATIVES ? List.of()
                        : fixed.get(slot).stream().map(BuiltInRegistries.ITEM::get).distinct().toList());
            }
            return new OpenData(definition.slotCount(), definition.guiLayout(), definition.maxStackSize(), List.copyOf(rows));
        }

        private static OpenData read(FriendlyByteBuf buffer) {
            int slotCount = bounded(buffer.readVarInt(), 1, BombDefinition.MAX_COMPONENT_SLOTS);
            ResourceLocation layoutId = buffer.readResourceLocation();
            int limit = bounded(buffer.readVarInt(), 1, 64);
            var rows = new java.util.ArrayList<List<Item>>(slotCount);
            for (int slot = 0; slot < slotCount; slot++) {
                int count = bounded(buffer.readVarInt(), 0, MAX_HINT_ALTERNATIVES);
                var allowed = new java.util.ArrayList<Item>(count);
                for (int i = 0; i < count; i++)
                    allowed.add(java.util.Objects.requireNonNull(buffer.readById(BuiltInRegistries.ITEM)));
                rows.add(List.copyOf(allowed));
            }
            return new OpenData(slotCount, layoutId, limit, List.copyOf(rows));
        }

        private static int bounded(int value, int min, int max) {
            if (value < min || value > max) throw new IllegalArgumentException("Invalid bomb menu data: " + value);
            return value;
        }
    }
}
