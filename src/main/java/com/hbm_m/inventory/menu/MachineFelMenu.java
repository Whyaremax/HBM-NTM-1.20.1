package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.recipe.SilexWavelength;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Original battery/crystal slots and lossless 20MHE telemetry, with no invented progress cycle. */
public final class MachineFelMenu extends AbstractContainerMenu {
    private final MachineFelBlockEntity blockEntity;
    private final ContainerData data;
    public MachineFelMenu(int id, Inventory inventory, FriendlyByteBuf extra) {
        this(id, inventory, require(inventory, extra), new SimpleContainerData(SilexFelLayout.FEL_DATA));
    }
    public MachineFelMenu(int id, Inventory inventory, MachineFelBlockEntity be) { this(id, inventory, be, be.getContainerData()); }
    public MachineFelMenu(int id, Inventory inventory, MachineFelBlockEntity be, ContainerData data) {
        super(ModMenuTypes.FEL_MENU.get(), id); blockEntity = be; this.data = data; checkContainerDataCount(data, SilexFelLayout.FEL_DATA);
        var handler = be.getInventory(); var container = new ModItemStackHandlerContainer(handler, be::setChanged);
        addSlot(new Slot(container, 0, 182, 144) { @Override public boolean mayPlace(ItemStack stack) { return handler.isItemValid(0, stack); } });
        addSlot(new Slot(container, 1, 141, 23) {
            @Override public boolean mayPlace(ItemStack stack) { return handler.isItemValid(1, stack); }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 83 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 141));
        addDataSlots(data);
    }
    private static MachineFelBlockEntity require(Inventory inventory, FriendlyByteBuf extra) {
        var pos = extra.readBlockPos();
        if (inventory.player.level().getBlockEntity(pos) instanceof MachineFelBlockEntity be) return be;
        throw new IllegalStateException("Missing FEL controller at " + pos);
    }
    public static MachineFelMenu create(int id, Inventory inventory, MachineFelBlockEntity be) { return new MachineFelMenu(id, inventory, be); }
    public MachineFelBlockEntity getBlockEntity() { return blockEntity; }
    public long getEnergyStored() { return ContainerDataCodec.readLong(data, 0); }
    public long getMaxEnergyStored() { return ContainerDataCodec.readLong(data, 4); }
    public SilexWavelength getMode() { return SilexWavelength.values()[Math.max(0, Math.min(SilexWavelength.values().length - 1, data.get(8)))]; }
    public boolean isOn() { return data.get(9) != 0; }
    public int getDistance() { return data.get(10) & 0xffff; }
    public boolean isMissingValidSilex() { return data.get(11) != 0; }
    @Override public boolean stillValid(Player player) {
        var level = blockEntity.getLevel(); var pos = blockEntity.getBlockPos();
        return level != null && level == player.level() && !blockEntity.isRemoved() && level.hasChunkAt(pos)
                && level.getBlockEntity(pos) == blockEntity && level.getBlockState(pos).is(ModBlocks.FEL.get())
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !slots.get(index).hasItem()) return ItemStack.EMPTY;
        var slot = slots.get(index); var stack = slot.getItem(); var original = stack.copy(); boolean moved;
        if (index < 2) moved = moveItemStackTo(stack, 2, slots.size(), true);
        else if (blockEntity.getInventory().isItemValid(0, stack)) moved = moveItemStackTo(stack, 0, 1, false);
        else moved = moveItemStackTo(stack, 1, 2, false);
        if (!moved || stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged(); slot.onTake(player, stack); return original;
    }
}
